package it.attocchi.views.banda;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import it.attocchi.entity.Adesione;
import it.attocchi.entity.Evento;
import it.attocchi.security.SecurityService;
import it.attocchi.service.AdesioneService;
import it.attocchi.service.EventoService;
import it.attocchi.service.MusicistaService;
import it.attocchi.service.PermessiBanda;
import it.attocchi.views.CardMobile;
import it.attocchi.views.FiltriIndirizzo;
import it.attocchi.views.MainLayout;
import it.attocchi.views.Schede;
import it.attocchi.views.ViewSupport;
import jakarta.annotation.security.RolesAllowed;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Eventi della banda, prossimi o passati: tutti i ruoli della banda li vedono (il musicista con la sua risposta),
 * admin, segreteria e maestro li creano. Un evento si apre nella sua pagina ({@link EventoView}).
 */
@Route(value = "eventi", layout = MainLayout.class)
@PageTitle("Eventi")
@Menu(title = "Eventi", order = 14.5, icon = "vaadin:calendar-user")
@RolesAllowed({"ADMIN", "SEGRETERIA", "MAESTRO", "STAFF", "MUSICISTA"})
public class EventiView extends VerticalLayout implements BeforeEnterObserver {

    /** Filtro principale. */
    public enum Periodo {
        PROSSIMI("Prossimi"), PASSATI("Passati");

        private final String etichetta;

        Periodo(String etichetta) {
            this.etichetta = etichetta;
        }
    }

    private final EventoService eventoService;
    private final AdesioneService adesioneService;
    private final String username;
    private final boolean musicista;
    private final Grid<Evento> grid = new Grid<>(Evento.class, false);
    private final Schede<Periodo> periodo = new Schede<>("Periodo degli eventi", List.of(Periodo.values()),
        p -> p.etichetta, null);
    private final FiltriIndirizzo filtri = new FiltriIndirizzo(EventiView.class);
    private Map<Long, Adesione> mie = Map.of();

    public EventiView(EventoService eventoService, AdesioneService adesioneService, MusicistaService musicistaService,
                      PermessiBanda permessi, SecurityService securityService) {
        this.eventoService = eventoService;
        this.adesioneService = adesioneService;
        this.username = securityService.getUsername().orElse(null);
        this.musicista = musicistaService.perUsername(username).isPresent();
        addClassNames("size-full");
        LocalDate oggi = LocalDate.now();

        grid.addColumn(Evento::getNome).setHeader("Evento").setSortable(true);
        grid.addColumn(BandaUI::date).setHeader("Date");
        grid.addColumn(Evento::getLuogo).setHeader("Luogo");
        grid.addColumn(e -> BandaUI.stato(e, oggi)).setHeader("Stato e adesioni");
        if (musicista) {
            grid.addColumn(e -> BandaUI.riassunto(mie.get(e.getId()))).setHeader("La mia risposta");
        }
        ViewSupport.configureActionsColumn(grid.addComponentColumn(this::createAzioni));
        grid.setEmptyStateText("Nessun evento");
        grid.addItemDoubleClickListener(e -> EventoView.apri(e.getItem().getId()));
        CardMobile<Evento> carta = CardMobile.per(grid)
            .titolo(Evento::getNome)
            .sottotitolo(BandaUI::date)
            .campo("Luogo", Evento::getLuogo)
            .campo("Stato e adesioni", e -> BandaUI.stato(e, oggi));
        if (musicista) {
            carta.campo("La mia risposta", e -> BandaUI.riassunto(mie.get(e.getId())));
        }
        carta.azioni(this::createAzioni).applica();

        HorizontalLayout toolbar = new HorizontalLayout();
        toolbar.addClassNames("flex-wrap w-full items-center");
        if (permessi.gestisceEventi(username)) {
            toolbar.add(new Button("Nuovo evento", VaadinIcon.PLUS.create(),
                e -> UI.getCurrentOrThrow().navigate(EventoFormView.class)));
        }
        add(periodo, toolbar, grid);
        grid.addClassNames("grow");
        filtri.enumerato(ViewSupport.PARAMETRO_STATO, periodo, Periodo.class);
        periodo.addValueChangeListener(e -> updateGrid());
        updateGrid();
    }

    private HorizontalLayout createAzioni(Evento evento) {
        return ViewSupport.actions(ViewSupport.iconButton(VaadinIcon.BOOK, "Apri", e -> EventoView.apri(evento.getId())));
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        filtri.leggi(event.getLocation().getQueryParameters(), grid, Evento::getId, true);
    }

    private void updateGrid() {
        LocalDate oggi = LocalDate.now();
        mie = musicista ? adesioneService.mieAdesioni(username) : Map.of();
        boolean passati = periodo.getValue() == Periodo.PASSATI;
        grid.setItems(eventoService.elenco(oggi).stream().filter(e -> e.isConcluso(oggi) == passati).toList());
    }
}
