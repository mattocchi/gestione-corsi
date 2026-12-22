package it.attocchi.security;

import org.springframework.security.authentication.AccountStatusException;

/** Accesso rifiutato perché il nome è bloccato da troppe password sbagliate ({@link TentativiAccesso}). */
public class TroppiTentativiException extends AccountStatusException {

    public TroppiTentativiException(String messaggio) {
        super(messaggio);
    }
}
