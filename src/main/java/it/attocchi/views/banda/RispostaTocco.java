package it.attocchi.views.banda;

import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.function.SerializableConsumer;
import it.attocchi.entity.Risposta;
import it.attocchi.views.Tocco;

import java.util.Arrays;

/**
 * Badge della risposta a una data di un evento che cambia con un tocco (o Invio/Spazio): Presente → Incerto → Assente
 * → Presente, subito nel browser ({@link Tocco}) e salvato dal server con {@code salva}; se il salvataggio fallisce la
 * pagina si ricarica. Il tocco non arriva ai contenitori cliccabili (es. la card della Home che apre l'evento).
 */
public class RispostaTocco extends Tocco {

    /** Stato di chi non ha ancora risposto: fuori dal ciclo, il primo tocco porta a Presente. */
    private static final String NESSUNA = "NESSUNA";

    private final String descrizione;

    /**
     * @param descrizione chi e quando, per i lettori di schermo (es. "Luigi Berti, sab 6 giugno")
     * @param salva       salva la risposta scelta (un'eccezione = non salvata)
     * @param dopo        chiamato dopo un cambio salvato (es. per aggiornare i riepiloghi), può essere {@code null}
     */
    public RispostaTocco(String descrizione, Risposta iniziale, SerializableConsumer<Risposta> salva,
                         SerializableConsumer<Risposta> dopo) {
        super(Arrays.stream(Risposta.values()).map(Enum::name).toList(), stato(iniziale), nuovo -> {
            salva.accept(Risposta.valueOf(nuovo));
            return true;
        });
        this.descrizione = descrizione;
        addClassNames("inline-flex min-h-8 items-center");
        // Un badge per stato, mostrato solo con il suo stato (classi per esteso: Tailwind le cerca nel sorgente)
        Badge nessuna = BandaUI.badge(null);
        nessuna.addClassNames("hidden group-data-[stato=NESSUNA]:inline-flex");
        Badge presente = BandaUI.badge(Risposta.PRESENTE);
        presente.addClassNames("hidden group-data-[stato=PRESENTE]:inline-flex");
        Badge incerto = BandaUI.badge(Risposta.INCERTO);
        incerto.addClassNames("hidden group-data-[stato=INCERTO]:inline-flex");
        Badge assente = BandaUI.badge(Risposta.ASSENTE);
        assente.addClassNames("hidden group-data-[stato=ASSENTE]:inline-flex");
        add(nessuna, presente, incerto, assente);
        setTitle("Tocca per cambiare");
        etichetta();
        addSalvatoListener(nuovo -> {
            etichetta();
            if (dopo != null) {
                dopo.accept(getRisposta());
            }
        });
    }

    private static String stato(Risposta risposta) {
        return risposta == null ? NESSUNA : risposta.name();
    }

    /** La risposta mostrata, {@code null} = nessuna risposta. */
    public Risposta getRisposta() {
        return NESSUNA.equals(getStato()) ? null : Risposta.valueOf(getStato());
    }

    /** Mostra una risposta cambiata altrove (es. lo stesso musicista toccato nell'altra vista della pagina). */
    public void imposta(Risposta risposta) {
        imposta(stato(risposta));
        etichetta();
    }

    private void etichetta() {
        Risposta risposta = getRisposta();
        getElement().setAttribute("aria-label", descrizione + ": "
            + (risposta == null ? "nessuna risposta" : risposta.getEtichetta()) + ". Tocca per cambiare");
    }
}
