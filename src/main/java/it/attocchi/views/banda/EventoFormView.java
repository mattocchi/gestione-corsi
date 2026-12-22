package it.attocchi.views.banda;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;
import it.attocchi.entity.Evento;
import it.attocchi.entity.EventoData;
import it.attocchi.entity.Sezione;
import it.attocchi.entity.StatoEvento;
import it.attocchi.security.SecurityService;
import it.attocchi.service.EventoService.DataEvento;
import it.attocchi.service.EventoService.DatiEvento;
import it.attocchi.service.EventoService;
import it.attocchi.service.SezioneService;
import it.attocchi.views.Formati;
import it.attocchi.views.MainLayout;
import it.attocchi.views.SegmentedControl;
import it.attocchi.views.Stili;
import it.attocchi.views.ViewSupport;
import jakarta.annotation.security.RolesAllowed;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Creazione e modifica di un evento (admin, segreteria, maestro): nome, luogo, descrizione, date con orari facoltativi,
 * termine adesioni e minimo per sezione (predefinito quello della sezione). Pagine {@code eventi/nuovo} e
 * {@code eventi/<id>/modifica}.
 */
@Route(value = "eventi/:" + EventoFormView.PARAMETRO_ID + "([0-9]+)/modifica", layout = MainLayout.class)
@RouteAlias(value = "eventi/nuovo", layout = MainLayout.class)
@RolesAllowed({"ADMIN", "SEGRETERIA", "MAESTRO"})
public class EventoFormView extends VerticalLayout implements BeforeEnterObserver, HasDynamicTitle {

    static final String PARAMETRO_ID = "id";

    private final EventoService eventoService;
    private final SezioneService sezioneService;
    private final String username;
    private final H2 titolo = new H2();
    private final TextField nome = new TextField("Nome dell'evento");
    private final TextField luogo = new TextField("Luogo");
    private final TextArea descrizione = new TextArea("Descrizione");
    private final DatePicker termine = ViewSupport.datePicker("Termine adesioni");
    private final SegmentedControl<StatoEvento> stato = new SegmentedControl<>("Stato dell'evento",
        List.of(StatoEvento.values()), StatoEvento::getDescrizione, StatoEvento::getDescrizione,
        s -> s == StatoEvento.ANNULLATO ? ButtonVariant.ERROR : null);
    private final Div righeDate = new Div();
    private final List<RigaData> date = new ArrayList<>();
    private final Map<Sezione, IntegerField> minimi = new LinkedHashMap<>();
    private Long eventoId;

    /** Una data con i suoi orari scritti come testo ("14:00, 15:30"). */
    private final class RigaData extends Div {
        final DatePicker data = ViewSupport.datePicker("Data");
        final TextField orari = new TextField("Orari (facoltativi)");

        RigaData(EventoData esistente) {
            orari.setPlaceholder("14:00, 15:30");
            orari.setHelperText("Uno o più, separati da virgola");
            Button togli = ViewSupport.iconButton(VaadinIcon.TRASH, "Togli questa data", e -> {
                date.remove(this);
                righeDate.remove(this);
            });
            togli.addThemeVariants(ButtonVariant.ERROR);
            togli.addClassNames("self-end");
            if (esistente != null) {
                data.setValue(esistente.getData());
                orari.setValue(String.join(", ", esistente.getOrari().stream().map(Formati::ora).toList()));
            }
            addClassNames("flex flex-wrap gap-2 items-start");
            add(data, orari, togli);
        }
    }

    public EventoFormView(EventoService eventoService, SezioneService sezioneService, SecurityService securityService) {
        this.eventoService = eventoService;
        this.sezioneService = sezioneService;
        this.username = securityService.getUsername().orElse(null);
        nome.setMaxLength(Evento.LUNGHEZZA_NOME);
        nome.setRequiredIndicatorVisible(true);
        nome.addClassNames("w-full");
        luogo.setMaxLength(Evento.LUNGHEZZA_LUOGO);
        descrizione.setMaxLength(Evento.LUNGHEZZA_DESCRIZIONE);
        termine.setHelperText("Facoltativo: senza termine si risponde fino al giorno prima dell'ultima data");
        termine.setClearButtonVisible(true);
        righeDate.addClassNames("flex flex-col gap-2");
        titolo.addClassNames("m-0 text-(length:--aura-font-size-xl)");
        addClassNames("sm:max-w-3xl");
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        removeAll();
        date.clear();
        righeDate.removeAll();
        minimi.clear();
        eventoId = event.getRouteParameters().get(PARAMETRO_ID).map(Long::valueOf).orElse(null);
        Evento evento = eventoId == null ? null : eventoService.findById(eventoId).orElse(null);
        if (eventoId != null && evento == null) {
            Notification.show("Evento non trovato");
            event.forwardTo(EventiView.class);
            return;
        }
        titolo.setText(evento == null ? "Nuovo evento" : "Modifica " + evento.getNome());
        Button indietro = new Button(evento == null ? "Torna agli eventi" : "Torna all'evento", VaadinIcon.ARROW_LEFT.create(),
            e -> torna());
        indietro.addThemeVariants(ButtonVariant.TERTIARY);

        if (evento != null) {
            nome.setValue(evento.getNome());
            luogo.setValue(evento.getLuogo() == null ? "" : evento.getLuogo());
            descrizione.setValue(evento.getDescrizione() == null ? "" : evento.getDescrizione());
            termine.setValue(evento.getTermineAdesioni());
            stato.setValue(evento.getStato());
            evento.getDate().forEach(this::aggiungiData);
        } else {
            stato.setValue(StatoEvento.DA_CONFERMARE);
            aggiungiData(null);
        }
        Span etichettaStato = new Span("Stato dell'evento");
        etichettaStato.addClassNames(Stili.TESTO_SECONDARIO);
        Span aiutoStato = new Span("Annullato: le risposte si chiudono e restano visibili; niente più solleciti e promemoria.");
        aiutoStato.addClassNames(Stili.TESTO_SECONDARIO, "text-(length:--aura-font-size-s)");
        stato.addClassNames("w-full sm:w-[28rem]");
        Div statoEvento = new Div(etichettaStato, stato, aiutoStato);
        statoEvento.addClassNames("flex flex-col gap-1");
        Button altraData = new Button("Aggiungi una data", VaadinIcon.PLUS.create(), e -> aggiungiData(null));

        FormLayout minimiForm = new FormLayout();
        Set<Sezione> sezioni = new LinkedHashSet<>(sezioneService.attive());
        for (Sezione sezione : sezioni) {
            IntegerField campo = new IntegerField(sezione.getNome());
            campo.setMin(0);
            campo.setStepButtonsVisible(true);
            campo.setValue(evento == null ? sezione.getMinimo() : evento.minimo(sezione));
            campo.setHelperText("Predefinito " + sezione.getMinimo());
            minimi.put(sezione, campo);
            minimiForm.add(campo);
        }
        Paragraph aiutoMinimi = new Paragraph("Musicisti presenti necessari per sezione: il riepilogo dell'evento segnala"
            + " le sezioni sotto il minimo.");
        aiutoMinimi.addClassNames(Stili.TESTO_SECONDARIO, "m-0");

        Button salva = new Button("Salva", e -> salva());
        salva.addThemeVariants(ButtonVariant.PRIMARY);
        Button annulla = new Button("Annulla", e -> torna());
        Div pulsanti = new Div(annulla, salva);
        pulsanti.addClassNames("flex flex-wrap gap-2 py-2");

        FormLayout dati = new FormLayout(nome, luogo, termine, descrizione, statoEvento);
        dati.setColspan(statoEvento, 2);
        dati.setColspan(nome, 2);
        dati.setColspan(descrizione, 2);
        add(indietro, titolo, dati, ViewSupport.sezione("Date"), righeDate, altraData);
        if (!minimi.isEmpty()) {
            add(ViewSupport.sezione("Minimo per sezione"), aiutoMinimi, minimiForm);
        }
        add(pulsanti);
    }

    private void aggiungiData(EventoData esistente) {
        RigaData riga = new RigaData(esistente);
        date.add(riga);
        righeDate.add(riga);
    }

    private void torna() {
        if (eventoId == null) {
            UI.getCurrentOrThrow().navigate(EventiView.class);
        } else {
            EventoView.apri(eventoId);
        }
    }

    private void salva() {
        nome.setInvalid(false);
        List<DataEvento> dateEvento = new ArrayList<>();
        boolean valido = true;
        for (RigaData riga : date) {
            riga.data.setInvalid(false);
            riga.orari.setInvalid(false);
            if (riga.data.getValue() == null) {
                riga.data.setErrorMessage("Scegli la data");
                riga.data.setInvalid(true);
                valido = false;
                continue;
            }
            Set<LocalTime> orari = new TreeSet<>();
            for (String parte : riga.orari.getValue().split("[,;\\s]+")) {
                if (parte.isBlank()) {
                    continue;
                }
                try {
                    orari.add(orario(parte));
                } catch (DateTimeParseException ex) {
                    riga.orari.setErrorMessage("Orario non valido: " + parte.strip() + " (es. 14:00)");
                    riga.orari.setInvalid(true);
                    valido = false;
                }
            }
            dateEvento.add(new DataEvento(riga.data.getValue(), orari));
        }
        if (nome.getValue().isBlank()) {
            nome.setErrorMessage("Inserisci il nome dell'evento");
            nome.setInvalid(true);
            valido = false;
        }
        Map<Long, Integer> diversi = new HashMap<>();
        for (Map.Entry<Sezione, IntegerField> voce : minimi.entrySet()) {
            Integer valore = voce.getValue().getValue();
            if (valore == null || valore < 0) {
                voce.getValue().setErrorMessage("Indica un numero da 0 in su");
                voce.getValue().setInvalid(true);
                valido = false;
            } else if (valore != voce.getKey().getMinimo()) {
                diversi.put(voce.getKey().getId(), valore);
            }
        }
        if (!valido) {
            return;
        }
        LocalDate termineAdesioni = termine.getValue();
        try {
            Evento salvato = eventoService.salva(eventoId, new DatiEvento(nome.getValue(), luogo.getValue(),
                descrizione.getValue(), termineAdesioni, dateEvento, diversi), stato.getValue(), username);
            Notification.show("Evento salvato");
            EventoView.apri(salvato.getId());
        } catch (IllegalArgumentException | IllegalStateException ex) {
            Notification.show(ex.getMessage());
        }
    }

    /** Orario scritto a mano: "14:00", "9.30", "15" (= 15:00). */
    static LocalTime orario(String testo) {
        String valore = testo.strip().replace('.', ':');
        if (valore.matches("\\d{1,2}")) {
            valore += ":00";
        }
        return LocalTime.parse(valore, ORARIO);
    }

    private static final DateTimeFormatter ORARIO = DateTimeFormatter.ofPattern("H:mm");

    @Override
    public String getPageTitle() {
        return titolo.getText();
    }
}
