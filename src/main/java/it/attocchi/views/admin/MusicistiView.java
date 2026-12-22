package it.attocchi.views.admin;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.badge.BadgeVariant;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.dataview.GridListDataView;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.function.SerializablePredicate;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;
import it.attocchi.entity.TipoSocio;
import it.attocchi.entity.MezzoPagamentoQuota;
import it.attocchi.entity.Musicista;
import it.attocchi.entity.Sezione;
import it.attocchi.entity.Tesseramento;
import it.attocchi.security.SecurityService;
import it.attocchi.service.MusicistaService;
import it.attocchi.service.QuotaAssociativaService;
import it.attocchi.service.SchedeRuoliService;
import it.attocchi.views.CardMobile;
import it.attocchi.views.FiltriIndirizzo;
import it.attocchi.views.Formati;
import it.attocchi.views.MainLayout;
import it.attocchi.views.RicercaRapida;
import it.attocchi.views.Stili;
import it.attocchi.views.ViewSupport;
import jakarta.annotation.security.RolesAllowed;

import java.math.BigDecimal;
import java.time.Year;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Associati: i musicisti della banda (con sezioni) e chi non suona (es. soci onorari). Admin e segreteria li vedono
 * tutti, li creano e modificano (elimina solo l'admin) e per l'anno scelto vedono tipo di socio, tesseramento, quota
 * associativa e donazioni (filtri: suona, attivi, tipo, quota / in regola / con donazione, mezzo; totali). Il maestro
 * vede chi suona e lo staff chi suona nelle sue sezioni, in sola lettura e senza tesseramento. Indirizzi
 * {@code musicisti} e {@code associati}.
 */
@Route(value = "musicisti", layout = MainLayout.class)
@RouteAlias(value = "associati", layout = MainLayout.class)
@PageTitle("Associati")
@Menu(title = "Associati", order = 14.6, icon = "vaadin:music")
@RolesAllowed({"ADMIN", "SEGRETERIA", "MAESTRO", "STAFF"})
public class MusicistiView extends VerticalLayout implements BeforeEnterObserver {

    private final MusicistaService musicistaService;
    private final String username;
    private final boolean puoModificare;
    private final boolean puoEliminare;
    private final QuotaAssociativaService quotaService;
    private final SchedeRuoliService schedeRuoliService;
    private final Grid<Musicista> grid = new Grid<>(Musicista.class, false);
    private final ComboBox<Integer> filtroAnno = new ComboBox<>();
    private final Select<FiltroQuota> filtroQuota = new Select<>();
    private final Select<MezzoPagamentoQuota> filtroMezzo = new Select<>();
    private final Select<Ordinamento> ordinamento = new Select<>();
    private final Select<FiltroSuona> filtroSuona = new Select<>();
    private final Select<FiltroAttivo> filtroAttivo = new Select<>();
    private final Select<TipoSocio> filtroTipo = new Select<>();
    private final Span riepilogo = new Span();
    private Grid.Column<Musicista> colonnaTesserato;
    private Grid.Column<Musicista> colonnaQuota;
    private Grid.Column<Musicista> colonnaDonazione;
    private List<Musicista> tutti = List.of();
    private GridListDataView<Musicista> righe;

    /** Ordine dell'elenco; il nome si mostra con il cognome davanti, salvo "Nome e cognome". */
    public enum Ordinamento {
        SEZIONE("Ordina per sezione", MusicistaService.PER_SEZIONE),
        COGNOME("Ordina per cognome e nome", Comparator.comparing((Musicista m) -> m.getUser().getCognome(), PER_TESTO)
            .thenComparing(m -> m.getUser().getNome(), PER_TESTO)),
        NOME("Ordina per nome e cognome", Comparator.comparing((Musicista m) -> m.getUser().getNome(), PER_TESTO)
            .thenComparing(m -> m.getUser().getCognome(), PER_TESTO)),
        REGISTRO("Ordina per numero di registro", Comparator.comparing(Musicista::getNumeroRegistro,
                Comparator.nullsLast(Comparator.<Integer>naturalOrder()))
            .thenComparing(m -> m.getUser().getCognome(), PER_TESTO)
            .thenComparing(m -> m.getUser().getNome(), PER_TESTO));

        private final String etichetta;
        private final Comparator<Musicista> ordine;

        Ordinamento(String etichetta, Comparator<Musicista> ordine) {
            this.etichetta = etichetta;
            this.ordine = ordine;
        }

        public String getEtichetta() {
            return etichetta;
        }

        public Comparator<Musicista> getOrdine() {
            return ordine;
        }

        /** "Rossi Mario", o "Mario Rossi" ordinando per nome. */
        public String nome(Musicista musicista) {
            String nome = Objects.toString(musicista.getUser().getNome(), "");
            String cognome = Objects.toString(musicista.getUser().getCognome(), "");
            return (this == NOME ? nome + " " + cognome : cognome + " " + nome).strip();
        }
    }

    private static final Comparator<String> PER_TESTO = Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER);

    /** Chi suona nella banda e chi no (vuoto = tutti; solo admin e segreteria). */
    public enum FiltroSuona {
        SUONA("Solo musicisti"),
        NON_SUONA("Solo chi non suona");

        private final String etichetta;

        FiltroSuona(String etichetta) {
            this.etichetta = etichetta;
        }

        public String getEtichetta() {
            return etichetta;
        }

        boolean ammette(Musicista musicista) {
            return musicista.isSuona() == (this == SUONA);
        }
    }

    /** Attivi e non attivi (vuoto = tutti). */
    public enum FiltroAttivo {
        ATTIVI("Solo attivi"),
        NON_ATTIVI("Solo non attivi");

        private final String etichetta;

        FiltroAttivo(String etichetta) {
            this.etichetta = etichetta;
        }

        public String getEtichetta() {
            return etichetta;
        }

        boolean ammette(Musicista musicista) {
            return musicista.isAttivo() == (this == ATTIVI);
        }
    }

    /**
     * Filtro sul tesseramento dell'anno scelto (vuoto = tutti): quota, soci in regola (attivi con la quota versata, o
     * onorari) e donazioni.
     */
    public enum FiltroQuota {
        DA_VERSARE("Solo quota da versare"),
        VERSATA("Solo quota versata"),
        NON_TESSERATI("Solo non tesserati"),
        IN_REGOLA("Solo soci in regola"),
        CON_DONAZIONE("Solo con donazione");

        private final String etichetta;

        FiltroQuota(String etichetta) {
            this.etichetta = etichetta;
        }

        public String getEtichetta() {
            return etichetta;
        }

        boolean ammette(Musicista musicista, int anno) {
            return switch (this) {
                case DA_VERSARE -> daVersare(musicista, anno);
                case VERSATA -> musicista.isQuotaVersata(anno);
                case NON_TESSERATI -> !musicista.isTesserato(anno);
                case IN_REGOLA -> musicista.isInRegola(anno);
                case CON_DONAZIONE -> musicista.donazione(anno).isPresent();
            };
        }
    }
    /** Tesserato che deve la quota e non l'ha versata (gli onorari non la devono). */
    static boolean daVersare(Musicista musicista, int anno) {
        return musicista.isTesserato(anno) && musicista.getTipoSocio().versaQuota() && !musicista.isQuotaVersata(anno);
    }

    private final RicercaRapida ricerca = new RicercaRapida();
    private final FiltriIndirizzo filtri = new FiltriIndirizzo(MusicistiView.class);

    public MusicistiView(MusicistaService musicistaService, QuotaAssociativaService quotaService,
                         SchedeRuoliService schedeRuoliService,
                         SecurityService securityService) {
        this.musicistaService = musicistaService;
        this.quotaService = quotaService;
        this.schedeRuoliService = schedeRuoliService;
        this.username = securityService.getUsername().orElse(null);
        this.puoModificare = securityService.isStaff();
        this.puoEliminare = securityService.hasRole("ADMIN");
        addClassNames("size-full");

        grid.addColumn(m -> m.getNumeroRegistro() == null ? "" : m.getNumeroRegistro().toString())
            .setHeader("N. registro").setWidth("7.5rem").setFlexGrow(0);
        grid.addColumn(this::nome).setHeader("Nome");
        grid.addColumn(MusicistiView::principale).setHeader("Sezione");
        grid.addColumn(MusicistiView::secondarie).setHeader("Altre sezioni");
        grid.addColumn(m -> m.getUser().getTelefono()).setHeader("Telefono");
        grid.addComponentColumn(MusicistiView::stato).setHeader("Stato").setWidth("8.5rem").setFlexGrow(0);
        if (puoModificare) {
            grid.addColumn(m -> m.getTipoSocio().getDescrizione()).setHeader("Tipo").setWidth("8rem").setFlexGrow(0);
        }
        if (puoModificare) {
            colonnaTesserato = grid.addComponentColumn(this::tesserato).setHeader("Tesserato").setWidth("9rem")
                .setFlexGrow(0);
            colonnaQuota = grid.addComponentColumn(this::quota).setHeader("Quota").setWidth("12rem").setFlexGrow(0);
            colonnaDonazione = grid.addColumn(this::donazione).setHeader("Donazione").setWidth("8rem").setFlexGrow(0);
        }
        if (puoModificare) {
            ViewSupport.configureActionsColumn(grid.addComponentColumn(this::createAzioni));
        }
        grid.setEmptyStateText(puoModificare ? "Nessun associato" : "Nessun musicista");
        CardMobile.per(grid)
            .titolo(this::nome)
            .sottotitolo(MusicistiView::principale)
            .stato(MusicistiView::stato)
            .campo("N. registro", m -> m.getNumeroRegistro() == null ? null : m.getNumeroRegistro().toString())
            .campo("Altre sezioni", MusicistiView::secondarie)
            .campo("Telefono", m -> m.getUser().getTelefono())
            .campo("Tipo", m -> puoModificare ? m.getTipoSocio().getDescrizione() : null)
            .campo("Tesserato", m -> puoModificare ? tesserato(m) : null)
            .campo("Quota", m -> puoModificare ? quota(m) : null)
            .campo("Donazione", m -> puoModificare ? donazione(m) : null)
            .azioni(puoModificare ? this::createAzioni : m -> null)
            .applica();

        HorizontalLayout toolbar = new HorizontalLayout();
        toolbar.addClassNames("flex-wrap w-full items-center");
        if (puoModificare) {
            toolbar.add(new Button("Nuovo associato", e -> new NuovoMusicistaDialog(schedeRuoliService).open()));
        }
        if (puoModificare) {
            filtroAnno.setAriaLabel("Anno del tesseramento");
            filtroAnno.setItemLabelGenerator(a -> "Tesseramento " + a);
            filtroAnno.addClassNames("w-52");
            filtroQuota.setItems(FiltroQuota.values());
            filtroQuota.setEmptySelectionAllowed(true);
            filtroQuota.setEmptySelectionCaption("Quota: tutti");
            filtroQuota.setItemLabelGenerator(f -> f == null ? "Quota: tutti" : f.getEtichetta());
            filtroQuota.setAriaLabel("Filtra per quota associativa");
            filtroQuota.addClassNames("w-56");
            filtroMezzo.setItems(MezzoPagamentoQuota.values());
            filtroMezzo.setEmptySelectionAllowed(true);
            filtroMezzo.setEmptySelectionCaption("Tutti i mezzi");
            filtroMezzo.setItemLabelGenerator(m -> m == null ? "Tutti i mezzi" : "Versata con " + m.getDescrizione());
            filtroMezzo.setAriaLabel("Filtra per mezzo di pagamento");
            filtroMezzo.addClassNames("w-52");
            Button quote = new Button("Quote associative", VaadinIcon.EURO.create(),
                e -> UI.getCurrent().navigate(ImpostazioniView.QUOTE_ASSOCIATIVE));
            quote.addThemeVariants(ButtonVariant.TERTIARY);
            filtroSuona.setItems(FiltroSuona.values());
            filtroSuona.setEmptySelectionAllowed(true);
            filtroSuona.setEmptySelectionCaption("Musicisti e non");
            filtroSuona.setItemLabelGenerator(f -> f == null ? "Musicisti e non" : f.getEtichetta());
            filtroSuona.setAriaLabel("Filtra per chi suona nella banda");
            filtroSuona.addClassNames("w-48");
            filtroTipo.setItems(TipoSocio.values());
            filtroTipo.setEmptySelectionAllowed(true);
            filtroTipo.setEmptySelectionCaption("Tutti i tipi di socio");
            filtroTipo.setItemLabelGenerator(t -> t == null ? "Tutti i tipi di socio" : "Soci " + t.getPlurale());
            filtroTipo.setAriaLabel("Filtra per tipo di socio");
            filtroTipo.addClassNames("w-52");
            toolbar.add(filtroSuona, filtroAttivo, filtroTipo, filtroAnno, filtroQuota, filtroMezzo);
            riepilogo.addClassNames(Stili.RIEPILOGO_PAGAMENTI);
            add(toolbar, new HorizontalLayout(riepilogo, quote), grid);
        } else {
            toolbar.add(filtroAttivo);
            add(toolbar, grid);
        }
        filtroAttivo.setItems(FiltroAttivo.values());
        filtroAttivo.setEmptySelectionAllowed(true);
        filtroAttivo.setEmptySelectionCaption("Attivi e non attivi");
        filtroAttivo.setItemLabelGenerator(f -> f == null ? "Attivi e non attivi" : f.getEtichetta());
        filtroAttivo.setAriaLabel("Filtra per stato");
        filtroAttivo.addClassNames("w-48");
        ordinamento.setItems(Ordinamento.values());
        ordinamento.setItemLabelGenerator(Ordinamento::getEtichetta);
        ordinamento.setAriaLabel("Ordina per");
        ordinamento.setValue(Ordinamento.SEZIONE);
        ordinamento.addClassNames("w-64");
        ordinamento.addValueChangeListener(e -> ordina());
        toolbar.add(ordinamento, ricerca);
        ricerca.addRicercaListener(this::applicaFiltri);
        filtroAnno.addValueChangeListener(e -> applicaFiltri());
        filtroQuota.addValueChangeListener(e -> applicaFiltri());
        filtroMezzo.addValueChangeListener(e -> applicaFiltri());
        filtroSuona.addValueChangeListener(e -> applicaFiltri());
        filtroAttivo.addValueChangeListener(e -> applicaFiltri());
        filtroTipo.addValueChangeListener(e -> applicaFiltri());
        grid.addClassNames("grow");
        updateGrid();
        if (puoModificare) {
            filtroAnno.setValue(Year.now().getValue());
            filtri.voce(ViewSupport.PARAMETRO_ANNO, filtroAnno, String::valueOf)
                .enumerato("quota", filtroQuota, FiltroQuota.class)
                .enumerato("mezzo", filtroMezzo, MezzoPagamentoQuota.class)
                .enumerato("suona", filtroSuona, FiltroSuona.class)
                .enumerato("tipo", filtroTipo, TipoSocio.class);
        }
        filtri.enumerato("attivi", filtroAttivo, FiltroAttivo.class);
        filtri.enumerato("ordine", ordinamento, Ordinamento.class);
        filtri.testo(ViewSupport.PARAMETRO_CERCA, ricerca.getCampo());
    }

    private String nome(Musicista musicista) {
        return (ordinamento.getValue() != null ? ordinamento.getValue() : Ordinamento.SEZIONE).nome(musicista);
    }

    private void ordina() {
        if (righe != null) {
            righe.setSortComparator((ordinamento.getValue() != null ? ordinamento.getValue() : Ordinamento.SEZIONE)
                .getOrdine()::compare);
        }
    }

    private int anno() {
        return filtroAnno.getValue() != null ? filtroAnno.getValue() : Year.now().getValue();
    }

    private Badge tesserato(Musicista musicista) {
        if (musicista.isTesserato(anno())) {
            Badge badge = new Badge("Tesserato", VaadinIcon.CHECK.create());
            badge.addThemeVariants(BadgeVariant.SUCCESS);
            return badge;
        }
        return new Badge("No", VaadinIcon.MINUS.create());
    }

    private Component quota(Musicista musicista) {
        int anno = anno();
        if (!musicista.isTesserato(anno)) {
            return new Span();
        }
        if (musicista.isQuotaVersata(anno)) {
            Tesseramento tesseramento = musicista.tesseramento(anno).orElseThrow();
            StringBuilder testo = new StringBuilder("Versata");
            if (tesseramento.getMezzo() != null) {
                testo.append(" · ").append(tesseramento.getMezzo().getDescrizione());
            }
            if (tesseramento.getDataVersamento() != null) {
                testo.append(" · ").append(Formati.dataNumerica(tesseramento.getDataVersamento()));
            }
            Badge badge = new Badge(testo.toString(), VaadinIcon.CHECK.create());
            badge.addThemeVariants(BadgeVariant.SUCCESS);
            return badge;
        }
        if (!musicista.getTipoSocio().versaQuota()) {
            return new Badge("Non dovuta", VaadinIcon.STAR.create());
        }
        Badge badge = new Badge("Da versare", VaadinIcon.EXCLAMATION.create());
        badge.addThemeVariants(BadgeVariant.WARNING);
        return badge;
    }

    private String donazione(Musicista musicista) {
        return musicista.donazione(anno()).map(Formati::euro).orElse("");
    }

    private void applicaFiltri() {
        if (righe == null) {
            return;
        }
        int anno = anno();
        FiltroQuota quota = puoModificare ? filtroQuota.getValue() : null;
        MezzoPagamentoQuota mezzo = puoModificare ? filtroMezzo.getValue() : null;
        FiltroSuona suona = puoModificare ? filtroSuona.getValue() : null;
        TipoSocio tipo = puoModificare ? filtroTipo.getValue() : null;
        FiltroAttivo attivo = filtroAttivo.getValue();
        SerializablePredicate<Musicista> filtro = m -> (quota == null || quota.ammette(m, anno))
            && (mezzo == null || m.tesseramento(anno).filter(t -> t.isQuotaVersata() && t.getMezzo() == mezzo).isPresent())
            && (suona == null || suona.ammette(m))
            && (attivo == null || attivo.ammette(m))
            && (tipo == null || m.getTipoSocio() == tipo);
        righe.setFilter(m -> filtro.test(m) && ricerca.corrisponde(testo(m)));
        ricerca.mostraConteggio(righe.getItemCount(), (int) tutti.stream().filter(filtro).count());
        if (puoModificare) {
            colonnaTesserato.setHeader("Tesserato " + anno);
            colonnaQuota.setHeader("Quota " + anno);
            colonnaDonazione.setHeader("Donazione " + anno);
            aggiornaRiepilogo(anno);
        }
    }

    /**
     * Quota dell'anno, tesserati con la quota versata e da versare, soci in regola e donazioni (su tutti gli
     * associati, non solo quelli filtrati).
     */
    private void aggiornaRiepilogo(int anno) {
        Optional<BigDecimal> importo = quotaService.importo(anno);
        long tesserati = tutti.stream().filter(m -> m.isTesserato(anno)).count();
        long versate = tutti.stream().filter(m -> m.isQuotaVersata(anno)).count();
        long daVersare = tutti.stream().filter(m -> daVersare(m, anno)).count();
        long inRegola = tutti.stream().filter(m -> m.isInRegola(anno)).count();
        List<BigDecimal> donazioni = tutti.stream().flatMap(m -> m.donazione(anno).stream()).toList();
        String testo = importo.map(i -> "Quota " + anno + ": " + Formati.euro(i)).orElse("Quota " + anno + " non impostata")
            + " · Tesserati " + tesserati
            + " · Versata da " + versate + importo.map(i -> " (" + Formati.euro(i.multiply(BigDecimal.valueOf(versate))) + ")").orElse("")
            + " · Da versare " + daVersare + importo.map(i -> " (" + Formati.euro(i.multiply(BigDecimal.valueOf(daVersare))) + ")").orElse("")
            + " · " + inRegola + (inRegola == 1 ? " socio in regola" : " soci in regola")
            + (donazioni.isEmpty() ? "" : " · Donazioni " + donazioni.size() + " ("
                + Formati.euro(donazioni.stream().reduce(BigDecimal.ZERO, BigDecimal::add)) + ")");
        // Versamenti per mezzo (solo quelli presenti)
        Map<MezzoPagamentoQuota, Long> perMezzo = new EnumMap<>(MezzoPagamentoQuota.class);
        long senzaMezzo = 0;
        for (Musicista m : tutti) {
            if (m.isQuotaVersata(anno)) {
                MezzoPagamentoQuota mezzo = m.tesseramento(anno).orElseThrow().getMezzo();
                if (mezzo == null) {
                    senzaMezzo++;
                } else {
                    perMezzo.merge(mezzo, 1L, Long::sum);
                }
            }
        }
        StringBuilder mezzi = new StringBuilder();
        perMezzo.forEach((mezzo, n) -> mezzi.append(" · ").append(mezzo.getDescrizione()).append(" ").append(n));
        if (senzaMezzo > 0 && !perMezzo.isEmpty()) {
            mezzi.append(" · Senza mezzo ").append(senzaMezzo);
        }
        riepilogo.setText(testo + mezzi);
    }

    private static String testo(Musicista m) {
        return RicercaRapida.testo(RicercaRapida.testo(m.getUser()), principale(m), secondarie(m));
    }

    private static String principale(Musicista musicista) {
        if (!musicista.isSuona()) {
            return "Non suona";
        }
        return musicista.getSezionePrincipale() == null ? "" : musicista.getSezionePrincipale().getNome();
    }

    private static String secondarie(Musicista musicista) {
        return musicista.getSezioniSecondarie().stream().map(Sezione::getNome).sorted().collect(Collectors.joining(", "));
    }

    private static Badge stato(Musicista musicista) {
        if (musicista.isAttivo()) {
            Badge badge = new Badge("Attivo", VaadinIcon.CHECK.create());
            badge.addThemeVariants(BadgeVariant.SUCCESS);
            return badge;
        }
        return new Badge("Non attivo", VaadinIcon.BAN.create());
    }

    private HorizontalLayout createAzioni(Musicista musicista) {
        HorizontalLayout azioni = ViewSupport.actions(
            ViewSupport.iconButton(VaadinIcon.PENCIL, "Modifica", e -> MusicistaView.apri(musicista.getId())));
        Button invita = InvitoUI.pulsante(musicista.getUser(), this::updateGrid);
        if (invita != null) {
            azioni.add(invita);
        }
        if (puoEliminare) {
            Button elimina = ViewSupport.iconButton(VaadinIcon.TRASH, "Elimina", e -> confermaEliminazione(musicista));
            elimina.addThemeVariants(ButtonVariant.ERROR);
            azioni.add(elimina);
        }
        return azioni;
    }

    /** Si elimina solo la scheda: l'utente resta, senza il ruolo MUSICISTA. */
    private void confermaEliminazione(Musicista musicista) {
        boolean unicoRuolo = musicista.getUser().getRoles().equals(Set.of("MUSICISTA"));
        Dialog conferma = ViewSupport.dialog("Eliminare la scheda musicista?", "460px");
        conferma.add(new Span(musicista.getNomeCompleto() + ": si elimina la scheda musicista con le sue adesioni agli"
            + " eventi, non l'utente, che perde il ruolo MUSICISTA."
            + (unicoRuolo ? " L'utente non avrà più ruoli: se serve, eliminalo da Utenti." : "")));
        Button elimina = new Button("Elimina", e -> {
            try {
                musicistaService.elimina(musicista.getId(), ViewSupport.utente());
                conferma.close();
                updateGrid();
                Notification.show("Scheda musicista eliminata");
            } catch (RuntimeException ex) {
                Notification.show("Impossibile eliminare la scheda: " + ViewSupport.messaggio(ex));
            }
        });
        elimina.addThemeVariants(ButtonVariant.PRIMARY, ButtonVariant.ERROR);
        conferma.getFooter().add(ViewSupport.closeButton(conferma, "Annulla"), elimina);
        conferma.open();
    }

    /**
     * Filtri dall'indirizzo ({@code ?anno=…&quota=in-regola&mezzo=paypal&suona=non-suona&attivi=attivi&tipo=onorario
     * &ordine=registro&cerca=…}, {@code &ultima=ID}).
     */
    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        filtri.leggi(event.getLocation().getQueryParameters(), grid, Musicista::getId, true);
    }

    private void updateGrid() {
        tutti = musicistaService.visibiliA(username);
        if (puoModificare) {
            Integer scelto = filtroAnno.getValue();
            Set<Integer> anni = new TreeSet<>(Comparator.reverseOrder());
            anni.add(Year.now().getValue());
            tutti.forEach(m -> anni.addAll(m.getTesseramenti().keySet()));
            quotaService.elenco().forEach(q -> anni.add(q.getAnno()));
            filtroAnno.setItems(List.copyOf(anni));
            filtroAnno.setValue(scelto);
        }
        righe = grid.setItems(tutti);
        ordina();
        applicaFiltri();
    }
}
