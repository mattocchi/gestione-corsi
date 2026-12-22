package it.attocchi.views.banda;

import it.attocchi.views.ViewSupport;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.function.SerializableBiConsumer;
import com.vaadin.flow.function.SerializableRunnable;
import it.attocchi.entity.Adesione;
import it.attocchi.entity.Evento;
import it.attocchi.entity.EventoData;
import it.attocchi.entity.Risposta;
import it.attocchi.views.SegmentedControl;
import it.attocchi.views.Stili;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Risposta di un musicista a un evento: Presente / Incerto / Assente per ogni data e una nota, salvate subito (un tocco
 * su una risposta, la nota uscendo dal campo) con {@code salva}, che riceve tutte le risposte e la nota; con un
 * {@code motivo} (es. adesioni chiuse) è in sola lettura con il motivo sotto. Usata nella pagina dell'evento e nel link
 * personale senza login.
 */
public class RispostaForm extends Div {

    public RispostaForm(Evento evento, Adesione esistente, String motivo,
                        SerializableBiConsumer<Map<Long, Risposta>, String> salva) {
        addClassNames("flex flex-col gap-3 w-full");
        Map<Long, SegmentedControl<Risposta>> scelte = new LinkedHashMap<>();
        TextArea nota = new TextArea("Nota");
        SerializableRunnable salvaTutto = () -> {
            Map<Long, Risposta> risposte = new HashMap<>();
            scelte.forEach((id, scelta) -> risposte.put(id, scelta.getValue()));
            try {
                salva.accept(risposte, nota.getValue());
            } catch (RuntimeException ex) {
                Notification.show(ViewSupport.messaggio(ex));
            }
        };
        for (EventoData data : evento.getDate()) {
            SegmentedControl<Risposta> scelta = BandaUI.sceltaRisposta("Risposta per " + BandaUI.data(data));
            if (esistente != null) {
                scelta.setValue(esistente.risposta(data));
            }
            scelta.setReadOnly(motivo != null);
            scelta.addValueChangeListener(e -> {
                if (e.isFromClient()) {
                    salvaTutto.run();
                }
            });
            Span etichetta = new Span(BandaUI.data(data));
            etichetta.addClassNames("font-(--aura-font-weight-medium)");
            Div riga = new Div(etichetta, scelta);
            riga.addClassNames("flex flex-col gap-1 sm:max-w-md");
            add(riga);
            scelte.put(data.getId(), scelta);
        }
        nota.setPlaceholder("Es. ci sono solo se suoniamo alle 15:30");
        nota.setMaxLength(Adesione.LUNGHEZZA_NOTA);
        nota.addClassNames("w-full sm:max-w-md");
        if (esistente != null && esistente.getNota() != null) {
            nota.setValue(esistente.getNota());
        }
        nota.setReadOnly(motivo != null);
        nota.addValueChangeListener(e -> {
            if (e.isFromClient()) {
                salvaTutto.run();
            }
        });
        add(nota);
        if (motivo != null) {
            Paragraph avviso = new Paragraph(motivo);
            avviso.addClassNames(Stili.TESTO_SECONDARIO, "m-0");
            add(avviso);
            return;
        }
        Paragraph aiuto = new Paragraph("Si salva da sola: tocca Presente, Incerto o Assente; la nota quando esci dal campo.");
        aiuto.addClassNames(Stili.TESTO_SECONDARIO, "m-0 text-(length:--aura-font-size-s)");
        add(aiuto);
    }
}
