package it.attocchi.service;

import it.attocchi.entity.Corso;
import it.attocchi.entity.Lezione;
import it.attocchi.entity.Luogo;
import it.attocchi.repository.CorsoRepository;
import it.attocchi.repository.LezioneRepository;
import it.attocchi.repository.LuogoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.List;
import java.util.Set;

/** Elenco dei luoghi di corsi e lezioni (gestito da admin e segreteria; elimina solo l'admin). */
@Service
@Transactional(readOnly = true)
public class LuogoService {

    private final Permessi permessi;

    public static final Comparator<Luogo> PER_NOME = Comparator.comparing(Luogo::getNome, String.CASE_INSENSITIVE_ORDER);

    private final LuogoRepository luogoRepository;
    private final CorsoRepository corsoRepository;
    private final LezioneRepository lezioneRepository;

    public LuogoService(LuogoRepository luogoRepository, CorsoRepository corsoRepository,
                        LezioneRepository lezioneRepository, Permessi permessi) {
        this.permessi = permessi;
        this.luogoRepository = luogoRepository;
        this.corsoRepository = corsoRepository;
        this.lezioneRepository = lezioneRepository;
    }

    /** Tutti i luoghi, in ordine di nome. */
    public List<Luogo> elenco() {
        return luogoRepository.findAllByOrderByNomeAsc();
    }

    /** Luoghi che si possono scegliere per corsi e lezioni. */
    public List<Luogo> attivi() {
        return luogoRepository.findByAttivoTrueOrderByNomeAsc();
    }

    /** Id dei luoghi usati da almeno un corso o una lezione (non eliminabili). */
    public Set<Long> usati() {
        Set<Long> usati = new HashSet<>(corsoRepository.findLuoghiPredefinitiUsati());
        usati.addAll(corsoRepository.findLuoghiAbilitatiUsati());
        usati.addAll(lezioneRepository.findLuoghiUsati());
        return usati;
    }

    /**
     * Scelte per una lezione: prima i luoghi abilitati del corso (predefinito in testa), poi gli altri luoghi attivi;
     * comprende il luogo già assegnato alla lezione anche se non è più attivo.
     */
    public List<Luogo> sceltePerLezione(Lezione lezione) {
        Corso corso = lezione.getCorso();
        Map<Long, Luogo> scelte = new LinkedHashMap<>();
        if (corso.getLuogo() != null) {
            scelte.put(corso.getLuogo().getId(), corso.getLuogo());
        }
        corso.getLuoghiAbilitati().stream().sorted(PER_NOME).forEach(l -> scelte.putIfAbsent(l.getId(), l));
        if (lezione.getLuogo() != null) {
            scelte.putIfAbsent(lezione.getLuogo().getId(), lezione.getLuogo());
        }
        attivi().forEach(l -> scelte.putIfAbsent(l.getId(), l));
        return List.copyOf(scelte.values());
    }

    /** Scelte per un corso: i luoghi attivi più quelli che ha già (anche se non più attivi), in ordine di nome. */
    public List<Luogo> scelteCorso(Collection<Luogo> giaAssegnati) {
        Map<Long, Luogo> scelte = new LinkedHashMap<>();
        attivi().forEach(l -> scelte.put(l.getId(), l));
        giaAssegnati.stream().filter(Objects::nonNull).forEach(l -> scelte.putIfAbsent(l.getId(), l));
        return scelte.values().stream().sorted(PER_NOME).toList();
    }

    /** Crea o rinomina un luogo; il nome è obbligatorio e unico (senza distinguere maiuscole). */
    @Transactional
    public Luogo salva(Luogo luogo) {
        String nome = luogo.getNome() == null ? "" : luogo.getNome().strip();
        if (nome.isEmpty()) {
            throw new IllegalArgumentException("Inserisci il nome del luogo");
        }
        if (nome.length() > Luogo.LUNGHEZZA_NOME) {
            throw new IllegalArgumentException("Il nome può avere al massimo " + Luogo.LUNGHEZZA_NOME + " caratteri");
        }
        boolean doppio = luogo.getId() == null ? luogoRepository.existsByNomeIgnoreCase(nome)
            : luogoRepository.existsByNomeIgnoreCaseAndIdNot(nome, luogo.getId());
        if (doppio) {
            throw new IllegalArgumentException("Il luogo " + nome + " è già presente");
        }
        luogo.setNome(nome);
        return luogoRepository.save(luogo);
    }

    /** Un luogo non attivo non si può più scegliere, ma resta su corsi e lezioni che lo hanno già. */
    @Transactional
    public void impostaAttivo(Long id, boolean attivo) {
        luogoRepository.findById(id).orElseThrow().setAttivo(attivo);
    }

    /** Come {@link #elimina(Long)}, dalle viste: elimina il luogo solo l'admin. */
    @Transactional
    public void elimina(Long id, String username) {
        permessi.verificaAdmin(username);
        elimina(id);
    }

    @Transactional
    public void elimina(Long id) {
        Luogo luogo = luogoRepository.findById(id).orElseThrow();
        if (usati().contains(id)) {
            throw new IllegalStateException("Il luogo " + luogo.getNome() + " è usato da corsi o lezioni: disattivalo");
        }
        luogoRepository.delete(luogo);
    }
}
