package it.attocchi.views;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.server.DefaultErrorHandler;
import com.vaadin.flow.server.ErrorEvent;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.springframework.stereotype.Component;

/**
 * Errori non gestiti dalle pagine (eccezioni sfuggite a un listener): Vaadin li scrive nel log come sempre
 * ({@link DefaultErrorHandler}) e l'utente vede un messaggio generico invece di nulla o del testo tecnico.
 * Le regole violate (es. "Il corso ha pagamenti registrati") le mostrano le pagine con {@link ViewSupport#messaggio}.
 */
@Component
public class GestoreErrori implements VaadinServiceInitListener {

    static final String MESSAGGIO_GENERICO = "Si è verificato un errore imprevisto: riprova, e se si ripete avvisa l'amministratore";

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.getSource().addSessionInitListener(e -> e.getSession().setErrorHandler(new Gestore()));
    }

    private static final class Gestore extends DefaultErrorHandler {

        @Override
        public void error(ErrorEvent event) {
            if (!shouldHandle(findRelevantThrowable(event.getThrowable()))) {
                return;
            }
            super.error(event);
            UI ui = UI.getCurrent();
            if (ui != null) {
                ui.access(() -> Notification.show(MESSAGGIO_GENERICO, 5000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.ERROR));
            }
        }
    }
}
