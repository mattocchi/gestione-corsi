package it.attocchi.views.admin;

import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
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
import it.attocchi.service.PagamentoService;
import it.attocchi.service.PagamentoService.SpesaFamiglia;
import it.attocchi.service.UserService;
import it.attocchi.views.AnagraficaFields;
import it.attocchi.views.Formati;
import it.attocchi.views.IntestazioneFields;
import it.attocchi.views.MainLayout;
import it.attocchi.views.Stili;
import it.attocchi.views.UtenteFields;
import it.attocchi.views.ViewSupport;
import jakarta.annotation.security.RolesAllowed;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Scheda di un genitore (admin e segreteria), pagina {@code genitori/<id>} o {@code genitori/nuovo} al posto del
 * vecchio dialog di Genitori: utente e contatti, figli (con i collegamenti alle loro schede e la spesa prevista sui
 * corsi attivi), dati anagrafici e intestazione dei documenti fiscali.
 */
@Route(value = "genitori" + PaginaScheda.MODELLO_ID, layout = MainLayout.class)
@RolesAllowed({"ADMIN", "SEGRETERIA"})
public class GenitoreView extends PaginaScheda {

    private final GenitoreService genitoreService;
    private final UserService userService;
    private final AllievoService allievoService;
    private final PagamentoService pagamentoService;
    private Genitore genitore;

    public GenitoreView(GenitoreService genitoreService, UserService userService, AllievoService allievoService,
                        PagamentoService pagamentoService) {
        super(GenitoriView.class, "Torna ai genitori");
        this.genitoreService = genitoreService;
        this.pagamentoService = pagamentoService;
        this.userService = userService;
        this.allievoService = allievoService;
    }

    /** Apre la scheda del genitore ({@code null} = nuovo). */
    public static void apri(Long id) {
        apri(GenitoreView.class, id);
    }

    @Override
    protected Long idAperto() {
        return genitore != null ? genitore.getId() : null;
    }

    @Override
    protected boolean carica(Optional<Long> id) {
        genitore = id.isPresent() ? genitoreService.findById(id.get()).orElse(null) : new Genitore();
        if (genitore == null) {
            return false;
        }
        boolean nuovo = genitore.getId() == null;

        User user = nuovo ? new User() : genitore.getUser();
        UtenteFields utente = new UtenteFields(user, userService, true);
        Binder<Genitore> binder = new Binder<>(Genitore.class);
        AnagraficaFields<Genitore> anagrafica = new AnagraficaFields<>(binder, false, false);
        IntestazioneFields<Genitore> intestazione = new IntestazioneFields<>(binder, user, IntestazioneFields.AIUTO_GENITORE);
        binder.readBean(genitore);

        // Figli: anche allievi di un altro genitore, che al salvataggio passano a questo
        MultiSelectComboBox<Allievo> figli = new MultiSelectComboBox<>("Figli");
        figli.setPlaceholder("Cerca un allievo");
        figli.setHelperText("Un allievo con un altro genitore passa a questo; togliendolo resta senza genitore");
        figli.setItems(allievoService.findAll().stream()
            .sorted(Comparator.comparing(Allievo::getNomeCompleto, String.CASE_INSENSITIVE_ORDER)).toList());
        Genitore questo = genitore;
        figli.setItemLabelGenerator(allievo -> allievo.getGenitore() != null && !allievo.getGenitore().equals(questo)
            ? allievo.getNomeCompleto() + " (figlio di " + allievo.getGenitore().getNomeCompleto() + ")"
            : allievo.getNomeCompleto());
        Set<Allievo> figliSalvati = nuovo ? Set.of() : Set.copyOf(allievoService.findByGenitore(genitore.getId()));
        figli.setValue(figliSalvati);
        figli.addClassNames("w-full");

        // Link alle schede dei figli già collegati (non di quelli appena scelti nel campo)
        HorizontalLayout collegamenti = new HorizontalLayout();
        collegamenti.addClassNames("flex-wrap gap-x-2 gap-y-0");
        figliSalvati.stream().sorted(Comparator.comparing(Allievo::getNomeCompleto, String.CASE_INSENSITIVE_ORDER))
            .forEach(figlio -> collegamenti.add(SchedaCollegata.link(figlio.getNomeCompleto(), AllievoView.class, figlio.getId())));
        collegamenti.setVisible(!figliSalvati.isEmpty());

        VerticalLayout scheda = new VerticalLayout(
            ViewSupport.sezione("Utente e contatti"), new FormLayout(utente.getComponents()),
            ViewSupport.sezione("Figli"), figli, collegamenti);
        if (!nuovo) {
            scheda.add(ViewSupport.sezione("Corsi attivi dei figli"), spesaFamiglia(genitore.getId()));
        }
        scheda.add(ViewSupport.sezione("Dati anagrafici"), new FormLayout(anagrafica.getComponents()));
        scheda.add(intestazione.getSezione());
        scheda.addClassNames("p-0");

        mostra(nuovo ? "Nuovo genitore" : genitore.getNomeCompleto(), scheda,
            () -> binder.hasChanges() || utente.hasChanges() || !figli.getValue().equals(figliSalvati), () -> {
                // Valida tutto prima di salvare: niente utenti creati per un genitore che poi non si salva
                boolean valido = binder.validate().isOk() & utente.validate();
                if (!valido || !binder.writeBeanIfValid(genitore) || !utente.writeBeanIfValid(user)) {
                    return null;
                }
                try {
                    List<String> spostati = genitoreService.salvaConFigli(genitore, user, utente.getPassword(),
                        figli.getValue().stream().map(Allievo::getId).toList());
                    return new Salvato(genitore.getId(), spostati.isEmpty() ? "Genitore salvato con successo"
                        : "Genitore salvato. Spostati a questo genitore: " + String.join(", ", spostati));
                } catch (RuntimeException ex) {
                    Notification.show("Errore nel salvataggio: " + ViewSupport.messaggio(ex));
                    return null;
                }
            });
        return true;
    }

    /**
     * Spesa prevista della famiglia sui corsi attivi dei figli (anche non pubblicati): totali in alto, poi una riga
     * per figlio.
     */
    private Div spesaFamiglia(Long genitoreId) {
        Map<Allievo, SpesaFamiglia> perFiglio = pagamentoService.spesaPerFiglio(genitoreId);
        Div riquadro = new Div();
        riquadro.addClassNames("flex flex-col gap-1 w-full");
        if (perFiglio.isEmpty()) {
            Span nessuno = new Span("Nessun figlio iscritto a corsi attivi");
            nessuno.addClassNames(Stili.TESTO_SECONDARIO);
            riquadro.add(nessuno);
            return riquadro;
        }
        SpesaFamiglia totale = perFiglio.values().stream().reduce(SpesaFamiglia.NESSUNA, SpesaFamiglia::piu);
        Div riepilogo = new Div(new Span(corsi(totale.corsi())),
            new Span("Spesa prevista " + Formati.euro(totale.quota())),
            new Span("Pagato " + Formati.euro(totale.pagato())),
            new Span("Residuo " + Formati.euro(totale.residuo())));
        riepilogo.addClassNames(Stili.RIEPILOGO_PAGAMENTI);
        riepilogo.getElement().setAttribute("aria-label", "Spesa prevista della famiglia");
        riquadro.add(riepilogo);
        perFiglio.forEach((figlio, spesa) -> {
            Span riga = new Span(figlio.getNomeCompleto() + ": " + corsi(spesa.corsi()) + " · spesa prevista "
                + Formati.euro(spesa.quota()) + " · pagato " + Formati.euro(spesa.pagato())
                + " · residuo " + Formati.euro(spesa.residuo()));
            riga.addClassNames(Stili.TESTO_SECONDARIO);
            riquadro.add(riga);
        });
        return riquadro;
    }

    private static String corsi(int corsi) {
        return corsi + (corsi == 1 ? " corso" : " corsi");
    }
}
