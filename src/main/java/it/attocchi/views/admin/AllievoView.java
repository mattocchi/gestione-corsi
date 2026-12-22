package it.attocchi.views.admin;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.router.Route;
import it.attocchi.entity.Allievo;
import it.attocchi.entity.Genitore;
import it.attocchi.entity.User;
import it.attocchi.service.AllievoService;
import it.attocchi.service.GenitoreService;
import it.attocchi.service.UserService;
import it.attocchi.views.AnagraficaFields;
import it.attocchi.views.IntestazioneFields;
import it.attocchi.views.MainLayout;
import it.attocchi.views.SchedaAllievo;
import it.attocchi.views.UtenteFields;
import it.attocchi.views.ViewSupport;
import jakarta.annotation.security.RolesAllowed;

import java.util.Optional;

/**
 * Scheda di un allievo (admin e segreteria), pagina {@code allievi/<id>} o {@code allievi/nuovo} al posto del vecchio
 * dialog di Allievi: {@link SchedaAllievo} con il genitore (anche creato al volo) e il collegamento alla sua scheda.
 */
@Route(value = "allievi" + PaginaScheda.MODELLO_ID, layout = MainLayout.class)
@RolesAllowed({"ADMIN", "SEGRETERIA"})
public class AllievoView extends PaginaScheda {

    private final AllievoService allievoService;
    private final UserService userService;
    private final GenitoreService genitoreService;
    private Allievo allievo;

    public AllievoView(AllievoService allievoService, UserService userService, GenitoreService genitoreService) {
        super(AllieviView.class, "Torna agli allievi");
        this.allievoService = allievoService;
        this.userService = userService;
        this.genitoreService = genitoreService;
    }

    /** Apre la scheda dell'allievo ({@code null} = nuovo). */
    public static void apri(Long id) {
        apri(AllievoView.class, id);
    }

    @Override
    protected Long idAperto() {
        return allievo != null ? allievo.getId() : null;
    }

    @Override
    protected boolean carica(Optional<Long> id) {
        allievo = id.isPresent() ? allievoService.findById(id.get()) : new Allievo();
        if (allievo == null) {
            return false;
        }
        boolean nuovo = allievo.getId() == null;

        // Nome, cognome, contatti e credenziali sono dell'utente collegato all'allievo
        User user = nuovo ? new User() : allievo.getUser();
        UtenteFields utente = new UtenteFields(user, userService, true);

        Binder<Allievo> binder = new Binder<>(Allievo.class);
        ComboBox<Genitore> genitore = new ComboBox<>("Genitore");
        genitore.setItems(genitoreService.findAll());
        genitore.setItemLabelGenerator(Genitore::getNomeCompleto);
        // Facoltativo: gli allievi adulti non hanno genitore (documenti ed email vanno all'allievo)
        genitore.setClearButtonVisible(true);
        genitore.setHelperText("Lascia vuoto per gli allievi adulti; scrivi un nome nuovo e premi Invio per crearlo");
        binder.forField(genitore).bind(Allievo::getGenitore, Allievo::setGenitore);
        // Genitore non ancora presente: si crea al volo scrivendone il nome (Invio) o con il pulsante "+"
        genitore.setAllowCustomValue(true);
        genitore.addCustomValueSetListener(e -> nuovoGenitore(genitore, e.getDetail()));
        Button nuovoGenitore = ViewSupport.iconButton(VaadinIcon.PLUS, "Nuovo genitore", e -> nuovoGenitore(genitore, ""));
        nuovoGenitore.setTooltipText("Nuovo genitore");
        genitore.addClassNames("grow");
        HorizontalLayout sceltaGenitore = new HorizontalLayout(genitore, nuovoGenitore);
        sceltaGenitore.addClassNames("w-full items-baseline gap-2");
        AnagraficaFields<Allievo> anagrafica = new AnagraficaFields<>(binder, true);
        IntestazioneFields<Allievo> intestazione = new IntestazioneFields<>(binder, user, IntestazioneFields.AIUTO_ALLIEVO);
        binder.readBean(allievo);

        // Link alla scheda del genitore già collegato (non a quello appena scelto nel campo)
        Component campoGenitore = sceltaGenitore;
        if (!nuovo && allievo.getGenitore() != null) {
            VerticalLayout genitoreECollegamento = new VerticalLayout(sceltaGenitore, SchedaCollegata.link(
                allievo.getGenitore().getNomeCompleto(), GenitoreView.class, allievo.getGenitore().getId()));
            genitoreECollegamento.addClassNames("p-0 gap-0 items-start");
            campoGenitore = genitoreECollegamento;
        }
        // Con genitore i contatti di riferimento sono i suoi; allievo adulto: contatti e indirizzo propri
        SchedaAllievo scheda = new SchedaAllievo(utente, anagrafica, campoGenitore, true);
        scheda.conIntestazione(intestazione);
        scheda.mostraGenitore(genitore.getValue());
        genitore.addValueChangeListener(e -> scheda.mostraGenitore(e.getValue()));

        mostra(nuovo ? "Nuovo allievo" : allievo.getNomeCompleto(), scheda,
            () -> binder.hasChanges() || utente.hasChanges(), () -> {
                // Valida tutto prima di salvare: niente utenti creati per un allievo che poi non si salva
                boolean valido = binder.validate().isOk() & utente.validate();
                if (!valido || !binder.writeBeanIfValid(allievo) || !utente.writeBeanIfValid(user)) {
                    return null;
                }
                try {
                    return new Salvato(allievoService.salva(allievo, user, utente.getPassword()).getId(),
                        "Allievo salvato con successo");
                } catch (RuntimeException ex) {
                    Notification.show("Errore nel salvataggio: " + ViewSupport.messaggio(ex));
                    return null;
                }
            });
        return true;
    }

    /** Crea un genitore al volo ({@link NuovoGenitoreRapidoDialog}) e lo sceglie nel campo. */
    private void nuovoGenitore(ComboBox<Genitore> campo, String testo) {
        new NuovoGenitoreRapidoDialog(genitoreService, testo, scelto -> {
            campo.setItems(genitoreService.findAll());
            campo.setValue(scelto);
        }).open();
    }
}
