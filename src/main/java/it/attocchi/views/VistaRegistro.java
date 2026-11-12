package it.attocchi.views;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.function.SerializableConsumer;
import com.vaadin.flow.server.VaadinSession;

/**
 * Vista del registro delle presenze (pagina Gestisci presenze, schede in fondo, nell'ordine delle costanti): la scelta
 * è ricordata sul dispositivo ({@code localStorage}, chiave {@value #CHIAVE}) e copiata nella sessione, da cui il
 * registro la legge all'apertura. Di default {@link #TOCCO}, per tutti i ruoli. La vista "Compatta" del prototipo è
 * stata tolta il 12-11-2026 ([F-2026-11-12/REGISTRO.1]); la chiave è cambiata allora, così le scelte salvate prima si
 * ignorano e tutti ripartono da {@link #TOCCO}.
 */
public enum VistaRegistro {
    TOCCO("Tocco sul nome"),
    ATTUALE("Attuale");

    static final String CHIAVE = "vista-registro-2";

    private final String etichetta;

    VistaRegistro(String etichetta) {
        this.etichetta = etichetta;
    }

    public String getEtichetta() {
        return etichetta;
    }

    /** Vista scelta in questa sessione; {@link #TOCCO} se non ancora scelta (o non ancora letta dal dispositivo). */
    public static VistaRegistro corrente() {
        VaadinSession sessione = VaadinSession.getCurrent();
        Object valore = sessione != null ? sessione.getAttribute(CHIAVE) : null;
        return valore instanceof VistaRegistro vista ? vista : TOCCO;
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
