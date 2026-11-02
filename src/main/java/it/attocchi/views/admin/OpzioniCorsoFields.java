package it.attocchi.views.admin;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextField;
import it.attocchi.entity.OpzioneCorso;
import it.attocchi.entity.TipoOpzione;
import it.attocchi.views.Stili;
import it.attocchi.views.ViewSupport;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Sezione "Opzioni aggiuntive" o "Varianti di prezzo" dei dati del corso (una per {@link TipoOpzione}): una riga per
 * opzione (descrizione, importo e importo con la pre-iscrizione, facoltativo; anche negativi) e "Aggiungi". Le opzioni
 * si salvano con il corso ({@code CorsoService.salva(corso, opzioni)}); togliere un'opzione già salvata è solo per
 * l'admin (il servizio rifiuta quelle attive per qualche iscritto).
 */
class OpzioniCorsoFields extends Div {

    /** Una riga: l'opzione salvata ({@code null} se nuova) con i suoi campi. */
    private record Riga(OpzioneCorso opzione, TextField descrizione, BigDecimalField importo,
                        BigDecimalField importoPreiscrizione, Div contenitore) {
    }

    private final List<Riga> righe = new ArrayList<>();
    private final Div elenco = new Div();
    private final TipoOpzione tipo;
    private final boolean puoEliminare;
    /** Righe aggiunte o tolte, o valori cambiati, dopo la costruzione. */
    private boolean modificato;

    /**
     * @param opzioni      opzioni del corso (si mostrano solo quelle del tipo)
     * @param puoEliminare {@code true} per l'admin, che può togliere anche le opzioni già salvate
     */
    OpzioniCorsoFields(TipoOpzione tipo, List<OpzioneCorso> opzioni, boolean puoEliminare) {
        this.tipo = tipo;
        this.puoEliminare = puoEliminare;
        Span titolo = new Span(tipo.getPlurale());
        titolo.addClassNames(Stili.TITOLO_SEZIONE);
        Span aiuto = new Span(tipo == TipoOpzione.VARIANTE
            ? "Prezzi diversi per alcuni iscritti (es. lo strumento scelto): la differenza, di solito negativa, si "
                + "somma alla quota di chi ha la variante (al massimo una), scelta in Iscritti o in Quota e pagamenti."
            : "Importi una tantum (es. kit) che si sommano alla quota di chi li attiva in Iscritti.");
        aiuto.addClassNames(Stili.TESTO_SECONDARIO);
        elenco.addClassNames("flex flex-col gap-1");
        Button aggiungi = new Button(tipo == TipoOpzione.VARIANTE ? "Aggiungi variante" : "Aggiungi opzione",
            VaadinIcon.PLUS.create(), e -> aggiungi(null).descrizione().focus());
        aggiungi.addClassNames("self-start");
        opzioni.stream().filter(o -> o.getTipo() == tipo).forEach(this::aggiungi);
        modificato = false;
        add(titolo, aiuto, elenco, aggiungi);
        addClassNames("flex flex-col gap-1 w-full");
    }

    private Riga aggiungi(OpzioneCorso opzione) {
        TextField descrizione = new TextField("Descrizione");
        descrizione.setMaxLength(OpzioneCorso.LUNGHEZZA_DESCRIZIONE);
        descrizione.setPlaceholder(tipo == TipoOpzione.VARIANTE ? "Es. Chitarra" : "Es. Kit strumentario");
        descrizione.addClassNames("grow");
        BigDecimalField importo = new BigDecimalField(tipo == TipoOpzione.VARIANTE ? "Differenza" : "Importo");
        importo.setLocale(Locale.ITALY);
        importo.setPrefixComponent(new Span("€"));
        importo.setHelperText("Con la quota piena");
        importo.addClassNames("w-36");
        BigDecimalField importoPreiscrizione = new BigDecimalField("Con pre-iscrizione");
        importoPreiscrizione.setLocale(Locale.ITALY);
        importoPreiscrizione.setPrefixComponent(new Span("€"));
        importoPreiscrizione.setClearButtonVisible(true);
        importoPreiscrizione.setHelperText("Vuoto = uguale");
        importoPreiscrizione.addClassNames("w-36");
        if (opzione != null) {
            descrizione.setValue(opzione.getDescrizione());
            importo.setValue(opzione.getImporto());
            importoPreiscrizione.setValue(opzione.getImportoPreiscrizione());
        }
        descrizione.addValueChangeListener(e -> modificato = true);
        importo.addValueChangeListener(e -> modificato = true);
        importoPreiscrizione.addValueChangeListener(e -> modificato = true);
        Div contenitore = new Div(descrizione, importo, importoPreiscrizione);
        contenitore.addClassNames("flex flex-wrap items-baseline gap-2");
        Riga riga = new Riga(opzione, descrizione, importo, importoPreiscrizione, contenitore);
        // Le nuove si tolgono sempre; quelle salvate solo l'admin
        if (opzione == null || puoEliminare) {
            String nome = opzione != null ? opzione.getDescrizione()
                : tipo == TipoOpzione.VARIANTE ? "nuova variante" : "nuova opzione";
            Button togli = ViewSupport.iconButton(VaadinIcon.TRASH, "Togli " + nome, e -> {
                righe.remove(riga);
                elenco.remove(contenitore);
                modificato = true;
            });
            togli.addThemeVariants(ButtonVariant.ERROR);
            contenitore.add(togli);
        }
        righe.add(riga);
        elenco.add(contenitore);
        modificato = true;
        return riga;
    }

    /** Modifiche non ancora salvate: opzioni aggiunte, tolte o cambiate. */
    boolean hasChanges() {
        return modificato;
    }

    /** Controlla descrizione e importi (diversi da zero, anche negativi) di ogni riga, mostrando gli errori sui campi. */
    boolean valida() {
        boolean valida = true;
        for (Riga riga : righe) {
            boolean senzaDescrizione = riga.descrizione().getValue().isBlank();
            riga.descrizione().setInvalid(senzaDescrizione);
            riga.descrizione().setErrorMessage(senzaDescrizione ? "Inserisci la descrizione" : null);
            boolean senzaImporto = riga.importo().getValue() == null || riga.importo().getValue().signum() == 0;
            riga.importo().setInvalid(senzaImporto);
            riga.importo().setErrorMessage(senzaImporto ? "Diverso da zero" : null);
            boolean preiscrizioneZero = riga.importoPreiscrizione().getValue() != null
                && riga.importoPreiscrizione().getValue().signum() == 0;
            riga.importoPreiscrizione().setInvalid(preiscrizioneZero);
            riga.importoPreiscrizione().setErrorMessage(preiscrizioneZero ? "Diverso da zero, o vuoto" : null);
            valida &= !senzaDescrizione && !senzaImporto && !preiscrizioneZero;
        }
        return valida;
    }

    /** Opzioni da salvare: quelle salvate con i nuovi valori e le nuove (senza id). */
    List<OpzioneCorso> getOpzioni() {
        List<OpzioneCorso> opzioni = new ArrayList<>();
        for (Riga riga : righe) {
            OpzioneCorso opzione = riga.opzione() != null ? riga.opzione() : new OpzioneCorso();
            opzione.setTipo(tipo);
            opzione.setDescrizione(riga.descrizione().getValue());
            opzione.setImporto(riga.importo().getValue());
            opzione.setImportoPreiscrizione(riga.importoPreiscrizione().getValue());
            opzioni.add(opzione);
        }
        return opzioni;
    }
}
