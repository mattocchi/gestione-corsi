package it.attocchi.views.banda;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.badge.BadgeVariant;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.treegrid.TreeGrid;
import com.vaadin.flow.function.SerializableBiFunction;
import com.vaadin.flow.function.SerializableFunction;
import it.attocchi.entity.Evento;
import it.attocchi.entity.EventoData;
import it.attocchi.service.AdesioneService.Conteggio;
import it.attocchi.service.AdesioneService.Prospetto;
import it.attocchi.service.AdesioneService.RiepilogoSezione;
import it.attocchi.service.AdesioneService.RigaMusicista;
import it.attocchi.views.ViewSupport;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Risposte all'evento su computer: tabella a gruppi con una riga per sezione (ordine configurato) con il minimo e
 * presenti/incerti/assenti per data, sotto i suoi musicisti (numero di registro e cognome) con risposta, nota e, se
 * indicate, le azioni. "Espandi tutti / Comprimi tutti"; dopo {@link #mostra} le sezioni chiuse restano chiuse. Usata
 * nella pagina dell'evento e, in sola lettura, nel riepilogo condiviso (su smartphone c'è {@link RisposteCompatte}): chi
 * la usa aggiunge {@code hidden sm:flex}.
 */
public class RisposteTabella extends Div {

    /**
     * Riga della tabella: una sezione (con il suo riepilogo; {@code riepilogo} null = "Senza sezione") oppure un
     * musicista sotto la sua sezione. L'identità è la sezione o il musicista, non i dati: dopo un tocco
     * {@link #aggiorna} cambia i dati e ridisegna solo le righe cambiate.
     */
    public static final class Voce {

        private final String chiave;
        private RiepilogoSezione riepilogo;
        private RigaMusicista riga;

        Voce(RiepilogoSezione riepilogo, RigaMusicista riga) {
            this.riepilogo = riepilogo;
            this.riga = riga;
            this.chiave = riga != null ? "M" + riga.musicista().getId()
                : "S" + (riepilogo == null ? "-" : riepilogo.sezione().getId());
        }

        public RiepilogoSezione riepilogo() {
            return riepilogo;
        }

        public RigaMusicista riga() {
            return riga;
        }

        public boolean isSezione() {
            return riga == null;
        }

        /** Chiave del gruppo per ricordare quali sezioni sono aperte ({@code -1} = senza sezione). */
        Long chiave() {
            return riepilogo == null ? -1L : riepilogo.sezione().getId();
        }

        String titolo() {
            if (isSezione()) {
                return riepilogo == null ? "Senza sezione" : riepilogo.sezione().getNome();
            }
            Integer numero = riga.musicista().getNumeroRegistro();
            String nome = (riga.musicista().getUser().getCognome() + " " + riga.musicista().getUser().getNome()).strip();
            return numero == null ? nome : numero + " · " + nome;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Voce v && chiave.equals(v.chiave);
        }

        @Override
        public int hashCode() {
            return chiave.hashCode();
        }
    }

    private final TreeGrid<Voce> grid = new TreeGrid<>();
    private final List<Voce> sezioni = new ArrayList<>();
    private final Map<Voce, List<Voce>> musicistiDi = new HashMap<>();
    private final SerializableBiFunction<RigaMusicista, EventoData, Component> risposta;
    private boolean caricata;

    /**
     * @param risposta risposta del musicista per la data (badge, o badge da toccare)
     * @param azioni   azioni sulla riga del musicista, {@code null} = sola lettura (nessuna colonna)
     */
    public RisposteTabella(Evento evento, SerializableBiFunction<RigaMusicista, EventoData, Component> risposta,
                           SerializableFunction<RigaMusicista, Component> azioni) {
        this.risposta = risposta;
        // La visualizzazione (es. "hidden sm:flex") la sceglie chi la usa
        addClassNames("flex-col gap-2 w-full");
        grid.setAllRowsVisible(true);
        grid.addComponentHierarchyColumn(RisposteTabella::nome).setHeader("Sezione / Musicista").setWidth("14rem")
            .setFlexGrow(2);
        for (EventoData data : evento.getDate()) {
            String intestazione = evento.getDate().size() == 1 ? "Risposta" : BandaUI.data(data);
            grid.addComponentColumn(v -> cella(v, data)).setHeader(intestazione).setFlexGrow(2);
        }
        grid.addColumn(v -> v.isSezione() ? "" : Objects.toString(v.riga().nota(), "")).setHeader("Nota");
        if (azioni != null) {
            ViewSupport.configureActionsColumn(grid.addComponentColumn(v -> v.isSezione() ? new Span() : azioni.apply(v.riga())));
        }
        grid.setPartNameGenerator(v -> v.isSezione() ? "riga-sezione" : null);
        grid.setEmptyStateText("Nessuna sezione");

        Button espandi = new Button("Espandi tutti", VaadinIcon.PLUS_SQUARE_O.create(), e -> grid.expand(sezioni));
        Button comprimi = new Button("Comprimi tutti", VaadinIcon.MINUS_SQUARE_O.create(), e -> grid.collapse(sezioni));
        espandi.addThemeVariants(ButtonVariant.TERTIARY);
        comprimi.addThemeVariants(ButtonVariant.TERTIARY);
        Div pulsanti = new Div(espandi, comprimi);
        pulsanti.addClassNames("flex flex-wrap gap-2");
        add(pulsanti, grid);
    }

    /** Sezioni con sotto i musicisti del prospetto; le sezioni chiuse prima restano chiuse. */
    public void mostra(Prospetto prospetto) {
        Set<Long> chiuse = new HashSet<>();
        if (caricata) {
            sezioni.stream().filter(v -> !grid.isExpanded(v)).map(Voce::chiave).forEach(chiuse::add);
        }
        caricata = true;
        sezioni.clear();
        musicistiDi.clear();
        for (RiepilogoSezione riepilogo : prospetto.sezioni()) {
            Voce sezione = new Voce(riepilogo, null);
            sezioni.add(sezione);
            musicistiDi.put(sezione, prospetto.righe().stream().filter(r -> riepilogo.sezione().equals(r.sezione()))
                .map(r -> new Voce(null, r)).toList());
        }
        List<Voce> senza = prospetto.righe().stream().filter(r -> r.sezione() == null).map(r -> new Voce(null, r)).toList();
        if (!senza.isEmpty()) {
            Voce sezione = new Voce(null, null);
            sezioni.add(sezione);
            musicistiDi.put(sezione, senza);
        }
        grid.setItems(sezioni, v -> musicistiDi.getOrDefault(v, List.of()));
        grid.expand(sezioni.stream().filter(v -> !chiuse.contains(v.chiave())).toList());
    }

    /**
     * Dopo un tocco: se sezioni e musicisti sono gli stessi ridisegna solo le righe cambiate (conteggi della sezione,
     * risposte cambiate anche da altri), tranne quella del musicista {@code toccato} qui, il cui badge è già giusto;
     * altrimenti {@link #mostra}.
     *
     * @param toccato musicista appena toccato in questa tabella, {@code null} se il tocco era altrove
     */
    public void aggiorna(Prospetto prospetto, Long toccato) {
        Map<Voce, List<Voce>> nuove = new java.util.LinkedHashMap<>();
        for (RiepilogoSezione riepilogo : prospetto.sezioni()) {
            nuove.put(new Voce(riepilogo, null), prospetto.righe().stream()
                .filter(r -> riepilogo.sezione().equals(r.sezione())).map(r -> new Voce(null, r)).toList());
        }
        List<Voce> senza = prospetto.righe().stream().filter(r -> r.sezione() == null).map(r -> new Voce(null, r)).toList();
        if (!senza.isEmpty()) {
            nuove.put(new Voce(null, null), senza);
        }
        boolean stesse = caricata && List.copyOf(nuove.keySet()).equals(sezioni)
            && sezioni.stream().allMatch(v -> nuove.get(v).equals(musicistiDi.get(v)));
        if (!stesse) {
            mostra(prospetto);
            return;
        }
        for (Voce sezione : sezioni) {
            Voce nuova = nuove.keySet().stream().filter(sezione::equals).findFirst().orElseThrow();
            if (!Objects.equals(sezione.riepilogo, nuova.riepilogo)) {
                sezione.riepilogo = nuova.riepilogo;
                grid.getDataProvider().refreshItem(sezione, false);
            }
            List<Voce> attuali = musicistiDi.get(sezione);
            List<Voce> aggiornate = nuove.get(sezione);
            for (int i = 0; i < attuali.size(); i++) {
                Voce voce = attuali.get(i);
                RigaMusicista riga = aggiornate.get(i).riga;
                if (!voce.riga.equals(riga)) {
                    voce.riga = riga;
                    if (!riga.musicista().getId().equals(toccato)) {
                        grid.getDataProvider().refreshItem(voce, false);
                    }
                }
            }
        }
    }

    /** Riga di una sezione: per data presenti/incerti/assenti e minimo; nella riga di un musicista la risposta. */
    private Component cella(Voce voce, EventoData data) {
        if (!voce.isSezione()) {
            return risposta.apply(voce.riga(), data);
        }
        return voce.riepilogo() == null ? new Span() : conteggio(voce.riepilogo(), data);
    }

    private static Component conteggio(RiepilogoSezione riepilogo, EventoData data) {
        Conteggio c = riepilogo.conteggio(data);
        Span testo = new Span(c.presenti() + " presenti · " + c.incerti() + " incerti · " + c.assenti() + " assenti"
            + (c.senzaRisposta() > 0 ? " · " + c.senzaRisposta() + " senza risposta" : ""));
        Badge badge = riepilogo.sottoMinimo(data)
            ? new Badge("Sotto il minimo di " + riepilogo.minimo(), VaadinIcon.WARNING.create())
            : new Badge("Minimo di " + riepilogo.minimo() + " raggiunto", VaadinIcon.CHECK.create());
        badge.addThemeVariants(riepilogo.sottoMinimo(data) ? BadgeVariant.ERROR : BadgeVariant.SUCCESS);
        Div div = new Div(badge, testo);
        div.addClassNames("flex flex-wrap items-center gap-2");
        return div;
    }

    /** Nome della sezione, o numero di registro e nome del musicista con il badge "Spostato". */
    private static Component nome(Voce voce) {
        Span nome = new Span(voce.titolo());
        if (voce.isSezione()) {
            nome.addClassNames("font-(--aura-font-weight-semibold)");
            return nome;
        }
        Div div = new Div(nome);
        div.addClassNames("flex flex-wrap items-center gap-2");
        Badge spostato = spostato(voce.riga());
        if (spostato != null) {
            div.add(spostato);
        }
        return div;
    }

    /** Badge "Spostato" se nell'evento suona in una sezione diversa dalla principale, altrimenti {@code null}. */
    static Badge spostato(RigaMusicista riga) {
        if (riga.sezione() == null || riga.sezione().equals(riga.musicista().getSezionePrincipale())) {
            return null;
        }
        Badge spostato = new Badge("Spostato", VaadinIcon.EXCHANGE.create());
        com.vaadin.flow.component.shared.Tooltip.forComponent(spostato).setText("Sezione principale: "
            + (riga.musicista().getSezionePrincipale() == null ? "nessuna" : riga.musicista().getSezionePrincipale().getNome()));
        return spostato;
    }
}
