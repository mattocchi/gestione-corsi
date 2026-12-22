package it.attocchi.security;

import it.attocchi.service.AccessoRevocato;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Collection;

/**
 * Sessioni aperte degli utenti (dal {@link SessionRegistry} di {@link SecurityConfig}): quando cambia lo username di un
 * utente le sue sessioni si chiudono, perché il loro principal ha ancora quello vecchio; alla richiesta successiva si
 * torna all'accesso.
 */
@Component
public class SessioniUtenti {

    private static final Logger log = LoggerFactory.getLogger(SessioniUtenti.class);

    private final SessionRegistry sessionRegistry;

    public SessioniUtenti(SessionRegistry sessionRegistry) {
        this.sessionRegistry = sessionRegistry;
    }

    /**
     * Utenti che hanno perso l'accesso o un ruolo: le loro sessioni si chiudono dopo il commit (senza transazione
     * subito), così al nuovo accesso i ruoli sono già quelli salvati.
     */
    @TransactionalEventListener(fallbackExecution = true)
    public void accessoRevocato(AccessoRevocato evento) {
        int chiuse = chiudi(evento.usernames());
        if (chiuse > 0) {
            log.info("Chiuse {} sessioni di {}: accesso o ruoli cambiati", chiuse, evento.usernames());
        }
    }

    /** Chiude ogni sessione degli utenti con questi username; restituisce quante. */
    public int chiudi(Collection<String> usernames) {
        int chiuse = 0;
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (principal instanceof UserDetails utente && usernames.contains(utente.getUsername())) {
                for (SessionInformation sessione : sessionRegistry.getAllSessions(principal, false)) {
                    sessione.expireNow();
                    chiuse++;
                }
            }
        }
        return chiuse;
    }
}
