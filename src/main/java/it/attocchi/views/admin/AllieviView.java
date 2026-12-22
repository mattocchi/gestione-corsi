package it.attocchi.views.admin;

import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.badge.BadgeVariant;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.dataview.GridListDataView;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.shared.Tooltip;
import com.vaadin.flow.function.SerializablePredicate;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import it.attocchi.entity.Genitore;
import it.attocchi.entity.Allievo;
import it.attocchi.entity.Corso;
import it.attocchi.security.SecurityService;
import it.attocchi.service.AllievoService;
import it.attocchi.service.CorsoService;
import it.attocchi.service.DocumentiService;
import it.attocchi.service.SchedeRuoliService;
import it.attocchi.views.CardMobile;
import it.attocchi.views.Formati;
import it.attocchi.views.MainLayout;
import it.attocchi.views.RicercaRapida;
import it.attocchi.views.FiltriIndirizzo;
import it.attocchi.views.ViewSupport;
import jakarta.annotation.security.RolesAllowed;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Route(value = "allievi", layout = MainLayout.class)
@PageTitle("Allievi")
@Menu(title = "Allievi", order = 11, icon = "vaadin:academy-cap")
@RolesAllowed({"ADMIN", "SEGRETERIA"})
public class AllieviView extends VerticalLayout implements BeforeEnterObserver {

    private final AllievoService allievoService;
    /** L'eliminazione degli allievi è riservata all'admin. */
    private final boolean puoEliminare;
    private final SchedeRuoliService schedeRuoliService;

    private final Grid<Allievo> grid = new Grid<>(Allievo.class, false);
    private final RicercaRapida ricerca = new RicercaRapida();
    private final ComboBox<FiltroCorso> filtroCorso = new ComboBox<>();
    /** Parametri dell'indirizzo: corso filtrato (id, o {@value #SENZA_CORSI}). */
    public static final String PARAMETRO_CORSO = "corso";
    private static final String SENZA_CORSI = "senza";
    private final FiltriIndirizzo filtri = new FiltriIndirizzo(AllieviView.class);
    private GridListDataView<Allievo> allievi;
    private List<Allievo> tutti = List.of();

    /** Scelta del filtro per corso: un corso, oppure ({@code corso == null}) gli allievi senza corsi. */
    public record FiltroCorso(Corso corso) {

        static final FiltroCorso SENZA_CORSI = new FiltroCorso(null);

        String etichetta() {
            if (corso == null) {
                return "Senza corsi";
            }
            return corso.getAnnoScolastico() != null ? corso.getNome() + " (" + corso.getAnnoScolastico() + ")" : corso.getNome();
        }

        boolean ammette(Allievo allievo) {
            return corso == null ? allievo.getCorsi().isEmpty()
                : allievo.getCorsi().stream().anyMatch(c -> c.getId().equals(corso.getId()));
        }
    }

    public AllieviView(AllievoService allievoService, CorsoService corsoService, SecurityService securityService,
                       SchedeRuoliService schedeRuoliService) {
        this.allievoService = allievoService;
        this.schedeRuoliService = schedeRuoliService;
        this.puoEliminare = securityService.hasRole("ADMIN");

        addClassNames("size-full");
        configureGrid();

        Button addButton = new Button("Nuovo Allievo", e -> AllievoView.apri(null));
        // Filtro per corso: prima "Senza corsi", poi i corsi attivi e gli altri, per nome
        filtroCorso.setPlaceholder("Tutti i corsi");
        filtroCorso.setAriaLabel("Filtra per corso");
        filtroCorso.setClearButtonVisible(true);
        filtroCorso.setItemLabelGenerator(FiltroCorso::etichetta);
        filtroCorso.setItems(Stream.concat(Stream.of(FiltroCorso.SENZA_CORSI), corsoService.elenco().stream()
            .sorted(Comparator.comparing((Corso c) -> !c.isAttivo())
                .thenComparing(Corso::getNome, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Corso::getAnnoScolastico, Comparator.nullsLast(Comparator.reverseOrder())))
            .map(FiltroCorso::new)).toList());
        filtroCorso.addClassNames("w-60");
        filtroCorso.addValueChangeListener(e -> applicaFiltri());
        ricerca.addRicercaListener(this::applicaFiltri);
        HorizontalLayout toolbar = new HorizontalLayout(addButton, filtroCorso, ricerca);
        toolbar.addClassNames("flex-wrap w-full items-center");
        add(toolbar, grid);
        filtri.testo(ViewSupport.PARAMETRO_CERCA, ricerca.getCampo())
            .voce(PARAMETRO_CORSO, filtroCorso, f -> f.corso() == null ? SENZA_CORSI : f.corso().getId().toString());
        grid.addClassNames("grow");

        updateGrid();
    }

    private void configureGrid() {
        grid.addComponentColumn(AllieviView::nome).setHeader("Nome")
            .setComparator(Allievo::getNomeCompleto);
        grid.addColumn(Allievo::getCodiceFiscale).setHeader("Codice Fiscale");
        grid.addColumn(allievo -> Formati.dataNumerica(allievo.getDataNascita())).setHeader("Data Nascita")
            .setComparator(Allievo::getDataNascita).setAutoWidth(true).setFlexGrow(0);
        // Anni compiuti a oggi
        grid.addColumn(Formati::eta).setHeader("Età")
            .setComparator(Formati.PER_ETA).setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(allievo -> allievo.getGenitore() != null ? allievo.getGenitore().getNomeCompleto() : "")
            .setHeader("Genitore");
        grid.addColumn(Formati::indirizzo).setHeader("Indirizzo");
        grid.addColumn(allievo -> allievo.getCorsi().size()).setHeader("N. Corsi").setAutoWidth(true).setFlexGrow(0);

        ViewSupport.configureActionsColumn(grid.addComponentColumn(this::createActions));

        CardMobile.per(grid)
            .titolo(Allievo::getNomeCompleto)
            .stato(AllieviView::datiMancanti)
            .campo("Codice Fiscale", Allievo::getCodiceFiscale)
            .campo("Data Nascita", allievo -> Formati.dataNumerica(allievo.getDataNascita()))
            .campo("Età", Formati::eta)
            .campo("Genitore", allievo -> allievo.getGenitore() != null ? allievo.getGenitore().getNomeCompleto() : null)
            .campo("Indirizzo", Formati::indirizzo)
            .campo("N. Corsi", allievo -> allievo.getCorsi().size())
            .azioni(this::createActions)
            .applica();
    }

    private HorizontalLayout createActions(Allievo allievo) {
        Button editButton = ViewSupport.iconButton(VaadinIcon.PENCIL, "Modifica", e -> AllievoView.apri(allievo.getId()));
        HorizontalLayout actions = ViewSupport.actions(editButton);
        Button invita = InvitoUI.pulsante(allievo.getUser(), this::updateGrid);
        if (invita != null) {
            actions.add(invita);
        }
        if (puoEliminare) {
            Button deleteButton = ViewSupport.iconButton(VaadinIcon.TRASH, "Elimina", e -> deleteAllievo(allievo));
            deleteButton.addThemeVariants(ButtonVariant.ERROR);
            actions.add(deleteButton);
        }
        return actions;
    }

    /** Nome con il badge "Dati mancanti" se manca il codice fiscale (ricevute) o la data di nascita (ogni documento). */
    private static HorizontalLayout nome(Allievo allievo) {
        HorizontalLayout cella = new HorizontalLayout(new Span(allievo.getNomeCompleto()));
        cella.addClassNames("items-center");
        Badge badge = datiMancanti(allievo);
        if (badge != null) {
            cella.add(badge);
        }
        return cella;
    }

    /** Badge "Dati mancanti" con l'elenco nel tooltip, {@code null} se i dati per i documenti ci sono. */
    private static Badge datiMancanti(Allievo allievo) {
        String avviso = DocumentiService.avvisoDatiMancanti(allievo);
        if (avviso == null) {
            return null;
        }
        Badge badge = new Badge("Dati mancanti", VaadinIcon.WARNING.create());
        badge.addThemeVariants(BadgeVariant.WARNING);
        Tooltip.forComponent(badge).setText(avviso);
        return badge;
    }

    /**
     * Filtri dall'indirizzo ({@code ?corso=ID|senza&cerca=…}, {@code &ultima=ID}); il vecchio {@code ?id=…} porta alla
     * scheda dell'allievo ({@link AllievoView}).
     */
    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        filtri.leggi(event.getLocation().getQueryParameters(), grid, Allievo::getId, true);
        // Vecchio indirizzo allievi?id=… (link dalle schede): la pagina della scheda
        SchedaCollegata.id(event).ifPresent(id -> event.forwardTo(AllievoView.class, PaginaScheda.parametri(id)));
    }

    /**
     * Conferma, con le regole di Utenti: rifiutata con pagamenti, iscrizioni o presenze; l'utente si elimina con la
     * scheda se non ha altre schede o ruoli, altrimenti perde solo il ruolo ALLIEVO.
     */
    private void deleteAllievo(Allievo allievo) {
        SchedeRuoliService.EliminazioneAllievo verifica = schedeRuoliService.verificaEliminazioneAllievo(allievo.getId());
        if (!verifica.possibile()) {
            Notification.show("Impossibile eliminare " + allievo.getNomeCompleto() + ": " + verifica.motivoBlocco());
            return;
        }
        Dialog conferma = ViewSupport.dialog("Eliminare l'allievo?", "460px");
        conferma.add(new Span(allievo.getNomeCompleto() + (verifica.conUtente()
            ? ": si elimina la scheda allievo con il suo utente."
            : ": si elimina la scheda allievo, non l'utente, che ha altre schede e perde il ruolo ALLIEVO.")));
        Button elimina = new Button("Elimina", e -> {
            try {
                schedeRuoliService.eliminaAllievo(allievo.getId(), ViewSupport.utente());
                conferma.close();
                updateGrid();
                Notification.show("Allievo eliminato");
            } catch (RuntimeException ex) {
                Notification.show("Impossibile eliminare l'allievo: " + ViewSupport.messaggio(ex));
            }
        });
        elimina.addThemeVariants(ButtonVariant.PRIMARY, ButtonVariant.ERROR);
        conferma.getFooter().add(ViewSupport.closeButton(conferma, "Annulla"), elimina);
        conferma.open();
    }

    private void updateGrid() {
        tutti = allievoService.findAll();
        allievi = grid.setItems(tutti);
        applicaFiltri();
    }

    /** Corso scelto e ricerca rapida; "N di M" sugli allievi del corso scelto. */
    private void applicaFiltri() {
        if (allievi != null) {
            FiltroCorso scelto = filtroCorso.getValue();
            SerializablePredicate<Allievo> delCorso = allievo -> scelto == null || scelto.ammette(allievo);
            allievi.setFilter(allievo -> delCorso.test(allievo) && ricerca.corrisponde(RicercaRapida.testo(
                RicercaRapida.testo(allievo.getUser()), RicercaRapida.testo(allievo), Formati.indirizzo(allievo),
                allievo.getGenitore() != null ? allievo.getGenitore().getNomeCompleto() : null,
                allievo.getCorsi().stream().map(Corso::getNome).collect(Collectors.joining(" ")))));
            ricerca.mostraConteggio(allievi.getItemCount(), (int) tutti.stream().filter(delCorso).count());
        }
    }
}
