package it.attocchi.views.admin;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.function.SerializableSupplier;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.BeforeLeaveEvent;
import com.vaadin.flow.router.BeforeLeaveObserver;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.RouteParam;
import com.vaadin.flow.router.RouteParameters;
import it.attocchi.views.FiltriIndirizzo;
import it.attocchi.views.ViewSupport;

import java.util.Optional;

/**
 * Pagina della scheda di una persona (allievo, genitore, insegnante, utente) al posto del vecchio dialog: indirizzo
 * {@code <elenco>/<id>} o {@code <elenco>/nuovo}, "Torna a …" in alto, "Annulla" e "Salva" in fondo. Dopo "Salva" si
 * torna all'elenco con i filtri di prima e la persona evidenziata ({@link FiltriIndirizzo}); uscendo con modifiche non
 * salvate (Torna, menu, Indietro) si chiede conferma.
 */
abstract class PaginaScheda extends VerticalLayout implements BeforeEnterObserver, BeforeLeaveObserver, HasDynamicTitle {

    /** Parametro del percorso con l'id della scheda, o {@value #NUOVO}. */
    static final String PARAMETRO_ID = "id";
    static final String NUOVO = "nuovo";
    /** Modello del percorso: {@code <elenco>/:id(nuovo|[0-9]+)}. */
    static final String MODELLO_ID = "/:" + PARAMETRO_ID + "(" + NUOVO + "|[0-9]+)";

    /** Dice se la scheda ha modifiche non salvate. */
    @FunctionalInterface
    interface Modificato extends java.io.Serializable {
        boolean getAsBoolean();
    }

    private final Class<? extends Component> elenco;
    private final H2 titolo = new H2();
    private final Div contenuto = new Div();
    private final Div pulsanti = new Div();
    private Modificato modificato = () -> false;
    /** Salvato (o eliminato): si esce senza chiedere. */
    private boolean uscitaLibera;

    /** @param elenco vista dell'elenco a cui si torna; {@code torna} il testo del pulsante (es. "Torna agli allievi") */
    protected PaginaScheda(Class<? extends Component> elenco, String torna) {
        this.elenco = elenco;
        Button indietro = new Button(torna, VaadinIcon.ARROW_LEFT.create(), e -> FiltriIndirizzo.torna(elenco, idAperto()));
        indietro.addThemeVariants(ButtonVariant.TERTIARY);
        indietro.addClassNames("self-start");
        titolo.addClassNames("m-0 text-(length:--aura-font-size-xl)");
        contenuto.addClassNames("w-full sm:max-w-3xl");
        pulsanti.addClassNames("flex flex-wrap gap-2 py-2");
        add(indietro, titolo, contenuto, pulsanti);
    }

    /** Indirizzo della scheda: {@code id} o nuova ({@code null}). */
    static RouteParameters parametri(Long id) {
        return new RouteParameters(new RouteParam(PARAMETRO_ID, id != null ? id.toString() : NUOVO));
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        uscitaLibera = false;
        String valore = event.getRouteParameters().get(PARAMETRO_ID).orElse(NUOVO);
        Optional<Long> id = NUOVO.equals(valore) ? Optional.empty() : Optional.of(Long.valueOf(valore));
        if (!carica(id)) {
            Notification.show("Scheda non trovata");
            event.forwardTo(elenco);
        }
    }

    /**
     * Costruisce la scheda ({@code empty} = nuova) con {@link #mostra}; {@code false} se la scheda non esiste.
     */
    protected abstract boolean carica(Optional<Long> id);

    /** Id della scheda aperta (per ritrovarla nell'elenco), {@code null} se nuova. */
    protected abstract Long idAperto();

    /** Esito di un salvataggio riuscito: id della scheda e messaggio da mostrare. */
    record Salvato(Long id, String messaggio) {
    }

    /**
     * Mostra la scheda: {@code salva} valida e salva, restituisce l'esito o {@code null} se non è andato (errori già
     * mostrati); {@code modificato} dice se ci sono modifiche non salvate.
     */
    protected void mostra(String titoloScheda, Component scheda, Modificato modificato, SerializableSupplier<Salvato> salva) {
        this.modificato = modificato;
        titolo.setText(titoloScheda);
        contenuto.removeAll();
        contenuto.add(scheda);
        Button annulla = new Button("Annulla", e -> FiltriIndirizzo.torna(elenco, idAperto()));
        Button salvaButton = new Button("Salva", e -> {
            Salvato esito = salva.get();
            if (esito != null) {
                uscitaLibera = true;
                Notification.show(esito.messaggio());
                FiltriIndirizzo.torna(elenco, esito.id());
            }
        });
        salvaButton.addThemeVariants(ButtonVariant.PRIMARY);
        pulsanti.removeAll();
        pulsanti.add(annulla, salvaButton);
    }

    /** Pulsante in più, prima di "Annulla" (dopo {@link #mostra}). */
    protected void aggiungiPulsante(Component pulsante) {
        pulsanti.addComponentAsFirst(pulsante);
    }

    /** Esce verso un'altra pagina senza chiedere (es. dopo un'eliminazione). */
    protected void esciSenzaChiedere(Runnable navigazione) {
        uscitaLibera = true;
        navigazione.run();
    }

    @Override
    public void beforeLeave(BeforeLeaveEvent event) {
        if (uscitaLibera || !modificato.getAsBoolean()) {
            return;
        }
        BeforeLeaveEvent.ContinueNavigationAction azione = event.postpone();
        Dialog conferma = ViewSupport.dialog("Modifiche non salvate", "420px");
        conferma.add(new Span("La scheda ha modifiche non salvate: uscire senza salvarle?"));
        Button resta = new Button("Resta", e -> conferma.close());
        resta.addThemeVariants(ButtonVariant.TERTIARY);
        Button esci = new Button("Esci senza salvare", e -> {
            conferma.close();
            uscitaLibera = true;
            azione.proceed();
        });
        esci.addThemeVariants(ButtonVariant.PRIMARY, ButtonVariant.ERROR);
        conferma.getFooter().add(resta, esci);
        conferma.open();
    }

    @Override
    public String getPageTitle() {
        return titolo.getText();
    }

    /** Naviga alla scheda {@code id} della pagina indicata ({@code null} = nuova). */
    static void apri(Class<? extends PaginaScheda> pagina, Long id) {
        UI.getCurrentOrThrow().navigate(pagina, parametri(id));
    }
}
