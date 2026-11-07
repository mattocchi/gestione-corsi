package it.attocchi.views;

import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.badge.BadgeVariant;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.function.SerializableConsumer;
import com.vaadin.flow.function.SerializablePredicate;
import it.attocchi.entity.Presenza;
import it.attocchi.entity.Presenza.StatoPresenza;
import it.attocchi.service.PresenzaService;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Elenco delle presenze di una lezione in forma compatta per lo smartphone (prototipo, {@link VistaRegistro}): una
 * riga per allievo, salvata subito come nel registro normale.
 * <ul>
 *   <li>{@link VistaRegistro#COMPATTA}: nome e i tre pulsanti dello stato ({@link StatoPresenzaToggle#compatto()});</li>
 *   <li>{@link VistaRegistro#TOCCO}: un tocco sul nome fa passare lo stato Presente → Giustificata → Ingiustificata,
 *   con il riepilogo "N presenti · N assenti" in alto.</li>
 * </ul>
 * In entrambe la nota dell'allievo si scrive dall'icona a destra (piena se c'è già una nota).
 */
public class RegistroCompatto extends Div {

    private final PresenzaService presenzaService;
    private final boolean tocco;
    private final Map<Presenza, Div> righe = new LinkedHashMap<>();
    private final Span riepilogo = new Span();

    public RegistroCompatto(List<Presenza> presenze, VistaRegistro vista, PresenzaService presenzaService) {
        this.presenzaService = presenzaService;
        this.tocco = vista == VistaRegistro.TOCCO;
        addClassNames("flex flex-col w-full");
        if (tocco) {
            riepilogo.addClassNames(Stili.TESTO_SECONDARIO, "pb-1");
            add(riepilogo);
            Span aiuto = new Span("Tocca il nome per cambiare lo stato");
            aiuto.addClassNames(Stili.TESTO_SECONDARIO, "text-(length:--aura-font-size-s) pb-1");
            add(aiuto);
        }
        for (Presenza presenza : presenze) {
            Div riga = tocco ? rigaTocco(presenza) : rigaCompatta(presenza);
            riga.addClassNames("flex items-center gap-2 py-1 min-h-11 border-b border-(--vaadin-border-color-secondary)");
            righe.put(presenza, riga);
            add(riga);
        }
        aggiornaRiepilogo();
    }

    /** Mostra solo le righe che soddisfano il filtro (schede dei gruppi). */
    public void filtra(SerializablePredicate<Presenza> filtro) {
        righe.forEach((presenza, riga) -> riga.setVisible(filtro.test(presenza)));
    }

    private Div rigaCompatta(Presenza presenza) {
        Span nome = nome(presenza);
        StatoPresenzaToggle stato = StatoPresenzaToggle.compatto();
        stato.setValue(presenza.getStato());
        stato.addValueChangeListener(e -> salva(presenza, p -> p.setStato(e.getValue())));
        return new Div(nome, pulsanteNota(presenza), stato);
    }

    private Div rigaTocco(Presenza presenza) {
        Span nome = nome(presenza);
        Badge badge = new Badge();
        badge.addClassNames("flex-none");
        Div area = new Div(nome, badge);
        area.addClassNames("flex items-center gap-2 grow min-w-0 cursor-pointer select-none");
        area.getElement().setAttribute("role", "button");
        area.getElement().setAttribute("tabindex", "0");
        aggiornaBadge(presenza, area, badge);
        SerializableConsumer<Void> cambia = v -> {
            StatoPresenza successivo = successivo(presenza.getStato());
            if (salva(presenza, p -> p.setStato(successivo))) {
                aggiornaBadge(presenza, area, badge);
                aggiornaRiepilogo();
            }
        };
        area.addClickListener(e -> cambia.accept(null));
        area.getElement().addEventListener("keydown", e -> cambia.accept(null))
            .setFilter("event.key === 'Enter' || event.key === ' '").preventDefault();
        return new Div(area, pulsanteNota(presenza));
    }

    private static Span nome(Presenza presenza) {
        Span nome = new Span(presenza.getAllievo().getNomeCompleto());
        nome.addClassNames("grow min-w-0 truncate");
        return nome;
    }

    static StatoPresenza successivo(StatoPresenza stato) {
        StatoPresenza[] stati = StatoPresenza.values();
        return stato == null ? StatoPresenza.PRESENTE : stati[(stato.ordinal() + 1) % stati.length];
    }

    private static void aggiornaBadge(Presenza presenza, Div area, Badge badge) {
        StatoPresenza stato = presenza.getStato() != null ? presenza.getStato() : StatoPresenza.PRESENTE;
        badge.setText(switch (stato) {
            case PRESENTE -> "Presente";
            case ASSENTE_GIUSTIFICATA -> "Giustificata";
            case ASSENTE_INGIUSTIFICATA -> "Ingiustificata";
        });
        badge.removeThemeVariants(BadgeVariant.SUCCESS, BadgeVariant.WARNING, BadgeVariant.ERROR);
        badge.addThemeVariants(switch (stato) {
            case PRESENTE -> BadgeVariant.SUCCESS;
            case ASSENTE_GIUSTIFICATA -> BadgeVariant.WARNING;
            case ASSENTE_INGIUSTIFICATA -> BadgeVariant.ERROR;
        });
        area.getElement().setAttribute("aria-label", presenza.getAllievo().getNomeCompleto() + ": "
            + stato.getDescrizione() + ". Tocca per cambiare");
    }

    private void aggiornaRiepilogo() {
        long presenti = righe.keySet().stream().filter(p -> p.getStato() == null || p.getStato() == StatoPresenza.PRESENTE).count();
        long assenti = righe.size() - presenti;
        riepilogo.setText(presenti + (presenti == 1 ? " presente" : " presenti") + " · "
            + assenti + (assenti == 1 ? " assente" : " assenti"));
    }

    /** Icona della nota (piena se c'è una nota) che apre un piccolo dialog per scriverla. */
    private Button pulsanteNota(Presenza presenza) {
        Button pulsante = ViewSupport.iconButton(VaadinIcon.COMMENT_O, "Nota per " + presenza.getAllievo().getNomeCompleto());
        pulsante.addClassNames("flex-none");
        aggiornaNota(presenza, pulsante);
        pulsante.addClickListener(e -> apriNota(presenza, pulsante));
        return pulsante;
    }

    private static void aggiornaNota(Presenza presenza, Button pulsante) {
        boolean conNota = presenza.getNote() != null && !presenza.getNote().isBlank();
        pulsante.setIcon((conNota ? VaadinIcon.COMMENT : VaadinIcon.COMMENT_O).create());
        pulsante.setThemeVariant(ButtonVariant.TERTIARY, !conNota);
        String etichetta = "Nota per " + presenza.getAllievo().getNomeCompleto() + (conNota ? ": " + presenza.getNote() : "");
        pulsante.setAriaLabel(etichetta);
        pulsante.setTooltipText(etichetta);
    }

    private void apriNota(Presenza presenza, Button pulsante) {
        Dialog dialog = ViewSupport.dialog("Nota per " + presenza.getAllievo().getNomeCompleto(), "420px");
        TextArea nota = new TextArea("Nota");
        nota.setMaxLength(255);
        nota.addClassNames("w-full");
        nota.setValue(presenza.getNote() != null ? presenza.getNote() : "");
        Button salva = new Button("Salva", e -> {
            String testo = nota.getValue().isBlank() ? null : nota.getValue().strip();
            if (salva(presenza, p -> p.setNote(testo))) {
                aggiornaNota(presenza, pulsante);
                dialog.close();
            }
        });
        salva.addThemeVariants(ButtonVariant.PRIMARY);
        dialog.add(nota);
        dialog.getFooter().add(ViewSupport.closeButton(dialog, "Annulla"), salva);
        dialog.open();
        nota.focus();
    }

    /** Salva subito la modifica; in caso di errore un avviso e la presenza in memoria torna com'era. */
    private boolean salva(Presenza presenza, SerializableConsumer<Presenza> modifica) {
        StatoPresenza stato = presenza.getStato();
        String note = presenza.getNote();
        modifica.accept(presenza);
        try {
            presenzaService.save(presenza);
            return true;
        } catch (RuntimeException ex) {
            presenza.setStato(stato);
            presenza.setNote(note);
            Notification.show("Errore nel salvataggio della presenza di "
                + presenza.getAllievo().getNomeCompleto() + ": " + ex.getMessage());
            return false;
        }
    }
}
