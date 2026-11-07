package it.attocchi.views;

import com.vaadin.flow.signals.Signal;
import com.vaadin.flow.component.Text;
import it.attocchi.entity.Luogo;
import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.badge.BadgeVariant;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.dataview.GridListDataView;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.shared.Tooltip;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.function.SerializablePredicate;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.router.Location;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.RouteConfiguration;
import com.vaadin.flow.server.VaadinSession;
import it.attocchi.views.admin.LezioniView;
import it.attocchi.views.insegnante.LezioniInsegnanteView;
import java.util.LinkedHashMap;
import java.util.Optional;
import com.vaadin.flow.function.SerializableSupplier;
import com.vaadin.flow.server.VaadinService;
import it.attocchi.entity.Corso;
import it.attocchi.entity.Insegnante;
import it.attocchi.entity.Lezione;
import java.util.Map;
import it.attocchi.entity.GruppoCorso;
import it.attocchi.service.CalendarioFestivita;
import it.attocchi.service.FestivitaService;
import it.attocchi.service.LezioneService;
import it.attocchi.service.PresenzaService;
import it.attocchi.views.insegnante.QuandoLezione;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Lista delle lezioni con filtro per stato, badge sulla data, dialog delle presenze, lezioni non effettuate e
 * nuove lezioni: usata da "Le mie lezioni" dell'insegnante e dalla vista "Lezioni" di admin e segreteria.
 */
public class ElencoLezioni extends VerticalLayout {

    /** Filtro della griglia per stato della lezione. */
    public enum FiltroLezioni {
        DA_FARE("Da fare", Lezione::isDaFare),
        COMPLETATE("Completate", Lezione::isCompletata),
        NON_EFFETTUATE("Non effettuate", Lezione::isNonEffettuata),
        TUTTE("Tutte", lezione -> true);

        private final String etichetta;
        private final SerializablePredicate<Lezione> condizione;

        FiltroLezioni(String etichetta, SerializablePredicate<Lezione> condizione) {
            this.etichetta = etichetta;
            this.condizione = condizione;
        }

        public String getEtichetta() {
            return etichetta;
        }
    }

    /** Parametro {@value} dell'indirizzo con l'id del corso filtrato (solo Lezioni di admin e segreteria). */
    public static final String PARAMETRO_CORSO = "corso";
    /** Parametro {@value}: lezione da ritrovare (scorrendo l'elenco) tornando dal registro presenze. */
    public static final String PARAMETRO_ULTIMA = "ultima";
    /** Attributo di sessione con gli ultimi filtri di un elenco, seguito dal nome della vista. */
    private static final String FILTRI_IN_SESSIONE = ElencoLezioni.class.getName() + ".filtri.";

    private final LezioneService lezioneService;
    private final PresenzaService presenzaService;
    /** Vista che contiene l'elenco: il suo indirizzo riceve i filtri. */
    private final Class<? extends Component> vista;
    /** Filtri impostati dall'indirizzo: non si riscrive l'indirizzo e non si toglie la lezione da ritrovare. */
    private boolean leggendoIndirizzo;
    /** Lezione da ritrovare tornando dal registro ({@link #PARAMETRO_ULTIMA}), finché l'utente non cambia filtro. */
    private Long daEvidenziare;
    private final SerializableSupplier<List<Lezione>> fonte;
    private final SerializableSupplier<List<Corso>> corsi;
    private final String username;
    /** Lezioni di più insegnanti (vista Lezioni di admin e segreteria): filtro per corso e colonna Insegnante. */
    private final boolean tuttiICorsi;
    private final ComboBox<Corso> filtroCorso = new ComboBox<>();
    private List<Lezione> elenco = List.of();
    private Map<Long, List<GruppoCorso>> gruppiPerCorso = Map.of();
    /** Persone in prova per lezione (id lezione → numero), per il badge "N in prova" sulla data. */
    private Map<Long, Long> provePerLezione = Map.of();
    /** Festività attive, rilette con l'elenco: segnalano le lezioni da fare che cadono in un giorno festivo. */
    private CalendarioFestivita festivita;

    private final Grid<Lezione> gridLezioni = new Grid<>(Lezione.class, false);
    private final Schede<FiltroLezioni> filtro = new Schede<>("Filtra le lezioni per stato",
        List.of(FiltroLezioni.values()), FiltroLezioni::getEtichetta, f -> "Mostra lezioni: " + f.getEtichetta());
    private GridListDataView<Lezione> lezioni;
    /** Selezione multipla (solo admin e segreteria, scheda "Da fare"): segna più lezioni effettuate o non effettuate. */
    private final Button segnaEffettuate = new Button("Segna effettuate", VaadinIcon.CHECK.create());
    private final Button segnaNonEffettuate = new Button("Segna non effettuate", VaadinIcon.BAN.create());
    private boolean selezioneMultipla;
    /** Finestra più stretta del breakpoint mobile: card al posto della tabella, niente selezione multipla. */
    private Signal<Boolean> mobile;

    /**
     * {@code fonte} fornisce le lezioni da mostrare, riletta dopo ogni modifica; {@code corsi} i corsi a cui si possono
     * aggiungere lezioni e, con {@code tuttiICorsi}, quelli del filtro: un corso non attivo (solo per l'admin) vi compare
     * con "(non attivo)" e, scelto, se ne mostrano le lezioni al posto di {@code fonte};
     * {@code username} è l'utente corrente, di cui il service verifica i permessi.
     */
    public ElencoLezioni(LezioneService lezioneService, PresenzaService presenzaService,
                         SerializableSupplier<List<Lezione>> fonte, SerializableSupplier<List<Corso>> corsi,
                         String username) {
        this(lezioneService, presenzaService, fonte, corsi, username, false);
    }

    public ElencoLezioni(LezioneService lezioneService, PresenzaService presenzaService,
                         SerializableSupplier<List<Lezione>> fonte, SerializableSupplier<List<Corso>> corsi,
                         String username, boolean tuttiICorsi) {
        this.tuttiICorsi = tuttiICorsi;
        this.vista = tuttiICorsi ? LezioniView.class : LezioniInsegnanteView.class;
        this.lezioneService = lezioneService;
        this.presenzaService = presenzaService;
        this.fonte = fonte;
        this.corsi = corsi;
        this.username = username;

        addClassNames("size-full p-0");
        configureGrid();

        // Di default solo le lezioni ancora da fare
        filtro.setValue(FiltroLezioni.DA_FARE);
        // Prima i filtri ricordati (e la lezione da ritrovare tolta), poi la griglia
        filtro.addValueChangeListener(e -> {
            filtriCambiati();
            applicaFiltro();
        });

        Button nuova = new Button("Nuova lezione", VaadinIcon.PLUS.create(), e -> apriNuovaLezione(null));
        HorizontalLayout barra = new HorizontalLayout();
        if (tuttiICorsi) {
            filtroCorso.setPlaceholder("Tutti i corsi");
            filtroCorso.setAriaLabel("Filtra per corso");
            filtroCorso.setClearButtonVisible(true);
            filtroCorso.setItemLabelGenerator(c -> c.isAttivo() ? c.getNome() : c.getNome() + " (non attivo)");
            filtroCorso.setItems(corsi.get());
            filtroCorso.addValueChangeListener(e -> {
                filtriCambiati();
                if (nonAttivo(e.getOldValue()) || nonAttivo(e.getValue())) {
                    updateGrid();
                } else {
                    applicaFiltro();
                }
            });
            barra.add(filtroCorso);
        }
        barra.add(nuova);
        if (tuttiICorsi) {
            segnaEffettuate.setTooltipText("Segna come completate le lezioni selezionate");
            segnaEffettuate.addClickListener(e -> confermaEffettuate());
            segnaNonEffettuate.setTooltipText("Segna come non effettuate le lezioni selezionate");
            segnaNonEffettuate.addClickListener(e -> confermaNonEffettuate());
            barra.add(segnaEffettuate, segnaNonEffettuate);
        }
        barra.addClassNames("flex-wrap items-center");
        add(filtro, barra, gridLezioni);
        gridLezioni.addClassNames("grow");
        updateGrid();
    }

    private void configureGrid() {
        gridLezioni.addComponentColumn(l -> TipoCorsoUI.nome(l.getCorso())).setHeader("Corso")
            .setComparator(l -> l.getCorso().getNome());
        var insegnante = gridLezioni.addColumn(ElencoLezioni::insegnante).setHeader("Insegnanti").setSortable(true);
        insegnante.setVisible(tuttiICorsi);
        // Data con il badge "Oggi", "Settimana scorsa", … (QuandoLezione)
        gridLezioni.addComponentColumn(this::createData).setHeader("Data")
            .setComparator(Lezione::getData).setSortable(true).setWidth("17rem").setFlexGrow(0);
        gridLezioni.addColumn(this::numero).setHeader("N. Lezione")
            .setComparator(Lezione::getNumeroLezione);
        gridLezioni.addColumn(this::orario).setHeader("Orario");
        gridLezioni.addComponentColumn(ElencoLezioni::createLuogo).setHeader("Luogo")
            .setComparator(l -> l.getLuogoEffettivo() != null ? l.getLuogoEffettivo().getNome() : "");
        // Stato come badge, non ordinabile (il filtro separa già gli stati). Larghezza fissa: quella automatica
        // verrebbe calcolata sulle sole righe visibili all'apertura ("Da fare") e troncherebbe "Completata".
        gridLezioni.addComponentColumn(ElencoLezioni::createStatoBadge).setHeader("Stato").setWidth("8.5rem").setFlexGrow(0);
        var azioni = gridLezioni.addComponentColumn(this::createAzioni);
        ViewSupport.configureActionsColumn(azioni);
        azioni.setAutoWidth(false).setWidth("5.5rem");

        // Card corte da smartphone, uguali per tutti i ruoli: corso, data con i badge, numero e orario; un tocco sulla
        // card apre le presenze (da smartphone non c'è la selezione multipla, vedi aggiornaSelezione)
        CardMobile.per(gridLezioni)
            .titolo(l -> l.getCorso().getNome())
            .stato(ElencoLezioni::createStatoBadge)
            .classi(l -> "cursor-pointer")
            .riga(this::createData)
            .riga(l -> "Lezione " + numero(l) + " · " + orario(l))
            .riga(l -> TipoCorsoUI.badge(l.getCorso()))
            .campo("Insegnanti", l -> tuttiICorsi ? insegnante(l) : null)
            .campo("Luogo", l -> l.isLuogoDiverso() ? createLuogo(l) : null)
            .applica();
        mobile = ViewSupport.isMobile();
        gridLezioni.addItemClickListener(e -> {
            if (mobile.peek()) {
                RegistroLezioneView.apri(e.getItem().getId(), null);
            }
        });
        // Passando da computer a smartphone (o viceversa) la selezione multipla si toglie o torna
        Signal.effect(this, () -> {
            mobile.get();
            aggiornaSelezione();
        });
    }

    /**
     * Orario della lezione; nei corsi con gruppi, se la lezione è all'orario del corso, quelli dei gruppi del suo
     * giorno ("10:00 · 11:00").
     */
    /** Luogo della lezione, con il badge "Cambiato" se non è quello del corso. */
    private static Span createLuogo(Lezione lezione) {
        Span luogo = new Span(lezione.getLuogoEffettivo() != null ? lezione.getLuogoEffettivo().getNome() : "");
        if (lezione.isLuogoDiverso()) {
            Badge badge = new Badge("Cambiato", VaadinIcon.MAP_MARKER.create());
            badge.addThemeVariants(BadgeVariant.WARNING);
            badge.getElement().setAttribute("title", Formati.luogo(lezione));
            luogo.add(new Text(" "), badge);
        }
        return luogo;
    }

    private String orario(Lezione lezione) {
        if (Objects.equals(lezione.getOrarioInizio(), lezione.getCorso().getOrarioInizio())) {
            DayOfWeek giorno = (lezione.getRecuperoDi() != null ? lezione.getRecuperoDi() : lezione).getDataDelCalendario().getDayOfWeek();
            String orari = gruppiPerCorso.getOrDefault(lezione.getCorso().getId(), List.of()).stream()
                .filter(g -> g.getGiorno() == giorno && g.getOrario() != null)
                .map(GruppoCorso::getOrario).distinct().sorted().map(Formati::ora)
                .collect(Collectors.joining(" · "));
            if (!orari.isEmpty()) {
                return orari;
            }
        }
        return Formati.ora(lezione.getOrarioInizio());
    }

    private HorizontalLayout createAzioni(Lezione lezione) {
        return ViewSupport.actions(ViewSupport.iconButton(VaadinIcon.CLIPBOARD_CHECK, "Gestisci Presenze",
            e -> RegistroLezioneView.apri(lezione.getId(), null)));
    }

    private static String insegnante(Lezione lezione) {
        return lezione.getCorso().getNomiInsegnanti();
    }

    private Div createData(Lezione lezione) {
        Div data = new Div(new Span(Formati.data(lezione.getData())));
        data.addClassNames("flex flex-wrap items-center gap-x-2 gap-y-1");
        QuandoLezione.di(lezione, LocalDate.now()).ifPresent(quando -> {
            Badge badge = new Badge(quando.getEtichetta());
            badge.addThemeVariants(BadgeVariant.SMALL);
            if (quando.getVariante() != null) {
                badge.addThemeVariants(quando.getVariante());
            }
            data.add(badge);
        });
        if (lezione.isSpostata()) {
            Badge badge = new Badge("Spostata", VaadinIcon.CALENDAR_CLOCK.create());
            badge.addThemeVariants(BadgeVariant.SMALL);
            Tooltip.forComponent(badge).setText("Spostata dal " + Formati.data(lezione.getDataOriginale()));
            data.add(badge);
        }
        long prove = provePerLezione.getOrDefault(lezione.getId(), 0L);
        if (prove > 0) {
            Badge badge = new Badge(prove + " in prova", VaadinIcon.USER_STAR.create());
            badge.addThemeVariants(BadgeVariant.SMALL);
            Tooltip.forComponent(badge).setText(prove == 1 ? "Una persona ha fatto la lezione di prova"
                : prove + " persone hanno fatto la lezione di prova");
            data.add(badge);
        }
        if (lezione.isDaFare()) {
            festivita.festivita(lezione.getData()).ifPresent(nome -> {
                Badge badge = new Badge(nome, VaadinIcon.FLAG_O.create());
                badge.addThemeVariants(BadgeVariant.SMALL, BadgeVariant.WARNING);
                Tooltip.forComponent(badge).setText(lezione.isSpostata() ? "Festività"
                    : "Festività: con \"Genera Lezioni\" la lezione viene spostata");
                data.add(badge);
            });
        }
        return data;
    }

    private static FestivitaService festivitaService() {
        return VaadinService.getCurrent().getInstantiator().getOrCreate(FestivitaService.class);
    }

    static Badge createStatoBadge(Lezione lezione) {
        Badge badge;
        if (lezione.isCompletata()) {
            badge = new Badge("Completata", VaadinIcon.CHECK.create());
            badge.addThemeVariants(BadgeVariant.SUCCESS);
        } else if (lezione.isNonEffettuata()) {
            badge = new Badge("Non effettuata", VaadinIcon.BAN.create());
            badge.addThemeVariants(BadgeVariant.CONTRAST);
            if (lezione.getMotivoNonEffettuata() != null) {
                Tooltip.forComponent(badge).setText(lezione.getMotivoNonEffettuata());
            }
        } else {
            badge = new Badge("Da fare", VaadinIcon.CLOCK.create());
        }
        return badge;
    }

    /**
     * Filtri dall'indirizzo della vista: {@code ?stato=…} ({@link ViewSupport#stato(Enum)}, altrimenti "Da fare") e,
     * per lo staff, {@code &corso=ID} (altrimenti tutti i corsi); con {@code &ultima=ID} l'elenco scorre fino a quella
     * lezione e la seleziona. I filtri restano ricordati nella sessione per {@link #ritorno}.
     */
    public void mostraFiltri(QueryParameters parametri) {
        leggendoIndirizzo = true;
        try {
            filtro.setValue(ViewSupport.stato(FiltroLezioni.class, parametri).orElse(FiltroLezioni.DA_FARE));
            if (tuttiICorsi) {
                filtroCorso.setValue(parametri.getSingleParameter(PARAMETRO_CORSO).flatMap(ElencoLezioni::id)
                    .flatMap(id -> filtroCorso.getListDataView().getItems().filter(c -> id.equals(c.getId())).findFirst())
                    .orElse(null));
            }
        } finally {
            leggendoIndirizzo = false;
        }
        ricorda(parametriFiltri());
        daEvidenziare = parametri.getSingleParameter(PARAMETRO_ULTIMA).flatMap(ElencoLezioni::id).orElse(null);
        evidenzia();
    }

    /**
     * Indirizzo per tornare all'elenco della vista indicata con gli ultimi filtri usati in questa sessione e, se non
     * {@code null}, la lezione da ritrovare.
     */
    public static QueryParameters ritorno(Class<? extends Component> vista, Long lezioneId) {
        Object ricordati = VaadinSession.getCurrent() != null
            ? VaadinSession.getCurrent().getAttribute(FILTRI_IN_SESSIONE + vista.getSimpleName()) : null;
        Map<String, List<String>> parametri = new LinkedHashMap<>(
            ricordati instanceof String testo ? QueryParameters.fromString(testo).getParameters() : Map.of());
        if (lezioneId != null) {
            parametri.put(PARAMETRO_ULTIMA, List.of(lezioneId.toString()));
        }
        return new QueryParameters(parametri);
    }

    /** Parametri dei filtri attuali; quelli di default ("Da fare", tutti i corsi) non compaiono. */
    private QueryParameters parametriFiltri() {
        Map<String, List<String>> parametri = new LinkedHashMap<>();
        if (filtro.getValue() != FiltroLezioni.DA_FARE) {
            parametri.putAll(ViewSupport.stato(filtro.getValue()).getParameters());
        }
        if (tuttiICorsi && filtroCorso.getValue() != null) {
            parametri.put(PARAMETRO_CORSO, List.of(filtroCorso.getValue().getId().toString()));
        }
        return new QueryParameters(parametri);
    }

    /** Filtro cambiato dall'utente: indirizzo aggiornato senza nuove voci nella cronologia e filtri ricordati. */
    private void filtriCambiati() {
        if (leggendoIndirizzo) {
            return;
        }
        daEvidenziare = null;
        QueryParameters parametri = parametriFiltri();
        ricorda(parametri);
        String percorso = RouteConfiguration.forApplicationScope().getUrl(vista);
        getUI().ifPresent(ui -> ui.getPage().getHistory().replaceState(null, new Location(percorso, parametri)));
    }

    private void ricorda(QueryParameters parametri) {
        if (VaadinSession.getCurrent() != null) {
            VaadinSession.getCurrent().setAttribute(FILTRI_IN_SESSIONE + vista.getSimpleName(), parametri.getQueryString());
        }
    }

    /** Porta in vista e seleziona la lezione da ritrovare, se è nel filtro (con la selezione multipla solo in vista). */
    private void evidenzia() {
        if (daEvidenziare == null || lezioni == null) {
            return;
        }
        lezioni.getItems().filter(l -> daEvidenziare.equals(l.getId())).findFirst().ifPresent(lezione -> {
            if (!selezioneMultipla) {
                gridLezioni.select(lezione);
            }
            gridLezioni.scrollToItem(lezione);
        });
    }

    private static Optional<Long> id(String valore) {
        try {
            return Optional.of(Long.valueOf(valore));
        } catch (NumberFormatException ex) {
            return Optional.empty();
        }
    }

    /**
     * Nuova lezione: con {@code saltata} è il suo recupero (stesso corso e numero), altrimenti una lezione in più
     * di uno dei corsi ({@link NuovaLezioneDialog}).
     */
    private void apriNuovaLezione(Lezione saltata) {
        List<Corso> scelte = saltata != null ? List.of(saltata.getCorso())
            : nonAttivo(filtroCorso.getValue()) ? List.of(filtroCorso.getValue())
            : corsi.get().stream().filter(Corso::isAttivo).toList();
        NuovaLezioneDialog.apri(scelte, saltata, lezioneService, username, this::updateGrid);
    }

    /** Numero della lezione, con l'indicazione delle lezioni di recupero e di quelle aggiunte. */
    private String numero(Lezione lezione) {
        String numero = Formati.numeroLezione(lezione, gruppiPerCorso.get(lezione.getCorso().getId()));
        if (lezione.getRecuperoDi() != null) {
            return numero + " · Recupero";
        }
        return lezione.isAggiunta() ? numero + " · Aggiunta" : numero;
    }

    private void updateGrid() {
        festivita = festivitaService().calendario();
        Corso corso = filtroCorso.getValue();
        elenco = nonAttivo(corso) ? lezioneService.findByCorso(corso.getId()) : fonte.get();
        gruppiPerCorso = lezioneService.gruppiPerCorso();
        provePerLezione = lezioneService.provePerLezione();
        lezioni = gridLezioni.setItems(elenco);
        applicaFiltro();
    }

    /**
     * Admin e segreteria da computer nella scheda "Da fare": griglia a selezione multipla con i pulsanti per segnare le
     * lezioni selezionate; nelle altre schede e da smartphone (card uguali a quelle degli insegnanti, il tocco apre il
     * registro) selezione singola. A ogni cambio di filtro la selezione si svuota.
     */
    private void aggiornaSelezione() {
        boolean multipla = tuttiICorsi && filtro.getValue() == FiltroLezioni.DA_FARE && !mobile.peek();
        if (multipla != selezioneMultipla) {
            selezioneMultipla = multipla;
            gridLezioni.setSelectionMode(multipla ? Grid.SelectionMode.MULTI : Grid.SelectionMode.SINGLE);
            // Il listener appartiene al modello di selezione, che setSelectionMode sostituisce
            gridLezioni.addSelectionListener(e -> aggiornaPulsantiSelezione());
        } else {
            gridLezioni.deselectAll();
        }
        segnaEffettuate.setVisible(multipla);
        segnaNonEffettuate.setVisible(multipla);
        // La selezione appena svuotata torna sulla lezione da ritrovare (anche dopo il passaggio computer/smartphone)
        evidenzia();
        aggiornaPulsantiSelezione();
    }

    private void aggiornaPulsantiSelezione() {
        int selezionate = selezioneMultipla ? gridLezioni.getSelectedItems().size() : 0;
        String conteggio = selezionate > 0 ? " (" + selezionate + ")" : "";
        segnaEffettuate.setText("Segna effettuate" + conteggio);
        segnaNonEffettuate.setText("Segna non effettuate" + conteggio);
        segnaEffettuate.setEnabled(selezionate > 0);
        segnaNonEffettuate.setEnabled(selezionate > 0);
    }

    private List<Lezione> selezionate() {
        return gridLezioni.getSelectedItems().stream()
            .sorted(java.util.Comparator.comparing(Lezione::getData)).toList();
    }

    private static String lezioniNum(int n) {
        return n == 1 ? "1 lezione" : n + " lezioni";
    }

    /** Conferma prima di segnare come completate (effettuate) le lezioni selezionate, anche quelle future. */
    private void confermaEffettuate() {
        List<Long> ids = selezionate().stream().map(Lezione::getId).toList();
        if (ids.isEmpty()) {
            return;
        }
        Dialog dialog = ViewSupport.dialog("Segna effettuate", "420px");
        dialog.add(new Span(lezioniNum(ids.size()) + (ids.size() == 1 ? " selezionata sarà segnata" : " selezionate saranno segnate")
            + " come effettuata (completata), con le presenze così come sono."));
        Button conferma = new Button("Segna " + lezioniNum(ids.size()), e -> esegui(dialog,
            () -> lezioneService.completaTutte(ids, username),
            lezioniNum(ids.size()) + (ids.size() == 1 ? " segnata come effettuata" : " segnate come effettuate")));
        conferma.addThemeVariants(ButtonVariant.SUCCESS);
        dialog.getFooter().add(ViewSupport.closeButton(dialog, "Annulla"), conferma);
        dialog.open();
    }

    /**
     * Conferma con un motivo facoltativo comune prima di segnare come non effettuate le lezioni selezionate; quelle
     * aggiunte a mano non si segnano non effettuate (si eliminano) e sono saltate.
     */
    private void confermaNonEffettuate() {
        List<Lezione> scelte = selezionate();
        List<Long> ids = scelte.stream().filter(l -> !l.isAggiunta()).map(Lezione::getId).toList();
        long aggiunte = scelte.size() - ids.size();
        if (scelte.isEmpty()) {
            return;
        }
        Dialog dialog = ViewSupport.dialog("Segna non effettuate", "420px");
        TextField motivo = new TextField("Motivo");
        motivo.setPlaceholder("es. sede chiusa");
        motivo.setHelperText("Facoltativo, uguale per tutte le lezioni");
        motivo.addClassNames("w-full");
        Span testo = new Span(ids.isEmpty() ? "Nessuna lezione da segnare."
            : lezioniNum(ids.size()) + (ids.size() == 1 ? " sarà segnata" : " saranno segnate")
              + " come non effettuata: le presenze non verranno conteggiate.");
        dialog.add(testo);
        if (aggiunte > 0) {
            Span saltate = new Span((aggiunte == 1 ? "1 lezione aggiunta a mano sarà saltata"
                : aggiunte + " lezioni aggiunte a mano saranno saltate") + ": non si segnano non effettuate, si eliminano.");
            saltate.addClassNames(Stili.TESTO_SECONDARIO);
            dialog.add(saltate);
        }
        dialog.add(motivo);
        Button conferma = new Button("Segna " + lezioniNum(ids.size()), e -> esegui(dialog,
            () -> lezioneService.segnaNonEffettuate(ids, motivo.getValue(), username),
            lezioniNum(ids.size()) + (ids.size() == 1 ? " segnata come non effettuata" : " segnate come non effettuate")));
        conferma.addThemeVariants(ButtonVariant.PRIMARY);
        conferma.setEnabled(!ids.isEmpty());
        dialog.getFooter().add(ViewSupport.closeButton(dialog, "Annulla"), conferma);
        dialog.open();
    }

    /** Esegue l'operazione, chiude il dialog e aggiorna la lista; in caso di errore mostra il messaggio. */
    private void esegui(Dialog dialog, Runnable operazione, String conferma) {
        try {
            operazione.run();
        } catch (RuntimeException ex) {
            Notification.show(ex.getMessage());
            return;
        }
        dialog.close();
        updateGrid();
        Notification.show(conferma);
    }

    private static boolean nonAttivo(Corso corso) {
        return corso != null && !corso.isAttivo();
    }

    private void applicaFiltro() {
        if (lezioni != null) {
            Corso corso = filtroCorso.getValue();
            SerializablePredicate<Lezione> stato = filtro.getValue().condizione;
            lezioni.setFilter(l -> stato.test(l) && (corso == null || corso.getId().equals(l.getCorso().getId())));
        }
        aggiornaSelezione();
    }
}
