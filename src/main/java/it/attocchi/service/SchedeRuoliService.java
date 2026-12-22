package it.attocchi.service;

import it.attocchi.entity.Allievo;
import it.attocchi.entity.Anagrafica;
import it.attocchi.entity.Genitore;
import it.attocchi.entity.Insegnante;
import it.attocchi.entity.Musicista;
import it.attocchi.entity.User;
import it.attocchi.repository.AdesioneRepository;
import it.attocchi.repository.AllievoRepository;
import it.attocchi.repository.GenitoreRepository;
import it.attocchi.repository.IscrizioneRepository;
import it.attocchi.repository.LinkAdesioneRepository;
import it.attocchi.repository.MusicistaRepository;
import it.attocchi.repository.InsegnanteRepository;
import it.attocchi.repository.PagamentoRepository;
import it.attocchi.repository.PresenzaRepository;
import it.attocchi.repository.RecuperoPasswordRepository;
import it.attocchi.repository.SezioneRepository;
import it.attocchi.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Schede di insegnante, genitore, allievo e musicista degli utenti con quei ruoli: gli elenchi mostrano le schede, non gli
 * utenti, quindi un ruolo assegnato da Gestione Utenti crea la scheda che manca (con l'anagrafica copiata da
 * un'altra scheda dello stesso utente). Togliere il ruolo non cancella la scheda, che resta come incongruenza.
 */
@Service
@Transactional(readOnly = true)
public class SchedeRuoliService {

    private final ApplicationEventPublisher eventi;

    private final UserService userService;
    private final UserRepository userRepository;
    private final InsegnanteRepository insegnanteRepository;
    private final GenitoreRepository genitoreRepository;
    private final AllievoRepository allievoRepository;
    private final InsegnanteService insegnanteService;
    private final PagamentoRepository pagamentoRepository;
    private final IscrizioneRepository iscrizioneRepository;
    private final PresenzaRepository presenzaRepository;
    private final RecuperoPasswordRepository recuperoPasswordRepository;
    private final MusicistaRepository musicistaRepository;
    private final AdesioneRepository adesioneRepository;
    private final SezioneRepository sezioneRepository;
    private final LinkAdesioneRepository linkAdesioneRepository;
    private final Permessi permessi;

    public SchedeRuoliService(UserService userService, UserRepository userRepository,
                              InsegnanteRepository insegnanteRepository, GenitoreRepository genitoreRepository,
                              AllievoRepository allievoRepository, InsegnanteService insegnanteService,
                              PagamentoRepository pagamentoRepository, IscrizioneRepository iscrizioneRepository,
                              PresenzaRepository presenzaRepository, RecuperoPasswordRepository recuperoPasswordRepository,
                              MusicistaRepository musicistaRepository, AdesioneRepository adesioneRepository,
                              SezioneRepository sezioneRepository, LinkAdesioneRepository linkAdesioneRepository,
                              Permessi permessi, ApplicationEventPublisher eventi) {
        this.eventi = eventi;
        this.permessi = permessi;
        this.userService = userService;
        this.userRepository = userRepository;
        this.insegnanteRepository = insegnanteRepository;
        this.genitoreRepository = genitoreRepository;
        this.allievoRepository = allievoRepository;
        this.insegnanteService = insegnanteService;
        this.pagamentoRepository = pagamentoRepository;
        this.iscrizioneRepository = iscrizioneRepository;
        this.presenzaRepository = presenzaRepository;
        this.recuperoPasswordRepository = recuperoPasswordRepository;
        this.musicistaRepository = musicistaRepository;
        this.adesioneRepository = adesioneRepository;
        this.sezioneRepository = sezioneRepository;
        this.linkAdesioneRepository = linkAdesioneRepository;
    }

    /**
     * Cosa comporta eliminare l'utente: le schede che verrebbero eliminate con lui (es. "scheda genitore, 2 figli
     * restano senza genitore") e, se non si può, il motivo (scheda con collegamenti, o il proprio utente).
     */
    public record EliminazioneUtente(List<String> schede, String motivoBlocco) {

        public boolean possibile() {
            return motivoBlocco == null;
        }
    }

    public EliminazioneUtente verificaEliminazione(Long userId, String usernameCorrente) {
        User user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("Utente non trovato: " + userId));
        if (user.getUsername().equals(usernameCorrente)) {
            return new EliminazioneUtente(List.of(), "non puoi eliminare il tuo utente");
        }
        List<String> schede = new ArrayList<>();
        Optional<Allievo> allievo = allievoRepository.findByUserId(userId);
        if (allievo.isPresent()) {
            String motivo = motivoPerNonEliminareAllievo(allievo.get().getId());
            if (motivo != null) {
                return new EliminazioneUtente(List.of(), motivo);
            }
            schede.add("scheda allievo");
        }
        Optional<Insegnante> insegnante = insegnanteRepository.findByUserId(userId);
        if (insegnante.isPresent()) {
            String motivo = insegnanteService.motivoPerNonEliminare(insegnante.get().getId());
            if (motivo != null) {
                return new EliminazioneUtente(List.of(), "la scheda insegnante " + motivo);
            }
            schede.add("scheda insegnante");
        }
        Optional<Genitore> genitore = genitoreRepository.findByUserId(userId);
        if (genitore.isPresent()) {
            long figli = figli(genitore.get()).size();
            schede.add("scheda genitore" + (figli == 0 ? "" : figli == 1 ? " (1 figlio resta senza genitore)"
                : " (" + figli + " figli restano senza genitore)"));
        }
        if (musicistaRepository.findByUserId(userId).isPresent()) {
            schede.add("scheda musicista con le sue adesioni agli eventi");
        }
        return new EliminazioneUtente(schede, null);
    }

    /** Perché la scheda allievo non si può eliminare (pagamenti, iscrizioni, presenze), {@code null} se si può. */
    private String motivoPerNonEliminareAllievo(Long allievoId) {
        if (pagamentoRepository.existsByAllievo(allievoId)) {
            return "la scheda allievo ha pagamenti registrati";
        }
        if (!iscrizioneRepository.findByAllievoIdWithCorso(allievoId).isEmpty()) {
            return "l'allievo è iscritto a dei corsi: toglilo prima dai partecipanti";
        }
        if (!presenzaRepository.findByAllievoId(allievoId).isEmpty()) {
            return "l'allievo ha presenze registrate in lezioni passate";
        }
        return null;
    }

    /**
     * Cosa comporta eliminare la scheda allievo da Allievi: se non si può, il motivo; se si può, se con la scheda si
     * elimina anche l'utente (nessun'altra scheda e nessun ruolo oltre ad ALLIEVO) o gli si toglie solo il ruolo.
     */
    public record EliminazioneAllievo(String motivoBlocco, boolean conUtente) {

        public boolean possibile() {
            return motivoBlocco == null;
        }
    }

    public EliminazioneAllievo verificaEliminazioneAllievo(Long allievoId) {
        Allievo allievo = allievoRepository.findById(allievoId)
            .orElseThrow(() -> new IllegalArgumentException("Allievo non trovato: " + allievoId));
        String motivo = motivoPerNonEliminareAllievo(allievoId);
        if (motivo != null) {
            return new EliminazioneAllievo(motivo, false);
        }
        User user = allievo.getUser();
        boolean conUtente = user != null && user.getRoles().stream().allMatch("ALLIEVO"::equals)
            && insegnanteRepository.findByUserId(user.getId()).isEmpty()
            && genitoreRepository.findByUserId(user.getId()).isEmpty()
            && musicistaRepository.findByUserId(user.getId()).isEmpty();
        return new EliminazioneAllievo(null, conUtente);
    }

    /**
     * Elimina la scheda allievo da Allievi (solo l'admin), con le regole di {@link #verificaEliminazioneAllievo}:
     * rifiutata ({@link IllegalStateException}) con pagamenti, iscrizioni o presenze; l'utente si elimina con la scheda
     * se non ha altro, altrimenti perde il ruolo ALLIEVO. Restituisce {@code true} se è stato eliminato anche l'utente.
     */
    @Transactional
    public boolean eliminaAllievo(Long allievoId, String username) {
        permessi.verificaAdmin(username);
        EliminazioneAllievo verifica = verificaEliminazioneAllievo(allievoId);
        if (!verifica.possibile()) {
            throw new IllegalStateException(verifica.motivoBlocco());
        }
        Allievo allievo = allievoRepository.findById(allievoId).orElseThrow();
        User user = allievo.getUser();
        if (verifica.conUtente()) {
            eliminaUtente(user.getId(), username);
            return true;
        }
        allievoRepository.delete(allievo);
        if (user != null) {
            user.getRoles().remove("ALLIEVO");
            eventi.publishEvent(AccessoRevocato.di(user.getUsername()));
        }
        return false;
    }

    /**
     * Elimina l'utente con le sue schede e i suoi link di recupero password, se {@link #verificaEliminazione} lo
     * permette; altrimenti {@link IllegalStateException} con il motivo.
     */
    @Transactional
    public void eliminaUtente(Long userId, String usernameCorrente) {
        permessi.verificaAdmin(usernameCorrente);
        EliminazioneUtente verifica = verificaEliminazione(userId, usernameCorrente);
        if (!verifica.possibile()) {
            throw new IllegalStateException("Impossibile eliminare l'utente: " + verifica.motivoBlocco());
        }
        allievoRepository.findByUserId(userId).ifPresent(allievoRepository::delete);
        insegnanteRepository.findByUserId(userId).ifPresent(insegnanteRepository::delete);
        musicistaRepository.findByUserId(userId).ifPresent(musicista -> {
            adesioneRepository.deleteByMusicistaId(musicista.getId());
            linkAdesioneRepository.deleteByMusicistaId(musicista.getId());
            musicistaRepository.delete(musicista);
        });
        genitoreRepository.findByUserId(userId).ifPresent(genitore -> {
            figli(genitore).forEach(figlio -> figlio.setGenitore(null));
            genitoreRepository.delete(genitore);
        });
        // Staff di qualche sezione: lo si toglie
        sezioneRepository.findAll().forEach(sezione -> {
            sezione.getStaff().removeIf(u -> u.getId().equals(userId));
            if (sezione.getStaffPrincipale() != null && sezione.getStaffPrincipale().getId().equals(userId)) {
                sezione.setStaffPrincipale(null);
            }
        });
        sezioneRepository.flush();
        recuperoPasswordRepository.deleteByUserId(userId);
        userRepository.findById(userId).ifPresent(user -> eventi.publishEvent(AccessoRevocato.di(user.getUsername())));
        userRepository.deleteById(userId);
    }

    private List<Allievo> figli(Genitore genitore) {
        return allievoRepository.findAll().stream().filter(a -> genitore.equals(a.getGenitore())).toList();
    }

    /** Come {@link #salvaUtente(User, String)}, da Gestione Utenti: solo l'admin. */
    @Transactional
    public User salvaUtente(User user, String rawPassword, String username) {
        permessi.verificaAdmin(username);
        return salvaUtente(user, rawPassword);
    }

    /**
     * Salva l'utente da Gestione Utenti e crea le schede che mancano per i suoi ruoli; togliendo il ruolo MUSICISTA la
     * scheda resta come associato che non suona.
     */
    @Transactional
    public User salvaUtente(User user, String rawPassword) {
        User salvato = userService.aggiornaDaGestione(user, rawPassword);
        if (!salvato.getRoles().contains("MUSICISTA")) {
            musicistaRepository.findByUserId(salvato.getId()).filter(Musicista::isSuona).ifPresent(m -> m.setSuona(false));
        }
        completaSchede(salvato);
        return salvato;
    }

    /**
     * Incongruenze tra ruoli e schede, per id dell'utente (solo gli utenti che ne hanno): un ruolo senza la sua scheda
     * ("Allievo senza scheda") o una scheda rimasta senza il ruolo ("Scheda allievo senza ruolo").
     */
    public Map<Long, List<String>> incongruenze() {
        Map<String, Set<Long>> schede = new LinkedHashMap<>();
        schede.put("INSEGNANTE", insegnanteRepository.findAll().stream().map(i -> i.getUser().getId()).collect(Collectors.toSet()));
        schede.put("GENITORE", genitoreRepository.findAll().stream().map(g -> g.getUser().getId()).collect(Collectors.toSet()));
        schede.put("ALLIEVO", allievoRepository.findAll().stream().map(a -> a.getUser().getId()).collect(Collectors.toSet()));
        // Gli associati che non suonano hanno la scheda senza il ruolo MUSICISTA: non è un'incongruenza
        schede.put("MUSICISTA", musicistaRepository.findAll().stream().filter(Musicista::isSuona)
            .map(m -> m.getUser().getId()).collect(Collectors.toSet()));
        Map<Long, List<String>> incongruenze = new HashMap<>();
        for (User user : userRepository.findAll()) {
            schede.forEach((ruolo, utentiConScheda) -> {
                boolean haRuolo = user.getRoles().contains(ruolo);
                boolean haScheda = utentiConScheda.contains(user.getId());
                String nome = ruolo.charAt(0) + ruolo.substring(1).toLowerCase(Locale.ITALIAN);
                if (haRuolo && !haScheda) {
                    incongruenze.computeIfAbsent(user.getId(), k -> new ArrayList<>()).add(nome + " senza scheda");
                } else if (!haRuolo && haScheda) {
                    incongruenze.computeIfAbsent(user.getId(), k -> new ArrayList<>())
                        .add("Scheda " + nome.toLowerCase(Locale.ITALIAN) + " senza ruolo");
                }
            });
        }
        return incongruenze;
    }

    /** Crea le schede mancanti di tutti gli utenti (all'avvio e da Gestione Utenti); restituisce quante ne ha create. */
    @Transactional
    public int completaTutte() {
        return userRepository.findAll().stream().mapToInt(this::completaSchede).sum();
    }

    private int completaSchede(User user) {
        int create = 0;
        if (user.getRoles().contains("INSEGNANTE") && insegnanteRepository.findByUserId(user.getId()).isEmpty()) {
            Insegnante insegnante = new Insegnante();
            insegnante.setUser(user);
            anagraficaEsistente(user).ifPresent(da -> Anagrafica.copia(da, insegnante));
            insegnanteRepository.save(insegnante);
            create++;
        }
        if (user.getRoles().contains("GENITORE") && genitoreRepository.findByUserId(user.getId()).isEmpty()) {
            Genitore genitore = new Genitore();
            genitore.setUser(user);
            anagraficaEsistente(user).ifPresent(da -> Anagrafica.copia(da, genitore));
            genitoreRepository.save(genitore);
            create++;
        }
        if (user.getRoles().contains("ALLIEVO") && allievoRepository.findByUserId(user.getId()).isEmpty()) {
            Allievo allievo = new Allievo();
            allievo.setUser(user);
            anagraficaEsistente(user).ifPresent(da -> Anagrafica.copia(da, allievo));
            allievoRepository.save(allievo);
            create++;
        }
        Optional<Musicista> associato = musicistaRepository.findByUserId(user.getId());
        if (user.getRoles().contains("MUSICISTA") && associato.isEmpty()) {
            Musicista musicista = new Musicista();
            musicista.setUser(user);
            anagraficaEsistente(user).ifPresent(da -> Anagrafica.copia(da, musicista));
            musicistaRepository.save(musicista);
            create++;
        }
        // Un associato che non suonava riceve il ruolo MUSICISTA (Utenti): ora suona nella banda
        associato.filter(m -> !m.isSuona() && user.getRoles().contains("MUSICISTA")).ifPresent(m -> m.setSuona(true));
        return create;
    }

    /** Persone che si mostrano al massimo cercando chi è già presente ({@link #personeSimili}). */
    public static final int MASSIMO_SIMILI = 10;

    /** Etichette dei ruoli, nell'ordine in cui si mostrano. */
    private static final Map<String, String> ETICHETTE_RUOLI = etichetteRuoli();

    private static Map<String, String> etichetteRuoli() {
        Map<String, String> etichette = new LinkedHashMap<>();
        etichette.put("ALLIEVO", "Allievo");
        etichette.put("GENITORE", "Genitore");
        etichette.put("INSEGNANTE", "Insegnante");
        etichette.put("MUSICISTA", "Musicista");
        etichette.put("MAESTRO", "Maestro");
        etichette.put("STAFF", "Staff");
        etichette.put("SEGRETERIA", "Segreteria");
        etichette.put("ADMIN", "Admin");
        return etichette;
    }

    /**
     * Persona già presente con un nome simile a quello di chi si sta inserendo: utente, ruoli ("Allievo", "Genitore"…),
     * data di nascita da una sua scheda (se c'è) e id della scheda musicista se lo è già.
     */
    public record PersonaPresente(User user, List<String> ruoli, LocalDate dataNascita, Long musicistaId) {

        public boolean isMusicista() {
            return musicistaId != null;
        }
    }

    /**
     * Utenti il cui nome e cognome contengono tutte le parole scritte in {@code nome} e {@code cognome} (anche
     * invertiti, senza maiuscole e accenti), per non creare un doppione di chi è già allievo, genitore, insegnante o
     * utente; al massimo {@value #MASSIMO_SIMILI}, per cognome e nome. Nessuno se si è scritto meno di due lettere.
     */
    public List<PersonaPresente> personeSimili(String nome, String cognome) {
        String cercato = normalizza(Objects.toString(nome, "") + " " + Objects.toString(cognome, ""));
        if (cercato.replace(" ", "").length() < 2) {
            return List.of();
        }
        List<String> parole = Arrays.asList(cercato.split("\\s+"));
        return userRepository.findAll().stream()
            .filter(u -> {
                String testo = normalizza(Objects.toString(u.getNome(), "") + " " + Objects.toString(u.getCognome(), ""));
                return parole.stream().allMatch(testo::contains);
            })
            .sorted(Comparator.comparing((User u) -> Objects.toString(u.getCognome(), ""), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(u -> Objects.toString(u.getNome(), ""), String.CASE_INSENSITIVE_ORDER))
            .limit(MASSIMO_SIMILI)
            .map(u -> new PersonaPresente(u,
                ruoli(u),
                anagraficaEsistente(u).map(Anagrafica::getDataNascita).orElse(null),
                musicistaRepository.findByUserId(u.getId()).map(Musicista::getId).orElse(null)))
            .toList();
    }

    /** Ruoli dell'utente da mostrare ("Allievo", "Genitore", …). */
    public static List<String> ruoli(User user) {
        return ETICHETTE_RUOLI.entrySet().stream().filter(e -> user.getRoles().contains(e.getKey())).map(Map.Entry::getValue).toList();
    }

    /** Anagrafica da una scheda già esistente dell'utente (per un nuovo musicista sullo stesso utente). */
    public Optional<Anagrafica> anagraficaDi(Long userId) {
        return userRepository.findById(userId).flatMap(this::anagraficaEsistente);
    }

    private static String normalizza(String testo) {
        return Normalizer.normalize(testo, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ITALIAN).strip();
    }

    /** Una scheda già esistente dello stesso utente da cui copiare codice fiscale, nascita e indirizzo. */
    private Optional<Anagrafica> anagraficaEsistente(User user) {
        return Stream.<Optional<? extends Anagrafica>>of(allievoRepository.findByUserId(user.getId()),
                insegnanteRepository.findByUserId(user.getId()), genitoreRepository.findByUserId(user.getId()),
                musicistaRepository.findByUserId(user.getId()))
            .flatMap(Optional::stream)
            .map(Anagrafica.class::cast)
            .findFirst();
    }
}
