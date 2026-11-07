package it.attocchi.views;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.checkbox.CheckboxGroup;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.contextmenu.MenuItem;
import com.vaadin.flow.component.contextmenu.SubMenu;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.dataview.GridListDataView;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.menubar.MenuBar;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.timepicker.TimePicker;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.function.SerializableConsumer;
import com.vaadin.flow.function.SerializableFunction;
import com.vaadin.flow.function.SerializablePredicate;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinService;
import it.attocchi.entity.GruppoCorso;
import it.attocchi.entity.Insegnante;
import it.attocchi.entity.Lezione;
import it.attocchi.entity.Luogo;
import it.attocchi.entity.Presenza;
import it.attocchi.security.SecurityService;
import it.attocchi.service.LezioneService;
import it.attocchi.service.LuogoService;
import it.attocchi.service.PresenzaService;
import it.attocchi.views.admin.LezioniView;
import it.attocchi.views.insegnante.LezioniInsegnanteView;
import jakarta.annotation.security.RolesAllowed;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Registro di una lezione (Gestisci presenze) come pagina intera, per l'insegnante del corso, admin e segreteria
 * ({@link LezioneService#perRegistro}): intestazione con "Torna alle lezioni", il registro che scorre e in fondo una
 * barra sempre visibile con le schede della vista ({@link VistaRegistro}: Attuale | Compatta | Tocco sul nome,
 * ricordata sul dispositivo) e i pulsanti della lezione. Dopo Segna completata, Non effettuata, Cambia data o Elimina
 * si torna all'elenco delle lezioni. Indirizzo {@code presenze/<id>}, con {@code ?gruppo=<id>|senza|tutti} per aprire
 * la scheda di un gruppo.
 */
@Route(value = "presenze", layout = MainLayout.class)
@PageTitle("Gestisci presenze")
@RolesAllowed({"ADMIN", "SEGRETERIA", "INSEGNANTE"})
public class RegistroLezioneView extends VerticalLayout implements HasUrlParameter<Long> {

    /** Parametro {@value #PARAMETRO_GRUPPO}: la scheda del gruppo da aprire, il suo id o {@value #SENZA_GRUPPO}. */
    public static final String PARAMETRO_GRUPPO = "gruppo";

    public static final String SENZA_GRUPPO = "senza";

    /** Scheda "Tutti" del registro. */
    static final String TUTTI = "tutti";

    /** Vecchio parametro delle liste ({@code lezioni?lezione=ID}) che ora porta a questa pagina. */
    public static final String PARAMETRO_LEZIONE = "lezione";

    private final LezioneService lezioneService;
    private final PresenzaService presenzaService;
    private final String username;
    private final boolean staff;
    private Lezione lezione;
    private List<GruppoCorso> gruppiDelCorso = List.of();
    /** Scheda del gruppo aperta, tenuta al cambio di vista. */
    private String schedaAperta;
    private final Div intestazione = new Div();
    private final Div contenuto = new Div();
    private final Div barra = new Div();
    private final Schede<VistaRegistro> schedeVista = new Schede<>("Vista del registro",
        List.of(VistaRegistro.values()), VistaRegistro::getEtichetta, v -> "Vista del registro: " + v.getEtichetta());

    public RegistroLezioneView(LezioneService lezioneService, PresenzaService presenzaService,
                               SecurityService securityService) {
        this.lezioneService = lezioneService;
        this.presenzaService = presenzaService;
        this.username = securityService.getUsername().orElse("");
        this.staff = securityService.hasRole("ADMIN") || securityService.hasRole("SEGRETERIA");
        // Colonna a tutta altezza: il registro scorre, intestazione e barra in fondo restano sempre visibili.
        // box-border: senza preflight i Div sono content-box e w-full + px-4 sborderebbe di 32px a destra
        addClassNames("size-full p-0 gap-0");
        intestazione.addClassNames("flex-none w-full box-border flex flex-col gap-1 px-4 pt-3 pb-2");
        contenuto.addClassNames("grow min-h-0 w-full box-border overflow-auto flex flex-col gap-3 px-4 pb-4");
        barra.addClassNames("flex-none w-full box-border flex flex-col gap-2 px-4 py-2 border-t border-(--vaadin-border-color-secondary)"
            + " bg-(--vaadin-background-color)");
        schedeVista.setValue(VistaRegistro.corrente());
        schedeVista.addValueChangeListener(e -> {
            if (e.isFromClient()) {
                VistaRegistro.salva(e.getValue());
            }
            costruisci();
        });
        add(intestazione, contenuto, barra);
        // La vista scelta su questo dispositivo arriva dal browser dopo la prima costruzione
        addAttachListener(e -> VistaRegistro.carica(e.getUI(), vista -> {
            if (vista != schedeVista.getValue()) {
                schedeVista.setValue(vista);
            }
        }));
    }

    /** Apre il registro della lezione, sulla scheda del gruppo indicato ({@code null} = la prima). */
    public static void apri(Long lezioneId, String scheda) {
        UI.getCurrentOrThrow().navigate(RegistroLezioneView.class, lezioneId,
            scheda != null ? QueryParameters.of(PARAMETRO_GRUPPO, scheda) : QueryParameters.empty());
    }

    /**
     * Vecchi indirizzi delle liste ({@code ?lezione=ID&gruppo=…}, da calendario e Home): porta alla pagina del
     * registro. Da chiamare nel {@code beforeEnter} delle viste delle lezioni.
     */
    public static void inoltra(com.vaadin.flow.router.BeforeEnterEvent event) {
        QueryParameters parametri = event.getLocation().getQueryParameters();
        parametri.getSingleParameter(PARAMETRO_LEZIONE).flatMap(RegistroLezioneView::id).ifPresent(id -> {
            String scheda = parametri.getSingleParameter(PARAMETRO_GRUPPO).orElse(null);
            event.forwardTo("presenze/" + id, scheda != null ? QueryParameters.of(PARAMETRO_GRUPPO, scheda) : QueryParameters.empty());
        });
    }

    private static Optional<Long> id(String valore) {
        try {
            return Optional.of(Long.valueOf(valore));
        } catch (NumberFormatException ex) {
            return Optional.empty();
        }
    }

    @Override
    public void setParameter(BeforeEvent event, Long lezioneId) {
        Optional<Lezione> trovata = lezioneId != null ? lezioneService.perRegistro(lezioneId, username) : Optional.empty();
        if (trovata.isEmpty()) {
            if (staff) {
                event.forwardTo(LezioniView.class);
            } else {
                event.forwardTo(LezioniInsegnanteView.class);
            }
            Notification.show("Lezione non trovata tra le tue lezioni");
            return;
        }
        lezione = trovata.get();
        gruppiDelCorso = lezioneService.gruppiPerCorso().getOrDefault(lezione.getCorso().getId(), List.of());
        schedaAperta = event.getLocation().getQueryParameters().getSingleParameter(PARAMETRO_GRUPPO).orElse(null);
        costruisciIntestazione();
        costruisci();
    }

    /** Torna all'elenco con gli ultimi filtri usati, sulla lezione di questo registro ({@link ElencoLezioni#ritorno}). */
    private void tornaAlleLezioni() {
        Class<? extends Component> elenco = staff ? LezioniView.class : LezioniInsegnanteView.class;
        UI.getCurrentOrThrow().navigate(elenco, ElencoLezioni.ritorno(elenco, lezione.getId()));
    }

    private void costruisciIntestazione() {
        intestazione.removeAll();
        Button torna = new Button("Torna alle lezioni", VaadinIcon.ARROW_LEFT.create(), e -> tornaAlleLezioni());
        torna.addThemeVariants(ButtonVariant.TERTIARY);
        torna.addClassNames("self-start -ml-2");
        H2 titolo = new H2(lezione.getCorso().getNome());
        titolo.addClassNames("m-0 text-(length:--aura-font-size-xl)");
        Span dettaglio = new Span("Lezione " + numero(lezione) + " · " + Formati.data(lezione.getData()));
        dettaglio.addClassNames(Stili.TESTO_SECONDARIO);
        Div riga = new Div(dettaglio, ElencoLezioni.createStatoBadge(lezione));
        riga.addClassNames("flex flex-wrap items-center gap-2");
        intestazione.add(torna, titolo, riga);
    }

    /** Contenuto e barra in fondo secondo lo stato della lezione e la vista scelta. */
    private void costruisci() {
        if (lezione == null) {
            return;
        }
        contenuto.removeAll();
        barra.removeAll();
        if (lezione.isNonEffettuata()) {
            costruisciNonEffettuata();
            return;
        }
        List<Insegnante> insegnanti = lezione.getCorso().getInsegnanti();
        Map<Long, GruppoCorso> gruppi = lezioneService.gruppiDeiPartecipanti(lezione.getCorso().getId());
        List<Presenza> presenze = lezioneService.presenzeInOrdine(lezione.getId());
        Div pulsanti = new Div();
        pulsanti.addClassNames("flex flex-wrap items-center gap-2");
        if (schedeVista.getValue() == VistaRegistro.ATTUALE) {
            costruisciAttuale(insegnanti, gruppi, presenze, pulsanti);
        } else {
            costruisciCompatto(insegnanti, gruppi, presenze, pulsanti);
        }
        barra.add(schedeVista);
        if (pulsanti.getComponentCount() > 0) {
            barra.add(pulsanti);
        }
    }

    /** Lezione non effettuata: le presenze non contano, niente registro; ripristino o recupero. */
    private void costruisciNonEffettuata() {
        Span avviso = new Span("Lezione non effettuata" + (lezione.getMotivoNonEffettuata() != null
            ? ": " + lezione.getMotivoNonEffettuata() : ""));
        avviso.addClassNames(Stili.TESTO_SECONDARIO);
        contenuto.add(avviso, createNoteLezione(lezione));
        Optional<Lezione> recupero = lezioneService.recuperoDi(lezione.getId());
        if (recupero.isPresent()) {
            contenuto.add(new Span("Recuperata il " + Formati.data(recupero.get().getData())));
            barra.setVisible(false);
            return;
        }
        Button ripristina = new Button("Ripristina", VaadinIcon.ROTATE_LEFT.create(),
            e -> esegui(() -> lezioneService.ripristina(lezione.getId(), username), "Lezione ripristinata"));
        Button recupera = new Button("Recupera", VaadinIcon.PLUS.create(),
            e -> NuovaLezioneDialog.apri(List.of(lezione.getCorso()), lezione, lezioneService, username, this::tornaAlleLezioni));
        recupera.addThemeVariants(ButtonVariant.PRIMARY);
        Div pulsanti = new Div(ripristina, recupera);
        pulsanti.addClassNames("flex flex-wrap items-center gap-2");
        barra.add(pulsanti);
    }

    /** Vista attuale: insegnanti presenti, tabella degli allievi (card su smartphone), prove, luogo e note. */
    private void costruisciAttuale(List<Insegnante> insegnanti, Map<Long, GruppoCorso> gruppi, List<Presenza> presenze,
                                   Div pulsanti) {
        if (insegnanti.size() == 2) {
            contenuto.add(ViewSupport.sezione("Insegnanti presenti"), createInsegnantiPresenti(lezione, insegnanti));
        } else if (insegnanti.size() > 2) {
            contenuto.add(ViewSupport.sezione("Insegnanti presenti"), createCaselleInsegnanti(lezione, insegnanti));
        }
        contenuto.add(ViewSupport.sezione("Allievi"));

        Grid<Presenza> gridPresenze = new Grid<>(Presenza.class, false);
        gridPresenze.addColumn(p -> p.getAllievo().getNomeCompleto()).setHeader("Allievo");
        // Il gruppo dell'allievo, solo nei corsi che hanno gruppi
        SerializableFunction<Presenza, String> gruppo = p -> Formati.gruppo(gruppi.get(p.getAllievo().getId()));
        gridPresenze.addColumn(gruppo::apply).setHeader("Gruppo").setAutoWidth(true).setFlexGrow(0)
            .setVisible(!gruppi.isEmpty());
        gridPresenze.addComponentColumn(this::createStatoPresenza).setHeader("Stato").setWidth("20rem").setFlexGrow(0);
        gridPresenze.addComponentColumn(this::createNotePresenza).setHeader("Note");
        CardMobile.per(gridPresenze)
            .titolo(p -> p.getAllievo().getNomeCompleto())
            .sottotitolo(p -> gruppi.containsKey(p.getAllievo().getId()) ? "Gruppo " + gruppo.apply(p) : null)
            .campo("Stato", this::createStatoPresenza)
            .campo("Note", this::createNotePresenza)
            .applica();
        // Tutte le righe: scorre la pagina, non la tabella
        gridPresenze.setAllRowsVisible(true);
        GridListDataView<Presenza> righe = gridPresenze.setItems(presenze);
        schedePerGruppo(presenze, gruppi, righe::setFilter, schedaAperta, s -> schedaAperta = s).ifPresent(contenuto::add);
        contenuto.add(gridPresenze);
        // Chi fa la prova senza essere iscritto: sotto gli allievi, fuori dalle schede dei gruppi
        contenuto.add(ViewSupport.sezione("Lezione di prova"), createProve(lezione));
        contenuto.add(ViewSupport.sezione("Luogo e note della lezione"), createLuogoLezione(lezione), createNoteLezione(lezione));

        if (!lezione.isCompletata()) {
            // Il cambio data solo ad admin e segreteria
            if (lezioneService.puoSpostare(username)) {
                pulsanti.add(new Button("Cambia data", VaadinIcon.CALENDAR.create(), e -> apriCambiaData(lezione)));
            }
            if (lezione.isAggiunta()) {
                // Le lezioni aggiunte a mano non si segnano non effettuate: si eliminano (insegnante o admin)
                if (lezioneService.puoEliminare(lezione.getCorso(), username)) {
                    Button elimina = new Button("Elimina", VaadinIcon.TRASH.create(), e -> confermaEliminazione(lezione));
                    elimina.addThemeVariants(ButtonVariant.ERROR);
                    pulsanti.add(elimina);
                }
            } else {
                pulsanti.add(new Button("Non effettuata", VaadinIcon.BAN.create(), e -> apriNonEffettuata(lezione)));
            }
            pulsanti.add(pulsanteCompleta());
        }
    }

    /**
     * Viste Compatta e Tocco sul nome ({@link RegistroCompatto}): l'elenco degli allievi con le schede dei gruppi; in
     * fondo "Altro" (insegnanti presenti, lezione di prova, luogo e note in dialog, azioni sulla lezione) e
     * "Segna completata".
     */
    private void costruisciCompatto(List<Insegnante> insegnanti, Map<Long, GruppoCorso> gruppi, List<Presenza> presenze,
                                    Div pulsanti) {
        RegistroCompatto registro = new RegistroCompatto(presenze, schedeVista.getValue(), presenzaService);
        schedePerGruppo(presenze, gruppi, registro::filtra, schedaAperta, s -> schedaAperta = s).ifPresent(contenuto::add);
        contenuto.add(registro);

        MenuBar menu = new MenuBar();
        MenuItem altro = menu.addItem("Altro");
        altro.setAriaLabel("Altro: insegnanti, prove, luogo, note e azioni sulla lezione");
        SubMenu voci = altro.getSubMenu();
        if (insegnanti.size() >= 2) {
            voci.addItem("Insegnanti presenti", e -> apriSezione("Insegnanti presenti", insegnanti.size() == 2
                ? createInsegnantiPresenti(lezione, insegnanti) : createCaselleInsegnanti(lezione, insegnanti)));
        }
        int prove = lezioneService.prove(lezione.getId()).size();
        voci.addItem("Lezione di prova" + (prove > 0 ? " (" + prove + ")" : ""),
            e -> apriSezione("Lezione di prova", createProve(lezione)));
        voci.addItem("Luogo e note della lezione",
            e -> apriSezione("Luogo e note della lezione", createLuogoLezione(lezione), createNoteLezione(lezione)));
        if (!lezione.isCompletata()) {
            if (lezioneService.puoSpostare(username)) {
                voci.addItem("Cambia data", e -> apriCambiaData(lezione));
            }
            if (!lezione.isAggiunta()) {
                voci.addItem("Non effettuata", e -> apriNonEffettuata(lezione));
            } else if (lezioneService.puoEliminare(lezione.getCorso(), username)) {
                voci.addItem("Elimina", e -> confermaEliminazione(lezione));
            }
        }
        pulsanti.add(menu);
        if (!lezione.isCompletata()) {
            Button completa = pulsanteCompleta();
            completa.addClassNames("grow");
            pulsanti.add(completa);
        }
    }

    private Button pulsanteCompleta() {
        Button completa = new Button("Segna completata", VaadinIcon.CHECK.create(),
            e -> esegui(() -> lezioneService.completa(lezione.getId(), username), "Lezione completata"));
        completa.addThemeVariants(ButtonVariant.PRIMARY, ButtonVariant.SUCCESS);
        return completa;
    }

    /** Sezione secondaria del registro compatto in un dialog a parte, salvata subito come nel registro normale. */
    private void apriSezione(String titolo, Component... contenuto) {
        Dialog dialog = ViewSupport.dialog(titolo, "480px");
        dialog.add(contenuto);
        dialog.getFooter().add(ViewSupport.closeButton(dialog, "Chiudi"));
        dialog.open();
    }

    /** Persone in prova alla lezione con il pulsante per aggiungerne. */
    private Div createProve(Lezione lezione) {
        Div prove = new Div();
        prove.addClassNames("flex flex-col gap-2");
        Div elenco = new Div();
        elenco.addClassNames("flex flex-col gap-2");
        Button aggiungiProva = new Button("Aggiungi in prova", VaadinIcon.PLUS.create(),
            e -> apriNuovaProva(lezione, () -> mostraProve(lezione, elenco)));
        mostraProve(lezione, elenco);
        prove.add(elenco, aggiungiProva);
        return prove;
    }

    /**
     * Sposta la lezione da fare a un'altra data e orario: stessi partecipanti e numero; in un giorno festivo un
     * avviso, se il corso ha già una lezione quel giorno il service la rifiuta.
     */
    private void apriCambiaData(Lezione lezione) {
        Dialog dialog = ViewSupport.dialog("Cambia data della lezione " + numero(lezione), "480px");
        DatePicker data = ViewSupport.datePicker("Data");
        TimePicker orario = ViewSupport.timePicker("Orario");
        Span avvisoFestivita = NuovaLezioneDialog.avvisoFestivita(data, "spostare");
        Binder<NuovaLezioneDialog.DataEOrario> binder = NuovaLezioneDialog.binder(data, orario);
        NuovaLezioneDialog.DataEOrario valori = new NuovaLezioneDialog.DataEOrario();
        valori.setData(lezione.getData());
        valori.setOrario(lezione.getOrarioInizio());
        binder.readBean(valori);

        Span info = new Span(lezione.isSpostata()
            ? "Data del calendario del corso: " + Formati.data(lezione.getDataOriginale()) + "."
            : "Partecipanti e numero della lezione restano gli stessi.");
        info.addClassNames(Stili.TESTO_SECONDARIO);
        Button salva = new Button("Salva", e -> {
            if (!binder.writeBeanIfValid(valori)) {
                return;
            }
            try {
                lezioneService.sposta(lezione.getId(), valori.getData(), valori.getOrario(), username);
            } catch (RuntimeException ex) {
                Notification.show(ex.getMessage());
                return;
            }
            dialog.close();
            tornaAlleLezioni();
            Notification.show("Lezione spostata a " + Formati.data(valori.getData()));
        });
        salva.addThemeVariants(ButtonVariant.PRIMARY);
        dialog.add(new FormLayout(data, orario, avvisoFestivita), info);
        dialog.getFooter().add(ViewSupport.closeButton(dialog, "Annulla"), salva);
        dialog.open();
    }

    private void confermaEliminazione(Lezione lezione) {
        Dialog conferma = ViewSupport.dialog("Eliminare la lezione?", "420px");
        conferma.add(new Span(lezione.getCorso().getNome() + " – lezione " + lezione.getNumeroLezione()
            + " del " + Formati.data(lezione.getData()) + ", con le sue presenze"));
        Button elimina = new Button("Elimina", e -> {
            conferma.close();
            esegui(() -> lezioneService.eliminaAggiunta(lezione.getId(), username), "Lezione eliminata");
        });
        elimina.addThemeVariants(ButtonVariant.PRIMARY, ButtonVariant.ERROR);
        conferma.getFooter().add(ViewSupport.closeButton(conferma, "Annulla"), elimina);
        conferma.open();
    }

    /** Numero della lezione, con l'indicazione delle lezioni di recupero e di quelle aggiunte. */
    private String numero(Lezione lezione) {
        String numero = Formati.numeroLezione(lezione, gruppiDelCorso);
        if (lezione.getRecuperoDi() != null) {
            return numero + " · Recupero";
        }
        return lezione.isAggiunta() ? numero + " · Aggiunta" : numero;
    }

    /** Elenco delle persone in prova alla lezione, ognuna con il pulsante per toglierla. */
    private void mostraProve(Lezione lezione, Div contenitore) {
        contenitore.removeAll();
        var prove = lezioneService.prove(lezione.getId());
        if (prove.isEmpty()) {
            Span vuoto = new Span("Nessuno in prova. Aggiungi chi fa una lezione di prova senza essere iscritto al corso.");
            vuoto.addClassNames(Stili.TESTO_SECONDARIO);
            contenitore.add(vuoto);
        }
        for (var prova : prove) {
            Button togli = ViewSupport.iconButton(VaadinIcon.TRASH, "Togli " + prova.getNomeCompleto(), e -> {
                try {
                    lezioneService.eliminaProva(prova.getId(), username);
                } catch (RuntimeException ex) {
                    Notification.show(ex.getMessage());
                    return;
                }
                mostraProve(lezione, contenitore);
            });
            togli.addThemeVariants(ButtonVariant.ERROR);
            Span nome = new Span(prova.getNomeCompleto());
            nome.addClassNames("grow");
            HorizontalLayout riga = new HorizontalLayout(nome, togli);
            riga.addClassNames("w-full items-center");
            contenitore.add(riga);
        }
    }

    /** Nome e cognome (obbligatori) di chi fa la prova; dopo il salvataggio aggiorna l'elenco del registro. */
    private void apriNuovaProva(Lezione lezione, Runnable dopo) {
        Dialog dialog = ViewSupport.dialog("Aggiungi in prova", "420px");
        TextField nome = new TextField("Nome");
        TextField cognome = new TextField("Cognome");
        for (TextField campo : List.of(nome, cognome)) {
            campo.setMaxLength(it.attocchi.entity.ProvaLezione.LUNGHEZZA_NOME);
            campo.addClassNames("w-full");
        }
        Span spiegazione = new Span("Chi fa la prova non diventa iscritto al corso: compare solo in questa lezione.");
        spiegazione.addClassNames(Stili.TESTO_SECONDARIO);
        NuovaProva nuova = new NuovaProva();
        Binder<NuovaProva> binder = new Binder<>();
        binder.forField(nome).asRequired("Inserisci il nome").bind(NuovaProva::getNome, NuovaProva::setNome);
        binder.forField(cognome).asRequired("Inserisci il cognome").bind(NuovaProva::getCognome, NuovaProva::setCognome);
        Button aggiungi = new Button("Aggiungi", e -> {
            if (!binder.writeBeanIfValid(nuova)) {
                return;
            }
            try {
                lezioneService.aggiungiProva(lezione.getId(), nuova.getNome(), nuova.getCognome(), username);
            } catch (RuntimeException ex) {
                Notification.show(ex.getMessage());
                return;
            }
            dialog.close();
            dopo.run();
        });
        aggiungi.addThemeVariants(ButtonVariant.PRIMARY);
        dialog.add(spiegazione, nome, cognome);
        dialog.getFooter().add(ViewSupport.closeButton(dialog, "Annulla"), aggiungi);
        dialog.open();
        nome.focus();
    }

    /** Valori del dialog "Aggiungi in prova". */
    private static class NuovaProva {
        private String nome = "";
        private String cognome = "";

        String getNome() { return nome; }
        void setNome(String nome) { this.nome = nome; }
        String getCognome() { return cognome; }
        void setCognome(String cognome) { this.cognome = cognome; }
    }

    /** Conferma con motivo facoltativo prima di segnare la lezione come non effettuata. */
    private void apriNonEffettuata(Lezione lezione) {
        Dialog dialog = ViewSupport.dialog("Lezione non effettuata", "420px");
        TextField motivo = new TextField("Motivo");
        motivo.setPlaceholder("es. insegnante assente");
        motivo.addClassNames("w-full");
        Button conferma = new Button("Segna non effettuata", e -> {
            dialog.close();
            esegui(() -> lezioneService.segnaNonEffettuata(lezione.getId(), motivo.getValue(), username),
                "Lezione segnata come non effettuata");
        });
        conferma.addThemeVariants(ButtonVariant.PRIMARY);
        dialog.add(new Span("Le presenze di questa lezione non verranno conteggiate."), motivo);
        dialog.getFooter().add(ViewSupport.closeButton(dialog, "Annulla"), conferma);
        dialog.open();
    }

    /** Esegue l'operazione e torna all'elenco delle lezioni con la conferma; in caso di errore mostra il messaggio. */
    private void esegui(Runnable operazione, String conferma) {
        try {
            operazione.run();
        } catch (RuntimeException ex) {
            Notification.show(ex.getMessage());
            return;
        }
        tornaAlleLezioni();
        Notification.show(conferma);
    }

    /**
     * Schede che filtrano il registro per gruppo: una per ogni gruppo con allievi alla lezione (in ordine di giorno e
     * orario, con il numero di allievi), "Senza gruppo" se c'è chi non ne ha e "Tutti"; si apre sulla scheda
     * {@code scheda} ({@link #PARAMETRO_GRUPPO}) se c'è, altrimenti sul primo gruppo.
     * Vuoto se la lezione non ha almeno due schede di gruppo (corso senza gruppi o un solo gruppo per tutti).
     */
    private static Optional<Tabs> schedePerGruppo(List<Presenza> presenze, Map<Long, GruppoCorso> gruppi,
                                                  SerializableConsumer<SerializablePredicate<Presenza>> filtra,
                                                  String scheda, SerializableConsumer<String> aperta) {
        Map<GruppoCorso, Long> perGruppo = new TreeMap<>(GruppoCorso.PER_GIORNO.thenComparing(GruppoCorso::getId));
        long senzaGruppo = 0;
        for (Presenza presenza : presenze) {
            GruppoCorso gruppo = gruppi.get(presenza.getAllievo().getId());
            if (gruppo != null) {
                perGruppo.merge(gruppo, 1L, Long::sum);
            } else {
                senzaGruppo++;
            }
        }
        if (perGruppo.size() + (senzaGruppo > 0 ? 1 : 0) < 2) {
            return Optional.empty();
        }
        Tabs schede = new Tabs();
        schede.getElement().setAttribute("aria-label", "Gruppi della lezione");
        Map<Tab, SerializablePredicate<Presenza>> filtri = new LinkedHashMap<>();
        Map<Tab, String> chiavi = new LinkedHashMap<>();
        Tab[] iniziale = new Tab[1];
        perGruppo.forEach((gruppo, numero) -> {
            String nome = gruppo.getNome() != null && !gruppo.getNome().isBlank() ? gruppo.getNome() : Formati.giorno(gruppo.getGiorno());
            Tab tab = new Tab(nome + (gruppo.getOrario() != null ? " " + Formati.ora(gruppo.getOrario()) : "") + " (" + numero + ")");
            filtri.put(tab, p -> gruppo.equals(gruppi.get(p.getAllievo().getId())));
            chiavi.put(tab, String.valueOf(gruppo.getId()));
            if (String.valueOf(gruppo.getId()).equals(scheda)) {
                iniziale[0] = tab;
            }
        });
        if (senzaGruppo > 0) {
            Tab tab = new Tab("Senza gruppo (" + senzaGruppo + ")");
            filtri.put(tab, p -> !gruppi.containsKey(p.getAllievo().getId()));
            chiavi.put(tab, SENZA_GRUPPO);
            if (SENZA_GRUPPO.equals(scheda)) {
                iniziale[0] = tab;
            }
        }
        Tab tutti = new Tab("Tutti (" + presenze.size() + ")");
        filtri.put(tutti, p -> true);
        chiavi.put(tutti, TUTTI);
        if (TUTTI.equals(scheda)) {
            iniziale[0] = tutti;
        }
        filtri.keySet().forEach(schede::add);
        schede.addSelectedChangeListener(e -> {
            filtra.accept(filtri.get(e.getSelectedTab()));
            aperta.accept(chiavi.get(e.getSelectedTab()));
        });
        Tab selezionata = iniziale[0] != null ? iniziale[0] : filtri.keySet().iterator().next();
        schede.setSelectedTab(selezionata);
        filtra.accept(filtri.get(selezionata));
        aperta.accept(chiavi.get(selezionata));
        return Optional.of(schede);
    }

    /**
     * Note della lezione per lo staff e per allievi e genitori, salvate subito all'uscita dal campo; in caso di
     * errore un avviso e il campo torna al valore precedente.
     */
    private FormLayout createNoteLezione(Lezione lezione) {
        TextArea staff = areaNote("Note per lo staff", "Visibili solo ad admin, segreteria e insegnanti del corso",
            lezione.getNote());
        TextArea pubbliche = areaNote("Note per allievi e genitori", "Visibili ad allievi e genitori nel calendario",
            lezione.getNotePubbliche());
        for (TextArea area : List.of(staff, pubbliche)) {
            area.addValueChangeListener(e -> {
                if (!e.isFromClient()) {
                    return;
                }
                try {
                    lezioneService.impostaNote(lezione.getId(), staff.getValue(), pubbliche.getValue(), username);
                    // La lezione in memoria tiene le note, per i dialog riaperti senza ricaricare la pagina
                    lezione.setNote(staff.getValue().isBlank() ? null : staff.getValue().strip());
                    lezione.setNotePubbliche(pubbliche.getValue().isBlank() ? null : pubbliche.getValue().strip());
                } catch (RuntimeException ex) {
                    Notification.show("Errore nel salvataggio delle note: " + ex.getMessage());
                    area.setValue(e.getOldValue());
                }
            });
        }
        FormLayout form = new FormLayout(staff, pubbliche);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 1), new FormLayout.ResponsiveStep("500px", 2));
        return form;
    }

    /**
     * Luogo della lezione, salvato subito: proposti prima i luoghi abilitati del corso, poi gli altri attivi; vuoto =
     * il luogo del corso. In caso di errore un avviso e il campo torna al valore precedente.
     */
    private ComboBox<Luogo> createLuogoLezione(Lezione lezione) {
        ComboBox<Luogo> campo = new ComboBox<>("Luogo");
        // Come InvioEmailDialog: il service senza passarlo ai costruttori delle due viste
        LuogoService luogoService = VaadinService.getCurrent().getInstantiator().getOrCreate(LuogoService.class);
        campo.setItems(luogoService.sceltePerLezione(lezione));
        campo.setItemLabelGenerator(Luogo::getNome);
        campo.setClearButtonVisible(true);
        Luogo delCorso = lezione.getCorso().getLuogo();
        campo.setPlaceholder(delCorso != null ? delCorso.getNome() : "Nessun luogo");
        campo.setHelperText(delCorso != null ? "Vuoto = luogo del corso (" + delCorso.getNome() + ")"
            : "Il corso non ha un luogo predefinito");
        campo.setValue(lezione.getLuogo());
        campo.addClassNames("w-full sm:w-80");
        campo.addValueChangeListener(e -> {
            if (!e.isFromClient()) {
                return;
            }
            try {
                lezioneService.impostaLuogo(lezione.getId(), e.getValue() != null ? e.getValue().getId() : null, username);
                // Come per le note: la lezione in memoria tiene il luogo
                lezione.setLuogo(e.getValue() == null || e.getValue().equals(delCorso) ? null : e.getValue());
            } catch (RuntimeException ex) {
                Notification.show("Errore nel salvataggio del luogo: " + ex.getMessage());
                campo.setValue(e.getOldValue());
            }
        });
        return campo;
    }

    private static TextArea areaNote(String etichetta, String aiuto, String valore) {
        TextArea area = new TextArea(etichetta);
        area.setHelperText(aiuto);
        area.setMaxLength(Lezione.LUNGHEZZA_NOTE);
        area.setValue(valore != null ? valore : "");
        return area;
    }

    /** Scelta degli insegnanti presenti a una lezione di un corso con due insegnanti. */
    private record SceltaInsegnanti(String etichetta, String descrizione, Set<Long> ids) {
    }

    /** "Entrambi / Solo X / Solo Y", salvato subito; in caso di errore torna al valore precedente. */
    private SegmentedControl<SceltaInsegnanti> createInsegnantiPresenti(Lezione lezione, List<Insegnante> insegnanti) {
        Insegnante primo = insegnanti.get(0);
        Insegnante secondo = insegnanti.get(1);
        List<SceltaInsegnanti> scelte = List.of(
            new SceltaInsegnanti("Entrambi", "Presenti entrambi gli insegnanti", Set.of(primo.getId(), secondo.getId())),
            new SceltaInsegnanti("Solo " + breve(primo), "Presente solo " + primo.getNomeCompleto(), Set.of(primo.getId())),
            new SceltaInsegnanti("Solo " + breve(secondo), "Presente solo " + secondo.getNomeCompleto(), Set.of(secondo.getId())));
        SegmentedControl<SceltaInsegnanti> controllo = new SegmentedControl<>("Insegnanti presenti", scelte,
            SceltaInsegnanti::etichetta, SceltaInsegnanti::descrizione, null);
        Set<Long> presenti = lezione.getInsegnantiPresenti().stream().map(Insegnante::getId).collect(Collectors.toSet());
        scelte.stream().filter(scelta -> scelta.ids().equals(presenti)).findFirst().ifPresent(controllo::setValue);
        controllo.addValueChangeListener(e -> {
            if (!e.isFromClient() || e.getValue() == null) {
                return;
            }
            try {
                lezioneService.impostaInsegnantiPresenti(lezione.getId(), e.getValue().ids(), username);
            } catch (RuntimeException ex) {
                Notification.show("Errore nel salvataggio degli insegnanti presenti: " + ex.getMessage());
                controllo.setValue(e.getOldValue());
            }
        });
        return controllo;
    }

    /**
     * Con più di due insegnanti, una casella per insegnante del corso, salvata subito; almeno uno deve restare
     * presente: togliendo l'ultimo la casella torna spuntata con un avviso.
     */
    private CheckboxGroup<Insegnante> createCaselleInsegnanti(Lezione lezione, List<Insegnante> insegnanti) {
        CheckboxGroup<Insegnante> caselle = new CheckboxGroup<>();
        caselle.setAriaLabel("Insegnanti presenti");
        caselle.setItems(insegnanti);
        caselle.setItemLabelGenerator(Insegnante::getNomeCompleto);
        caselle.setValue(insegnanti.stream().filter(lezione.getInsegnantiPresenti()::contains).collect(Collectors.toSet()));
        caselle.addValueChangeListener(e -> {
            if (!e.isFromClient()) {
                return;
            }
            if (e.getValue().isEmpty()) {
                Notification.show("Almeno un insegnante deve essere presente");
                caselle.setValue(e.getOldValue());
                return;
            }
            try {
                lezioneService.impostaInsegnantiPresenti(lezione.getId(),
                    e.getValue().stream().map(Insegnante::getId).collect(Collectors.toSet()), username);
            } catch (RuntimeException ex) {
                Notification.show("Errore nel salvataggio degli insegnanti presenti: " + ex.getMessage());
                caselle.setValue(e.getOldValue());
            }
        });
        return caselle;
    }

    /** Cognome dell'insegnante per le etichette brevi (il nome completo se manca). */
    private static String breve(Insegnante insegnante) {
        return insegnante.getUser() != null && insegnante.getUser().getCognome() != null
            ? insegnante.getUser().getCognome() : insegnante.getNomeCompleto();
    }

    private StatoPresenzaToggle createStatoPresenza(Presenza presenza) {
        StatoPresenzaToggle stato = new StatoPresenzaToggle();
        stato.setValue(presenza.getStato());
        stato.addValueChangeListener(e -> salva(presenza, p -> p.setStato(e.getValue())));
        return stato;
    }

    private TextField createNotePresenza(Presenza presenza) {
        TextField note = new TextField();
        note.addClassNames("w-full");
        note.setAriaLabel("Note per " + presenza.getAllievo().getNomeCompleto());
        note.setPlaceholder("Note");
        note.setValue(presenza.getNote() != null ? presenza.getNote() : "");
        note.addValueChangeListener(e -> salva(presenza, p -> p.setNote(e.getValue())));
        return note;
    }

    /** Salva subito la modifica; il riscontro è lo stato visibile nella riga, la notifica solo in caso di errore. */
    private void salva(Presenza presenza, Consumer<Presenza> modifica) {
        modifica.accept(presenza);
        try {
            presenzaService.save(presenza);
        } catch (RuntimeException ex) {
            Notification.show("Errore nel salvataggio della presenza di "
                + presenza.getAllievo().getNomeCompleto() + ": " + ex.getMessage());
        }
    }
}
