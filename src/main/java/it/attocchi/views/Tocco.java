package it.attocchi.views;

import com.vaadin.flow.component.ComponentEvent;
import com.vaadin.flow.component.DomEvent;
import com.vaadin.flow.component.EventData;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.function.SerializableConsumer;
import com.vaadin.flow.function.SerializablePredicate;

import java.util.ArrayList;
import java.util.List;

/**
 * Area da toccare che fa passare uno stato al successivo (es. Presente → Giustificata → Ingiustificata) cambiando
 * <em>subito nel browser</em>, senza aspettare il server: lo stato è l'attributo {@code data-stato}, i badge di tutti
 * gli stati sono già nella pagina e ognuno si mostra solo col suo stato (classi Tailwind scritte per esteso, es.
 * {@code hidden group-data-[stato=PRESENTE]:inline-flex}). Uno script installato all'attach cambia {@code data-stato}
 * al tocco (click, Invio, Spazio), non lascia arrivare il tocco ai contenitori (es. la card della Home) e manda
 * l'evento {@code tocco} con il nuovo stato; tocchi rapidi si accodano nel browser e il server salva ogni volta lo stato
 * ricevuto, quindi resta coerente. Il server non rimanda l'attributo (niente rimbalzi); se il salvataggio fallisce la
 * pagina si ricarica e mostra lo stato salvato.
 * <p>
 * Nei test browserless: {@code ComponentUtil.fireEvent(tocco, new Tocco.ToccoEvent(tocco, true, tocco.getSuccessivo()))}.
 */
public class Tocco extends Div {

    private static final String SCRIPT = """
        const el = this;
        el.dataset.stato = $0;
        if (el.__tocco) return;
        el.__tocco = true;
        const cambia = e => {
          if (e.type === 'keydown') {
            if (e.key !== 'Enter' && e.key !== ' ') return;
            e.preventDefault();
          }
          e.stopPropagation();
          const ordine = el.dataset.ordine.split(' ');
          const nuovo = ordine[(ordine.indexOf(el.dataset.stato) + 1) % ordine.length];
          el.dataset.stato = nuovo;
          el.dispatchEvent(new CustomEvent('tocco', {detail: nuovo}));
        };
        el.addEventListener('click', cambia);
        el.addEventListener('keydown', cambia);
        """;

    /** Il tocco nel browser: {@code stato} è lo stato appena mostrato. */
    @DomEvent("tocco")
    public static class ToccoEvent extends ComponentEvent<Tocco> {

        private final String stato;

        public ToccoEvent(Tocco source, boolean fromClient, @EventData("event.detail") String stato) {
            super(source, fromClient);
            this.stato = stato;
        }

        public String getStato() {
            return stato;
        }
    }

    private final List<String> ordine;
    private String stato;
    private final List<SerializableConsumer<String>> salvati = new ArrayList<>();

    /**
     * @param ordine  gli stati nell'ordine in cui si susseguono (senza spazi né "_", che nelle classi Tailwind
     *                {@code group-data-[stato=…]} diventa uno spazio); dopo l'ultimo torna il primo, da uno
     *                stato fuori elenco (es. "nessuna risposta") si passa al primo
     * @param iniziale lo stato mostrato all'inizio
     * @param salva   salva lo stato scelto; {@code false} o un'eccezione = non salvato, la pagina si ricarica
     */
    public Tocco(List<String> ordine, String iniziale, SerializablePredicate<String> salva) {
        this.ordine = List.copyOf(ordine);
        this.stato = iniziale;
        addClassNames("group cursor-pointer select-none");
        getElement().setAttribute("role", "button");
        getElement().setAttribute("tabindex", "0");
        getElement().setAttribute("data-ordine", String.join(" ", this.ordine));
        getElement().setAttribute("data-stato", iniziale);
        // Anche a ogni nuovo attach: lo stato attuale, non quello con cui è stato creato
        addAttachListener(e -> getElement().executeJs(SCRIPT, stato));
        addListener(ToccoEvent.class, e -> {
            String nuovo = e.getStato();
            boolean salvato;
            try {
                salvato = this.ordine.contains(nuovo) && salva.test(nuovo);
            } catch (RuntimeException ex) {
                salvato = false;
            }
            if (salvato) {
                stato = nuovo;
                List.copyOf(salvati).forEach(l -> l.accept(nuovo));
            } else {
                UI.getCurrentOrThrow().getPage().reload();
            }
        });
    }

    /** Chiamato dopo ogni tocco salvato, con il nuovo stato (es. per aggiornare un riepilogo). */
    public void addSalvatoListener(SerializableConsumer<String> listener) {
        salvati.add(listener);
    }

    public String getStato() {
        return stato;
    }

    /** Lo stato che mostrerebbe un tocco (per i test). */
    public String getSuccessivo() {
        return ordine.get((ordine.indexOf(stato) + 1) % ordine.size());
    }

    /** Cambia lo stato dal server (es. dopo una modifica fatta altrove nella pagina). */
    public void imposta(String nuovo) {
        if (!nuovo.equals(stato)) {
            stato = nuovo;
            getElement().executeJs("this.dataset.stato = $0", nuovo);
        }
    }
}
