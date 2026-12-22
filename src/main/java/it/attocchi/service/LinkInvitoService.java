package it.attocchi.service;

import it.attocchi.config.RecuperoPasswordProperties;
import it.attocchi.entity.RecuperoPassword;
import it.attocchi.entity.User;
import it.attocchi.repository.RecuperoPasswordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Link d'invito ad accedere ({@code nuova-password?token=…} con {@link RecuperoPassword#isInvito()}): impostata la
 * password l'account si attiva e l'utente entra subito. Usato dall'invito di {@link RecuperoPasswordService#invita} e
 * dall'email di conferma di iscrizione a chi non è mai entrato ({@link EmailService}); separato da
 * {@link RecuperoPasswordService} perché quello dipende da {@link EmailService}.
 */
@Service
@Transactional(readOnly = true)
public class LinkInvitoService {

    private final RecuperoPasswordRepository recuperoPasswordRepository;
    private final RecuperoPasswordProperties proprieta;

    public LinkInvitoService(RecuperoPasswordRepository recuperoPasswordRepository, RecuperoPasswordProperties proprieta) {
        this.recuperoPasswordRepository = recuperoPasswordRepository;
        this.proprieta = proprieta;
    }

    /**
     * Nuovo link d'invito per {@code user}, valido {@code giorni} giorni, e aggiorna {@link User#getInvitatoIl()}.
     * Con {@code annullaPrecedenti} i link precedenti dell'account (invito, recupero) non valgono più, come per un invito
     * esplicito o una reimpostazione dell'accesso; senza (conferme di iscrizione) restano validi, così due conferme allo
     * stesso genitore non si annullano a vicenda: al primo uso si annullano tutti. {@code user} dev'essere gestito dalla
     * transazione.
     */
    @Transactional
    public String crea(User user, int giorni, boolean annullaPrecedenti) {
        String token = RecuperoPasswordService.nuovoToken();
        if (annullaPrecedenti) {
            recuperoPasswordRepository.deleteByUserId(user.getId());
        }
        recuperoPasswordRepository.save(new RecuperoPassword(user, RecuperoPasswordService.hash(token),
            LocalDateTime.now().plusDays(giorni), true));
        user.setInvitatoIl(LocalDateTime.now());
        return proprieta.linkNuovaPassword(token);
    }

    /** Link d'esempio per le anteprime, senza token valido. */
    public String esempio() {
        return proprieta.linkNuovaPassword("…");
    }
}
