package it.attocchi.views.admin;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.checkbox.CheckboxGroup;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.router.Route;
import it.attocchi.entity.User;
import it.attocchi.security.SecurityService;
import it.attocchi.security.SessioniUtenti;
import it.attocchi.views.ViewSupport;
import it.attocchi.service.SchedeRuoliService;
import it.attocchi.service.UserService;
import it.attocchi.views.FiltriIndirizzo;
import it.attocchi.views.MainLayout;
import jakarta.annotation.security.RolesAllowed;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Scheda di un utente (solo admin), pagina {@code utenti/<id>} o {@code utenti/nuovo} al posto del vecchio dialog di
 * Utenti: credenziali, contatti, stato e ruoli; con lo username generato non più attuale "Allinea username".
 */
@Route(value = "utenti" + PaginaScheda.MODELLO_ID, layout = MainLayout.class)
@RolesAllowed("ADMIN")
public class UtenteView extends PaginaScheda {

    private final UserService userService;
    private final SchedeRuoliService schedeRuoliService;
    private final SecurityService securityService;
    private final SessioniUtenti sessioniUtenti;
    private User user;

    public UtenteView(UserService userService, SchedeRuoliService schedeRuoliService, SecurityService securityService,
                      SessioniUtenti sessioniUtenti) {
        super(UtentiView.class, "Torna agli utenti");
        this.userService = userService;
        this.schedeRuoliService = schedeRuoliService;
        this.securityService = securityService;
        this.sessioniUtenti = sessioniUtenti;
    }

    /** Apre la scheda dell'utente ({@code null} = nuovo). */
    public static void apri(Long id) {
        apri(UtenteView.class, id);
    }

    @Override
    protected Long idAperto() {
        return user != null ? user.getId() : null;
    }

    @Override
    protected boolean carica(Optional<Long> id) {
        user = id.isPresent() ? userService.findById(id.get()) : new User();
        if (user == null) {
            return false;
        }
        FormLayout formLayout = new FormLayout();
        Binder<User> binder = new Binder<>(User.class);

        TextField username = new TextField("Username");
        PasswordField password = new PasswordField("Password");
        TextField nome = new TextField("Nome");
        TextField cognome = new TextField("Cognome");
        TextField email = new TextField("Email");
        TextField telefono = new TextField("Telefono");

        Checkbox attivo = new Checkbox("Attivo");
        attivo.setTooltipText("Solo un utente attivo può accedere all'app");

        CheckboxGroup<String> roles = new CheckboxGroup<>();
        roles.setLabel("Ruoli");
        roles.setItems(Arrays.asList("ADMIN", "SEGRETERIA", "INSEGNANTE", "ALLIEVO", "GENITORE", "MUSICISTA", "STAFF", "MAESTRO"));

        if (user.getId() != null) {
            password.setPlaceholder("Lascia vuoto per non modificare");
        } else {
            password.setRequiredIndicatorVisible(true);
        }

        // Obbligatori: username (anche i soli spazi contano come vuoto, salvato senza spazi ai lati), nome e cognome
        boolean nuovo = user.getId() == null;
        String usernameAttuale = user.getUsername();
        binder.forField(username).asRequired("Inserisci lo username")
            .withValidator(u -> u != null && !u.isBlank(), "Inserisci lo username")
            .withValidator(u -> u.strip().equals(usernameAttuale) || !userService.existsByUsername(u.strip()), "Username già in uso")
            .bind(User::getUsername, (u, v) -> u.setUsername(v.strip()));
        binder.forField(nome).asRequired("Inserisci il nome").bind(User::getNome, User::setNome);
        binder.forField(cognome).asRequired("Inserisci il cognome").bind(User::getCognome, User::setCognome);
        binder.forField(email).bind(User::getEmail, User::setEmail);
        binder.forField(telefono).bind(User::getTelefono, User::setTelefono);
        binder.forField(attivo).bind(User::isEnabled, User::setEnabled);
        binder.forField(roles).bind(User::getRoles, User::setRoles);

        binder.readBean(user);

        formLayout.add(username, password, nome, cognome, email, telefono, attivo, roles);
        User questo = user;

        mostra(nuovo ? "Nuovo utente" : user.getNomeCompleto(), formLayout,
            () -> binder.hasChanges() || !password.isEmpty(), () -> {
                // Errori sui campi, mai un valore mancante che fallisce sul database
                boolean passwordOk = !nuovo || !password.isEmpty();
                password.setInvalid(!passwordOk);
                password.setErrorMessage(passwordOk ? null : "Inserisci la password");
                if (!(binder.validate().isOk() & passwordOk) || !binder.writeBeanIfValid(questo)) {
                    return null;
                }
                try {
                    // Con i ruoli Insegnante o Genitore crea anche la scheda che manca, così compare in quegli elenchi
                    return new Salvato(schedeRuoliService.salvaUtente(questo, password.getValue(), ViewSupport.utente()).getId(),
                        "Utente salvato con successo");
                } catch (Exception ex) {
                    Notification.show("Errore nel salvataggio: " + ViewSupport.messaggio(ex));
                    return null;
                }
            });
        // Username generato non più attuale: si allinea a nome e cognome salvati
        if (!nuovo) {
            userService.proposta(user).ifPresent(proposto -> {
                Button allinea = new Button("Allinea username (" + proposto + ")", VaadinIcon.EXCHANGE.create(),
                    e -> allinea(questo.getId()));
                allinea.setTooltipText("Lo username generato non corrisponde più a nome e cognome");
                aggiungiPulsante(allinea);
            });
        }
        return true;
    }

    /** Allinea lo username, chiude le sessioni dell'utente e torna all'elenco; se è il proprio, esce. */
    private void allinea(Long userId) {
        String corrente = securityService.getUsername().orElse("");
        try {
            Map<String, String> cambiati = userService.allineaUsername(List.of(userId), corrente);
            sessioniUtenti.chiudi(cambiati.keySet());
            if (cambiati.containsKey(corrente)) {
                securityService.logout();
                return;
            }
            Notification.show("Username allineati: " + cambiati.size());
            esciSenzaChiedere(() -> FiltriIndirizzo.torna(UtentiView.class, userId));
        } catch (RuntimeException ex) {
            Notification.show("Allineamento non riuscito: " + ViewSupport.messaggio(ex));
        }
    }
}
