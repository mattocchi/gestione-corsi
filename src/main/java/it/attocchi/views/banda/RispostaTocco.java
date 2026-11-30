package it.attocchi.views.banda;

import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.function.SerializableConsumer;
import com.vaadin.flow.function.SerializableSupplier;
import it.attocchi.entity.Risposta;

/**
 * Badge della risposta a una data di un evento che cambia con un tocco (o Invio/Spazio): Presente → Incerto → Assente
 * → Presente, salvato subito come nel registro delle lezioni. {@code cambia} salva lo stato successivo e lo
 * restituisce; un errore si mostra in una notifica e il badge resta com'era. Il tocco non arriva ai contenitori
 * cliccabili (es. la card della Home che apre l'evento).
 */
public class RispostaTocco extends Div {

    private final String descrizione;
    private Risposta risposta;

    /**
     * @param descrizione chi e quando, per i lettori di schermo (es. "Luigi Berti, sab 6 giugno")
     * @param dopo        chiamato dopo un cambio riuscito (es. per aggiornare i riepiloghi), può essere {@code null}
     */
    public RispostaTocco(String descrizione, Risposta iniziale, SerializableSupplier<Risposta> cambia,
                         SerializableConsumer<Risposta> dopo) {
        this.descrizione = descrizione;
        this.risposta = iniziale;
        addClassNames("inline-flex cursor-pointer select-none min-h-8 items-center");
        getElement().setAttribute("role", "button");
        getElement().setAttribute("tabindex", "0");
        addClickListener(e -> tocca(cambia, dopo));
        // Il tocco cambia solo la risposta: non apre la card o la riga che la contiene
        getElement().addEventListener("click", e -> { }).stopPropagation();
        getElement().addEventListener("keydown", e -> tocca(cambia, dopo))
            .setFilter("event.key === 'Enter' || event.key === ' '").preventDefault().stopPropagation();
        mostra();
    }

    public Risposta getRisposta() {
        return risposta;
    }

    private void tocca(SerializableSupplier<Risposta> cambia, SerializableConsumer<Risposta> dopo) {
        try {
            risposta = cambia.get();
        } catch (RuntimeException ex) {
            Notification.show(ex.getMessage());
            return;
        }
        mostra();
        if (dopo != null) {
            dopo.accept(risposta);
        }
    }

    private void mostra() {
        removeAll();
        Badge badge = BandaUI.badge(risposta);
        add(badge);
        getElement().setAttribute("aria-label", descrizione + ": "
            + (risposta == null ? "nessuna risposta" : risposta.getEtichetta()) + ". Tocca per cambiare");
        setTitle("Tocca per cambiare");
    }
}
