package it.attocchi.views.admin;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.grid.ColumnTextAlign;
import com.vaadin.flow.component.grid.FooterRow;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.dataview.GridListDataView;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.function.SerializableRunnable;
import it.attocchi.entity.Genitore;
import it.attocchi.entity.Allievo;
import it.attocchi.security.SecurityService;
import it.attocchi.service.GenitoreService;
import it.attocchi.service.PagamentoService;
import it.attocchi.service.PagamentoService.SpesaFamiglia;
import it.attocchi.views.CardMobile;
import it.attocchi.views.Formati;
import it.attocchi.views.MainLayout;
import it.attocchi.views.RicercaRapida;
import it.attocchi.views.FiltriIndirizzo;
import it.attocchi.views.ViewSupport;
import jakarta.annotation.security.RolesAllowed;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Genitori con i loro figli: admin e segreteria li creano e ne modificano utente e dati anagrafici.
 */
@Route(value = "genitori", layout = MainLayout.class)
@PageTitle("Genitori")
@Menu(title = "Genitori", order = 14, icon = "vaadin:family")
@RolesAllowed({"ADMIN", "SEGRETERIA"})
public class GenitoriView extends VerticalLayout implements BeforeEnterObserver {

    private final GenitoreService genitoreService;
    private final PagamentoService pagamentoService;
    /** Spesa prevista sui corsi attivi per id del genitore; manca per chi non ha figli in corsi attivi. */
    private Map<Long, SpesaFamiglia> spese = Map.of();
    private final FooterRow totale;
    private final Grid.Column<Genitore> colonnaNome;
    private final Grid.Column<Genitore> colonnaCorsi;
    private final Grid.Column<Genitore> colonnaQuota;
    private final Grid.Column<Genitore> colonnaPagato;
    private final Grid.Column<Genitore> colonnaResiduo;
    private final Grid.Column<Genitore> colonnaCard;
    /** Eliminare una scheda genitore è riservato all'admin. */
    private final boolean puoEliminare;
    private final Grid<Genitore> grid = new Grid<>(Genitore.class, false);
    private final RicercaRapida ricerca = new RicercaRapida();
    private final FiltriIndirizzo filtri = new FiltriIndirizzo(GenitoriView.class);

    public GenitoriView(GenitoreService genitoreService, PagamentoService pagamentoService,
                        SecurityService securityService) {
        this.genitoreService = genitoreService;
        this.pagamentoService = pagamentoService;
        this.puoEliminare = securityService.hasRole("ADMIN");
        addClassNames("size-full");

        colonnaNome = grid.addColumn(Genitore::getNomeCompleto).setHeader("Nome").setSortable(true);
        grid.addColumn(genitore -> genitore.getUser() != null ? genitore.getUser().getEmail() : "")
            .setHeader("Email");
        grid.addColumn(genitore -> genitore.getUser() != null ? genitore.getUser().getTelefono() : "")
            .setHeader("Telefono");
        grid.addColumn(GenitoriView::nomiFigli).setHeader("Figli");
        grid.addColumn(genitore -> genitore.getFigli().size()).setHeader("N. Figli").setWidth("6.5rem").setFlexGrow(0);
        // Spesa prevista della famiglia sui corsi attivi dei figli
        colonnaCorsi = grid.addColumn(genitore -> spesa(genitore).corsi()).setHeader("Corsi")
            .setTooltipGenerator(genitore -> "Iscrizioni dei figli ai corsi attivi")
            .setComparator(genitore -> spesa(genitore).corsi()).setWidth("5.5rem").setFlexGrow(0).setTextAlign(ColumnTextAlign.END);
        colonnaQuota = euro("Spesa prevista", SpesaFamiglia::quota);
        colonnaPagato = euro("Pagato", SpesaFamiglia::pagato);
        colonnaResiduo = euro("Residuo", SpesaFamiglia::residuo);
        ViewSupport.configureActionsColumn(grid.addComponentColumn(this::createActions));
        colonnaCard = CardMobile.per(grid)
            .titolo(Genitore::getNomeCompleto)
            .campo("Email", genitore -> genitore.getUser() != null ? genitore.getUser().getEmail() : null)
            .campo("Telefono", genitore -> genitore.getUser() != null ? genitore.getUser().getTelefono() : null)
            .campo("Figli", GenitoriView::nomiFigli)
            .campo("Corsi attivi", genitore -> spesa(genitore).corsi() > 0 ? spesa(genitore).corsi() : null)
            .campo("Spesa prevista", genitore -> importo(genitore, SpesaFamiglia::quota))
            .campo("Pagato", genitore -> importo(genitore, SpesaFamiglia::pagato))
            .campo("Residuo", genitore -> importo(genitore, SpesaFamiglia::residuo))
            .azioni(this::createActions)
            .applica();
        totale = grid.appendFooterRow();

        Button addButton = new Button("Nuovo Genitore", e -> GenitoreView.apri(null));
        HorizontalLayout toolbar = new HorizontalLayout(addButton, ricerca);
        toolbar.addClassNames("flex-wrap w-full items-center");
        add(toolbar, grid);
        filtri.testo(ViewSupport.PARAMETRO_CERCA, ricerca.getCampo());
        grid.addClassNames("grow");
        updateGrid();
    }

    private HorizontalLayout createActions(Genitore genitore) {
        HorizontalLayout azioni = ViewSupport.actions(ViewSupport.iconButton(VaadinIcon.PENCIL, "Modifica", e -> GenitoreView.apri(genitore.getId())));
        Button invita = InvitoUI.pulsante(genitore.getUser(), this::updateGrid);
        if (invita != null) {
            azioni.add(invita);
        }
        if (puoEliminare) {
            Button elimina = ViewSupport.iconButton(VaadinIcon.TRASH, "Elimina", e -> confermaEliminazione(genitore));
            elimina.addThemeVariants(ButtonVariant.ERROR);
            azioni.add(elimina);
        }
        return azioni;
    }

    /** Conferma: si elimina solo la scheda del genitore, l'utente resta (senza il ruolo GENITORE). */
    private void confermaEliminazione(Genitore genitore) {
        int figli = genitore.getFigli().size();
        boolean unicoRuolo = genitore.getUser() != null && genitore.getUser().getRoles().equals(Set.of("GENITORE"));
        Dialog conferma = ViewSupport.dialog("Eliminare la scheda genitore?", "460px");
        conferma.add(new Span(genitore.getNomeCompleto() + ": si elimina la scheda genitore, non l'utente, che perde il ruolo"
            + " GENITORE." + (figli > 0 ? " " + figli + (figli == 1 ? " figlio resta" : " figli restano") + " senza genitore." : "")
            + (unicoRuolo ? " L'utente non avrà più ruoli: se serve, eliminalo da Utenti." : "")));
        Button elimina = new Button("Elimina", e -> {
            try {
                genitoreService.elimina(genitore.getId(), ViewSupport.utente());
                conferma.close();
                updateGrid();
                Notification.show("Scheda genitore eliminata");
            } catch (RuntimeException ex) {
                Notification.show("Impossibile eliminare la scheda: " + ViewSupport.messaggio(ex));
            }
        });
        elimina.addThemeVariants(ButtonVariant.PRIMARY, ButtonVariant.ERROR);
        conferma.getFooter().add(ViewSupport.closeButton(conferma, "Annulla"), elimina);
        conferma.open();
    }

    /**
     * Ricerca dall'indirizzo ({@code ?cerca=…}, {@code &ultima=ID}); il vecchio {@code ?id=…} porta alla scheda del
     * genitore ({@link GenitoreView}).
     */
    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        filtri.leggi(event.getLocation().getQueryParameters(), grid, Genitore::getId, true);
        // Vecchio indirizzo genitori?id=… (link dalle schede): la pagina della scheda
        SchedaCollegata.id(event).ifPresent(id -> event.forwardTo(GenitoreView.class, PaginaScheda.parametri(id)));
    }

    private void updateGrid() {
        spese = pagamentoService.spesaFamiglie();
        GridListDataView<Genitore> righe = grid.setItems(genitoreService.findAllWithFigli());
        int tutti = righe.getItemCount();
        // Come RicercaRapida.collega, in più i totali in fondo delle righe trovate
        SerializableRunnable applica = () -> {
            righe.setFilter(genitore -> ricerca.corrisponde(RicercaRapida.testo(
                RicercaRapida.testo(genitore.getUser()), RicercaRapida.testo(genitore), nomiFigli(genitore))));
            ricerca.mostraConteggio(righe.getItemCount(), tutti);
            aggiornaTotale(righe.getItems().toList());
        };
        ricerca.addRicercaListener(applica);
        applica.run();
    }

    /** Totali delle famiglie mostrate (con la ricerca, solo quelle trovate). */
    private void aggiornaTotale(List<Genitore> mostrati) {
        SpesaFamiglia somma = mostrati.stream().map(this::spesa).reduce(SpesaFamiglia.NESSUNA, SpesaFamiglia::piu);
        totale.getCell(colonnaNome).setText("Totale (" + mostrati.size() + (mostrati.size() == 1 ? " famiglia)" : " famiglie)"));
        totale.getCell(colonnaCorsi).setText(String.valueOf(somma.corsi()));
        totale.getCell(colonnaQuota).setText(Formati.euro(somma.quota()));
        totale.getCell(colonnaPagato).setText(Formati.euro(somma.pagato()));
        totale.getCell(colonnaResiduo).setText(Formati.euro(somma.residuo()));
        totale.getCell(colonnaCard).setText("Totale: " + somma.corsi() + (somma.corsi() == 1 ? " corso" : " corsi")
            + " · spesa prevista " + Formati.euro(somma.quota()) + " · pagato " + Formati.euro(somma.pagato())
            + " · residuo " + Formati.euro(somma.residuo()));
    }

    private SpesaFamiglia spesa(Genitore genitore) {
        return spese.getOrDefault(genitore.getId(), SpesaFamiglia.NESSUNA);
    }

    /** Importo della famiglia, vuoto se non ha figli in corsi attivi. */
    private String importo(Genitore genitore, Function<SpesaFamiglia, BigDecimal> importo) {
        SpesaFamiglia spesa = spesa(genitore);
        return spesa.corsi() > 0 ? Formati.euro(importo.apply(spesa)) : null;
    }

    private Grid.Column<Genitore> euro(String header, Function<SpesaFamiglia, BigDecimal> importo) {
        return grid.addColumn(genitore -> importo(genitore, importo)).setHeader(header)
            .setComparator(Comparator.comparing(genitore -> importo.apply(spesa(genitore))))
            .setWidth("8.5rem").setFlexGrow(0).setTextAlign(ColumnTextAlign.END);
    }

    private static String nomiFigli(Genitore genitore) {
        return genitore.getFigli().stream()
            .map(Allievo::getNomeCompleto)
            .sorted()
            .collect(Collectors.joining(", "));
    }
}
