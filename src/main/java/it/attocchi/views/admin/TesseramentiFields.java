package it.attocchi.views.admin;

import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import it.attocchi.entity.MezzoPagamentoQuota;
import it.attocchi.entity.Tesseramento;
import it.attocchi.service.QuotaAssociativaService;
import it.attocchi.views.Formati;
import it.attocchi.views.SegmentedControl;
import it.attocchi.views.Stili;
import it.attocchi.views.ViewSupport;

import java.time.LocalDate;
import java.time.Year;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.IntStream;

/**
 * Tesseramento dell'associato anno per anno: una riga per anno con "Tesserato", "Quota versata" (con l'importo
 * dell'anno), la data e il mezzo del versamento (Bonifico / Contanti / PayPal, facoltativi), e sotto la "Donazione"
 * (importo libero, con data e mezzo facoltativi, anche senza la quota). Segnare la quota versata o una donazione segna
 * anche il tesseramento; togliere il tesseramento toglie quota e donazione. L'anno corrente c'è sempre; gli altri si
 * aggiungono con "Aggiungi un anno".
 */
public class TesseramentiFields extends VerticalLayout {

    /** Anni proposti in "Aggiungi un anno": fino a tanti anni fa. */
    private static final int ANNI_INDIETRO = 15;

    private final QuotaAssociativaService quote;
    private final int annoCorrente = Year.now().getValue();
    /** Dal più recente. */
    private final Map<Integer, Riga> righe = new TreeMap<>(Comparator.reverseOrder());
    private final Div elenco = new Div();
    private final ComboBox<Integer> aggiungi = new ComboBox<>("Aggiungi un anno");
    private Map<Integer, Tesseramento> letti = Map.of();
    private boolean solaLettura;

    private record Riga(Checkbox tesserato, Checkbox versata, DatePicker data, SegmentedControl<MezzoPagamentoQuota> mezzo,
                        BigDecimalField donazione, DatePicker dataDonazione,
                        SegmentedControl<MezzoPagamentoQuota> mezzoDonazione) {

        boolean conDonazione() {
            return donazione.getValue() != null && donazione.getValue().signum() > 0;
        }
    }

    public TesseramentiFields(QuotaAssociativaService quote) {
        this.quote = quote;
        addClassNames("p-0");
        elenco.addClassNames("flex flex-col gap-2 w-full");
        aggiungi.setItemLabelGenerator(String::valueOf);
        aggiungi.addValueChangeListener(e -> {
            if (e.getValue() != null) {
                aggiungiRiga(e.getValue(), null);
                disegna();
                aggiungi.clear();
            }
        });
        add(elenco, aggiungi);
    }

    /** Mostra i tesseramenti del musicista (più l'anno corrente, vuoto se non c'è). */
    public void leggi(Map<Integer, Tesseramento> tesseramenti) {
        letti = copia(tesseramenti);
        righe.clear();
        tesseramenti.forEach(this::aggiungiRiga);
        if (!righe.containsKey(annoCorrente)) {
            aggiungiRiga(annoCorrente, null);
        }
        disegna();
    }

    /** Gli anni con il tesseramento, con quota e data. */
    public Map<Integer, Tesseramento> getValore() {
        Map<Integer, Tesseramento> valore = new HashMap<>();
        righe.forEach((anno, riga) -> {
            if (riga.tesserato().getValue()) {
                boolean versata = riga.versata().getValue();
                Tesseramento tesseramento = new Tesseramento(versata, versata ? riga.data().getValue() : null,
                    versata ? riga.mezzo().getValue() : null);
                // Anche un importo non valido (zero, negativo) arriva al servizio, che lo rifiuta
                tesseramento.setImportoDonazione(riga.donazione().getValue());
                if (riga.conDonazione()) {
                    tesseramento.setDataDonazione(riga.dataDonazione().getValue());
                    tesseramento.setMezzoDonazione(riga.mezzoDonazione().getValue());
                }
                valore.put(anno, tesseramento);
            }
        });
        return valore;
    }

    public boolean hasChanges() {
        return !getValore().equals(letti);
    }

    public void setSolaLettura(boolean solaLettura) {
        this.solaLettura = solaLettura;
        aggiungi.setVisible(!solaLettura);
        righe.values().forEach(riga -> {
            riga.tesserato().setReadOnly(solaLettura);
            riga.versata().setReadOnly(solaLettura);
            riga.data().setReadOnly(solaLettura);
            impostaMezzo(riga.mezzo(), riga.versata().getValue());
            riga.donazione().setReadOnly(solaLettura);
            riga.dataDonazione().setReadOnly(solaLettura);
            impostaMezzo(riga.mezzoDonazione(), riga.conDonazione());
        });
    }

    private void aggiungiRiga(int anno, Tesseramento tesseramento) {
        Checkbox tesserato = new Checkbox("Tesserato", tesseramento != null);
        Checkbox versata = new Checkbox("Quota versata", tesseramento != null && tesseramento.isQuotaVersata());
        DatePicker data = ViewSupport.datePicker("Data del versamento");
        data.setValue(tesseramento != null ? tesseramento.getDataVersamento() : null);
        data.setEnabled(versata.getValue());
        SegmentedControl<MezzoPagamentoQuota> mezzo = new SegmentedControl<>("Mezzo di pagamento " + anno,
            List.of(MezzoPagamentoQuota.values()), MezzoPagamentoQuota::getDescrizione,
            MezzoPagamentoQuota::getDescrizione, null);
        mezzo.setValue(tesseramento != null ? tesseramento.getMezzo() : null);
        mezzo.addClassNames("w-72");
        data.setAriaLabel("Data del versamento " + anno);
        tesserato.setAriaLabel("Tesserato " + anno);
        versata.setAriaLabel("Quota versata " + anno);
        versata.addValueChangeListener(e -> {
            data.setEnabled(e.getValue());
            impostaMezzo(mezzo, e.getValue());
            if (!e.getValue()) {
                mezzo.clear();
            }
            if (e.getValue()) {
                tesserato.setValue(true);
                if (e.isFromClient() && data.isEmpty()) {
                    data.setValue(LocalDate.now());
                }
            } else {
                data.clear();
            }
        });
        BigDecimalField donazione = new BigDecimalField("Donazione");
        donazione.setPrefixComponent(new Span("€"));
        donazione.setAriaLabel("Donazione " + anno);
        donazione.setHelperText("Facoltativa, anche senza la quota");
        donazione.setValue(tesseramento != null ? tesseramento.getImportoDonazione() : null);
        donazione.addClassNames("w-40");
        DatePicker dataDonazione = ViewSupport.datePicker("Data della donazione");
        dataDonazione.setAriaLabel("Data della donazione " + anno);
        dataDonazione.setValue(tesseramento != null ? tesseramento.getDataDonazione() : null);
        SegmentedControl<MezzoPagamentoQuota> mezzoDonazione = new SegmentedControl<>("Mezzo della donazione " + anno,
            List.of(MezzoPagamentoQuota.values()), MezzoPagamentoQuota::getDescrizione,
            MezzoPagamentoQuota::getDescrizione, null);
        mezzoDonazione.setValue(tesseramento != null ? tesseramento.getMezzoDonazione() : null);
        mezzoDonazione.addClassNames("w-72");
        Riga riga = new Riga(tesserato, versata, data, mezzo, donazione, dataDonazione, mezzoDonazione);
        dataDonazione.setEnabled(riga.conDonazione());
        donazione.addValueChangeListener(e -> {
            boolean con = riga.conDonazione();
            dataDonazione.setEnabled(con);
            impostaMezzo(mezzoDonazione, con);
            if (con) {
                tesserato.setValue(true);
                if (e.isFromClient() && dataDonazione.isEmpty()) {
                    dataDonazione.setValue(LocalDate.now());
                }
            } else {
                dataDonazione.clear();
                mezzoDonazione.clear();
            }
        });
        tesserato.addValueChangeListener(e -> {
            if (!e.getValue()) {
                versata.setValue(false);
                donazione.clear();
            }
        });
        tesserato.setReadOnly(solaLettura);
        versata.setReadOnly(solaLettura);
        data.setReadOnly(solaLettura);
        donazione.setReadOnly(solaLettura);
        dataDonazione.setReadOnly(solaLettura);
        impostaMezzo(mezzo, versata.getValue());
        impostaMezzo(mezzoDonazione, riga.conDonazione());
        righe.put(anno, riga);
    }

    /**
     * Il mezzo si sceglie solo con la quota versata (o la donazione) e fuori dalla sola lettura (il pulsante scelto
     * resta visibile).
     */
    private void impostaMezzo(SegmentedControl<MezzoPagamentoQuota> mezzo, boolean versata) {
        mezzo.setReadOnly(solaLettura);
        mezzo.setEnabled(versata && !solaLettura);
    }

    private void disegna() {
        elenco.removeAll();
        righe.forEach((anno, riga) -> {
            Span titolo = new Span(String.valueOf(anno));
            titolo.addClassNames("font-(--aura-font-weight-semibold) w-14");
            Span importo = new Span(quote.importo(anno).map(i -> "Quota " + Formati.euro(i)).orElse("Quota non impostata"));
            importo.addClassNames(Stili.TESTO_SECONDARIO, "w-32");
            HorizontalLayout caselle = new HorizontalLayout(riga.tesserato(), riga.versata());
            caselle.addClassNames("items-center p-0");
            HorizontalLayout linea = new HorizontalLayout(titolo, importo, caselle, riga.data(), riga.mezzo());
            linea.addClassNames("flex-wrap items-baseline p-0 w-full");
            // Donazione sotto, allineata dopo l'anno e la quota
            Span rientro = new Span();
            rientro.addClassNames("hidden sm:block w-48");
            HorizontalLayout donazione = new HorizontalLayout(rientro, riga.donazione(), riga.dataDonazione(),
                riga.mezzoDonazione());
            donazione.addClassNames("flex-wrap items-baseline p-0 w-full");
            elenco.add(linea, donazione);
        });
        aggiungi.setItems(IntStream.rangeClosed(annoCorrente - ANNI_INDIETRO, annoCorrente + 1)
            .filter(a -> !righe.containsKey(a)).boxed().sorted(Comparator.reverseOrder()).toList());
    }

    private static Map<Integer, Tesseramento> copia(Map<Integer, Tesseramento> tesseramenti) {
        Map<Integer, Tesseramento> copia = new HashMap<>();
        tesseramenti.forEach((anno, t) -> {
            Tesseramento c = new Tesseramento(t.isQuotaVersata(), t.getDataVersamento(), t.getMezzo());
            c.setImportoDonazione(t.getImportoDonazione());
            c.setDataDonazione(t.getDataDonazione());
            c.setMezzoDonazione(t.getMezzoDonazione());
            copia.put(anno, c);
        });
        return copia;
    }
}
