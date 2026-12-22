package it.attocchi.views.admin;

import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.badge.BadgeVariant;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import it.attocchi.entity.AnnoScolastico;
import it.attocchi.security.SecurityService;
import it.attocchi.service.AnnoScolasticoService;
import it.attocchi.views.CardMobile;
import it.attocchi.views.Formati;
import it.attocchi.views.Stili;
import it.attocchi.views.ViewSupport;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Elenco degli anni scolastici che si possono scegliere per i corsi: admin e segreteria li aggiungono
 * e li attivano/disattivano, con le scadenze di pagamento della conferma che i corsi dell'anno ereditano; solo l'admin elimina, e solo gli anni che nessun corso usa.
 */
public class AnniScolasticiScheda extends VerticalLayout {

    private final AnnoScolasticoService annoScolasticoService;
    private final boolean puoEliminare;
    private final Grid<AnnoScolastico> grid = new Grid<>(AnnoScolastico.class, false);
    private Set<String> usati = Set.of();

    public AnniScolasticiScheda(AnnoScolasticoService annoScolasticoService, SecurityService securityService) {
        this.annoScolasticoService = annoScolasticoService;
        this.puoEliminare = securityService.hasRole("ADMIN");
        addClassNames("size-full");

        grid.addColumn(AnnoScolastico::getNome).setHeader("Anno").setSortable(true);
        grid.addComponentColumn(this::createStatoBadge).setHeader("Stato").setWidth("8.5rem").setFlexGrow(0);
        grid.addColumn(anno -> usati.contains(anno.getNome()) ? "Sì" : "No").setHeader("Usato nei corsi")
            .setWidth("9rem").setFlexGrow(0);
        grid.addColumn(AnniScolasticiScheda::scadenze).setHeader("Scadenze pagamento").setAutoWidth(true);
        ViewSupport.configureActionsColumn(grid.addComponentColumn(this::createAzioni));
        CardMobile.per(grid)
            .titolo(AnnoScolastico::getNome)
            .stato(this::createStatoBadge)
            .campo("Usato nei corsi", anno -> usati.contains(anno.getNome()) ? "Sì" : "No")
            .campo("Scadenze pagamento", AnniScolasticiScheda::scadenze)
            .azioni(this::createAzioni)
            .applica();

        Button addButton = new Button("Nuovo Anno Scolastico", e -> openDialog());
        add(addButton, grid);
        grid.addClassNames("grow");
        updateGrid();
    }

    private Badge createStatoBadge(AnnoScolastico anno) {
        Badge badge = anno.isAttivo()
            ? new Badge("Attivo", VaadinIcon.CHECK.create())
            : new Badge("Non attivo", VaadinIcon.BAN.create());
        if (anno.isAttivo()) {
            badge.addThemeVariants(BadgeVariant.SUCCESS);
        }
        return badge;
    }

    private HorizontalLayout createAzioni(AnnoScolastico anno) {
        Button attivaButton = anno.isAttivo()
            ? ViewSupport.iconButton(VaadinIcon.EYE_SLASH, "Disattiva", e -> impostaAttivo(anno, false))
            : ViewSupport.iconButton(VaadinIcon.EYE, "Attiva", e -> impostaAttivo(anno, true));
        Button modificaButton = ViewSupport.iconButton(VaadinIcon.PENCIL, "Modifica le scadenze di pagamento", e -> apriScadenze(anno));
        modificaButton.setAriaLabel("Modifica");
        HorizontalLayout actions = ViewSupport.actions(modificaButton, attivaButton);
        if (puoEliminare) {
            boolean usato = usati.contains(anno.getNome());
            Button deleteButton = ViewSupport.iconButton(VaadinIcon.TRASH, usato ? "Usato da almeno un corso: non si può eliminare" : "Elimina",
                e -> elimina(anno));
            deleteButton.setAriaLabel("Elimina");
            deleteButton.addThemeVariants(ButtonVariant.ERROR);
            deleteButton.setEnabled(!usato);
            actions.add(deleteButton);
        }
        return actions;
    }

    private void openDialog() {
        Dialog dialog = ViewSupport.dialog("Nuovo Anno Scolastico", "400px");

        TextField nome = new TextField("Anno Scolastico");
        nome.setPlaceholder("2026/2027");
        nome.setHelperText("Formato AAAA/AAAA, anni consecutivi");
        nome.addClassNames("w-full");
        nome.setValue(prossimoAnno());

        DatePicker prima = ViewSupport.datePicker("Saldo o prima rata entro");
        DatePicker seconda = ViewSupport.datePicker("Seconda rata entro");
        Binder<AnnoScolastico> binder = new Binder<>(AnnoScolastico.class);
        bindScadenze(binder, prima, seconda);
        binder.forField(nome).asRequired("Inserisci l'anno scolastico")
            .withValidator(valore -> AnnoScolastico.valido(valore.strip()), "Usa il formato AAAA/AAAA con anni consecutivi, es. 2026/2027")
            .bind(AnnoScolastico::getNome, AnnoScolastico::setNome);

        Button saveButton = new Button("Salva", e -> {
            AnnoScolastico nuovo = new AnnoScolastico();
            if (!binder.writeBeanIfValid(nuovo)) {
                return;
            }
            try {
                AnnoScolastico creato = annoScolasticoService.crea(nuovo.getNome());
                annoScolasticoService.impostaScadenze(creato.getId(), nuovo.getScadenzaPrimaRata(), nuovo.getScadenzaSecondaRata());
            } catch (IllegalArgumentException ex) {
                nome.setErrorMessage(ex.getMessage());
                nome.setInvalid(true);
                return;
            }
            updateGrid();
            dialog.close();
            Notification.show("Anno scolastico aggiunto");
        });
        saveButton.addThemeVariants(ButtonVariant.PRIMARY);

        VerticalLayout campi = new VerticalLayout(nome, prima, seconda);
        campi.addClassNames("p-0");
        dialog.add(campi);
        dialog.getFooter().add(ViewSupport.closeButton(dialog, "Annulla"), saveButton);
        dialog.open();
    }

    /** Modifica delle scadenze di pagamento dell'anno (vuote = predefinite). */
    private void apriScadenze(AnnoScolastico anno) {
        Dialog dialog = ViewSupport.dialog("Scadenze di pagamento " + anno.getNome(), "400px");
        DatePicker prima = ViewSupport.datePicker("Saldo o prima rata entro");
        DatePicker seconda = ViewSupport.datePicker("Seconda rata entro");
        Binder<AnnoScolastico> binder = new Binder<>(AnnoScolastico.class);
        bindScadenze(binder, prima, seconda);
        binder.readBean(anno);
        Span aiuto = new Span("Scritte nella conferma di iscrizione dei corsi dell'anno che non hanno scadenze proprie. "
            + "Vuote: 30 novembre e 31 gennaio.");
        aiuto.addClassNames(Stili.TESTO_SECONDARIO);

        Button saveButton = new Button("Salva", e -> {
            AnnoScolastico valori = new AnnoScolastico();
            if (!binder.writeBeanIfValid(valori)) {
                return;
            }
            try {
                annoScolasticoService.impostaScadenze(anno.getId(), valori.getScadenzaPrimaRata(), valori.getScadenzaSecondaRata());
            } catch (IllegalArgumentException ex) {
                Notification.show(ex.getMessage());
                return;
            }
            updateGrid();
            dialog.close();
            Notification.show("Scadenze di pagamento salvate");
        });
        saveButton.addThemeVariants(ButtonVariant.PRIMARY);
        VerticalLayout content = new VerticalLayout(aiuto, prima, seconda);
        content.addClassNames("p-0");
        dialog.add(content);
        dialog.getFooter().add(ViewSupport.closeButton(dialog, "Annulla"), saveButton);
        dialog.open();
    }

    /** Le due scadenze: entrambe o nessuna, la seconda dopo la prima. */
    private static void bindScadenze(Binder<AnnoScolastico> binder, DatePicker prima, DatePicker seconda) {
        prima.setClearButtonVisible(true);
        seconda.setClearButtonVisible(true);
        prima.addClassNames("w-full");
        seconda.addClassNames("w-full");
        prima.setHelperText("Facoltativa: vuota = 30 novembre");
        seconda.setHelperText("Facoltativa: vuota = 31 gennaio");
        var bindingPrima = binder.forField(prima)
            .withValidator(d -> d != null || seconda.getValue() == null, "Indica anche questa scadenza, o svuota entrambe")
            .bind(AnnoScolastico::getScadenzaPrimaRata, AnnoScolastico::setScadenzaPrimaRata);
        var bindingSeconda = binder.forField(seconda)
            .withValidator(d -> d != null || prima.getValue() == null, "Indica anche questa scadenza, o svuota entrambe")
            .withValidator(d -> d == null || prima.getValue() == null || d.isAfter(prima.getValue()),
                "Deve essere dopo la scadenza della prima rata")
            .bind(AnnoScolastico::getScadenzaSecondaRata, AnnoScolastico::setScadenzaSecondaRata);
        prima.addValueChangeListener(e -> bindingSeconda.validate());
        seconda.addValueChangeListener(e -> bindingPrima.validate());
    }

    /** "30/11/2026 · 31/01/2027" o "Predefinite" (30 novembre e 31 gennaio). */
    private static String scadenze(AnnoScolastico anno) {
        return anno.getScadenzaPrimaRata() != null && anno.getScadenzaSecondaRata() != null
            ? Formati.dataNumerica(anno.getScadenzaPrimaRata()) + " · " + Formati.dataNumerica(anno.getScadenzaSecondaRata())
            : "Predefinite";
    }

    /** Proposta per il nuovo anno: quello dopo il più recente dell'elenco (o l'anno corrente se l'elenco è vuoto). */
    private String prossimoAnno() {
        List<AnnoScolastico> anni = annoScolasticoService.elenco();
        if (anni.isEmpty() || !AnnoScolastico.valido(anni.getFirst().getNome())) {
            return AnnoScolastico.di(LocalDate.now());
        }
        int fine = Integer.parseInt(anni.getFirst().getNome().substring(5));
        return fine + "/" + (fine + 1);
    }

    private void impostaAttivo(AnnoScolastico anno, boolean attivo) {
        annoScolasticoService.impostaAttivo(anno.getId(), attivo);
        updateGrid();
    }

    private void elimina(AnnoScolastico anno) {
        try {
            annoScolasticoService.elimina(anno.getId(), ViewSupport.utente());
            updateGrid();
            Notification.show("Anno scolastico eliminato");
        } catch (RuntimeException ex) {
            Notification.show("Impossibile eliminare: " + ViewSupport.messaggio(ex));
        }
    }

    private void updateGrid() {
        usati = annoScolasticoService.usati();
        grid.setItems(annoScolasticoService.elenco());
    }
}
