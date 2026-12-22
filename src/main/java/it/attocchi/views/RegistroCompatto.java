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

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Elenco delle presenze di una lezione nella vista {@link VistaRegistro#TOCCO}: una riga per allievo, un tocco sul
 * nome fa passare lo stato Presente → Giustificata → Ingiustificata (salvato subito come nel registro normale), con il
 * riepilogo "N presenti · N assenti" in alto. Il badge cambia subito nel browser ({@link Tocco}), il riepilogo alla
 * risposta del server. La nota dell'allievo si scrive dall'icona a destra (piena se c'è già una
 * nota).
 */
public class RegistroCompatto extends Div {

    private final SerializableConsumer<Presenza> salvataggio;
    private final Map<Presenza, Div> righe = new LinkedHashMap<>();
    private final Span riepilogo = new Span();

    /** {@code salvataggio} salva stato e note di una presenza (con i permessi dell'utente). */
    public RegistroCompatto(List<Presenza> presenze, SerializableConsumer<Presenza> salvataggio) {
        this.salvataggio = salvataggio;
        addClassNames("flex flex-col w-full");
        riepilogo.addClassNames(Stili.TESTO_SECONDARIO, "pb-1");
        add(riepilogo);
        Span aiuto = new Span("Tocca il nome per cambiare lo stato");
        aiuto.addClassNames(Stili.TESTO_SECONDARIO, "text-(length:--aura-font-size-s) pb-1");
        add(aiuto);
        for (Presenza presenza : presenze) {
            Div riga = rigaTocco(presenza);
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

    private Div rigaTocco(Presenza presenza) {
        StatoPresenza iniziale = presenza.getStato() != null ? presenza.getStato() : StatoPresenza.PRESENTE;
        Tocco area = new Tocco(Arrays.stream(StatoPresenza.values()).map(RegistroCompatto::stato).toList(), stato(iniziale),
            nuovo -> salva(presenza, p -> p.setStato(Arrays.stream(StatoPresenza.values())
                .filter(s -> stato(s).equals(nuovo)).findFirst().orElseThrow())));
        area.addClassNames("flex items-center gap-2 grow min-w-0");
        // Un badge per stato, mostrato solo con il suo stato: il tocco lo cambia subito nel browser (Tocco)
        Badge presente = badge(StatoPresenza.PRESENTE);
        presente.addClassNames("hidden group-data-[stato=PRESENTE]:inline-flex");
        Badge giustificata = badge(StatoPresenza.ASSENTE_GIUSTIFICATA);
        giustificata.addClassNames("hidden group-data-[stato=GIUSTIFICATA]:inline-flex");
        Badge ingiustificata = badge(StatoPresenza.ASSENTE_INGIUSTIFICATA);
        ingiustificata.addClassNames("hidden group-data-[stato=INGIUSTIFICATA]:inline-flex");
        area.add(nome(presenza), presente, giustificata, ingiustificata);
        aggiornaEtichetta(presenza, area);
        area.addSalvatoListener(nuovo -> {
            aggiornaEtichetta(presenza, area);
            aggiornaRiepilogo();
        });
        return new Div(area, pulsanteNota(presenza));
    }

    private static Span nome(Presenza presenza) {
        Span nome = new Span(presenza.getAllievo().getNomeCompleto());
        nome.addClassNames("grow min-w-0 truncate");
        return nome;
    }

    /** Nome dello stato in {@code data-stato}: senza "_", che nelle classi Tailwind diventa uno spazio. */
    private static String stato(StatoPresenza stato) {
        return switch (stato) {
            case PRESENTE -> "PRESENTE";
            case ASSENTE_GIUSTIFICATA -> "GIUSTIFICATA";
            case ASSENTE_INGIUSTIFICATA -> "INGIUSTIFICATA";
        };
    }

    private static Badge badge(StatoPresenza stato) {
        Badge badge = new Badge(switch (stato) {
            case PRESENTE -> "Presente";
            case ASSENTE_GIUSTIFICATA -> "Giustificata";
            case ASSENTE_INGIUSTIFICATA -> "Ingiustificata";
        });
        badge.addThemeVariants(switch (stato) {
            case PRESENTE -> BadgeVariant.SUCCESS;
            case ASSENTE_GIUSTIFICATA -> BadgeVariant.WARNING;
            case ASSENTE_INGIUSTIFICATA -> BadgeVariant.ERROR;
        });
        badge.addClassNames("flex-none");
        return badge;
    }

    private static void aggiornaEtichetta(Presenza presenza, Tocco area) {
        StatoPresenza stato = presenza.getStato() != null ? presenza.getStato() : StatoPresenza.PRESENTE;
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

    /**
     * Salva subito la modifica; in caso di errore un avviso e la presenza in memoria torna com'era (per lo stato poi la
     * pagina si ricarica, vedi {@link Tocco}).
     */
    private boolean salva(Presenza presenza, SerializableConsumer<Presenza> modifica) {
        StatoPresenza stato = presenza.getStato();
        String note = presenza.getNote();
        modifica.accept(presenza);
        try {
            salvataggio.accept(presenza);
            return true;
        } catch (RuntimeException ex) {
            presenza.setStato(stato);
            presenza.setNote(note);
            Notification.show("Errore nel salvataggio della presenza di "
                + presenza.getAllievo().getNomeCompleto() + ": " + ViewSupport.messaggio(ex));
            return false;
        }
    }
}
