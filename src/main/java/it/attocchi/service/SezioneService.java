package it.attocchi.service;

import it.attocchi.entity.Sezione;
import it.attocchi.entity.User;
import it.attocchi.repository.SezioneRepository;
import it.attocchi.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Sezioni della banda (gestite da admin e segreteria in Impostazioni; elimina solo l'admin, e solo le sezioni che nessun
 * musicista usa). Lo staff di una sezione sono utenti con il ruolo STAFF.
 */
@Service
@Transactional(readOnly = true)
public class SezioneService {

    private final Permessi permessi;

    public static final String RUOLO_STAFF = "STAFF";


    private final SezioneRepository sezioneRepository;
    private final UserRepository userRepository;
    private final List<SezioneUsata> usi;

    /** Chi usa una sezione (es. i musicisti): una sezione usata non si elimina. */
    public interface SezioneUsata {
        boolean usa(Long sezioneId);
    }

    public SezioneService(SezioneRepository sezioneRepository, UserRepository userRepository, List<SezioneUsata> usi, Permessi permessi) {
        this.permessi = permessi;
        this.sezioneRepository = sezioneRepository;
        this.userRepository = userRepository;
        this.usi = usi;
    }

    /** Tutte le sezioni, nell'ordine configurato ({@link Sezione#PER_ORDINE}). */
    public List<Sezione> elenco() {
        return sezioneRepository.findAll().stream().sorted(Sezione.PER_ORDINE).toList();
    }

    /** Sezioni che si possono assegnare ai musicisti, nell'ordine configurato. */
    public List<Sezione> attive() {
        return elenco().stream().filter(Sezione::isAttiva).toList();
    }

    /** Sposta la sezione di un posto (su = verso l'inizio) e rinumera tutte da 1; ai bordi non cambia nulla. */
    @Transactional
    public void sposta(Long id, boolean su) {
        List<Sezione> sezioni = new ArrayList<>(elenco());
        int i = sezioni.indexOf(trova(id));
        int j = su ? i - 1 : i + 1;
        if (i >= 0 && j >= 0 && j < sezioni.size()) {
            sezioni.add(j, sezioni.remove(i));
        }
        rinumera(sezioni);
    }

    /**
     * All'avvio: se qualche sezione non ha un ordine (colonna nuova), le rinumera tutte; quelle senza vanno in fondo in
     * ordine di nome, quindi la prima volta l'ordine è alfabetico.
     */
    @Transactional
    public void inizializzaOrdine() {
        List<Sezione> sezioni = elenco();
        if (sezioni.stream().anyMatch(s -> s.getOrdine() == null)) {
            rinumera(sezioni);
        }
    }

    private static void rinumera(List<Sezione> sezioni) {
        for (int n = 0; n < sezioni.size(); n++) {
            sezioni.get(n).setOrdine(n + 1);
        }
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

    /**
     * Crea o modifica una sezione: nome obbligatorio e unico, minimo non negativo, staff (principale e altro) solo utenti
     * STAFF, il principale non anche nell'altro staff.
     */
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
        User principale = sezione.getStaffPrincipale();
        if (principale != null) {
            if (!principale.getRoles().contains(RUOLO_STAFF)) {
                throw new IllegalArgumentException(principale.getNomeCompleto() + " non ha il ruolo Staff");
            }
            if (sezione.getStaff().stream().anyMatch(u -> u.getId().equals(principale.getId()))) {
                throw new IllegalArgumentException(principale.getNomeCompleto()
                    + " è già lo staff principale: toglilo dall'altro staff");
            }
        }
        sezione.setNome(nome);
        if (sezione.getOrdine() == null) {
            // Una sezione nuova va in fondo
            sezione.setOrdine(sezioneRepository.findAll().stream().map(Sezione::getOrdine)
                .filter(o -> o != null).max(Integer::compare).orElse(0) + 1);
        }
        return sezioneRepository.save(sezione);
    }

    /** Una sezione non attiva non si assegna più, ma resta ai musicisti che la hanno già. */
    @Transactional
    public void impostaAttiva(Long id, boolean attiva) {
        trova(id).setAttiva(attiva);
    }

    /** Come {@link #elimina(Long)}, dalle viste: elimina la sezione solo l'admin. */
    @Transactional
    public void elimina(Long id, String username) {
        permessi.verificaAdmin(username);
        elimina(id);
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
