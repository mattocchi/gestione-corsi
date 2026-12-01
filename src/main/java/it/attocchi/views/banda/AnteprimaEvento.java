package it.attocchi.views.banda;

import it.attocchi.entity.Evento;
import it.attocchi.service.EventoService;
import it.attocchi.service.LinkRiepilogoService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Anteprima del link di un evento ({@code /evento/<codice>}) e del suo riepilogo ({@code /riepilogo-evento/<token>}) nelle app di messaggi come WhatsApp: il loro lettore non
 * esegue JavaScript, quindi titolo (nome dell'evento), descrizione (date e luogo) e immagine vanno nei meta Open Graph
 * della pagina iniziale ({@code Application.configurePage}).
 */
@Component
public class AnteprimaEvento {

    private static final Pattern PERCORSO = Pattern.compile("^/?" + EventoPubblicoView.PERCORSO + "/([A-Za-z0-9_-]+)/?$");
    private static final Pattern RIEPILOGO = Pattern.compile("^/?" + RiepilogoEventoView.PERCORSO + "/([A-Za-z0-9_-]+)/?$");

    private final EventoService eventoService;
    private final LinkRiepilogoService linkRiepilogoService;
    private final String appUrl;

    public AnteprimaEvento(EventoService eventoService, LinkRiepilogoService linkRiepilogoService,
                           @Value("${app.url}") String appUrl) {
        this.eventoService = eventoService;
        this.linkRiepilogoService = linkRiepilogoService;
        this.appUrl = appUrl.replaceAll("/+$", "");
    }

    /** Meta da aggiungere all'head per il percorso della richiesta, se è il link di un evento esistente. */
    public Optional<String> meta(String percorso) {
        if (percorso == null) {
            return Optional.empty();
        }
        Matcher riepilogo = RIEPILOGO.matcher(percorso);
        if (riepilogo.matches()) {
            // Riepilogo in sola lettura: nome e date, mai i nomi dei musicisti; fuori dai motori di ricerca
            return linkRiepilogoService.evento(riepilogo.group(1), LocalDate.now()).map(e -> proprieta("og:title", "Presenze – " + e.getNome())
                + proprieta("og:description", BandaUI.date(e) + " · Riepilogo delle presenze per sezione")
                + proprieta("og:type", "website")
                + proprieta("og:image", appUrl + "/images/logo-mosson.png")
                + "<meta name=\"robots\" content=\"noindex, nofollow\">");
        }
        Matcher m = PERCORSO.matcher(percorso);
        if (!m.matches()) {
            return Optional.empty();
        }
        return eventoService.perCodice(m.group(1)).map(this::meta);
    }

    private String meta(Evento evento) {
        String descrizione = BandaUI.date(evento) + (evento.getLuogo() == null ? "" : " · " + evento.getLuogo())
            + " · Rispondi se ci sei";
        String url = appUrl + "/" + EventoPubblicoView.PERCORSO + "/" + evento.getCodice();
        return proprieta("og:title", evento.getNome())
            + proprieta("og:description", descrizione)
            + proprieta("og:type", "website")
            + proprieta("og:url", url)
            + proprieta("og:image", appUrl + "/images/logo-mosson.png")
            + "<meta name=\"description\" content=\"" + html(descrizione) + "\">";
    }

    private static String proprieta(String nome, String valore) {
        return "<meta property=\"" + nome + "\" content=\"" + html(valore) + "\">";
    }

    static String html(String testo) {
        return testo.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
