package it.attocchi.views.admin;

import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.router.Route;
import it.attocchi.entity.Insegnante;
import it.attocchi.entity.User;
import it.attocchi.service.InsegnanteService;
import it.attocchi.service.UserService;
import it.attocchi.views.AnagraficaFields;
import it.attocchi.views.MainLayout;
import it.attocchi.views.UtenteFields;
import it.attocchi.views.ViewSupport;
import jakarta.annotation.security.RolesAllowed;

import java.util.Locale;
import java.util.Optional;

/**
 * Scheda di un insegnante (admin e segreteria), pagina {@code insegnanti/<id>} o {@code insegnanti/nuovo} al posto
 * del vecchio dialog di Insegnanti: utente e contatti, insegnamento (tariffa, forfait, biografia), dati anagrafici.
 */
@Route(value = "insegnanti" + PaginaScheda.MODELLO_ID, layout = MainLayout.class)
@RolesAllowed({"ADMIN", "SEGRETERIA"})
public class InsegnanteView extends PaginaScheda {

    private final InsegnanteService insegnanteService;
    private final UserService userService;
    private Insegnante insegnante;

    public InsegnanteView(InsegnanteService insegnanteService, UserService userService) {
        super(InsegnantiView.class, "Torna agli insegnanti");
        this.insegnanteService = insegnanteService;
        this.userService = userService;
    }

    /** Apre la scheda dell'insegnante ({@code null} = nuovo). */
    public static void apri(Long id) {
        apri(InsegnanteView.class, id);
    }

    @Override
    protected Long idAperto() {
        return insegnante != null ? insegnante.getId() : null;
    }

    @Override
    protected boolean carica(Optional<Long> id) {
        insegnante = id.isPresent() ? insegnanteService.findById(id.get()).orElse(null) : new Insegnante();
        if (insegnante == null) {
            return false;
        }
        boolean nuovo = insegnante.getId() == null;

        User user = nuovo ? new User() : insegnante.getUser();
        UtenteFields utente = new UtenteFields(user, userService, true);

        Binder<Insegnante> binder = new Binder<>(Insegnante.class);
        TextField specializzazione = new TextField("Specializzazione");
        BigDecimalField tariffa = new BigDecimalField("Tariffa oraria");
        tariffa.setLocale(Locale.ITALY);
        tariffa.setPrefixComponent(new Span("€"));
        tariffa.setSuffixComponent(new Span("/ora"));
        TextArea biografia = new TextArea("Biografia");
        binder.forField(specializzazione).withNullRepresentation("")
            .bind(Insegnante::getSpecializzazione, Insegnante::setSpecializzazione);
        binder.forField(tariffa).withValidator(t -> t == null || t.signum() >= 0, "La tariffa non può essere negativa")
            .bind(Insegnante::getTariffaOraria, Insegnante::setTariffaOraria);
        BigDecimalField forfait = new BigDecimalField("Rimborso forfettario annuo");
        forfait.setLocale(Locale.ITALY);
        forfait.setPrefixComponent(new Span("€"));
        forfait.setSuffixComponent(new Span("/anno"));
        forfait.setClearButtonVisible(true);
        forfait.setHelperText("Facoltativo: per ogni anno scolastico in cui ha corsi, si somma al costo delle lezioni");
        binder.forField(forfait).withValidator(f -> f == null || f.signum() >= 0, "Il rimborso non può essere negativo")
            .bind(Insegnante::getRimborsoForfettario, Insegnante::setRimborsoForfettario);
        binder.forField(biografia).withNullRepresentation("").bind(Insegnante::getBiografia, Insegnante::setBiografia);
        AnagraficaFields<Insegnante> anagrafica = new AnagraficaFields<>(binder, false);
        binder.readBean(insegnante);

        FormLayout insegnamento = new FormLayout(specializzazione, tariffa, forfait, biografia);
        insegnamento.setColspan(biografia, 2);
        VerticalLayout scheda = new VerticalLayout(
            ViewSupport.sezione("Utente e contatti"), new FormLayout(utente.getComponents()),
            ViewSupport.sezione("Insegnamento"), insegnamento,
            ViewSupport.sezione("Dati anagrafici"), new FormLayout(anagrafica.getComponents()));
        scheda.addClassNames("p-0");

        mostra(nuovo ? "Nuovo insegnante" : insegnante.getNomeCompleto(), scheda,
            () -> binder.hasChanges() || utente.hasChanges(), () -> {
                // Valida tutto prima di salvare: niente utenti creati per un insegnante che poi non si salva
                boolean valido = binder.validate().isOk() & utente.validate();
                if (!valido || !binder.writeBeanIfValid(insegnante) || !utente.writeBeanIfValid(user)) {
                    return null;
                }
                try {
                    return new Salvato(insegnanteService.salva(insegnante, user, utente.getPassword()).getId(),
                        "Insegnante salvato con successo");
                } catch (RuntimeException ex) {
                    Notification.show("Errore nel salvataggio: " + ViewSupport.messaggio(ex));
                    return null;
                }
            });
        return true;
    }
}
