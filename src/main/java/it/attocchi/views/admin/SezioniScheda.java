package it.attocchi.views.admin;

import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.badge.BadgeVariant;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import it.attocchi.entity.Sezione;
import it.attocchi.entity.User;
import it.attocchi.security.SecurityService;
import it.attocchi.service.SezioneService;
import it.attocchi.views.CardMobile;
import it.attocchi.views.Stili;
import it.attocchi.views.ViewSupport;

import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Sezioni della banda con il numero minimo per un evento e lo staff che le segue: admin e segreteria le aggiungono,
 * modificano, ordinano con le frecce (ordine usato in tutta l'app) e attivano/disattivano; solo l'admin elimina, e solo le
 * sezioni che nessun musicista ha.
 */
public class SezioniScheda extends VerticalLayout {

    private final SezioneService sezioneService;
    private final boolean puoEliminare;
    private final Grid<Sezione> grid = new Grid<>(Sezione.class, false);

    public SezioniScheda(SezioneService sezioneService, SecurityService securityService) {
        this.sezioneService = sezioneService;
        this.puoEliminare = securityService.hasRole("ADMIN");
        addClassNames("size-full");

        grid.addColumn(Sezione::getNome).setHeader("Sezione");
        grid.addColumn(Sezione::getMinimo).setHeader("Minimo").setWidth("7rem").setFlexGrow(0);
        grid.addColumn(SezioniScheda::staff).setHeader("Staff");
        grid.addComponentColumn(this::createStatoBadge).setHeader("Stato").setWidth("8.5rem").setFlexGrow(0);
        ViewSupport.configureActionsColumn(grid.addComponentColumn(this::createAzioni));
        grid.setEmptyStateText("Nessuna sezione: aggiungi le sezioni della banda (Clarinetti, Trombe…)");
        CardMobile.per(grid)
            .titolo(Sezione::getNome)
            .stato(this::createStatoBadge)
            .campo("Minimo", s -> String.valueOf(s.getMinimo()))
            .campo("Staff", SezioniScheda::staff)
            .azioni(this::createAzioni)
            .applica();

        Button addButton = new Button("Nuova sezione", e -> openDialog(new Sezione()));
        Span aiuto = new Span("L'ordine dell'elenco è quello delle sezioni in tutta l'app (eventi, musicisti): "
            + "cambialo con le frecce.");
        aiuto.addClassNames(Stili.TESTO_SECONDARIO);
        add(addButton, aiuto, grid);
        grid.addClassNames("grow");
        updateGrid();
    }

    private static String staff(Sezione sezione) {
        return sezione.getStaffInOrdine().stream()
            .map(u -> u.equals(sezione.getStaffPrincipale()) ? u.getNomeCompleto() + " (principale)" : u.getNomeCompleto())
            .collect(Collectors.joining(", "));
    }

    private Badge createStatoBadge(Sezione sezione) {
        Badge badge = sezione.isAttiva()
            ? new Badge("Attiva", VaadinIcon.CHECK.create())
            : new Badge("Non attiva", VaadinIcon.BAN.create());
        if (sezione.isAttiva()) {
            badge.addThemeVariants(BadgeVariant.SUCCESS);
        }
        return badge;
    }

    private HorizontalLayout createAzioni(Sezione sezione) {
        java.util.List<Sezione> sezioni = sezioneService.elenco();
        int posizione = sezioni.indexOf(sezione);
        Button su = ViewSupport.iconButton(VaadinIcon.ARROW_UP, "Sposta su", e -> sposta(sezione, true));
        su.setEnabled(posizione > 0);
        Button giu = ViewSupport.iconButton(VaadinIcon.ARROW_DOWN, "Sposta giù", e -> sposta(sezione, false));
        giu.setEnabled(posizione >= 0 && posizione < sezioni.size() - 1);
        Button editButton = ViewSupport.iconButton(VaadinIcon.PENCIL, "Modifica", e -> openDialog(sezione));
        Button attivaButton = sezione.isAttiva()
            ? ViewSupport.iconButton(VaadinIcon.EYE_SLASH, "Disattiva", e -> impostaAttiva(sezione, false))
            : ViewSupport.iconButton(VaadinIcon.EYE, "Attiva", e -> impostaAttiva(sezione, true));
        HorizontalLayout actions = ViewSupport.actions(su, giu, editButton, attivaButton);
        if (puoEliminare) {
            boolean usata = sezioneService.usata(sezione.getId());
            Button deleteButton = ViewSupport.iconButton(VaadinIcon.TRASH,
                usata ? "Assegnata a dei musicisti: non si può eliminare" : "Elimina", e -> elimina(sezione));
            deleteButton.setAriaLabel("Elimina");
            deleteButton.addThemeVariants(ButtonVariant.ERROR);
            deleteButton.setEnabled(!usata);
            actions.add(deleteButton);
        }
        return actions;
    }

    private void openDialog(Sezione sezione) {
        Dialog dialog = ViewSupport.dialog(sezione.getId() == null ? "Nuova sezione" : "Modifica sezione", "420px");

        TextField nome = new TextField("Nome");
        nome.setPlaceholder("Clarinetti");
        nome.setMaxLength(Sezione.LUNGHEZZA_NOME);
        nome.addClassNames("w-full");

        IntegerField minimo = new IntegerField("Numero minimo per un evento");
        minimo.setMin(0);
        minimo.setStepButtonsVisible(true);
        minimo.setHelperText("Si può cambiare nel singolo evento");
        minimo.addClassNames("w-full");

        Set<User> scelte = new LinkedHashSet<>(sezioneService.utentiStaff());
        scelte.addAll(sezione.getStaff());
        if (sezione.getStaffPrincipale() != null) {
            scelte.add(sezione.getStaffPrincipale());
        }
        List<User> utentiStaff = scelte.stream().sorted(Comparator.comparing(User::getNomeCompleto)).toList();
        ComboBox<User> principale = new ComboBox<>("Staff principale");
        principale.setItemLabelGenerator(User::getNomeCompleto);
        principale.setItems(utentiStaff);
        principale.setClearButtonVisible(true);
        principale.setHelperText("Facoltativo: il responsabile della sezione");
        principale.addClassNames("w-full");
        MultiSelectComboBox<User> staff = new MultiSelectComboBox<>("Altro staff");
        staff.setItemLabelGenerator(User::getNomeCompleto);
        staff.setItems(utentiStaff);
        staff.setHelperText("Utenti con il ruolo Staff: tutti, principale compreso, vedono e correggono le adesioni"
            + " di questa sezione");
        staff.addClassNames("w-full");
        // Chi diventa principale esce dall'altro staff
        principale.addValueChangeListener(e -> {
            if (e.getValue() != null && staff.getValue().contains(e.getValue())) {
                staff.deselect(e.getValue());
            }
        });

        Binder<Sezione> binder = new Binder<>(Sezione.class);
        binder.forField(nome).asRequired("Inserisci il nome della sezione").bind(Sezione::getNome, Sezione::setNome);
        binder.forField(minimo).withNullRepresentation(0)
            .withValidator(v -> v >= 0, "Il minimo non può essere negativo")
            .bind(Sezione::getMinimo, Sezione::setMinimo);
        binder.forField(principale).bind(Sezione::getStaffPrincipale, Sezione::setStaffPrincipale);
        binder.forField(staff)
            .withValidator(v -> principale.getValue() == null || !v.contains(principale.getValue()),
                "Lo staff principale non va anche nell'altro staff")
            .bind(s -> new HashSet<>(s.getStaff()), (s, v) -> s.setStaff(new HashSet<>(v)));
        binder.readBean(sezione);

        Button saveButton = new Button("Salva", e -> {
            if (!binder.writeBeanIfValid(sezione)) {
                return;
            }
            try {
                sezioneService.salva(sezione);
            } catch (IllegalArgumentException ex) {
                nome.setErrorMessage(ex.getMessage());
                nome.setInvalid(true);
                return;
            }
            updateGrid();
            dialog.close();
            Notification.show("Sezione salvata");
        });
        saveButton.addThemeVariants(ButtonVariant.PRIMARY);

        VerticalLayout content = new VerticalLayout(nome, minimo, principale, staff);
        content.addClassNames("p-0");
        dialog.add(content);
        dialog.getFooter().add(ViewSupport.closeButton(dialog, "Annulla"), saveButton);
        dialog.open();
    }

    private void sposta(Sezione sezione, boolean su) {
        sezioneService.sposta(sezione.getId(), su);
        updateGrid();
        grid.select(sezione);
    }

    private void impostaAttiva(Sezione sezione, boolean attiva) {
        sezioneService.impostaAttiva(sezione.getId(), attiva);
        updateGrid();
    }

    private void elimina(Sezione sezione) {
        try {
            sezioneService.elimina(sezione.getId(), ViewSupport.utente());
            updateGrid();
            Notification.show("Sezione eliminata");
        } catch (RuntimeException ex) {
            Notification.show("Impossibile eliminare: " + ViewSupport.messaggio(ex));
        }
    }

    private void updateGrid() {
        grid.setItems(sezioneService.elenco());
    }
}
