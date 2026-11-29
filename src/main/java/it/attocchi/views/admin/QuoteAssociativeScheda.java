package it.attocchi.views.admin;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.data.binder.Binder;
import it.attocchi.entity.QuotaAssociativa;
import it.attocchi.security.SecurityService;
import it.attocchi.service.QuotaAssociativaService;
import it.attocchi.views.CardMobile;
import it.attocchi.views.Formati;
import it.attocchi.views.Stili;
import it.attocchi.views.ViewSupport;

import java.time.Year;
import java.util.Locale;

/**
 * Quota associativa della banda per anno, uguale per tutti i musicisti: admin e segreteria la impostano, solo l'admin
 * elimina. Un anno senza riga usa l'importo dell'anno precedente.
 */
public class QuoteAssociativeScheda extends VerticalLayout {

    private final QuotaAssociativaService quotaService;
    private final boolean puoEliminare;
    private final Grid<QuotaAssociativa> grid = new Grid<>(QuotaAssociativa.class, false);

    public QuoteAssociativeScheda(QuotaAssociativaService quotaService, SecurityService securityService) {
        this.quotaService = quotaService;
        this.puoEliminare = securityService.hasRole("ADMIN");
        addClassNames("size-full");

        grid.addColumn(q -> String.valueOf(q.getAnno())).setHeader("Anno").setWidth("8rem").setFlexGrow(0);
        grid.addColumn(q -> Formati.euro(q.getImporto())).setHeader("Quota associativa");
        ViewSupport.configureActionsColumn(grid.addComponentColumn(this::createAzioni));
        grid.setEmptyStateText("Nessuna quota impostata");
        CardMobile.per(grid)
            .titolo(q -> String.valueOf(q.getAnno()))
            .campo("Quota associativa", q -> Formati.euro(q.getImporto()))
            .azioni(this::createAzioni)
            .applica();

        Span aiuto = new Span("La quota vale per tutti i musicisti; un anno senza importo usa quello dell'anno"
            + " precedente.");
        aiuto.addClassNames(Stili.TESTO_SECONDARIO);
        add(new Button("Nuova quota", e -> openDialog(nuova())), aiuto, grid);
        grid.addClassNames("grow");
        updateGrid();
    }

    /** Proposta: l'anno dopo l'ultimo impostato (almeno il corrente), con l'importo dell'ultimo. */
    private QuotaAssociativa nuova() {
        int corrente = Year.now().getValue();
        return quotaService.elenco().stream().findFirst()
            .map(q -> new QuotaAssociativa(Math.max(q.getAnno() + 1, corrente), q.getImporto()))
            .orElse(new QuotaAssociativa(corrente, QuotaAssociativaService.IMPORTO_INIZIALE));
    }

    private HorizontalLayout createAzioni(QuotaAssociativa quota) {
        HorizontalLayout azioni = ViewSupport.actions(
            ViewSupport.iconButton(VaadinIcon.PENCIL, "Modifica", e -> openDialog(quota)));
        if (puoEliminare) {
            Button elimina = ViewSupport.iconButton(VaadinIcon.TRASH, "Elimina", e -> {
                quotaService.elimina(quota.getId());
                updateGrid();
                Notification.show("Quota del " + quota.getAnno() + " eliminata");
            });
            elimina.addThemeVariants(ButtonVariant.ERROR);
            azioni.add(elimina);
        }
        return azioni;
    }

    private void openDialog(QuotaAssociativa quota) {
        Dialog dialog = ViewSupport.dialog(quota.getId() == null ? "Nuova quota associativa" : "Modifica quota associativa",
            "360px");
        IntegerField anno = new IntegerField("Anno");
        anno.setStepButtonsVisible(true);
        anno.addClassNames("w-full");
        BigDecimalField importo = new BigDecimalField("Importo");
        importo.setLocale(Locale.ITALY);
        importo.setPrefixComponent(new Span("€"));
        importo.addClassNames("w-full");

        Binder<QuotaAssociativa> binder = new Binder<>(QuotaAssociativa.class);
        binder.forField(anno).asRequired("Inserisci l'anno")
            .withValidator(a -> a >= 1900 && a <= 2200, "Anno non valido")
            .bind(QuotaAssociativa::getAnno, QuotaAssociativa::setAnno);
        binder.forField(importo).asRequired("Inserisci l'importo")
            .withValidator(i -> i.signum() >= 0, "L'importo non può essere negativo")
            .bind(QuotaAssociativa::getImporto, QuotaAssociativa::setImporto);
        binder.readBean(quota);

        Button salva = new Button("Salva", e -> {
            if (!binder.writeBeanIfValid(quota)) {
                return;
            }
            try {
                quotaService.salva(quota);
            } catch (IllegalArgumentException ex) {
                anno.setErrorMessage(ex.getMessage());
                anno.setInvalid(true);
                return;
            }
            updateGrid();
            dialog.close();
            Notification.show("Quota associativa salvata");
        });
        salva.addThemeVariants(ButtonVariant.PRIMARY);
        VerticalLayout contenuto = new VerticalLayout(anno, importo);
        contenuto.addClassNames("p-0");
        dialog.add(contenuto);
        dialog.getFooter().add(ViewSupport.closeButton(dialog, "Annulla"), salva);
        dialog.open();
    }

    private void updateGrid() {
        grid.setItems(quotaService.elenco());
    }
}
