package it.attocchi.service;

import it.attocchi.entity.User;
import it.attocchi.repository.UserRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * Controlli dei ruoli lato servizio, letti dal database con lo username dell'utente corrente: le viste nascondono i
 * pulsanti, i servizi rifiutano comunque chi non ha il ruolo (es. le eliminazioni riservate all'admin).
 */
@Component
@Transactional(readOnly = true)
public class Permessi {

    public static final String ADMIN = "ADMIN";
    public static final String SEGRETERIA = "SEGRETERIA";

    private final UserRepository userRepository;

    public Permessi(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** Ruoli dell'utente, vuoti se non esiste. */
    public Set<String> ruoli(String username) {
        return username == null ? Set.of() : userRepository.findByUsername(username).map(User::getRoles).map(Set::copyOf)
            .orElse(Set.of());
    }

    public boolean isAdmin(String username) {
        return ruoli(username).contains(ADMIN);
    }

    /** Admin o segreteria. */
    public boolean isStaff(String username) {
        return staff(ruoli(username));
    }

    /** Ruoli di admin o segreteria (lo staff che gestisce i corsi). */
    public static boolean staff(Set<String> ruoli) {
        return ruoli.contains(ADMIN) || ruoli.contains(SEGRETERIA);
    }

    /** {@link IllegalStateException} se l'utente non è admin. */
    public void verificaAdmin(String username) {
        if (!isAdmin(username)) {
            throw new IllegalStateException("Operazione riservata all'admin");
        }
    }

    /** {@link IllegalStateException} se l'utente non è admin o segreteria. */
    public void verificaStaff(String username) {
        if (!isStaff(username)) {
            throw new IllegalStateException("Operazione riservata ad admin e segreteria");
        }
    }
}
