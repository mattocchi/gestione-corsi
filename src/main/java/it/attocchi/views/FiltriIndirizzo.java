package it.attocchi.views;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasValue;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.dataview.GridListDataView;
import com.vaadin.flow.function.SerializableFunction;
import com.vaadin.flow.function.SerializablePredicate;
import com.vaadin.flow.function.SerializableRunnable;
import com.vaadin.flow.function.SerializableSupplier;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.router.Location;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.RouteConfiguration;
import com.vaadin.flow.server.VaadinSession;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Filtri di un elenco tenuti nell'indirizzo della vista, così il refresh e i link li mantengono e le pagine aperte
 * dall'elenco ci tornano con gli stessi filtri.
 * <ul>
 *   <li>ogni filtro ha un parametro; il valore che il campo ha quando lo si registra è il default e non compare
 *   nell'indirizzo; un campo svuotato quando il default non è vuoto diventa {@value #TUTTI};</li>
 *   <li>{@link #leggi(QueryParameters)} (nel {@code beforeEnter} della vista) imposta i campi dall'indirizzo, i
 *   parametri mancanti o sconosciuti riportano il default;</li>
 *   <li>a ogni cambio fatto dall'utente l'indirizzo è riscritto con {@code History.replaceState} (nessuna voce nella
 *   cronologia) e i filtri sono ricordati nella sessione, per {@link #ritorno(Class, Object)};</li>
 *   <li>{@value #PARAMETRO_ULTIMA} indica la riga da ritrovare tornando da una pagina ({@link #evidenzia}).</li>
 * </ul>
 * Registrare i filtri prima degli altri listener dei campi: {@link #alCambio} gira prima che l'elenco si aggiorni.
 */
public class FiltriIndirizzo implements Serializable {

    /** Parametro {@value}: riga da ritrovare (scorrendo l'elenco e selezionandola) tornando da una pagina. */
    public static final String PARAMETRO_ULTIMA = "ultima";
    /** Valore di un filtro svuotato quando il suo default non è vuoto (es. tutti gli anni scolastici). */
    public static final String TUTTI = "tutti";
    private static final String SESSIONE = FiltriIndirizzo.class.getName() + ".";

    /** Un filtro legato a un parametro dell'indirizzo. */
    private interface Filtro extends Serializable {

        String nome();

        /** Valore da scrivere nell'indirizzo; vuoto se il filtro è al suo default. */
        Optional<String> parametro();

        /** Imposta il filtro dal parametro ({@code empty} = default). */
        void imposta(Optional<String> parametro);
    }

    /** Filtro su un campo: il default è dato da {@code predefinito} (di solito il valore iniziale del campo). */
    private record FiltroCampo<T>(String nome, HasValue<?, T> campo, SerializableFunction<T, String> scrivi,
                                  SerializableFunction<String, Optional<T>> leggi,
                                  SerializableSupplier<T> predefinito) implements Filtro {

        @Override
        public Optional<String> parametro() {
            T valore = campo.getValue();
            if (Objects.equals(valore, predefinito.get())) {
                return Optional.empty();
            }
            return Optional.of(valore == null || Objects.equals(valore, campo.getEmptyValue()) ? TUTTI : scrivi.apply(valore));
        }

        @Override
        public void imposta(Optional<String> parametro) {
            T valore;
            T predefinitoOra = predefinito.get();
            // Un valore vero vince su TUTTI (es. la scheda "Tutti" di un enum TUTTI)
            Optional<T> letto = parametro.flatMap(leggi);
            if (parametro.isEmpty()) {
                valore = predefinitoOra;
            } else if (letto.isPresent()) {
                valore = letto.get();
            } else if (TUTTI.equals(parametro.get()) && !Objects.equals(predefinitoOra, campo.getEmptyValue())) {
                valore = campo.getEmptyValue();
            } else {
                valore = predefinitoOra;
            }
            if (!Objects.equals(valore, campo.getValue())) {
                if (valore == null) {
                    campo.clear();
                } else {
                    campo.setValue(valore);
                }
            }
        }

        FiltroCampo<T> conPredefinito(SerializableSupplier<T> nuovo) {
            return new FiltroCampo<>(nome, campo, scrivi, leggi, nuovo);
        }
    }

    /** Scheda aperta di un {@link TabSheet}, con una chiave per scheda; la prima è il default. */
    private record FiltroSchede(String nome, TabSheet schede, List<String> chiavi) implements Filtro {

        @Override
        public Optional<String> parametro() {
            int indice = schede.getSelectedIndex();
            return indice > 0 && indice < chiavi.size() ? Optional.of(chiavi.get(indice)) : Optional.empty();
        }

        @Override
        public void imposta(Optional<String> parametro) {
            int indice = parametro.map(chiavi::indexOf).filter(i -> i >= 0).orElse(0);
            if (schede.getSelectedIndex() != indice) {
                schede.setSelectedIndex(indice);
            }
        }
    }

    private final Class<? extends Component> vista;
    private final List<Filtro> filtri = new ArrayList<>();
    private boolean leggendo;
    private SerializableRunnable alCambio = () -> { };

    /** Filtri dell'elenco mostrato dalla vista (la classe con {@code @Route}) indicata. */
    public FiltriIndirizzo(Class<? extends Component> vista) {
        this.vista = vista;
    }

    /** Filtro generico: {@code scrivi} dà il testo del parametro, {@code leggi} il valore (vuoto se sconosciuto). */
    public <T> FiltriIndirizzo aggiungi(String nome, HasValue<?, T> campo, SerializableFunction<T, String> scrivi,
                                        SerializableFunction<String, Optional<T>> leggi) {
        T iniziale = campo.getValue();
        filtri.add(new FiltroCampo<>(nome, campo, scrivi, leggi, () -> iniziale));
        campo.addValueChangeListener(e -> cambiato());
        return this;
    }

    /**
     * Default calcolato per l'ultimo filtro aggiunto, al posto del valore iniziale del campo (es. l'anno che dipende
     * dal tipo di documento scelto).
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public FiltriIndirizzo predefinito(SerializableSupplier<?> predefinito) {
        int ultimo = filtri.size() - 1;
        if (!(filtri.get(ultimo) instanceof FiltroCampo filtro)) {
            throw new IllegalStateException("Il default calcolato vale solo per i filtri su un campo");
        }
        filtri.set(ultimo, filtro.conPredefinito((SerializableSupplier) predefinito));
        return this;
    }

    /** Scheda aperta di un {@link TabSheet}: una chiave per scheda, nell'ordine; la prima non compare. */
    public FiltriIndirizzo schede(String nome, TabSheet schede, String... chiavi) {
        filtri.add(new FiltroSchede(nome, schede, List.of(chiavi)));
        schede.addSelectedChangeListener(e -> cambiato());
        return this;
    }

    /** Enum come testo minuscolo con i trattini ({@code DA_PAGARE} → {@code da-pagare}). */
    public <E extends Enum<E>> FiltriIndirizzo enumerato(String nome, HasValue<?, E> campo, Class<E> tipo) {
        return aggiungi(nome, campo, e -> e.name().toLowerCase(Locale.ROOT).replace('_', '-'),
            testo -> Arrays.stream(tipo.getEnumConstants())
                .filter(e -> e.name().equalsIgnoreCase(testo.replace('-', '_'))).findFirst());
    }

    /** Testo libero (es. il campo Cerca). */
    public FiltriIndirizzo testo(String nome, HasValue<?, String> campo) {
        return aggiungi(nome, campo, t -> t, Optional::of);
    }

    /** Casella: {@code si} quando spuntata. */
    public FiltriIndirizzo casella(String nome, HasValue<?, Boolean> campo) {
        return aggiungi(nome, campo, b -> b ? "si" : "no", t -> Optional.of("si".equals(t)));
    }

    /** Valore scelto tra le voci di un ComboBox, scritto con la sua chiave (es. l'id); voci sconosciute ignorate. */
    public <T> FiltriIndirizzo voce(String nome, ComboBox<T> campo, SerializableFunction<T, String> chiave) {
        return aggiungi(nome, campo, chiave,
            testo -> campo.getListDataView().getItems().filter(v -> v != null && testo.equals(chiave.apply(v))).findFirst());
    }

    /** Azione al cambio di un filtro fatto dall'utente (non dall'indirizzo), prima degli altri listener. */
    public FiltriIndirizzo alCambio(SerializableRunnable azione) {
        this.alCambio = azione;
        return this;
    }

    /** Imposta i filtri dall'indirizzo (nel {@code beforeEnter}) e li ricorda nella sessione. */
    public void leggi(QueryParameters parametri) {
        leggendo = true;
        try {
            filtri.forEach(f -> f.imposta(parametri.getSingleParameter(f.nome())));
        } finally {
            leggendo = false;
        }
        ricorda(parametri());
    }

    /**
     * {@link #leggi(QueryParameters)} e poi, con {@value #PARAMETRO_ULTIMA}, porta in vista la riga la cui
     * {@code chiave} (es. l'id) è quella indicata ({@link #evidenzia}).
     */
    public <T> void leggi(QueryParameters parametri, Grid<T> grid, SerializableFunction<T, ?> chiave, boolean seleziona) {
        leggi(parametri);
        ultima(parametri).ifPresent(u -> evidenzia(grid, grid.getListDataView(),
            riga -> u.equals(String.valueOf(chiave.apply(riga))), seleziona));
    }

    /** Parametri dei filtri attuali (quelli al default non compaiono). */
    public QueryParameters parametri() {
        Map<String, List<String>> parametri = new LinkedHashMap<>();
        for (Filtro filtro : filtri) {
            filtro.parametro().ifPresent(valore -> parametri.put(filtro.nome(), List.of(valore)));
        }
        return new QueryParameters(parametri);
    }

    private void cambiato() {
        if (leggendo) {
            return;
        }
        alCambio.run();
        QueryParameters parametri = parametri();
        ricorda(parametri);
        String percorso = RouteConfiguration.forApplicationScope().getUrl(vista);
        UI ui = UI.getCurrent();
        if (ui != null) {
            ui.getPage().getHistory().replaceState(null, new Location(percorso, parametri));
        }
    }

    private void ricorda(QueryParameters parametri) {
        if (VaadinSession.getCurrent() != null) {
            VaadinSession.getCurrent().setAttribute(SESSIONE + vista.getName(), parametri.getQueryString());
        }
    }

    /**
     * Parametri per tornare all'elenco della vista con gli ultimi filtri usati nella sessione e, se non {@code null},
     * la riga da ritrovare ({@value #PARAMETRO_ULTIMA}).
     */
    public static QueryParameters ritorno(Class<? extends Component> vista, Object ultima) {
        Object ricordati = VaadinSession.getCurrent() != null
            ? VaadinSession.getCurrent().getAttribute(SESSIONE + vista.getName()) : null;
        Map<String, List<String>> parametri = new LinkedHashMap<>(
            ricordati instanceof String testo && !testo.isEmpty() ? QueryParameters.fromString(testo).getParameters() : Map.of());
        if (ultima != null) {
            parametri.put(PARAMETRO_ULTIMA, List.of(ultima.toString()));
        }
        return new QueryParameters(parametri);
    }

    /** Torna all'elenco della vista con gli ultimi filtri e la riga da ritrovare. */
    public static void torna(Class<? extends Component> vista, Object ultima) {
        UI.getCurrentOrThrow().navigate(vista, ritorno(vista, ultima));
    }

    /** Riga da ritrovare indicata nell'indirizzo, se c'è. */
    public static Optional<String> ultima(QueryParameters parametri) {
        return parametri.getSingleParameter(PARAMETRO_ULTIMA);
    }

    /**
     * Porta in vista la prima riga (tra quelle filtrate) che soddisfa {@code trova} e, con {@code seleziona}, la
     * seleziona. Restituisce {@code false} se non c'è.
     */
    public static <T> boolean evidenzia(Grid<T> grid, GridListDataView<T> righe, SerializablePredicate<T> trova,
                                        boolean seleziona) {
        if (righe == null) {
            return false;
        }
        Optional<T> riga = righe.getItems().filter(trova).findFirst();
        riga.ifPresent(r -> {
            if (seleziona) {
                grid.select(r);
            }
            grid.scrollToItem(r);
        });
        return riga.isPresent();
    }
}
