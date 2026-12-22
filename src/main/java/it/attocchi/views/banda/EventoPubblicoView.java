package it.attocchi.views.banda;

import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteParam;
import com.vaadin.flow.router.RouteParameters;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import it.attocchi.entity.Evento;
import it.attocchi.entity.EventoData;
import it.attocchi.security.SecurityService;
import it.attocchi.service.AdesioneService;
import it.attocchi.service.EventoService;
import it.attocchi.service.LinkAdesioneService;
import it.attocchi.service.LinkAdesioneService.Destinatario;
import com.vaadin.flow.component.notification.Notification;
import it.attocchi.service.MusicistaService;
import it.attocchi.service.PermessiBanda;
import it.attocchi.views.PaginaPubblica;
import it.attocchi.views.Stili;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Link pubblico di un evento ({@code evento/<codice>}) da condividere nel gruppo WhatsApp: l'anteprima mostra il nome
 * ({@link AnteprimaEvento}); la pagina mostra date e luogo e porta alla risposta. Chi è già collegato (anche con
 * "Ricordami") va diretto alla pagina dell'evento; gli altri accedono con il loro utente e ci tornano dopo il login.
 */
@Route(EventoPubblicoView.PERCORSO + "/:" + EventoPubblicoView.PARAMETRO_CODICE)
@AnonymousAllowed
public class EventoPubblicoView extends PaginaPubblica implements BeforeEnterObserver, HasDynamicTitle {

    public static final String PERCORSO = "evento";
    static final String PARAMETRO_CODICE = "codice";

    private final EventoService eventoService;
    private final MusicistaService musicistaService;
    private final PermessiBanda permessi;
    private final SecurityService securityService;
    private final LinkAdesioneService linkAdesioneService;
    private final AdesioneService adesioneService;
    private String titoloPagina = "Evento";

    public EventoPubblicoView(EventoService eventoService, MusicistaService musicistaService, PermessiBanda permessi,
                              SecurityService securityService, LinkAdesioneService linkAdesioneService,
                              AdesioneService adesioneService) {
        super("Evento");
        this.linkAdesioneService = linkAdesioneService;
        this.adesioneService = adesioneService;
        this.eventoService = eventoService;
        this.musicistaService = musicistaService;
        this.permessi = permessi;
        this.securityService = securityService;
    }

    /** Indirizzo pubblico dell'evento, relativo alla radice dell'app ("evento/abc…"). */
    public static String percorso(Evento evento) {
        return PERCORSO + "/" + evento.getCodice();
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        contenuto.removeAll();
        Optional<Evento> trovato = eventoService.perCodice(event.getRouteParameters().get(PARAMETRO_CODICE).orElse(null));
        if (trovato.isEmpty()) {
            titoloPagina = "Evento non trovato";
            setTitolo(titoloPagina);
            contenuto.add(new Paragraph("Il link non è valido o l'evento è stato eliminato."));
            return;
        }
        Evento evento = trovato.get();
        // Link personale di riserva: la risposta senza login
        String token = event.getLocation().getQueryParameters().getSingleParameter(LinkAdesioneService.PARAMETRO).orElse(null);
        if (token != null) {
            Optional<Destinatario> destinatario = linkAdesioneService.destinatario(evento.getCodice(), token);
            if (destinatario.isPresent()) {
                rispostaPersonale(destinatario.get());
                return;
            }
            contenuto.add(new Paragraph("Il link personale non è più valido: ne è stato creato uno nuovo o l'evento è"
                + " cambiato. Accedi con il tuo utente o chiedi un nuovo link."));
        }
        Optional<String> username = securityService.getUsername();
        if (username.isPresent() && (musicistaService.perUsername(username.get()).isPresent()
                || permessi.vedeAdesioni(username.get()))) {
            event.forwardTo(EventoView.class, new RouteParameters(new RouteParam(EventoView.PARAMETRO_ID,
                evento.getId().toString())));
            return;
        }
        titoloPagina = evento.getNome();
        setTitolo(evento.getNome());
        for (EventoData data : evento.getDate()) {
            Span riga = new Span(BandaUI.data(data));
            riga.addClassNames("font-(--aura-font-weight-medium)");
            contenuto.add(riga);
        }
        if (evento.getLuogo() != null) {
            contenuto.add(new Span(evento.getLuogo()));
        }
        Paragraph chiusura = new Paragraph(BandaUI.stato(evento, LocalDate.now()));
        chiusura.addClassNames(Stili.TESTO_SECONDARIO, "m-0");
        contenuto.add(chiusura);
        if (evento.isAnnullato()) {
            return;
        }
        if (username.isPresent()) {
            contenuto.add(new Paragraph("Il tuo utente non è tra i musicisti della banda: se suoni con noi, contatta la segreteria."));
            return;
        }
        // Caricamento completo della pagina protetta: dopo il login si torna lì
        Anchor accedi = new Anchor("eventi/" + evento.getId(), "Accedi per rispondere");
        accedi.setRouterIgnore(true);
        accedi.addClassNames("self-start px-4 py-2 rounded-(--vaadin-radius-m) bg-(--aura-accent-color) "
            + "text-(--aura-accent-contrast-color) no-underline font-(--aura-font-weight-medium)");
        Paragraph aiuto = new Paragraph("Entra con il tuo utente della banda. Spunta \"Ricordami\" per rispondere con un"
            + " tocco la prossima volta. Password dimenticata? La trovi nella pagina di accesso.");
        aiuto.addClassNames(Stili.TESTO_SECONDARIO, "m-0");
        contenuto.add(accedi, aiuto);
    }

    private void rispostaPersonale(Destinatario destinatario) {
        Evento evento = destinatario.evento();
        titoloPagina = evento.getNome();
        setTitolo(evento.getNome());
        contenuto.removeAll();
        Paragraph saluto = new Paragraph("Ciao " + destinatario.musicista().getUser().getNome() + ", ci sei?");
        saluto.addClassNames("m-0");
        contenuto.add(saluto);
        if (evento.getLuogo() != null) {
            contenuto.add(new Span(evento.getLuogo()));
        }
        LocalDate oggi = LocalDate.now();
        String motivo = adesioneService.motivoPerNonRispondere(evento, Optional.of(destinatario.musicista()), oggi);
        var esistente = adesioneService.adesione(evento.getId(), destinatario.musicista().getId()).orElse(null);
        contenuto.add(new RispostaForm(evento, esistente, motivo, (risposte, nota) -> {
            adesioneService.rispondiCome(evento, Optional.of(destinatario.musicista()), risposte, nota, LocalDate.now(),
                LinkAdesioneService.AUTORE);
            Notification.show("Risposta salvata, grazie!");
        }));
        if (motivo == null) {
            Paragraph cambia = new Paragraph("Puoi cambiarla con lo stesso link fino al "
                + it.attocchi.views.Formati.data(evento.getChiusura()) + ".");
            cambia.addClassNames("m-0");
            contenuto.add(cambia);
        }
    }

    @Override
    public String getPageTitle() {
        return titoloPagina;
    }
}
