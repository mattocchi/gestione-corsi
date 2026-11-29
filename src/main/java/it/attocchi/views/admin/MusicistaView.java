package it.attocchi.views.admin;

import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.router.Route;
import it.attocchi.entity.Musicista;
import it.attocchi.entity.Sezione;
import it.attocchi.entity.User;
import it.attocchi.service.MusicistaService;
import it.attocchi.service.SezioneService;
import it.attocchi.service.UserService;
import it.attocchi.views.AnagraficaFields;
import it.attocchi.views.MainLayout;
import it.attocchi.views.UtenteFields;
import it.attocchi.views.ViewSupport;
import jakarta.annotation.security.RolesAllowed;

import java.time.Year;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.IntStream;

/**
 * Scheda di un musicista (admin e segreteria), pagina {@code musicisti/<id>} o {@code musicisti/nuovo}: utente e
 * contatti, dati anagrafici, sezioni (principale obbligatoria e altre), attivo, anni di associazione e note.
 */
@Route(value = "musicisti" + PaginaScheda.MODELLO_ID, layout = MainLayout.class)
@RolesAllowed({"ADMIN", "SEGRETERIA"})
public class MusicistaView extends PaginaScheda {

    private final MusicistaService musicistaService;
    private final SezioneService sezioneService;
    private final UserService userService;
    private Musicista musicista;

    public MusicistaView(MusicistaService musicistaService, SezioneService sezioneService, UserService userService) {
        super(MusicistiView.class, "Torna ai musicisti");
        this.musicistaService = musicistaService;
        this.sezioneService = sezioneService;
        this.userService = userService;
    }

    /** Apre la scheda del musicista ({@code null} = nuovo). */
    public static void apri(Long id) {
        apri(MusicistaView.class, id);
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
        boolean nuovo = musicista.getId() == null;
        int anno = Year.now().getValue();
        if (nuovo) {
            musicista.getAnniAssociato().add(anno);
        }

        User user = nuovo ? new User() : musicista.getUser();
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

        Checkbox attivo = new Checkbox("Attivo");
        attivo.setTooltipText("Solo i musicisti attivi rispondono agli eventi");
        Set<Integer> anni = new TreeSet<>(musicista.getAnniAssociato());
        IntStream.rangeClosed(anno - 5, anno + 1).forEach(anni::add);
        MultiSelectComboBox<Integer> associato = new MultiSelectComboBox<>("Associato negli anni");
        associato.setItems(anni.stream().sorted((a, b) -> b - a).toList());
        associato.setItemLabelGenerator(String::valueOf);
        TextArea note = new TextArea("Note");
        note.setMaxLength(Musicista.LUNGHEZZA_NOTE);

        Binder<Musicista> binder = new Binder<>(Musicista.class);
        binder.forField(principale).asRequired("Scegli la sezione principale")
            .bind(Musicista::getSezionePrincipale, Musicista::setSezionePrincipale);
        binder.forField(secondarie).bind(m -> new HashSet<>(m.getSezioniSecondarie()),
            (m, v) -> m.setSezioniSecondarie(new HashSet<>(v)));
        binder.forField(attivo).bind(Musicista::isAttivo, Musicista::setAttivo);
        binder.forField(associato).bind(m -> new HashSet<>(m.getAnniAssociato()),
            (m, v) -> m.setAnniAssociato(new TreeSet<>(v)));
        binder.forField(note).withNullRepresentation("").bind(Musicista::getNote, Musicista::setNote);
        AnagraficaFields<Musicista> anagrafica = new AnagraficaFields<>(binder, false);
        binder.readBean(musicista);

        FormLayout banda = new FormLayout(principale, secondarie, attivo, associato, note);
        banda.setColspan(note, 2);
        VerticalLayout scheda = new VerticalLayout(
            ViewSupport.sezione("Utente e contatti"), new FormLayout(utente.getComponents()),
            ViewSupport.sezione("Dati anagrafici"), new FormLayout(anagrafica.getComponents()),
            ViewSupport.sezione("Banda"), banda);
        scheda.addClassNames("p-0");

        mostra(nuovo ? "Nuovo musicista" : musicista.getNomeCompleto(), scheda,
            () -> binder.hasChanges() || utente.hasChanges(), () -> {
                boolean valido = binder.validate().isOk() & utente.validate();
                if (!valido || !binder.writeBeanIfValid(musicista) || !utente.writeBeanIfValid(user)) {
                    return null;
                }
                try {
                    return new Salvato(musicistaService.salva(musicista, user, utente.getPassword()).getId(),
                        "Musicista salvato");
                } catch (RuntimeException ex) {
                    Notification.show("Errore nel salvataggio: " + ex.getMessage());
                    return null;
                }
            });
        return true;
    }
}
