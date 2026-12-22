package it.attocchi.views.banda;

import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.badge.BadgeVariant;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.icon.VaadinIcon;
import it.attocchi.entity.Adesione;
import it.attocchi.entity.Evento;
import com.vaadin.flow.component.html.Div;
import it.attocchi.entity.StatoEvento;
import it.attocchi.entity.EventoData;
import it.attocchi.entity.Risposta;
import it.attocchi.views.Formati;
import it.attocchi.views.SegmentedControl;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Testi e badge comuni alle pagine degli eventi. */
public final class BandaUI {

    private BandaUI() {
    }

    /** "sab 7 settembre, 14:00 · 15:30". */
    public static String data(EventoData data) {
        String orari = data.getOrari().stream().map(Formati::ora).collect(Collectors.joining(" · "));
        return Formati.data(data.getData()) + (orari.isEmpty() ? "" : ", " + orari);
    }

    /** Solo il giorno, per le schede delle date: "sab 7 settembre". */
    public static String dataBreve(EventoData data) {
        return Formati.data(data.getData());
    }

    /** Tutte le date: "sab 7 settembre, 14:00; dom 8 settembre". */
    public static String date(Evento evento) {
        return evento.getDate().stream().map(BandaUI::data).collect(Collectors.joining("; "));
    }

    /** "Rispondi entro sab 6 settembre", "Adesioni chiuse", "Concluso" o "Evento annullato". */
    public static String chiusura(Evento evento, LocalDate oggi) {
        if (evento.isAnnullato()) {
            return "Evento annullato";
        }
        if (evento.isConcluso(oggi)) {
            return "Concluso";
        }
        if (evento.isChiuso(oggi)) {
            return "Adesioni chiuse";
        }
        return evento.getChiusura() == null ? "" : "Rispondi entro " + Formati.data(evento.getChiusura());
    }

    /** Come {@link #chiusura}, con " · Da confermare" per un evento non ancora confermato (per i testi senza badge). */
    public static String stato(Evento evento, LocalDate oggi) {
        String chiusura = chiusura(evento, oggi);
        if (evento.getStato() != StatoEvento.DA_CONFERMARE || evento.isConcluso(oggi)) {
            return chiusura;
        }
        return chiusura.isEmpty() ? "Da confermare" : chiusura + " · Da confermare";
    }

    /**
     * Badge dello stato dell'evento per l'intestazione: le adesioni (aperte, chiuse, concluso) o "Evento annullato", più
     * "Da confermare" per un evento non ancora confermato.
     */
    public static Div badgeStato(Evento evento, LocalDate oggi) {
        Div badges = new Div();
        badges.addClassNames("flex flex-wrap gap-2");
        if (evento.isAnnullato()) {
            Badge annullato = new Badge("Evento annullato", VaadinIcon.BAN.create());
            annullato.addThemeVariants(BadgeVariant.ERROR);
            badges.add(annullato);
            return badges;
        }
        Badge adesioni = new Badge(chiusura(evento, oggi),
            evento.isChiuso(oggi) ? VaadinIcon.LOCK.create() : VaadinIcon.CLOCK.create());
        adesioni.addThemeVariants(evento.isChiuso(oggi) ? BadgeVariant.CONTRAST : BadgeVariant.SUCCESS);
        badges.add(adesioni);
        if (evento.getStato() == StatoEvento.DA_CONFERMARE && !evento.isConcluso(oggi)) {
            Badge daConfermare = new Badge("Da confermare", VaadinIcon.QUESTION_CIRCLE.create());
            daConfermare.addThemeVariants(BadgeVariant.WARNING);
            badges.add(daConfermare);
        }
        return badges;
    }

    /** Badge della risposta; "Non ha risposto" se {@code null}. */
    public static Badge badge(Risposta risposta) {
        if (risposta == null) {
            Badge badge = new Badge("Nessuna risposta", VaadinIcon.MINUS.create());
            badge.addThemeVariants(BadgeVariant.CONTRAST);
            return badge;
        }
        Badge badge = switch (risposta) {
            case PRESENTE -> new Badge(risposta.getEtichetta(), VaadinIcon.CHECK.create());
            case INCERTO -> new Badge(risposta.getEtichetta(), VaadinIcon.QUESTION.create());
            case ASSENTE -> new Badge(risposta.getEtichetta(), VaadinIcon.CLOSE_SMALL.create());
        };
        badge.addThemeVariants(switch (risposta) {
            case PRESENTE -> BadgeVariant.SUCCESS;
            case INCERTO -> BadgeVariant.WARNING;
            case ASSENTE -> BadgeVariant.ERROR;
        });
        return badge;
    }

    /** Riassunto delle risposte di un'adesione: "2 presente · 1 incerto", o "Nessuna risposta". */
    public static String riassunto(Adesione adesione) {
        if (adesione == null || adesione.getRisposte().isEmpty()) {
            return "Nessuna risposta";
        }
        Map<Risposta, Long> conteggi = new EnumMap<>(Risposta.class);
        adesione.getRisposte().values().forEach(r -> conteggi.merge(r, 1L, Long::sum));
        if (adesione.getEvento().getDate().size() == 1) {
            return conteggi.keySet().iterator().next().getEtichetta();
        }
        return conteggi.entrySet().stream()
            .map(e -> e.getValue() + " " + e.getKey().getEtichetta().toLowerCase())
            .collect(Collectors.joining(" · "));
    }

    /** Scelta Presente / Incerto / Assente con un tocco. */
    public static SegmentedControl<Risposta> sceltaRisposta(String ariaLabel) {
        return new SegmentedControl<>(ariaLabel, List.of(Risposta.values()), Risposta::getEtichetta,
            Risposta::getEtichetta, r -> switch (r) {
                case PRESENTE -> ButtonVariant.SUCCESS;
                case INCERTO -> ButtonVariant.WARNING;
                case ASSENTE -> ButtonVariant.ERROR;
            });
    }
}
