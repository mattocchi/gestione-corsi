package it.attocchi.views.admin;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import it.attocchi.entity.Genitore;
import it.attocchi.entity.Allievo;
import it.attocchi.security.SecurityService;
import it.attocchi.service.GenitoreService;
import it.attocchi.views.CardMobile;
import it.attocchi.views.MainLayout;
import it.attocchi.views.RicercaRapida;
import it.attocchi.views.FiltriIndirizzo;
import it.attocchi.views.ViewSupport;
import jakarta.annotation.security.RolesAllowed;

import java.util.Set;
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
    /** Eliminare una scheda genitore è riservato all'admin. */
    private final boolean puoEliminare;
    private final Grid<Genitore> grid = new Grid<>(Genitore.class, false);
    private final RicercaRapida ricerca = new RicercaRapida();
    private final FiltriIndirizzo filtri = new FiltriIndirizzo(GenitoriView.class);

    public GenitoriView(GenitoreService genitoreService,
                        SecurityService securityService) {
        this.genitoreService = genitoreService;
        this.puoEliminare = securityService.hasRole("ADMIN");
        addClassNames("size-full");

        grid.addColumn(Genitore::getNomeCompleto).setHeader("Nome").setSortable(true);
        grid.addColumn(genitore -> genitore.getUser() != null ? genitore.getUser().getEmail() : "")
            .setHeader("Email");
        grid.addColumn(genitore -> genitore.getUser() != null ? genitore.getUser().getTelefono() : "")
            .setHeader("Telefono");
        grid.addColumn(GenitoriView::nomiFigli).setHeader("Figli");
        grid.addColumn(genitore -> genitore.getFigli().size()).setHeader("N. Figli").setWidth("6.5rem").setFlexGrow(0);
        ViewSupport.configureActionsColumn(grid.addComponentColumn(this::createActions));
        CardMobile.per(grid)
            .titolo(Genitore::getNomeCompleto)
            .campo("Email", genitore -> genitore.getUser() != null ? genitore.getUser().getEmail() : null)
            .campo("Telefono", genitore -> genitore.getUser() != null ? genitore.getUser().getTelefono() : null)
            .campo("Figli", GenitoriView::nomiFigli)
            .azioni(this::createActions)
            .applica();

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
                genitoreService.elimina(genitore.getId());
                conferma.close();
                updateGrid();
                Notification.show("Scheda genitore eliminata");
            } catch (RuntimeException ex) {
                Notification.show("Impossibile eliminare la scheda: " + ex.getMessage());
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
        ricerca.collega(grid.setItems(genitoreService.findAllWithFigli()), genitore -> RicercaRapida.testo(
            RicercaRapida.testo(genitore.getUser()), RicercaRapida.testo(genitore), nomiFigli(genitore)));
    }

    private static String nomiFigli(Genitore genitore) {
        return genitore.getFigli().stream()
            .map(Allievo::getNomeCompleto)
            .sorted()
            .collect(Collectors.joining(", "));
    }
}
