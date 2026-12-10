package it.attocchi.views.banda;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.badge.BadgeVariant;
import com.vaadin.flow.component.contextmenu.ContextMenu;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import it.attocchi.entity.Evento;
import it.attocchi.entity.EventoData;
import it.attocchi.service.AdesioneService.Conteggio;
import it.attocchi.service.AdesioneService.Prospetto;
import it.attocchi.service.AdesioneService.RiepilogoSezione;
import it.attocchi.service.AdesioneService.RigaMusicista;
import it.attocchi.views.Schede;
import it.attocchi.views.Stili;

import java.io.Serializable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Risposte all'evento su smartphone, al posto della tabella a gruppi: un titolo per sezione (nome, presenti sul totale,
 * badge del minimo) e sotto una riga compatta per musicista (numero di registro, nome, nota, badge "Spostato", risposta
 * da toccare a destra). Con più date si sceglie la data dalle schede in alto. Il tocco sul nome apre un menu con
 * "Correggi" e "Link personale".
 */
public class RisposteCompatte extends Div {

    /** Cosa fa la pagina dell'evento: risposta da toccare, permessi e azioni sul musicista. */
    public interface Azioni extends Serializable {
        Component risposta(RigaMusicista riga, EventoData data);

        boolean puoCorreggere(RigaMusicista riga);

        void correggi(RigaMusicista riga);

        boolean haLinkPersonale(RigaMusicista riga);

        void linkPersonale(RigaMusicista riga);
    }

    private final Azioni azioni;
    private final Div elenco = new Div();
    private final Map<Long, ContextMenu> menu = new HashMap<>();
    /** Conteggio e badge del minimo nel titolo di ogni sezione, aggiornati dopo un tocco senza ridisegnare. */
    private final Map<Long, Titolo> titoli = new HashMap<>();
    /** Risposta mostrata per ogni musicista (data scelta), per aggiornarla senza ridisegnare la riga. */
    private final Map<Long, Component> risposte = new HashMap<>();
    /** Musicisti nell'ordine disegnato, per capire se dopo un tocco basta aggiornare. */
    private List<Long> disegnati = List.of();

    /** {@code presenti} è il numero in risalto, {@code resto} "/6 presenti · 1 incerto". */
    private record Titolo(Span presenti, Span resto, Div minimo) {
    }
    private EventoData data;
    private Prospetto prospetto;

    public RisposteCompatte(Evento evento, Azioni azioni) {
        this.azioni = azioni;
        addClassNames("flex flex-col w-full");
        data = evento.getDate().getFirst();
        if (evento.getDate().size() > 1) {
            Schede<EventoData> date = new Schede<>("Data dell'evento", evento.getDate(), BandaUI::dataBreve, BandaUI::data);
            date.addValueChangeListener(e -> {
                data = e.getValue();
                disegna();
            });
            add(date);
        }
        elenco.addClassNames("flex flex-col w-full");
        add(elenco);
    }

    /** Mostra le risposte del prospetto, per la data scelta (ridisegna l'elenco). */
    public void mostra(Prospetto prospetto) {
        this.prospetto = prospetto;
        disegna();
    }

    /**
     * Dopo un tocco su una risposta: cambia solo conteggi e minimo nei titoli delle sezioni e i badge delle risposte
     * cambiate altrove (es. nella tabella o da un altro utente). Le righe restano quelle (il badge toccato si è già
     * aggiornato), così la pagina non si sposta; si ridisegna solo se cambiano sezioni o musicisti.
     */
    public void aggiorna(Prospetto prospetto) {
        this.prospetto = prospetto;
        if (!prospetto.sezioni().stream().allMatch(r -> titoli.containsKey(r.sezione().getId()))
            || prospetto.sezioni().size() != titoli.size() || !ordine(prospetto).equals(disegnati)) {
            disegna();
            return;
        }
        prospetto.sezioni().forEach(r -> scriviConteggio(r, titoli.get(r.sezione().getId())));
        for (RigaMusicista riga : prospetto.righe()) {
            if (risposte.get(riga.musicista().getId()) instanceof RispostaTocco tocco
                && tocco.getRisposta() != riga.risposta(data)) {
                tocco.imposta(riga.risposta(data));
            }
        }
    }

    /** I musicisti nell'ordine in cui {@link #disegna} li mostra (per sezione, poi senza sezione). */
    private static List<Long> ordine(Prospetto prospetto) {
        List<Long> ordine = new java.util.ArrayList<>();
        for (RiepilogoSezione riepilogo : prospetto.sezioni()) {
            prospetto.righe().stream().filter(r -> riepilogo.sezione().equals(r.sezione()))
                .forEach(r -> ordine.add(r.musicista().getId()));
        }
        prospetto.righe().stream().filter(r -> r.sezione() == null).forEach(r -> ordine.add(r.musicista().getId()));
        return ordine;
    }

    /** Menu del musicista (Correggi, Link personale), {@code null} se non lo si può correggere; usato nei test. */
    public ContextMenu menu(Long musicistaId) {
        return menu.get(musicistaId);
    }

    private void disegna() {
        elenco.removeAll();
        menu.clear();
        titoli.clear();
        risposte.clear();
        if (prospetto == null) {
            disegnati = List.of();
            return;
        }
        disegnati = ordine(prospetto);
        for (RiepilogoSezione riepilogo : prospetto.sezioni()) {
            List<RigaMusicista> righe = prospetto.righe().stream()
                .filter(r -> riepilogo.sezione().equals(r.sezione())).toList();
            elenco.add(titolo(riepilogo.sezione().getNome(), riepilogo));
            righe.forEach(r -> elenco.add(riga(r)));
        }
        List<RigaMusicista> senza = prospetto.righe().stream().filter(r -> r.sezione() == null).toList();
        if (!senza.isEmpty()) {
            elenco.add(titolo("Senza sezione", null));
            senza.forEach(r -> elenco.add(riga(r)));
        }
        if (elenco.getComponentCount() == 0) {
            Span vuoto = new Span("Nessuna sezione");
            vuoto.addClassNames(Stili.TESTO_SECONDARIO);
            elenco.add(vuoto);
        }
    }

    /** "CLARINETTI  <b>4</b>/6 presenti · 1 incerto" con il badge del minimo (il numero dei presenti in risalto). */
    private Component titolo(String nome, RiepilogoSezione riepilogo) {
        Span sezione = new Span(nome);
        sezione.addClassNames("uppercase tracking-wide text-(length:--aura-font-size-s) font-(--aura-font-weight-semibold)");
        Div titolo = new Div(sezione);
        titolo.addClassNames("flex flex-wrap items-center gap-x-2 gap-y-1 pt-5 pb-1"
            + " border-b-2 border-(--vaadin-border-color)");
        if (riepilogo != null) {
            // Il numero dei presenti grande come il nome della sezione, il resto secondario
            Span presenti = new Span();
            presenti.addClassNames("text-(length:--aura-font-size-s) font-(--aura-font-weight-semibold) tabular-nums");
            Span resto = new Span();
            resto.addClassNames(Stili.TESTO_SECONDARIO, "text-(length:--aura-font-size-s)");
            Span conteggio = new Span(presenti, resto);
            Div minimo = new Div();
            minimo.addClassNames("ms-auto");
            Titolo parti = new Titolo(presenti, resto, minimo);
            scriviConteggio(riepilogo, parti);
            titoli.put(riepilogo.sezione().getId(), parti);
            titolo.add(conteggio, minimo);
        }
        return titolo;
    }

    private void scriviConteggio(RiepilogoSezione riepilogo, Titolo titolo) {
        Conteggio c = riepilogo.conteggio(data);
        int totale = c.presenti() + c.incerti() + c.assenti() + c.senzaRisposta();
        titolo.presenti().setText(String.valueOf(c.presenti()));
        titolo.resto().setText("/" + totale + " presenti"
            + (c.incerti() > 0 ? " · " + c.incerti() + (c.incerti() == 1 ? " incerto" : " incerti") : ""));
        boolean sotto = riepilogo.sottoMinimo(data);
        Badge minimo = sotto ? new Badge("Min " + riepilogo.minimo(), VaadinIcon.WARNING.create())
            : new Badge("Min " + riepilogo.minimo(), VaadinIcon.CHECK.create());
        minimo.addThemeVariants(sotto ? BadgeVariant.ERROR : BadgeVariant.SUCCESS);
        minimo.getElement().setAttribute("title", sotto ? "Sotto il minimo di " + riepilogo.minimo()
            : "Minimo di " + riepilogo.minimo() + " raggiunto");
        titolo.minimo().removeAll();
        titolo.minimo().add(minimo);
    }

    /** Numero, nome e nota a sinistra (tocco = menu), risposta a destra. */
    private Component riga(RigaMusicista riga) {
        Integer numero = riga.musicista().getNumeroRegistro();
        Span n = new Span(numero == null ? "" : numero.toString());
        n.addClassNames(Stili.TESTO_SECONDARIO, "w-7 flex-none text-end tabular-nums");
        String nomeCompleto = (riga.musicista().getUser().getCognome() + " " + riga.musicista().getUser().getNome()).strip();
        Span nome = new Span(nomeCompleto);
        nome.addClassNames("truncate");
        Div prima = new Div(nome);
        prima.addClassNames("flex items-center gap-2 min-w-0");
        if (riga.sezione() != null && !riga.sezione().equals(riga.musicista().getSezionePrincipale())) {
            Badge spostato = new Badge("Spostato", VaadinIcon.EXCHANGE.create());
            spostato.addClassNames("flex-none");
            prima.add(spostato);
        }
        Div testo = new Div(prima);
        testo.addClassNames("flex flex-col min-w-0");
        if (riga.nota() != null && !riga.nota().isBlank()) {
            Span nota = new Span(riga.nota());
            nota.addClassNames(Stili.TESTO_SECONDARIO, "text-(length:--aura-font-size-s) truncate");
            testo.add(nota);
        }
        Div area = new Div(n, testo);
        area.addClassNames("flex items-center gap-3 grow min-w-0");
        if (azioni.puoCorreggere(riga)) {
            area.addClassNames("cursor-pointer select-none");
            area.getElement().setAttribute("role", "button");
            area.getElement().setAttribute("tabindex", "0");
            area.getElement().setAttribute("aria-label", nomeCompleto + ": correggi o link personale");
            ContextMenu scelte = new ContextMenu(area);
            scelte.setOpenOnClick(true);
            scelte.addItem("Correggi", e -> azioni.correggi(riga));
            if (azioni.haLinkPersonale(riga)) {
                scelte.addItem("Link personale", e -> azioni.linkPersonale(riga));
            }
            menu.put(riga.musicista().getId(), scelte);
        }
        Component risposta = azioni.risposta(riga, data);
        risposte.put(riga.musicista().getId(), risposta);
        risposta.getElement().getClassList().add("flex-none");
        Div div = new Div(area, risposta);
        div.addClassNames("flex items-center gap-2 py-1 min-h-11 border-b border-(--vaadin-border-color-secondary)");
        return div;
    }
}
