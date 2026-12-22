package it.attocchi.service;

import java.util.Collection;
import java.util.List;

/**
 * Pubblicato quando degli utenti perdono l'accesso o parte dei permessi (disattivati, sospesi, eliminati, con un ruolo
 * tolto): dopo il commit le loro sessioni aperte si chiudono ({@code security/SessioniUtenti}), perché i ruoli della
 * sessione sono quelli dell'accesso.
 */
public record AccessoRevocato(List<String> usernames) {

    public static AccessoRevocato di(Collection<String> usernames) {
        return new AccessoRevocato(List.copyOf(usernames));
    }

    public static AccessoRevocato di(String username) {
        return new AccessoRevocato(List.of(username));
    }
}
