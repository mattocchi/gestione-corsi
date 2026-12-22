package it.attocchi.views;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.timepicker.TimePicker;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.function.SerializableRunnable;
import com.vaadin.flow.server.VaadinService;
import it.attocchi.entity.Corso;
import it.attocchi.entity.Lezione;
import it.attocchi.service.CalendarioFestivita;
import it.attocchi.service.FestivitaService;
import it.attocchi.service.LezioneService;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * Dialog "Nuova lezione" (una lezione in più di uno dei corsi) o, con {@code saltata}, "Recupero della lezione …"
 * (stesso corso e numero). Data obbligatoria, orario proposto dal corso, avviso se la data è una festività. Usato dalla
 * lista delle lezioni e dalla pagina del registro.
 */
public final class NuovaLezioneDialog {

    private NuovaLezioneDialog() {
    }

    /**
     * Apre il dialog con i corsi {@code scelte} (il campo si nasconde con un solo corso); dopo il salvataggio esegue
     * {@code dopo} e mostra la conferma.
     */
    public static void apri(List<Corso> scelte, Lezione saltata, LezioneService lezioneService, String username,
                            SerializableRunnable dopo) {
        if (scelte.isEmpty()) {
            Notification.show("Nessun corso attivo a cui aggiungere lezioni");
            return;
        }
        Dialog dialog = ViewSupport.dialog(saltata != null
            ? "Recupero della lezione " + saltata.getNumeroLezione() + " (" + Formati.data(saltata.getData()) + ")"
            : "Nuova lezione", "480px");
        ComboBox<Corso> corso = new ComboBox<>("Corso");
        corso.setItems(scelte);
        corso.setItemLabelGenerator(Corso::getNome);
        corso.setVisible(scelte.size() > 1);
        DatePicker data = ViewSupport.datePicker("Data");
        TimePicker orario = ViewSupport.timePicker("Orario");
        corso.addValueChangeListener(e -> orario.setValue(e.getValue() != null ? e.getValue().getOrarioInizio() : null));
        corso.setValue(scelte.getFirst());
        if (scelte.size() > 1) {
            corso.clear();
        }
        Span avvisoFestivita = avvisoFestivita(data, "inserire");

        // Il corso non è nel Binder: con un solo corso il campo è nascosto e il Binder non lo scriverebbe
        corso.setRequiredIndicatorVisible(true);
        corso.setErrorMessage("Scegli il corso");
        Binder<DataEOrario> binder = binder(data, orario);

        Button salva = new Button("Salva", e -> {
            DataEOrario nuova = new DataEOrario();
            corso.setInvalid(corso.isEmpty());
            if (!binder.writeBeanIfValid(nuova) || corso.isEmpty()) {
                return;
            }
            try {
                lezioneService.aggiungi(corso.getValue().getId(), nuova.getData(), nuova.getOrario(),
                    saltata != null ? saltata.getId() : null, username);
            } catch (RuntimeException ex) {
                Notification.show(ViewSupport.messaggio(ex));
                return;
            }
            dialog.close();
            dopo.run();
            Notification.show(saltata != null ? "Recupero inserito" : "Lezione inserita");
        });
        salva.addThemeVariants(ButtonVariant.PRIMARY);
        dialog.add(new FormLayout(corso, data, orario, avvisoFestivita));
        dialog.getFooter().add(ViewSupport.closeButton(dialog, "Annulla"), salva);
        dialog.open();
    }

    /** Avviso sotto la data se è una festività: la lezione si può comunque {@code azione} ("inserire", "spostare"). */
    static Span avvisoFestivita(DatePicker data, String azione) {
        Span avviso = new Span();
        avviso.addClassNames(Stili.TESTO_SECONDARIO);
        avviso.setVisible(false);
        CalendarioFestivita calendario = VaadinService.getCurrent().getInstantiator()
            .getOrCreate(FestivitaService.class).calendario();
        data.addValueChangeListener(e -> {
            var nome = e.getValue() != null ? calendario.festivita(e.getValue()) : Optional.<String>empty();
            avviso.setText(nome.map(n -> "È una festività (" + n + "): la lezione si può comunque " + azione + ".").orElse(""));
            avviso.setVisible(nome.isPresent());
        });
        return avviso;
    }

    /** Binder di data (obbligatoria) e orario dei dialog "Nuova lezione" e "Cambia data". */
    static Binder<DataEOrario> binder(DatePicker data, TimePicker orario) {
        Binder<DataEOrario> binder = new Binder<>();
        binder.forField(data).asRequired("Inserisci la data della lezione").bind(DataEOrario::getData, DataEOrario::setData);
        binder.forField(orario).bind(DataEOrario::getOrario, DataEOrario::setOrario);
        return binder;
    }

    /** Valori dei dialog "Nuova lezione" e "Cambia data". */
    static class DataEOrario implements Serializable {
        private LocalDate data;
        private LocalTime orario;

        LocalDate getData() { return data; }
        void setData(LocalDate data) { this.data = data; }
        LocalTime getOrario() { return orario; }
        void setOrario(LocalTime orario) { this.orario = orario; }
    }
}
