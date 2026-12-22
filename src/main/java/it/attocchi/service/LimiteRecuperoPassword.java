package it.attocchi.service;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Email di "Password dimenticata?" per account: al massimo {@link #MASSIMO} in {@link #FINESTRA}, così nessuno può
 * riempire di email la casella di un utente (né annullargli di continuo il link). Contatori in memoria: un solo server,
 * si azzerano al riavvio.
 */
@Component
public class LimiteRecuperoPassword {

    public static final int MASSIMO = 3;
    public static final Duration FINESTRA = Duration.ofHours(1);

    private final Map<Long, Deque<Instant>> invii = new ConcurrentHashMap<>();
    private Clock orologio = Clock.systemUTC();

    /** {@code true} (e lo conta) se all'account si può mandare un'altra email adesso. */
    public boolean consenti(Long userId) {
        Instant adesso = orologio.instant();
        boolean[] consentito = {false};
        invii.compute(userId, (id, recenti) -> {
            Deque<Instant> coda = recenti != null ? recenti : new ArrayDeque<>();
            coda.removeIf(t -> !t.plus(FINESTRA).isAfter(adesso));
            if (coda.size() < MASSIMO) {
                coda.addLast(adesso);
                consentito[0] = true;
            }
            return coda.isEmpty() ? null : coda;
        });
        return consentito[0];
    }

    /** Solo per i test: azzera i contatori e l'orologio. */
    public void azzera() {
        invii.clear();
        orologio = Clock.systemUTC();
    }

    /** Solo per i test. */
    void orologio(Clock orologio) {
        this.orologio = orologio;
    }
}
