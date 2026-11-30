package it.attocchi.views.banda;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.badge.BadgeVariant;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteParam;
import com.vaadin.flow.router.RouteParameters;
import it.attocchi.entity.Adesione;
import it.attocchi.entity.Evento;
import it.attocchi.entity.EventoData;
import it.attocchi.entity.Musicista;
import it.attocchi.entity.Risposta;
import it.attocchi.entity.Sezione;
import it.attocchi.security.SecurityService;
import it.attocchi.service.AdesioneService;
import it.attocchi.service.AdesioneService.Conteggio;
import it.attocchi.service.AdesioneService.Prospetto;
import it.attocchi.service.AdesioneService.RiepilogoSezione;
import it.attocchi.service.AdesioneService.RigaMusicista;
import it.attocchi.service.EventoService;
import it.attocchi.service.LinkAdesioneService;
import org.springframework.beans.factory.annotation.Value;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.textfield.TextField;
import it.attocchi.service.MusicistaService;
import it.attocchi.service.PermessiBanda;
import it.attocchi.views.CardMobile;
import it.attocchi.views.FiltriIndirizzo;
import it.attocchi.views.MainLayout;
import it.attocchi.views.SegmentedControl;
import it.attocchi.views.Stili;
import it.attocchi.views.ViewSupport;
import jakarta.annotation.security.RolesAllowed;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Pagina di un evento ({@code eventi/<id>}): date, luogo e stato delle adesioni; per il musicista la sua risposta
 * (per data, con una nota); per staff, maestro, admin e segreteria il riepilogo per sezione con i minimi e le risposte
 * dei musicisti delle sezioni che vedono, correggibili; per chi gestisce gli eventi Modifica ed Elimina.
 */
@Route(value = "eventi/:" + EventoView.PARAMETRO_ID + "([0-9]+)", layout = MainLayout.class)
@RolesAllowed({"ADMIN", "SEGRETERIA", "MAESTRO", "STAFF", "MUSICISTA"})
public class EventoView extends VerticalLayout implements BeforeEnterObserver, HasDynamicTitle {

    static final String PARAMETRO_ID = "id";

    private final EventoService eventoService;
    private final AdesioneService adesioneService;
    private final MusicistaService musicistaService;
    private final PermessiBanda permessi;
    private final LinkAdesioneService linkAdesioneService;
    private final String appUrl;
    private final String username;
    private Evento evento;
    /** Riepilogo per sezione e promemoria, sostituiti quando cambia una risposta con un tocco. */
    private Component riepilogoSezioni;
    private Component condivisione;

    public EventoView(EventoService eventoService, AdesioneService adesioneService, MusicistaService musicistaService,
                      PermessiBanda permessi, LinkAdesioneService linkAdesioneService,
                      @Value("${app.url}") String appUrl, SecurityService securityService) {
        this.linkAdesioneService = linkAdesioneService;
        this.appUrl = appUrl.replaceAll("/+$", "");
        this.eventoService = eventoService;
        this.adesioneService = adesioneService;
        this.musicistaService = musicistaService;
        this.permessi = permessi;
        this.username = securityService.getUsername().orElse(null);
        addClassNames("sm:max-w-5xl");
    }

    /** Apre la pagina dell'evento. */
    public static void apri(Long id) {
        UI.getCurrentOrThrow().navigate(EventoView.class, new RouteParameters(new RouteParam(PARAMETRO_ID, id.toString())));
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Long id = event.getRouteParameters().get(PARAMETRO_ID).map(Long::valueOf).orElse(null);
        evento = id == null ? null : eventoService.findById(id).orElse(null);
        if (evento == null) {
            Notification.show("Evento non trovato");
            event.forwardTo(EventiView.class);
            return;
        }
        costruisci();
    }

    private void costruisci() {
        removeAll();
        LocalDate oggi = LocalDate.now();
        Button indietro = new Button("Torna agli eventi", VaadinIcon.ARROW_LEFT.create(),
            e -> FiltriIndirizzo.torna(EventiView.class, evento.getId()));
        indietro.addThemeVariants(ButtonVariant.TERTIARY);
        H2 titolo = new H2(evento.getNome());
        titolo.addClassNames("m-0 text-(length:--aura-font-size-xl)");
        add(indietro, titolo, intestazione(oggi));

        if (permessi.gestisceEventi(username)) {
            Button modifica = new Button("Modifica", VaadinIcon.PENCIL.create(), e -> UI.getCurrentOrThrow().navigate(
                EventoFormView.class, new RouteParameters(new RouteParam(EventoFormView.PARAMETRO_ID, evento.getId().toString()))));
            Button elimina = new Button("Elimina", VaadinIcon.TRASH.create(), e -> confermaEliminazione());
            elimina.addThemeVariants(ButtonVariant.ERROR);
            Div pulsanti = new Div(modifica, elimina);
            pulsanti.addClassNames("flex flex-wrap gap-2");
            add(pulsanti);
        }

        Optional<Musicista> musicista = musicistaService.perUsername(username);
        if (musicista.isPresent()) {
            add(ViewSupport.sezione("La tua risposta"), miaRisposta(musicista, oggi));
        }
        if (permessi.vedeAdesioni(username)) {
            Prospetto prospetto = adesioneService.prospetto(evento.getId(), username);
            riepilogoSezioni = riepilogo(prospetto);
            condivisione = condividi(prospetto, oggi);
            add(ViewSupport.sezione("Riepilogo per sezione"), riepilogoSezioni);
            Span aiuto = new Span("Tocca una risposta per cambiarla: Presente, Incerto, Assente. Con la matita la nota"
                + " e la sezione.");
            aiuto.addClassNames(Stili.TESTO_SECONDARIO, "text-(length:--aura-font-size-s)");
            add(ViewSupport.sezione("Risposte dei musicisti"), aiuto, risposte(prospetto));
            add(ViewSupport.sezione("Condividi e promemoria"), condivisione);
        }
    }

    private Component intestazione(LocalDate oggi) {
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
        Div contenitore = new Div(stato);
        dati.add(contenitore);
        return dati;
    }

    /** Risposta del musicista collegato; in sola lettura se non può più rispondere. */
    private Component miaRisposta(Optional<Musicista> musicista, LocalDate oggi) {
        String motivo = adesioneService.motivoPerNonRispondere(evento, musicista, oggi);
        Adesione mia = adesioneService.mia(evento.getId(), username).orElse(null);
        return new RispostaForm(evento, mia, motivo, (risposte, nota) -> {
            adesioneService.rispondi(evento.getId(), username, risposte, nota, LocalDate.now());
            Notification.show("Risposta salvata");
            // Staff e maestro vedono anche riepilogo e risposte: si aggiornano
            if (permessi.vedeAdesioni(username)) {
                costruisci();
            }
        });
    }

    private Component riepilogo(Prospetto prospetto) {
        Grid<RiepilogoSezione> grid = new Grid<>();
        grid.setAllRowsVisible(true);
        grid.addColumn(r -> r.sezione().getNome()).setHeader("Sezione");
        grid.addColumn(RiepilogoSezione::minimo).setHeader("Minimo").setWidth("6rem").setFlexGrow(0);
        CardMobile<RiepilogoSezione> carta = CardMobile.per(grid).titolo(r -> r.sezione().getNome())
            .campo("Minimo", RiepilogoSezione::minimo);
        for (EventoData data : evento.getDate()) {
            String intestazione = evento.getDate().size() == 1 ? "Presenti" : BandaUI.data(data);
            grid.addComponentColumn(r -> conteggio(r, data)).setHeader(intestazione);
            carta.campo(intestazione, r -> conteggio(r, data));
        }
        carta.applica();
        grid.setItems(prospetto.sezioni());
        grid.setEmptyStateText("Nessuna sezione");
        return grid;
    }

    private static Component conteggio(RiepilogoSezione riepilogo, EventoData data) {
        Conteggio c = riepilogo.conteggio(data);
        Span testo = new Span(c.presenti() + " presenti · " + c.incerti() + " incerti · " + c.assenti() + " assenti"
            + (c.senzaRisposta() > 0 ? " · " + c.senzaRisposta() + " senza risposta" : ""));
        Badge badge = riepilogo.sottoMinimo(data)
            ? new Badge("Sotto il minimo", VaadinIcon.WARNING.create()) : new Badge("Minimo raggiunto", VaadinIcon.CHECK.create());
        badge.addThemeVariants(riepilogo.sottoMinimo(data) ? BadgeVariant.ERROR : BadgeVariant.SUCCESS);
        Div div = new Div(badge, testo);
        div.addClassNames("flex flex-wrap items-center gap-2");
        return div;
    }

    /**
     * Dopo una risposta cambiata con un tocco: righe, riepilogo per sezione e promemoria ricalcolati, senza ricostruire
     * la pagina.
     */
    private void aggiornaProspetto(Grid<RigaMusicista> grid) {
        Prospetto prospetto = adesioneService.prospetto(evento.getId(), username);
        grid.setItems(prospetto.righe());
        Component nuovoRiepilogo = riepilogo(prospetto);
        replace(riepilogoSezioni, nuovoRiepilogo);
        riepilogoSezioni = nuovoRiepilogo;
        Component nuovaCondivisione = condividi(prospetto, LocalDate.now());
        replace(condivisione, nuovaCondivisione);
        condivisione = nuovaCondivisione;
    }

    /**
     * Risposta di un musicista per una data: chi può correggerlo la cambia con un tocco, gli altri la vedono e basta.
     */
    private Component risposta(RigaMusicista riga, EventoData data, Grid<RigaMusicista> grid) {
        if (!permessi.puoCorreggere(username, riga.sezione())) {
            return BandaUI.badge(riga.risposta(data));
        }
        return new RispostaTocco(riga.musicista().getNomeCompleto() + ", " + BandaUI.data(data), riga.risposta(data),
            () -> adesioneService.cambiaRisposta(evento.getId(), riga.musicista().getId(), data.getId(), username),
            r -> aggiornaProspetto(grid));
    }

    private Component risposte(Prospetto prospetto) {
        Grid<RigaMusicista> grid = new Grid<>();
        grid.setAllRowsVisible(true);
        grid.addColumn(r -> r.musicista().getNomeCompleto()).setHeader("Musicista").setSortable(true);
        grid.addComponentColumn(EventoView::sezione).setHeader("Sezione");
        CardMobile<RigaMusicista> carta = CardMobile.per(grid).titolo(r -> r.musicista().getNomeCompleto())
            .campo("Sezione", EventoView::sezione);
        for (EventoData data : evento.getDate()) {
            String intestazione = evento.getDate().size() == 1 ? "Risposta" : BandaUI.data(data);
            grid.addComponentColumn(r -> risposta(r, data, grid)).setHeader(intestazione);
            carta.campo(intestazione, r -> risposta(r, data, grid));
        }
        grid.addColumn(RigaMusicista::nota).setHeader("Nota");
        ViewSupport.configureActionsColumn(grid.addComponentColumn(this::azioni));
        carta.campo("Nota", RigaMusicista::nota).azioni(this::azioni).applica();
        grid.setItems(prospetto.righe());
        grid.setEmptyStateText("Nessun musicista attivo");
        return grid;
    }

    private String linkPubblico() {
        return appUrl + "/" + EventoPubblicoView.percorso(evento);
    }

    /**
     * Link dell'evento da postare nel gruppo WhatsApp, chi sollecitare (nessuna risposta, adesioni aperte) e a chi
     * ricordare l'evento il giorno prima (presenti e incerti): un messaggio già scritto per ognuno.
     */
    private Component condividi(Prospetto prospetto, LocalDate oggi) {
        Div contenitore = new Div();
        contenitore.addClassNames("flex flex-col gap-3 w-full");
        String link = linkPubblico();
        TextField campo = new TextField("Link per il gruppo");
        campo.setValue(link);
        campo.setReadOnly(true);
        campo.addClassNames("w-full sm:max-w-xl");
        String invito = evento.getNome() + " – " + BandaUI.date(evento)
            + (evento.getLuogo() == null ? "" : " – " + evento.getLuogo())
            + (evento.isChiuso(oggi) ? "" : ". Rispondi entro " + it.attocchi.views.Formati.data(evento.getChiusura()))
            + ": " + link;
        contenitore.add(campo, whatsapp("Condividi su WhatsApp", null, invito));

        List<RigaMusicista> sollecitare = AdesioneService.daSollecitare(prospetto, oggi);
        contenitore.add(titoletto("Da sollecitare (" + sollecitare.size() + ")",
            "Non hanno ancora risposto: da mandare il giorno prima del termine adesioni"));
        for (RigaMusicista riga : sollecitare) {
            String testo = "Ciao " + riga.musicista().getUser().getNome() + ", non hai ancora risposto per \""
                + evento.getNome() + "\" (" + BandaUI.date(evento) + "). Rispondi entro "
                + it.attocchi.views.Formati.data(evento.getChiusura()) + " qui: " + link;
            contenitore.add(rigaPromemoria(riga, testo));
        }
        List<RigaMusicista> ricordare = AdesioneService.daRicordare(prospetto, oggi);
        contenitore.add(titoletto("Da ricordare (" + ricordare.size() + ")",
            "Presenti e incerti: da mandare il giorno prima dell'evento"));
        for (RigaMusicista riga : ricordare) {
            String date = evento.getDate().stream()
                .filter(d -> !d.getData().isBefore(oggi) && riga.risposta(d) != null && riga.risposta(d) != Risposta.ASSENTE)
                .map(BandaUI::data).collect(java.util.stream.Collectors.joining("; "));
            String testo = "Ciao " + riga.musicista().getUser().getNome() + ", ti ricordiamo \"" + evento.getNome()
                + "\": " + date + (evento.getLuogo() == null ? "" : ", " + evento.getLuogo()) + ". A presto!";
            contenitore.add(rigaPromemoria(riga, testo));
        }
        return contenitore;
    }

    private static Component titoletto(String titolo, String aiuto) {
        Span testo = new Span(titolo);
        testo.addClassNames("font-(--aura-font-weight-semibold)");
        Span spiegazione = new Span(aiuto);
        spiegazione.addClassNames(Stili.TESTO_SECONDARIO, "text-(length:--aura-font-size-s)");
        Div div = new Div(testo, spiegazione);
        div.addClassNames("flex flex-col mt-2");
        return div;
    }

    private static Component rigaPromemoria(RigaMusicista riga, String testo) {
        Span nome = new Span(riga.musicista().getNomeCompleto()
            + (riga.sezione() == null ? "" : " · " + riga.sezione().getNome()));
        nome.addClassNames("grow min-w-0");
        Div div = new Div(nome, whatsapp("WhatsApp", riga.musicista().getUser().getTelefono(), testo));
        div.addClassNames("flex flex-wrap items-center gap-2 sm:max-w-xl");
        return div;
    }

    /** Link che apre WhatsApp con il messaggio già scritto (in una nuova scheda o nell'app). */
    private static Anchor whatsapp(String etichetta, String telefono, String testo) {
        Anchor anchor = new Anchor(WhatsApp.link(telefono, testo), etichetta);
        anchor.setTarget("_blank");
        anchor.setRouterIgnore(true);
        anchor.setAriaLabel(etichetta + (telefono == null ? "" : " " + telefono));
        anchor.addClassNames("self-start px-3 py-1 rounded-(--vaadin-radius-m) border border-(--aura-accent-color)"
            + " text-(--aura-accent-text-color) no-underline");
        return anchor;
    }

    private static Component sezione(RigaMusicista riga) {
        Span nome = new Span(riga.sezione() == null ? "Senza sezione" : riga.sezione().getNome());
        Div div = new Div(nome);
        div.addClassNames("flex flex-wrap items-center gap-2");
        if (riga.sezione() != null && !riga.sezione().equals(riga.musicista().getSezionePrincipale())) {
            Badge spostato = new Badge("Spostato", VaadinIcon.EXCHANGE.create());
            com.vaadin.flow.component.shared.Tooltip.forComponent(spostato).setText("Sezione principale: " + (riga.musicista().getSezionePrincipale() == null ? "nessuna"
                : riga.musicista().getSezionePrincipale().getNome()));
            div.add(spostato);
        }
        return div;
    }

    private HorizontalLayout azioni(RigaMusicista riga) {
        HorizontalLayout azioni = ViewSupport.actions(
            ViewSupport.iconButton(VaadinIcon.PENCIL, "Correggi", e -> correggi(riga)));
        if (riga.musicista().isAttivo() && !evento.isChiuso(LocalDate.now())) {
            azioni.add(ViewSupport.iconButton(VaadinIcon.LINK, "Link personale", e -> linkPersonale(riga.musicista())));
        }
        return azioni;
    }

    /**
     * Link personale di riserva per chi non riesce ad accedere: apre la sua risposta senza login. Si manda con
     * WhatsApp (messaggio già scritto) o si copia; crearne uno nuovo annulla il precedente.
     */
    private void linkPersonale(Musicista musicista) {
        String token;
        try {
            token = linkAdesioneService.crea(evento.getId(), musicista.getId(), username);
        } catch (RuntimeException ex) {
            Notification.show(ex.getMessage());
            return;
        }
        String link = linkPubblico() + "?" + LinkAdesioneService.PARAMETRO + "=" + token;
        String messaggio = "Ciao " + musicista.getUser().getNome() + ", ci sei per \"" + evento.getNome() + "\" ("
            + BandaUI.date(evento) + ")? Rispondi qui, senza password: " + link;
        Dialog dialog = ViewSupport.dialog("Link personale di " + musicista.getNomeCompleto(), "480px");
        Paragraph spiegazione = new Paragraph("Apre la risposta di " + musicista.getUser().getNome() + " a questo evento"
            + " senza login. Non inoltrarlo ad altri; un nuovo link annulla questo.");
        spiegazione.addClassNames("m-0");
        TextField campo = new TextField("Link");
        campo.setValue(link);
        campo.setReadOnly(true);
        campo.addClassNames("w-full");
        Anchor whatsapp = whatsapp("Manda con WhatsApp", musicista.getUser().getTelefono(), messaggio);
        Span senzaNumero = new Span(musicista.getUser().getTelefono() == null || musicista.getUser().getTelefono().isBlank()
            ? "Nessun telefono nella scheda: WhatsApp chiederà a chi mandarlo." : "");
        senzaNumero.addClassNames(Stili.TESTO_SECONDARIO);
        VerticalLayout contenuto = new VerticalLayout(spiegazione, campo, whatsapp, senzaNumero);
        contenuto.addClassNames("p-0");
        dialog.add(contenuto);
        dialog.getFooter().add(ViewSupport.closeButton(dialog, "Chiudi"));
        dialog.open();
    }

    /** Correzione delle risposte, della nota e della sezione nell'evento di un musicista. */
    private void correggi(RigaMusicista riga) {
        Musicista musicista = riga.musicista();
        Dialog dialog = ViewSupport.dialog(musicista.getNomeCompleto(), "460px");
        VerticalLayout contenuto = new VerticalLayout();
        contenuto.addClassNames("p-0");
        Map<Long, SegmentedControl<Risposta>> scelte = new LinkedHashMap<>();
        for (EventoData data : evento.getDate()) {
            SegmentedControl<Risposta> scelta = BandaUI.sceltaRisposta("Risposta per " + BandaUI.data(data));
            scelta.setValue(riga.risposta(data));
            Span etichetta = new Span(BandaUI.data(data));
            contenuto.add(etichetta, scelta);
            scelte.put(data.getId(), scelta);
        }
        TextArea nota = new TextArea("Nota");
        nota.setMaxLength(Adesione.LUNGHEZZA_NOTA);
        nota.setValue(riga.nota() == null ? "" : riga.nota());
        nota.addClassNames("w-full");
        contenuto.add(nota);
        ComboBox<Sezione> sezione = new ComboBox<>("Sezione in questo evento");
        List<Sezione> sezioni = new ArrayList<>(musicista.getSezioni());
        sezioni.sort(it.attocchi.service.SezioneService.PER_NOME);
        sezione.setItems(sezioni);
        sezione.setItemLabelGenerator(s -> s.equals(musicista.getSezionePrincipale()) ? s.getNome() + " (principale)" : s.getNome());
        sezione.setValue(riga.sezione());
        sezione.addClassNames("w-full");
        sezione.setVisible(sezioni.size() > 1);
        contenuto.add(sezione);
        dialog.add(contenuto);

        Button salva = new Button("Salva", e -> {
            Map<Long, Risposta> risposte = new HashMap<>();
            scelte.forEach((id, scelta) -> risposte.put(id, scelta.getValue()));
            try {
                adesioneService.correggi(evento.getId(), musicista.getId(), risposte, nota.getValue(), username);
                if (sezione.getValue() != null && !sezione.getValue().equals(riga.sezione())) {
                    adesioneService.impostaSezione(evento.getId(), musicista.getId(), sezione.getValue().getId(), username);
                }
                dialog.close();
                Notification.show("Risposta corretta");
                costruisci();
            } catch (RuntimeException ex) {
                Notification.show(ex.getMessage());
            }
        });
        salva.addThemeVariants(ButtonVariant.PRIMARY);
        dialog.getFooter().add(ViewSupport.closeButton(dialog, "Annulla"), salva);
        dialog.open();
    }

    private void confermaEliminazione() {
        Dialog conferma = ViewSupport.dialog("Eliminare l'evento?", "420px");
        conferma.add(new Span(evento.getNome() + ": si eliminano l'evento e tutte le risposte dei musicisti."));
        Button elimina = new Button("Elimina", e -> {
            try {
                eventoService.elimina(evento.getId(), username);
                conferma.close();
                Notification.show("Evento eliminato");
                UI.getCurrentOrThrow().navigate(EventiView.class);
            } catch (RuntimeException ex) {
                Notification.show(ex.getMessage());
            }
        });
        elimina.addThemeVariants(ButtonVariant.PRIMARY, ButtonVariant.ERROR);
        conferma.getFooter().add(ViewSupport.closeButton(conferma, "Annulla"), elimina);
        conferma.open();
    }

    @Override
    public String getPageTitle() {
        return evento == null ? "Evento" : evento.getNome();
    }
}
