package it.attocchi.views.admin;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.router.BeforeEnterEvent;

import java.util.Optional;

/**
 * Link "Apri la scheda di …" dalla scheda di un allievo o di un genitore a quella della persona collegata
 * ({@link PaginaScheda}); {@link #id} legge il vecchio {@code ?id=…} degli elenchi, inoltrato alla pagina.
 */
final class SchedaCollegata {

    static final String PARAMETRO = "id";

    private SchedaCollegata() {
    }

    /**
     * Link alla pagina della scheda collegata; le modifiche non salvate le chiede la pagina che si lascia
     * ({@link PaginaScheda#beforeLeave}).
     */
    static Button link(String nome, Class<? extends PaginaScheda> pagina, Long id) {
        Button link = new Button("Apri la scheda di " + nome, VaadinIcon.ARROW_RIGHT.create(), e -> PaginaScheda.apri(pagina, id));
        link.addThemeVariants(ButtonVariant.TERTIARY, ButtonVariant.SMALL);
        link.setIconAfterText(true);
        return link;
    }

    /** Id della scheda da aprire, dal parametro dell'indirizzo; vuoto se manca o non è un numero. */
    static Optional<Long> id(BeforeEnterEvent event) {
        return event.getLocation().getQueryParameters().getSingleParameter(PARAMETRO).flatMap(valore -> {
            try {
                return Optional.of(Long.valueOf(valore));
            } catch (NumberFormatException ex) {
                return Optional.empty();
            }
        });
    }
}
