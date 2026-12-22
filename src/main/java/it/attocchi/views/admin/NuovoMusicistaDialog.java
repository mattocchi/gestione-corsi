package it.attocchi.views.admin;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.QueryParameters;
import it.attocchi.entity.User;
import it.attocchi.service.SchedeRuoliService;
import it.attocchi.service.SchedeRuoliService.PersonaPresente;
import it.attocchi.views.Formati;
import it.attocchi.views.Stili;
import it.attocchi.views.ViewSupport;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Primo passo di "Nuovo associato": nome e cognome e, mentre si scrive, le persone già presenti con un nome simile
 * (allievi, genitori, insegnanti, utenti) per non creare un doppione. "Usa questa persona" apre la scheda del nuovo
 * associato sullo stesso utente, chi ha già la scheda ha "Apri la scheda"; "Crea nuovo associato" apre la scheda con
 * nome e cognome già scritti.
 */
public class NuovoMusicistaDialog extends Dialog {

    private final SchedeRuoliService schedeRuoliService;
    private final TextField nome = new TextField("Nome");
    private final TextField cognome = new TextField("Cognome");
    private final Div presenti = new Div();

    public NuovoMusicistaDialog(SchedeRuoliService schedeRuoliService) {
        this.schedeRuoliService = schedeRuoliService;
        setHeaderTitle("Nuovo associato");
        setWidth("520px");
        setMaxWidth("100%");

        nome.setValueChangeMode(ValueChangeMode.LAZY);
        cognome.setValueChangeMode(ValueChangeMode.LAZY);
        nome.addValueChangeListener(e -> mostraPresenti());
        cognome.addValueChangeListener(e -> mostraPresenti());
        Span aiuto = new Span("Scrivi nome e cognome: se la persona è già presente (allievo, genitore, insegnante…) "
            + "usa quella, così resta un solo utente.");
        aiuto.addClassNames(Stili.TESTO_SECONDARIO, "block mb-2");
        presenti.addClassNames("flex flex-col gap-2 mt-2");
        add(aiuto, new FormLayout(nome, cognome), presenti);

        Button crea = new Button("Crea nuovo associato", e -> {
            boolean valido = true;
            for (TextField campo : List.of(nome, cognome)) {
                campo.setInvalid(campo.getValue().isBlank());
                campo.setErrorMessage("Inserisci il " + campo.getLabel().toLowerCase());
                valido &= !campo.isInvalid();
            }
            if (valido) {
                apri(Map.of(MusicistaView.PARAMETRO_NOME, nome.getValue().strip(),
                    MusicistaView.PARAMETRO_COGNOME, cognome.getValue().strip()));
            }
        });
        crea.addThemeVariants(ButtonVariant.PRIMARY);
        getFooter().add(ViewSupport.closeButton(this, "Annulla"), crea);
        addOpenedChangeListener(e -> {
            if (e.isOpened()) {
                nome.focus();
            }
        });
    }

    /** Elenco delle persone già presenti con un nome simile a quello scritto. */
    private void mostraPresenti() {
        presenti.removeAll();
        List<PersonaPresente> trovate = schedeRuoliService.personeSimili(nome.getValue(), cognome.getValue());
        if (trovate.isEmpty()) {
            return;
        }
        Span titolo = new Span(trovate.size() == SchedeRuoliService.MASSIMO_SIMILI
            ? "Già presenti (le prime " + trovate.size() + "):" : "Già presenti:");
        titolo.addClassNames("font-(--aura-font-weight-medium)");
        presenti.add(titolo);
        for (PersonaPresente persona : trovate) {
            Button azione = persona.isMusicista()
                ? new Button("Apri la scheda", e -> {
                    close();
                    MusicistaView.apri(persona.musicistaId());
                })
                : new Button("Usa questa persona", e -> apri(Map.of(MusicistaView.PARAMETRO_UTENTE,
                    persona.user().getId().toString())));
            azione.addThemeVariants(ButtonVariant.TERTIARY);
            azione.setAriaLabel(azione.getText() + " " + persona.user().getNomeCompleto());
            Span descrizione = new Span(descrizione(persona));
            Div riga = new Div(descrizione, azione);
            riga.addClassNames("flex flex-wrap items-center justify-between gap-x-2");
            presenti.add(riga);
        }
    }

    /** "Mario Rossi · Allievo, Genitore · nato il 05/03/2012" (o email e telefono se manca la data di nascita). */
    static String descrizione(PersonaPresente persona) {
        User user = persona.user();
        List<String> parti = new ArrayList<>();
        parti.add(user.getNomeCompleto());
        parti.add(persona.ruoli().isEmpty() ? "Utente" : String.join(", ", persona.ruoli()));
        if (persona.dataNascita() != null) {
            parti.add("nascita " + Formati.dataNumerica(persona.dataNascita()));
        } else {
            if (user.getEmail() != null && !user.getEmail().isBlank()) {
                parti.add(user.getEmail());
            }
            if (user.getTelefono() != null && !user.getTelefono().isBlank()) {
                parti.add(user.getTelefono());
            }
        }
        return String.join(" · ", parti);
    }

    private void apri(Map<String, String> parametri) {
        close();
        UI.getCurrentOrThrow().navigate(MusicistaView.class, PaginaScheda.parametri(null), QueryParameters.simple(parametri));
    }
}
