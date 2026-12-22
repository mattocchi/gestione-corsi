package it.attocchi.service;

import it.attocchi.entity.Anagrafica;
import it.attocchi.entity.Musicista;
import it.attocchi.entity.Sezione;
import it.attocchi.entity.User;
import it.attocchi.repository.AdesioneRepository;
import it.attocchi.repository.LinkAdesioneRepository;
import it.attocchi.repository.MusicistaRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Schede dei musicisti: admin e segreteria le gestiscono (elimina solo l'admin), maestro e staff le vedono (lo staff
 * solo quelle delle sue sezioni).
 */
@Service
@Transactional(readOnly = true)
public class MusicistaService implements SezioneService.SezioneUsata {

    private final ApplicationEventPublisher eventi;

    private final Permessi ruoli;

    /** Per sezione principale nell'ordine configurato (senza sezione in fondo), poi cognome e nome. */
    public static final Comparator<Musicista> PER_SEZIONE = Comparator
        .comparing(Musicista::getSezionePrincipale, Comparator.nullsLast(Sezione.PER_ORDINE))
        .thenComparing(m -> m.getUser().getCognome(), Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
        .thenComparing(m -> m.getUser().getNome(), Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));

    private final MusicistaRepository musicistaRepository;
    private final UserService userService;
    private final PermessiBanda permessi;
    private final AdesioneRepository adesioneRepository;
    private final LinkAdesioneRepository linkAdesioneRepository;

    public MusicistaService(MusicistaRepository musicistaRepository, UserService userService, PermessiBanda permessi,
                            AdesioneRepository adesioneRepository, LinkAdesioneRepository linkAdesioneRepository, Permessi ruoli, ApplicationEventPublisher eventi) {
        this.eventi = eventi;
        this.ruoli = ruoli;
        this.musicistaRepository = musicistaRepository;
        this.userService = userService;
        this.permessi = permessi;
        this.adesioneRepository = adesioneRepository;
        this.linkAdesioneRepository = linkAdesioneRepository;
    }

    /** Musicisti che l'utente può vedere: tutti per admin, segreteria e maestro, quelli delle sue sezioni per lo staff. */
    public List<Musicista> visibiliA(String username) {
        if (permessi.gestisceEventi(username)) {
            return musicistaRepository.findAll().stream().sorted(PER_SEZIONE).toList();
        }
        List<Sezione> sezioni = permessi.sezioniStaff(username);
        return musicistaRepository.findAll().stream()
            .filter(m -> m.getSezioni().stream().anyMatch(sezioni::contains))
            .sorted(PER_SEZIONE).toList();
    }

    /** Musicisti attivi: possono rispondere agli eventi. */
    public List<Musicista> attivi() {
        return musicistaRepository.findByAttivoTrue().stream().sorted(PER_SEZIONE).toList();
    }

    public Musicista trova(Long id) {
        return musicistaRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Musicista non trovato: " + id));
    }

    public Optional<Musicista> findById(Long id) {
        return musicistaRepository.findById(id);
    }

    public Optional<Musicista> perUsername(String username) {
        return username == null ? Optional.empty() : musicistaRepository.findByUserUsername(username);
    }

    /** Primo numero di registro libero dopo l'ultimo (1 se nessuno ne ha), proposto a un nuovo musicista. */
    public int prossimoNumeroRegistro() {
        Integer massimo = musicistaRepository.massimoNumeroRegistro();
        return massimo == null ? 1 : massimo + 1;
    }

    /** Se il numero di registro non è già di un altro musicista ({@code musicistaId} null = nuovo). */
    public boolean numeroRegistroLibero(Integer numero, Long musicistaId) {
        return numero == null || (musicistaId == null ? !musicistaRepository.existsByNumeroRegistro(numero)
            : !musicistaRepository.existsByNumeroRegistroAndIdNot(numero, musicistaId));
    }

    /**
     * Salva insieme utente e scheda (admin e segreteria). Un musicista nuovo riceve il ruolo MUSICISTA; senza
     * username ha un accesso generato e disattivato ({@link UserService#accessoGeneratoSeManca}). La sezione
     * principale è obbligatoria e non può essere anche secondaria; il numero di registro, se c'è, è positivo e unico; data e mezzo del versamento della quota restano solo
     * negli anni con la quota versata.
     */
    @Transactional
    public Musicista salva(Musicista musicista, User user, String rawPassword) {
        if (musicista.getSezionePrincipale() == null) {
            throw new IllegalArgumentException("Scegli la sezione principale");
        }
        Integer numero = musicista.getNumeroRegistro();
        if (numero != null && numero < 1) {
            throw new IllegalArgumentException("Il numero di registro deve essere maggiore di zero");
        }
        if (!numeroRegistroLibero(numero, musicista.getId())) {
            throw new IllegalArgumentException("Il numero di registro " + numero + " è già di un altro musicista");
        }
        if (musicista.getNote() != null && musicista.getNote().length() > Musicista.LUNGHEZZA_NOTE) {
            throw new IllegalArgumentException("Le note possono avere al massimo " + Musicista.LUNGHEZZA_NOTE + " caratteri");
        }
        musicista.getTesseramenti().keySet().stream().filter(a -> a == null || a < 1900 || a > 2200).findFirst()
            .ifPresent(a -> {
                throw new IllegalArgumentException("Anno di tesseramento non valido: " + a);
            });
        // Data e mezzo del versamento solo con la quota versata
        musicista.getTesseramenti().values().stream().filter(t -> !t.isQuotaVersata()).forEach(t -> {
            t.setDataVersamento(null);
            t.setMezzo(null);
        });
        Set<Sezione> secondarie = new HashSet<>(musicista.getSezioniSecondarie());
        secondarie.remove(musicista.getSezionePrincipale());
        musicista.setSezioniSecondarie(secondarie);
        if (musicista.getId() == null) {
            user.getRoles().add(PermessiBanda.MUSICISTA);
            rawPassword = userService.accessoGeneratoSeManca(user, rawPassword);
        }
        musicista.setUser(userService.aggiorna(user, rawPassword));
        return musicistaRepository.save(musicista);
    }

    /**
     * Profilo del musicista (Il mio profilo): contatti dell'utente e dati anagrafici; sezioni, stato e tesseramento
     * restano di admin e segreteria.
     */
    @Transactional
    public Musicista aggiornaProfilo(String username, Musicista dati, User datiUtente) {
        Musicista musicista = musicistaRepository.findByUserUsername(username)
            .orElseThrow(() -> new IllegalArgumentException("Nessun musicista per l'utente " + username));
        userService.aggiornaContatti(username, datiUtente);
        Anagrafica.copia(dati, musicista);
        return musicista;
    }

    /** Come {@link #elimina(Long)}, dalle viste: elimina la scheda musicista solo l'admin. */
    @Transactional
    public void elimina(Long musicistaId, String username) {
        ruoli.verificaAdmin(username);
        elimina(musicistaId);
    }

    /** Elimina la scheda con le sue adesioni ma non l'utente, a cui si toglie il ruolo MUSICISTA. */
    @Transactional
    public void elimina(Long musicistaId) {
        Musicista musicista = trova(musicistaId);
        adesioneRepository.deleteByMusicistaId(musicistaId);
        linkAdesioneRepository.deleteByMusicistaId(musicistaId);
        musicista.getUser().getRoles().remove(PermessiBanda.MUSICISTA);
        eventi.publishEvent(AccessoRevocato.di(musicista.getUser().getUsername()));
        musicistaRepository.delete(musicista);
    }

    @Override
    public boolean usa(Long sezioneId) {
        return musicistaRepository.usaSezione(sezioneId);
    }
}
