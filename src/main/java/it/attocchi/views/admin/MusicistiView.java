package it.attocchi.views.admin;

import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.badge.BadgeVariant;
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
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import it.attocchi.entity.Musicista;
import it.attocchi.entity.Sezione;
import it.attocchi.security.SecurityService;
import it.attocchi.service.MusicistaService;
import it.attocchi.views.CardMobile;
import it.attocchi.views.FiltriIndirizzo;
import it.attocchi.views.MainLayout;
import it.attocchi.views.RicercaRapida;
import it.attocchi.views.ViewSupport;
import jakarta.annotation.security.RolesAllowed;

import java.time.Year;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Musicisti della banda con sezioni, stato e associazione dell'anno: admin e segreteria li creano e modificano (elimina
 * solo l'admin); il maestro li vede tutti e lo staff quelli delle sue sezioni, in sola lettura.
 */
@Route(value = "musicisti", layout = MainLayout.class)
@PageTitle("Musicisti")
@Menu(title = "Musicisti", order = 14.6, icon = "vaadin:music")
@RolesAllowed({"ADMIN", "SEGRETERIA", "MAESTRO", "STAFF"})
public class MusicistiView extends VerticalLayout implements BeforeEnterObserver {

    private final MusicistaService musicistaService;
    private final String username;
    private final boolean puoModificare;
    private final boolean puoEliminare;
    private final int anno = Year.now().getValue();
    private final Grid<Musicista> grid = new Grid<>(Musicista.class, false);
    private final RicercaRapida ricerca = new RicercaRapida();
    private final FiltriIndirizzo filtri = new FiltriIndirizzo(MusicistiView.class);

    public MusicistiView(MusicistaService musicistaService, SecurityService securityService) {
        this.musicistaService = musicistaService;
        this.username = securityService.getUsername().orElse(null);
        this.puoModificare = securityService.hasRole("ADMIN") || securityService.hasRole("SEGRETERIA");
        this.puoEliminare = securityService.hasRole("ADMIN");
        addClassNames("size-full");

        grid.addColumn(Musicista::getNomeCompleto).setHeader("Nome").setSortable(true);
        grid.addColumn(MusicistiView::principale).setHeader("Sezione").setSortable(true);
        grid.addColumn(MusicistiView::secondarie).setHeader("Altre sezioni");
        grid.addColumn(m -> m.getUser().getTelefono()).setHeader("Telefono");
        grid.addColumn(m -> m.isTesserato(anno) ? "Sì" : "No").setHeader("Tesserato " + anno)
            .setWidth("9rem").setFlexGrow(0);
        grid.addComponentColumn(MusicistiView::stato).setHeader("Stato").setWidth("8.5rem").setFlexGrow(0);
        if (puoModificare) {
            ViewSupport.configureActionsColumn(grid.addComponentColumn(this::createAzioni));
        }
        grid.setEmptyStateText("Nessun musicista");
        CardMobile.per(grid)
            .titolo(Musicista::getNomeCompleto)
            .sottotitolo(MusicistiView::principale)
            .stato(MusicistiView::stato)
            .campo("Altre sezioni", MusicistiView::secondarie)
            .campo("Telefono", m -> m.getUser().getTelefono())
            .campo("Tesserato " + anno, m -> m.isTesserato(anno) ? "Sì" : "No")
            .azioni(puoModificare ? this::createAzioni : m -> null)
            .applica();

        HorizontalLayout toolbar = new HorizontalLayout();
        toolbar.addClassNames("flex-wrap w-full items-center");
        if (puoModificare) {
            toolbar.add(new Button("Nuovo musicista", e -> MusicistaView.apri(null)));
        }
        toolbar.add(ricerca);
        add(toolbar, grid);
        filtri.testo(ViewSupport.PARAMETRO_CERCA, ricerca.getCampo());
        grid.addClassNames("grow");
        updateGrid();
    }

    private static String principale(Musicista musicista) {
        return musicista.getSezionePrincipale() == null ? "" : musicista.getSezionePrincipale().getNome();
    }

    private static String secondarie(Musicista musicista) {
        return musicista.getSezioniSecondarie().stream().map(Sezione::getNome).sorted().collect(Collectors.joining(", "));
    }

    private static Badge stato(Musicista musicista) {
        if (musicista.isAttivo()) {
            Badge badge = new Badge("Attivo", VaadinIcon.CHECK.create());
            badge.addThemeVariants(BadgeVariant.SUCCESS);
            return badge;
        }
        return new Badge("Non attivo", VaadinIcon.BAN.create());
    }

    private HorizontalLayout createAzioni(Musicista musicista) {
        HorizontalLayout azioni = ViewSupport.actions(
            ViewSupport.iconButton(VaadinIcon.PENCIL, "Modifica", e -> MusicistaView.apri(musicista.getId())));
        Button invita = InvitoUI.pulsante(musicista.getUser(), this::updateGrid);
        if (invita != null) {
            azioni.add(invita);
        }
        if (puoEliminare) {
            Button elimina = ViewSupport.iconButton(VaadinIcon.TRASH, "Elimina", e -> confermaEliminazione(musicista));
            elimina.addThemeVariants(ButtonVariant.ERROR);
            azioni.add(elimina);
        }
        return azioni;
    }

    /** Si elimina solo la scheda: l'utente resta, senza il ruolo MUSICISTA. */
    private void confermaEliminazione(Musicista musicista) {
        boolean unicoRuolo = musicista.getUser().getRoles().equals(Set.of("MUSICISTA"));
        Dialog conferma = ViewSupport.dialog("Eliminare la scheda musicista?", "460px");
        conferma.add(new Span(musicista.getNomeCompleto() + ": si elimina la scheda musicista con le sue adesioni agli"
            + " eventi, non l'utente, che perde il ruolo MUSICISTA."
            + (unicoRuolo ? " L'utente non avrà più ruoli: se serve, eliminalo da Utenti." : "")));
        Button elimina = new Button("Elimina", e -> {
            try {
                musicistaService.elimina(musicista.getId());
                conferma.close();
                updateGrid();
                Notification.show("Scheda musicista eliminata");
            } catch (RuntimeException ex) {
                Notification.show("Impossibile eliminare la scheda: " + ex.getMessage());
            }
        });
        elimina.addThemeVariants(ButtonVariant.PRIMARY, ButtonVariant.ERROR);
        conferma.getFooter().add(ViewSupport.closeButton(conferma, "Annulla"), elimina);
        conferma.open();
    }

    /** Ricerca dall'indirizzo ({@code ?cerca=…}, {@code &ultima=ID}). */
    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        filtri.leggi(event.getLocation().getQueryParameters(), grid, Musicista::getId, true);
    }

    private void updateGrid() {
        ricerca.collega(grid.setItems(musicistaService.visibiliA(username)), m -> RicercaRapida.testo(
            RicercaRapida.testo(m.getUser()), principale(m), secondarie(m)));
    }
}
