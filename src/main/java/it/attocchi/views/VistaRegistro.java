package it.attocchi.views;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.function.SerializableConsumer;
import com.vaadin.flow.server.VaadinSession;

/**
 * Vista del registro delle presenze (pagina Gestisci presenze, schede in fondo): la scelta è ricordata sul dispositivo
 * ({@code localStorage}, chiave {@value #CHIAVE}) e copiata nella sessione, da cui il registro la legge all'apertura.
 * Prototipo per confrontare le varianti con gli insegnanti; di default {@link #ATTUALE}.
 */
public enum VistaRegistro {
    ATTUALE("Attuale"),
    COMPATTA("Compatta"),
    TOCCO("Tocco sul nome");

    static final String CHIAVE = "vista-registro";

    private final String etichetta;

    VistaRegistro(String etichetta) {
        this.etichetta = etichetta;
    }

    public String getEtichetta() {
        return etichetta;
    }

    /** Vista scelta in questa sessione; {@link #ATTUALE} se non ancora scelta (o non ancora letta dal dispositivo). */
    public static VistaRegistro corrente() {
        VaadinSession sessione = VaadinSession.getCurrent();
        Object valore = sessione != null ? sessione.getAttribute(CHIAVE) : null;
        return valore instanceof VistaRegistro vista ? vista : ATTUALE;
    }

    /**
     * Legge la scelta salvata sul dispositivo, la copia nella sessione e la passa a {@code letta} (senza effetto se
     * assente o illeggibile).
     */
    public static void carica(UI ui, SerializableConsumer<VistaRegistro> letta) {
        ui.getPage().executeJs("try { return localStorage.getItem($0); } catch (e) { return null; }", CHIAVE)
            .then(String.class, valore -> {
                for (VistaRegistro vista : values()) {
                    if (vista.name().equals(valore)) {
                        ui.getSession().setAttribute(CHIAVE, vista);
                        letta.accept(vista);
                    }
                }
            });
    }

    /** Ricorda la scelta nella sessione e sul dispositivo. */
    public static void salva(VistaRegistro vista) {
        VaadinSession.getCurrent().setAttribute(CHIAVE, vista);
        UI.getCurrentOrThrow().getPage()
            .executeJs("try { localStorage.setItem($0, $1); } catch (e) { }", CHIAVE, vista.name());
    }
}
