package it.attocchi.views.admin;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Menu;
import it.attocchi.views.FiltriIndirizzo;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import it.attocchi.entity.Insegnante;
import it.attocchi.entity.Corso;
import it.attocchi.security.SecurityService;
import it.attocchi.service.InsegnanteService;
import it.attocchi.views.CardMobile;
import it.attocchi.views.Formati;
import it.attocchi.views.MainLayout;
import it.attocchi.views.RicercaRapida;
import it.attocchi.views.ViewSupport;
import jakarta.annotation.security.RolesAllowed;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Insegnanti con il numero di corsi assegnati: admin e segreteria li creano e ne modificano
 * utente, anagrafica e tariffa oraria.
 */
@Route(value = "insegnanti", layout = MainLayout.class)
@PageTitle("Insegnanti")
@Menu(title = "Insegnanti", order = 13, icon = "vaadin:user-star")
@RolesAllowed({"ADMIN", "SEGRETERIA"})
public class InsegnantiView extends VerticalLayout implements BeforeEnterObserver {

    private final InsegnanteService insegnanteService;
    /** Eliminare una scheda insegnante è riservato all'admin. */
    private final boolean puoEliminare;
    private final Grid<Insegnante> grid = new Grid<>(Insegnante.class, false);
    private final RicercaRapida ricerca = new RicercaRapida();
    private final FiltriIndirizzo filtri = new FiltriIndirizzo(InsegnantiView.class);

    public InsegnantiView(InsegnanteService insegnanteService, SecurityService securityService) {
        this.insegnanteService = insegnanteService;
        this.puoEliminare = securityService.hasRole("ADMIN");
        addClassNames("size-full");

        grid.addColumn(Insegnante::getNomeCompleto).setHeader("Nome").setSortable(true);
        grid.addColumn(Insegnante::getSpecializzazione).setHeader("Specializzazione").setSortable(true);
        grid.addColumn(insegnante -> insegnante.getUser() != null ? insegnante.getUser().getEmail() : "")
            .setHeader("Email");
        grid.addColumn(insegnante -> Formati.euro(insegnante.getTariffaOraria())).setHeader("Tariffa oraria")
            .setWidth("8rem").setFlexGrow(0);
        grid.addColumn(insegnante -> Formati.euro(insegnante.getRimborsoForfettario())).setHeader("Forfait annuo")
            .setWidth("8rem").setFlexGrow(0);
        grid.addColumn(insegnante -> insegnante.getNumeroCorsi()).setHeader("N. Corsi").setWidth("6.5rem").setFlexGrow(0);
        ViewSupport.configureActionsColumn(grid.addComponentColumn(this::createActions));
        CardMobile.per(grid)
            .titolo(Insegnante::getNomeCompleto)
            .sottotitolo(Insegnante::getSpecializzazione)
            .campo("Email", insegnante -> insegnante.getUser() != null ? insegnante.getUser().getEmail() : null)
            .campo("Tariffa oraria", insegnante -> Formati.euro(insegnante.getTariffaOraria()))
            .campo("Forfait annuo", insegnante -> Formati.euro(insegnante.getRimborsoForfettario()))
            .campo("N. Corsi", insegnante -> insegnante.getNumeroCorsi())
            .azioni(this::createActions)
            .applica();

        Button addButton = new Button("Nuovo Insegnante", e -> InsegnanteView.apri(null));
        HorizontalLayout toolbar = new HorizontalLayout(addButton, ricerca);
        toolbar.addClassNames("flex-wrap w-full items-center");
        add(toolbar, grid);
        filtri.testo(ViewSupport.PARAMETRO_CERCA, ricerca.getCampo());
        grid.addClassNames("grow");
        updateGrid();
    }

    private HorizontalLayout createActions(Insegnante insegnante) {
        HorizontalLayout azioni = ViewSupport.actions(ViewSupport.iconButton(VaadinIcon.PENCIL, "Modifica", e -> InsegnanteView.apri(insegnante.getId())));
        Button invita = InvitoUI.pulsante(insegnante.getUser(), this::updateGrid);
        if (invita != null) {
            azioni.add(invita);
        }
        if (puoEliminare) {
            Button elimina = ViewSupport.iconButton(VaadinIcon.TRASH, "Elimina", e -> confermaEliminazione(insegnante));
            elimina.addThemeVariants(ButtonVariant.ERROR);
            azioni.add(elimina);
        }
        return azioni;
    }

    /** Conferma (o motivo del blocco): si elimina solo la scheda, l'utente resta senza il ruolo INSEGNANTE. */
    private void confermaEliminazione(Insegnante insegnante) {
        String motivo = insegnanteService.motivoPerNonEliminare(insegnante.getId());
        if (motivo != null) {
            Notification.show("Impossibile eliminare: " + insegnante.getNomeCompleto() + " " + motivo);
            return;
        }
        boolean unicoRuolo = insegnante.getUser() != null && insegnante.getUser().getRoles().equals(Set.of("INSEGNANTE"));
        Dialog conferma = ViewSupport.dialog("Eliminare la scheda insegnante?", "460px");
        conferma.add(new Span(insegnante.getNomeCompleto() + ": si elimina la scheda insegnante, non l'utente, che perde il"
            + " ruolo INSEGNANTE." + (unicoRuolo ? " L'utente non avrà più ruoli: se serve, eliminalo da Utenti." : "")));
        Button elimina = new Button("Elimina", e -> {
            try {
                insegnanteService.elimina(insegnante.getId(), ViewSupport.utente());
                conferma.close();
                updateGrid();
                Notification.show("Scheda insegnante eliminata");
            } catch (RuntimeException ex) {
                Notification.show("Impossibile eliminare la scheda: " + ViewSupport.messaggio(ex));
            }
        });
        elimina.addThemeVariants(ButtonVariant.PRIMARY, ButtonVariant.ERROR);
        conferma.getFooter().add(ViewSupport.closeButton(conferma, "Annulla"), elimina);
        conferma.open();
    }

    /** Ricerca dall'indirizzo ({@code ?cerca=…}, {@code &ultima=ID}). */
    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        filtri.leggi(event.getLocation().getQueryParameters(), grid, Insegnante::getId, true);
    }

    private void updateGrid() {
        ricerca.collega(grid.setItems(insegnanteService.findAllWithCorsi()), insegnante -> RicercaRapida.testo(
            RicercaRapida.testo(insegnante.getUser()), RicercaRapida.testo(insegnante), insegnante.getSpecializzazione(),
            insegnante.getTuttiICorsi().stream().map(Corso::getNome).collect(Collectors.joining(" "))));
    }
}
