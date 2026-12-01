package it.attocchi.views.banda;

import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.badge.BadgeVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import it.attocchi.entity.Evento;
import it.attocchi.entity.EventoData;
import it.attocchi.service.AdesioneService.Prospetto;
import it.attocchi.service.AdesioneService.RigaMusicista;
import it.attocchi.service.LinkRiepilogoService;
import it.attocchi.views.Formati;
import it.attocchi.views.MainLayout;
import it.attocchi.views.Stili;
import it.attocchi.views.ViewSupport;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

/**
 * Riepilogo dell'evento in sola lettura, senza login ({@code riepilogo-evento/<token>}), da condividere su WhatsApp:
 * date, luogo, stato delle adesioni e tutte le sezioni con presenze, musicisti e note, come le vede il maestro ma senza
 * pulsanti né telefoni. Su computer la tabella a gruppi, su smartphone l'elenco compatto. Il link lo crea chi gestisce
 * gli eventi ({@link LinkRiepilogoService}); scade una settimana dopo l'evento.
 */
@Route(RiepilogoEventoView.PERCORSO + "/:" + RiepilogoEventoView.PARAMETRO_TOKEN)
@AnonymousAllowed
public class RiepilogoEventoView extends VerticalLayout implements BeforeEnterObserver, HasDynamicTitle {

    public static final String PERCORSO = "riepilogo-evento";
    static final String PARAMETRO_TOKEN = "token";

    private final LinkRiepilogoService linkRiepilogoService;
    private String titoloPagina = "Riepilogo dell'evento";

    public RiepilogoEventoView(LinkRiepilogoService linkRiepilogoService) {
        this.linkRiepilogoService = linkRiepilogoService;
        addClassNames("w-full sm:max-w-5xl mx-auto");
    }

    /** Indirizzo del riepilogo, relativo alla radice dell'app ("riepilogo-evento/<token>"). */
    public static String percorso(String token) {
        return PERCORSO + "/" + token;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        removeAll();
        Span app = new Span(MainLayout.NOME_APP);
        app.addClassNames(Stili.TESTO_SECONDARIO, "text-(length:--aura-font-size-s)");
        add(app);
        String token = event.getRouteParameters().get(PARAMETRO_TOKEN).orElse(null);
        LocalDate oggi = LocalDate.now();
        Optional<Prospetto> prospetto = linkRiepilogoService.prospetto(token, oggi);
        if (prospetto.isEmpty()) {
            titoloPagina = "Riepilogo non disponibile";
            H1 titolo = new H1(titoloPagina);
            titolo.addClassNames("m-0 text-(length:--aura-font-size-xl)");
            add(titolo, new Paragraph("Il link non è valido: è scaduto (una settimana dopo l'evento), ne è stato creato"
                + " uno nuovo o l'evento è stato eliminato. Chiedi il link aggiornato a chi te l'ha mandato."));
            return;
        }
        Evento evento = prospetto.get().evento();
        titoloPagina = "Presenze – " + evento.getNome();
        H1 titolo = new H1(evento.getNome());
        titolo.addClassNames("m-0 text-(length:--aura-font-size-xl)");
        Span solaLettura = new Span("Riepilogo delle presenze in sola lettura · aggiornato alle "
            + Formati.ora(LocalTime.now().withSecond(0).withNano(0)));
        solaLettura.addClassNames(Stili.TESTO_SECONDARIO);
        add(titolo, solaLettura, intestazione(evento, oggi));

        add(ViewSupport.sezione("Risposte per sezione"));
        RisposteTabella tabella = new RisposteTabella(evento, (riga, data) -> BandaUI.badge(riga.risposta(data)), null);
        tabella.addClassNames("hidden sm:flex");
        tabella.mostra(prospetto.get());
        RisposteCompatte compatte = new RisposteCompatte(evento, new SolaLettura());
        compatte.addClassNames("sm:hidden");
        compatte.mostra(prospetto.get());
        add(tabella, compatte);
    }

    private static Div intestazione(Evento evento, LocalDate oggi) {
        Div dati = new Div();
        dati.addClassNames("flex flex-col gap-1");
        for (EventoData data : evento.getDate()) {
            Span riga = new Span(BandaUI.data(data));
            riga.addClassNames("font-(--aura-font-weight-medium)");
            dati.add(riga);
        }
        if (evento.getLuogo() != null) {
            dati.add(new Span(evento.getLuogo()));
        }
        if (evento.getDescrizione() != null) {
            Paragraph descrizione = new Paragraph(evento.getDescrizione());
            descrizione.addClassNames("m-0 whitespace-pre-line");
            dati.add(descrizione);
        }
        Badge stato = new Badge(BandaUI.chiusura(evento, oggi),
            evento.isChiuso(oggi) ? VaadinIcon.LOCK.create() : VaadinIcon.CLOCK.create());
        stato.addThemeVariants(evento.isChiuso(oggi) ? BadgeVariant.CONTRAST : BadgeVariant.SUCCESS);
        dati.add(new Div(stato));
        return dati;
    }

    /** Elenco compatto senza tocchi né menu. */
    private static class SolaLettura implements RisposteCompatte.Azioni {
        @Override
        public com.vaadin.flow.component.Component risposta(RigaMusicista riga, EventoData data) {
            return BandaUI.badge(riga.risposta(data));
        }

        @Override
        public boolean puoCorreggere(RigaMusicista riga) {
            return false;
        }

        @Override
        public void correggi(RigaMusicista riga) {
        }

        @Override
        public boolean haLinkPersonale(RigaMusicista riga) {
            return false;
        }

        @Override
        public void linkPersonale(RigaMusicista riga) {
        }
    }

    @Override
    public String getPageTitle() {
        return titoloPagina;
    }
}
