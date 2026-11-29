package it.attocchi.service;

import it.attocchi.entity.Sezione;
import it.attocchi.entity.User;
import it.attocchi.repository.SezioneRepository;
import it.attocchi.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/**
 * Sezioni della banda (gestite da admin e segreteria in Impostazioni; elimina solo l'admin, e solo le sezioni che nessun
 * musicista usa). Lo staff di una sezione sono utenti con il ruolo STAFF.
 */
@Service
@Transactional(readOnly = true)
public class SezioneService {

    public static final String RUOLO_STAFF = "STAFF";

    public static final Comparator<Sezione> PER_NOME = Comparator.comparing(Sezione::getNome, String.CASE_INSENSITIVE_ORDER);

    private final SezioneRepository sezioneRepository;
    private final UserRepository userRepository;
    private final List<SezioneUsata> usi;

    /** Chi usa una sezione (es. i musicisti): una sezione usata non si elimina. */
    public interface SezioneUsata {
        boolean usa(Long sezioneId);
    }

    public SezioneService(SezioneRepository sezioneRepository, UserRepository userRepository, List<SezioneUsata> usi) {
        this.sezioneRepository = sezioneRepository;
        this.userRepository = userRepository;
        this.usi = usi;
    }

    /** Tutte le sezioni, in ordine di nome. */
    public List<Sezione> elenco() {
        return sezioneRepository.findAllByOrderByNomeAsc();
    }

    /** Sezioni che si possono assegnare ai musicisti. */
    public List<Sezione> attive() {
        return sezioneRepository.findByAttivaTrueOrderByNomeAsc();
    }

    public Sezione trova(Long id) {
        return sezioneRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Sezione non trovata: " + id));
    }

    /** Sezioni di cui l'utente è staff. */
    public List<Sezione> delloStaff(String username) {
        return elenco().stream().filter(s -> s.haStaff(username)).toList();
    }

    /** Utenti che si possono indicare come staff di una sezione (ruolo STAFF). */
    public List<User> utentiStaff() {
        return userRepository.findByRuolo(RUOLO_STAFF);
    }

    public boolean usata(Long sezioneId) {
        return usi.stream().anyMatch(u -> u.usa(sezioneId));
    }

    /** Crea o modifica una sezione: nome obbligatorio e unico, minimo non negativo, staff solo utenti STAFF. */
    @Transactional
    public Sezione salva(Sezione sezione) {
        String nome = sezione.getNome() == null ? "" : sezione.getNome().strip();
        if (nome.isEmpty()) {
            throw new IllegalArgumentException("Inserisci il nome della sezione");
        }
        if (nome.length() > Sezione.LUNGHEZZA_NOME) {
            throw new IllegalArgumentException("Il nome può avere al massimo " + Sezione.LUNGHEZZA_NOME + " caratteri");
        }
        boolean doppio = sezione.getId() == null ? sezioneRepository.existsByNomeIgnoreCase(nome)
            : sezioneRepository.existsByNomeIgnoreCaseAndIdNot(nome, sezione.getId());
        if (doppio) {
            throw new IllegalArgumentException("La sezione " + nome + " è già presente");
        }
        if (sezione.getMinimo() < 0) {
            throw new IllegalArgumentException("Il numero minimo non può essere negativo");
        }
        sezione.getStaff().stream().filter(u -> !u.getRoles().contains(RUOLO_STAFF)).findFirst().ifPresent(u -> {
            throw new IllegalArgumentException(u.getNomeCompleto() + " non ha il ruolo Staff");
        });
        sezione.setNome(nome);
        return sezioneRepository.save(sezione);
    }

    /** Una sezione non attiva non si assegna più, ma resta ai musicisti che la hanno già. */
    @Transactional
    public void impostaAttiva(Long id, boolean attiva) {
        trova(id).setAttiva(attiva);
    }

    @Transactional
    public void elimina(Long id) {
        Sezione sezione = trova(id);
        if (usata(id)) {
            throw new IllegalStateException("La sezione " + sezione.getNome() + " è assegnata a dei musicisti: disattivala");
        }
        sezioneRepository.delete(sezione);
    }
}
