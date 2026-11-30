package it.attocchi.service;

import it.attocchi.entity.Sezione;
import it.attocchi.entity.User;
import it.attocchi.repository.SezioneRepository;
import it.attocchi.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

/**
 * Chi può fare cosa nella banda: admin e segreteria gestiscono musicisti ed eventi; il maestro gestisce gli eventi e
 * vede tutte le sezioni; lo staff vede e corregge le sezioni di cui è staff; il musicista solo sé stesso.
 */
@Service
@Transactional(readOnly = true)
public class PermessiBanda {

    public static final String MUSICISTA = "MUSICISTA";
    public static final String STAFF = "STAFF";
    public static final String MAESTRO = "MAESTRO";

    private final UserRepository userRepository;
    private final SezioneRepository sezioneRepository;

    public PermessiBanda(UserRepository userRepository, SezioneRepository sezioneRepository) {
        this.userRepository = userRepository;
        this.sezioneRepository = sezioneRepository;
    }

    public Set<String> ruoli(String username) {
        return username == null ? Set.of()
            : userRepository.findByUsername(username).map(User::getRoles).map(Set::copyOf).orElse(Set.of());
    }

    /** Admin e segreteria: schede dei musicisti. */
    public boolean gestisceMusicisti(String username) {
        Set<String> ruoli = ruoli(username);
        return ruoli.contains("ADMIN") || ruoli.contains("SEGRETERIA");
    }

    /** Admin, segreteria e maestro: creano e modificano gli eventi, vedono e correggono tutte le sezioni. */
    public boolean gestisceEventi(String username) {
        Set<String> ruoli = ruoli(username);
        return ruoli.contains("ADMIN") || ruoli.contains("SEGRETERIA") || ruoli.contains(MAESTRO);
    }

    /** Sezioni di cui l'utente è staff (vuoto senza il ruolo STAFF). */
    public List<Sezione> sezioniStaff(String username) {
        if (!ruoli(username).contains(STAFF)) {
            return List.of();
        }
        return sezioneRepository.findAll().stream().filter(s -> s.haStaff(username)).sorted(Sezione.PER_ORDINE).toList();
    }

    /** Se vede le adesioni di tutte le sezioni o almeno di una (staff). */
    public boolean vedeAdesioni(String username) {
        return gestisceEventi(username) || !sezioniStaff(username).isEmpty();
    }

    /** Se può vedere e correggere chi suona nella sezione. */
    public boolean puoCorreggere(String username, Sezione sezione) {
        return gestisceEventi(username) || (sezione != null && sezioniStaff(username).contains(sezione));
    }
}
