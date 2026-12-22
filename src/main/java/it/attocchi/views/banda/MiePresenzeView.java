package it.attocchi.views.banda;

import com.vaadin.flow.component.card.Card;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import it.attocchi.entity.Risposta;
import it.attocchi.security.SecurityService;
import it.attocchi.service.AdesioneService;
import it.attocchi.service.AdesioneService.PresenzaEvento;
import it.attocchi.views.CardMobile;
import it.attocchi.views.Formati;
import it.attocchi.views.HomeView;
import it.attocchi.views.MainLayout;
import it.attocchi.views.ViewSupport;
import jakarta.annotation.security.RolesAllowed;

import java.time.LocalDate;
import java.time.Year;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;

/**
 * Riepilogo del musicista (sola lettura): per anno quante volte è stato presente, incerto o assente negli eventi già
 * svolti e l'elenco delle date con la sua risposta. La risposta si cambia dalla pagina dell'evento.
 */
@Route(value = "mie-presenze", layout = MainLayout.class)
@PageTitle("Le mie presenze")
@Menu(title = "Le mie presenze", order = 14.7, icon = "vaadin:check-square-o")
@RolesAllowed("MUSICISTA")
public class MiePresenzeView extends VerticalLayout {

    private final List<PresenzaEvento> tutte;
    private final Select<Integer> anno = new Select<>();
    private final Div totali = new Div();
    private final Grid<PresenzaEvento> grid = new Grid<>();

    public MiePresenzeView(AdesioneService adesioneService, SecurityService securityService) {
        addClassNames("size-full");
        tutte = adesioneService.miePresenze(securityService.getUsername().orElse(null));

        TreeSet<Integer> anni = new TreeSet<>(Comparator.reverseOrder());
        anni.add(Year.now().getValue());
        tutte.forEach(p -> anni.add(p.data().getData().getYear()));
        anno.setLabel("Anno");
        anno.setItems(anni);
        anno.setValue(Year.now().getValue());
        anno.addValueChangeListener(e -> aggiorna());

        grid.addColumn(p -> Formati.data(p.data().getData())).setHeader("Data")
            .setComparator(Comparator.comparing((PresenzaEvento p) -> p.data().getData()));
        grid.addColumn(p -> p.evento().getNome() + (p.evento().isAnnullato() ? " (annullato)" : "")).setHeader("Evento");
        grid.addComponentColumn(p -> BandaUI.badge(p.risposta())).setHeader("Risposta");
        grid.addColumn(p -> p.sezione() == null ? "" : p.sezione().getNome()).setHeader("Sezione");
        grid.addColumn(PresenzaEvento::nota).setHeader("Nota");
        grid.addItemClickListener(e -> EventoView.apri(e.getItem().evento().getId()));
        grid.setEmptyStateText("Nessun evento in quest'anno");
        CardMobile.per(grid)
            .titolo(p -> p.evento().getNome() + (p.evento().isAnnullato() ? " (annullato)" : ""))
            .sottotitolo(p -> BandaUI.data(p.data()))
            .stato(p -> BandaUI.badge(p.risposta()))
            .campo("Sezione", p -> p.sezione() == null ? null : p.sezione().getNome())
            .campo("Nota", PresenzaEvento::nota)
            .applica();

        totali.addClassNames("grid grid-cols-[repeat(auto-fill,minmax(min(100%,10rem),1fr))] gap-4 w-full");
        add(anno, totali, ViewSupport.sezione("Date"), grid);
        grid.addClassNames("grow");
        aggiorna();
    }

    private void aggiorna() {
        LocalDate oggi = LocalDate.now();
        List<PresenzaEvento> dellAnno = tutte.stream().filter(p -> p.data().getData().getYear() == anno.getValue()).toList();
        // I totali contano le date già passate
        List<PresenzaEvento> svolte = dellAnno.stream().filter(p -> p.data().getData().isBefore(oggi)).toList();
        totali.removeAll();
        totali.add(
            card(VaadinIcon.CHECK, "Presente", svolte.stream().filter(p -> p.risposta() == Risposta.PRESENTE).count()),
            card(VaadinIcon.QUESTION, "Incerto", svolte.stream().filter(p -> p.risposta() == Risposta.INCERTO).count()),
            card(VaadinIcon.CLOSE_SMALL, "Assente", svolte.stream().filter(p -> p.risposta() == Risposta.ASSENTE).count()),
            card(VaadinIcon.MINUS, "Senza risposta", svolte.stream().filter(p -> p.risposta() == null).count()));
        grid.setItems(dellAnno);
    }

    private static Card card(VaadinIcon icona, String etichetta, long valore) {
        return HomeView.indicatore(icona, etichetta, String.valueOf(valore), "eventi già svolti");
    }
}
