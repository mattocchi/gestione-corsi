package it.attocchi.security;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tentativi di accesso sbagliati per nome (username o email, come scritto nel form): dopo {@link #MASSIMO} password
 * sbagliate di fila, entro {@link #BLOCCO} l'una dall'altra, quel nome è bloccato per {@link #BLOCCO} anche con la
 * password giusta. Contatori in memoria: un solo server, si azzerano al riavvio.
 */
@Component
public class TentativiAccesso {

    public static final int MASSIMO = 5;
    public static final Duration BLOCCO = Duration.ofMinutes(15);
    /** Oltre questo numero di nomi si tolgono quelli scaduti, così la mappa non cresce con nomi inventati. */
    private static final int PULIZIA_OLTRE = 10_000;

    private record Stato(int falliti, Instant ultimo, Instant bloccatoFino) {
    }

    private final Map<String, Stato> stati = new ConcurrentHashMap<>();
    private Clock orologio = Clock.systemUTC();

    /** {@code true} se il nome è bloccato adesso. */
    public boolean bloccato(String nome) {
        Stato stato = stati.get(chiave(nome));
        return stato != null && stato.bloccatoFino() != null && orologio.instant().isBefore(stato.bloccatoFino());
    }

    /** Password sbagliata: al {@link #MASSIMO}-esimo tentativo di fila il nome si blocca. */
    public void fallito(String nome) {
        Instant adesso = orologio.instant();
        stati.compute(chiave(nome), (k, stato) -> {
            int falliti = stato == null || stato.ultimo().plus(BLOCCO).isBefore(adesso) ? 1 : stato.falliti() + 1;
            return falliti >= MASSIMO ? new Stato(0, adesso, adesso.plus(BLOCCO)) : new Stato(falliti, adesso, null);
        });
        if (stati.size() > PULIZIA_OLTRE) {
            stati.values().removeIf(s -> s.ultimo().plus(BLOCCO).isBefore(adesso)
                && (s.bloccatoFino() == null || s.bloccatoFino().isBefore(adesso)));
        }
    }

    /** Accesso riuscito: si riparte da zero. */
    public void riuscito(String nome) {
        stati.remove(chiave(nome));
    }

    /** Solo per i test. */
    void azzera() {
        stati.clear();
        orologio = Clock.systemUTC();
    }

    /** Solo per i test. */
    void orologio(Clock orologio) {
        this.orologio = orologio;
    }

    private static String chiave(String nome) {
        return nome == null ? "" : nome.strip().toLowerCase(Locale.ROOT);
    }
}
