package it.attocchi.views.admin;

import com.vaadin.flow.component.html.Div;
import it.attocchi.entity.TipoSocio;
import it.attocchi.views.SegmentedControl;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.Route;
import it.attocchi.entity.Anagrafica;
import it.attocchi.entity.Musicista;
import it.attocchi.entity.Sezione;
import it.attocchi.entity.Tesseramento;
import it.attocchi.entity.User;
import it.attocchi.service.MusicistaService;
import it.attocchi.service.QuotaAssociativaService;
import it.attocchi.service.SchedeRuoliService;
import it.attocchi.service.SezioneService;
import it.attocchi.service.UserService;
import it.attocchi.views.AnagraficaFields;
import it.attocchi.views.MainLayout;
import it.attocchi.views.Stili;
import it.attocchi.views.UtenteFields;
import it.attocchi.views.ViewSupport;
import jakarta.annotation.security.RolesAllowed;

import java.time.Year;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Scheda di un associato (admin e segreteria), pagina {@code musicisti/<id>} o {@code musicisti/nuovo}: utente e
 * contatti, dati anagrafici, tipo di socio, "Suona nella banda" con le sezioni (principale obbligatoria per chi suona),
 * attivo, note e tesseramento anno per anno con quota associativa e donazione.
 * Un nuovo associato si apre da {@link NuovoMusicistaDialog}: {@code ?utente=<id>} = una persona già presente (stesso
 * utente, anagrafica copiata da una sua scheda), {@code ?nome=…&cognome=…} = nome e cognome già scritti.
 */
@Route(value = "musicisti" + PaginaScheda.MODELLO_ID, layout = MainLayout.class)
@RolesAllowed({"ADMIN", "SEGRETERIA"})
public class MusicistaView extends PaginaScheda {

    private final MusicistaService musicistaService;
    private final SezioneService sezioneService;
    private final UserService userService;
    private final QuotaAssociativaService quotaService;
    private final SchedeRuoliService schedeRuoliService;
    /** Parametri dell'indirizzo di un nuovo musicista. */
    static final String PARAMETRO_UTENTE = "utente";
    static final String PARAMETRO_NOME = "nome";
    static final String PARAMETRO_COGNOME = "cognome";
    private QueryParameters parametri = QueryParameters.empty();
    private Musicista musicista;

    public MusicistaView(MusicistaService musicistaService, SezioneService sezioneService, UserService userService,
                         QuotaAssociativaService quotaService, SchedeRuoliService schedeRuoliService) {
        super(MusicistiView.class, "Torna agli associati");
        this.schedeRuoliService = schedeRuoliService;
        this.quotaService = quotaService;
        this.musicistaService = musicistaService;
        this.sezioneService = sezioneService;
        this.userService = userService;
    }

    /** Apre la scheda del musicista ({@code null} = nuovo). */
    public static void apri(Long id) {
        apri(MusicistaView.class, id);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        parametri = event.getLocation().getQueryParameters();
        super.beforeEnter(event);
    }

    private Optional<String> parametro(String nome) {
        return parametri.getSingleParameter(nome).filter(v -> !v.isBlank());
    }

    @Override
    protected Long idAperto() {
        return musicista != null ? musicista.getId() : null;
    }

    @Override
    protected boolean carica(Optional<Long> id) {
        musicista = id.isPresent() ? musicistaService.findById(id.get()).orElse(null) : new Musicista();
        if (musicista == null) {
            return false;
        }
        User scelto = musicista.getId() != null ? musicista.getUser() : new User();
        Span personaPresente = null;
        if (musicista.getId() == null) {
            User esistente = parametro(PARAMETRO_UTENTE).flatMap(MusicistaView::numero).map(userService::findById).orElse(null);
            if (esistente != null) {
                Optional<Musicista> giaMusicista = musicistaService.perUsername(esistente.getUsername());
                if (giaMusicista.isPresent()) {
                    musicista = giaMusicista.get();
                    scelto = musicista.getUser();
                } else {
                    scelto = esistente;
                    schedeRuoliService.anagraficaDi(esistente.getId()).ifPresent(a -> Anagrafica.copia(a, musicista));
                    List<String> ruoli = SchedeRuoliService.ruoli(esistente);
                    personaPresente = new Span("Persona già presente" + (ruoli.isEmpty() ? "" : " (" + String.join(", ", ruoli) + ")")
                        + ": diventa associato con il suo utente e i suoi dati.");
                    personaPresente.addClassNames(Stili.TESTO_SECONDARIO);
                }
            } else {
                parametro(PARAMETRO_NOME).ifPresent(scelto::setNome);
                parametro(PARAMETRO_COGNOME).ifPresent(scelto::setCognome);
            }
        }
        User user = scelto;
        boolean nuovo = musicista.getId() == null;
        int anno = Year.now().getValue();
        if (nuovo) {
            musicista.getTesseramenti().put(anno, new Tesseramento());
        }

        UtenteFields utente = new UtenteFields(user, userService, true);

        Set<Sezione> scelte = new LinkedHashSet<>(sezioneService.attive());
        scelte.addAll(musicista.getSezioni());
        ComboBox<Sezione> principale = new ComboBox<>("Sezione principale");
        principale.setItems(scelte);
        principale.setItemLabelGenerator(Sezione::getNome);
        principale.setHelperText("Conta in questa sezione negli eventi");
        MultiSelectComboBox<Sezione> secondarie = new MultiSelectComboBox<>("Altre sezioni");
        secondarie.setItems(scelte);
        secondarie.setItemLabelGenerator(Sezione::getNome);
        secondarie.setHelperText("Staff e maestro possono spostarlo in una di queste per un evento");

        IntegerField numeroRegistro = new IntegerField("Numero di registro");
        numeroRegistro.setMin(1);
        numeroRegistro.setHelperText(nuovo ? "Proposto il primo libero; facoltativo" : "Facoltativo, senza doppioni");
        if (nuovo) {
            musicista.setNumeroRegistro(musicistaService.prossimoNumeroRegistro());
        }
        Checkbox attivo = new Checkbox("Attivo");
        attivo.setTooltipText("Solo gli associati attivi che suonano rispondono agli eventi");
        Checkbox suona = new Checkbox("Suona nella banda");
        suona.setTooltipText("Chi suona ha le sezioni e risponde agli eventi; chi non suona (es. socio onorario) no");
        SegmentedControl<TipoSocio> tipoSocio = new SegmentedControl<>("Tipo di socio", List.of(TipoSocio.values()),
            TipoSocio::getDescrizione, TipoSocio::getDescrizione, null);
        tipoSocio.addClassNames("w-80");
        Span etichettaTipo = new Span("Tipo di socio");
        etichettaTipo.addClassNames(Stili.TESTO_SECONDARIO);
        Div tipo = new Div(etichettaTipo, tipoSocio);
        tipo.addClassNames("flex flex-col gap-1");
        TesseramentiFields tesseramenti = new TesseramentiFields(quotaService);
        tesseramenti.leggi(musicista.getTesseramenti());
        TextArea note = new TextArea("Note");
        note.setMaxLength(Musicista.LUNGHEZZA_NOTE);

        Binder<Musicista> binder = new Binder<>(Musicista.class);
        binder.forField(suona).bind(Musicista::isSuona, Musicista::setSuona);
        binder.forField(tipoSocio).bind(Musicista::getTipoSocio, Musicista::setTipoSocio);
        binder.forField(principale)
            .withValidator(s -> s != null || !suona.getValue(), "Scegli la sezione principale")
            .bind(Musicista::getSezionePrincipale, Musicista::setSezionePrincipale);
        binder.forField(secondarie).bind(m -> new HashSet<>(m.getSezioniSecondarie()),
            (m, v) -> m.setSezioniSecondarie(new HashSet<>(v)));
        Long musicistaId = musicista.getId();
        binder.forField(numeroRegistro)
            .withValidator(n -> n == null || n > 0, "Il numero di registro deve essere maggiore di zero")
            .withValidator(n -> musicistaService.numeroRegistroLibero(n, musicistaId), "Numero già di un altro musicista")
            .bind(Musicista::getNumeroRegistro, Musicista::setNumeroRegistro);
        binder.forField(attivo).bind(Musicista::isAttivo, Musicista::setAttivo);
        binder.forField(note).withNullRepresentation("").bind(Musicista::getNote, Musicista::setNote);
        AnagraficaFields<Musicista> anagrafica = new AnagraficaFields<>(binder, false);
        binder.readBean(musicista);

        FormLayout banda = new FormLayout(tipo, numeroRegistro, attivo, suona, principale, secondarie, note);
        banda.setColspan(tipo, 2);
        banda.setColspan(note, 2);
        // Le sezioni solo per chi suona
        principale.setVisible(suona.getValue());
        secondarie.setVisible(suona.getValue());
        principale.setRequiredIndicatorVisible(true);
        suona.addValueChangeListener(e -> {
            principale.setVisible(e.getValue());
            secondarie.setVisible(e.getValue());
            if (!e.getValue()) {
                principale.setInvalid(false);
            }
        });
        VerticalLayout scheda = new VerticalLayout(
            ViewSupport.sezione("Utente e contatti"), new FormLayout(utente.getComponents()),
            ViewSupport.sezione("Dati anagrafici"), new FormLayout(anagrafica.getComponents()),
            ViewSupport.sezione("Associazione e banda"), banda,
            ViewSupport.sezione("Tesseramento, quota associativa e donazioni"), tesseramenti);
        scheda.addClassNames("p-0");
        if (personaPresente != null) {
            scheda.addComponentAsFirst(personaPresente);
        }

        mostra(nuovo ? "Nuovo associato" : musicista.getNomeCompleto(), scheda,
            () -> binder.hasChanges() || utente.hasChanges() || tesseramenti.hasChanges(), () -> {
                boolean valido = binder.validate().isOk() & utente.validate();
                if (!valido || !binder.writeBeanIfValid(musicista) || !utente.writeBeanIfValid(user)) {
                    return null;
                }
                musicista.getTesseramenti().clear();
                musicista.getTesseramenti().putAll(tesseramenti.getValore());
                try {
                    return new Salvato(musicistaService.salva(musicista, user, utente.getPassword()).getId(),
                        "Associato salvato");
                } catch (RuntimeException ex) {
                    Notification.show("Errore nel salvataggio: " + ViewSupport.messaggio(ex));
                    return null;
                }
            });
        return true;
    }

    private static Optional<Long> numero(String testo) {
        try {
            return Optional.of(Long.valueOf(testo));
        } catch (NumberFormatException ex) {
            return Optional.empty();
        }
    }
}
