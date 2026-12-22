package it.attocchi.service;

import it.attocchi.entity.Adesione;
import it.attocchi.entity.Evento;
import it.attocchi.entity.EventoData;
import it.attocchi.entity.Musicista;
import it.attocchi.entity.Risposta;
import it.attocchi.entity.Sezione;
import it.attocchi.repository.AdesioneRepository;
import it.attocchi.repository.EventoRepository;
import it.attocchi.repository.MusicistaRepository;
import it.attocchi.repository.SezioneRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Adesioni dei musicisti agli eventi: il musicista attivo risponde per sé fino alla chiusura dell'evento; staff (sue
 * sezioni), maestro, admin e segreteria correggono risposte e sezione in ogni momento e vedono il prospetto.
 */
@Service
@Transactional(readOnly = true)
public class AdesioneService implements EventoService.DateEliminate {

    /** Quanti musicisti per risposta in una data (chi non ha risposto in {@code senzaRisposta}). */
    public record Conteggio(int presenti, int incerti, int assenti, int senzaRisposta) {

        static final Conteggio ZERO = new Conteggio(0, 0, 0, 0);

        Conteggio con(Risposta risposta) {
            if (risposta == null) {
                return new Conteggio(presenti, incerti, assenti, senzaRisposta + 1);
            }
            return switch (risposta) {
                case PRESENTE -> new Conteggio(presenti + 1, incerti, assenti, senzaRisposta);
                case INCERTO -> new Conteggio(presenti, incerti + 1, assenti, senzaRisposta);
                case ASSENTE -> new Conteggio(presenti, incerti, assenti + 1, senzaRisposta);
            };
        }
    }

    /** Una sezione nell'evento: minimo e conteggi per id della data; sotto il minimo se i presenti non bastano. */
    public record RiepilogoSezione(Sezione sezione, int minimo, Map<Long, Conteggio> perData) {

        public Conteggio conteggio(EventoData data) {
            return perData.getOrDefault(data.getId(), Conteggio.ZERO);
        }

        public boolean sottoMinimo(EventoData data) {
            return conteggio(data).presenti() < minimo;
        }
    }

    /** Un musicista nell'evento: sezione in cui conta, risposte per id della data (vuote = non ha risposto), nota. */
    public record RigaMusicista(Musicista musicista, Sezione sezione, Map<Long, Risposta> risposte, String nota,
                                boolean correggibile, LocalDateTime aggiornataIl, String aggiornataDa) {

        public Risposta risposta(EventoData data) {
            return risposte.get(data.getId());
        }

        public boolean haRisposto() {
            return !risposte.isEmpty();
        }
    }

    /** Prospetto dell'evento per chi lo può vedere (tutte le sezioni o quelle dello staff). */
    public record Prospetto(Evento evento, List<RiepilogoSezione> sezioni, List<RigaMusicista> righe) {
    }

    private final AdesioneRepository adesioneRepository;
    private final MusicistaRepository musicistaRepository;
    private final SezioneRepository sezioneRepository;
    private final EventoRepository eventoRepository;
    private final PermessiBanda permessi;

    public AdesioneService(AdesioneRepository adesioneRepository, MusicistaRepository musicistaRepository,
                           SezioneRepository sezioneRepository, EventoRepository eventoRepository, PermessiBanda permessi) {
        this.adesioneRepository = adesioneRepository;
        this.musicistaRepository = musicistaRepository;
        this.sezioneRepository = sezioneRepository;
        this.eventoRepository = eventoRepository;
        this.permessi = permessi;
    }

    /** L'adesione del musicista collegato all'evento, se ha già risposto. */
    public Optional<Adesione> mia(Long eventoId, String username) {
        return musicistaRepository.findByUserUsername(username)
            .flatMap(m -> adesioneRepository.findByEventoIdAndMusicistaId(eventoId, m.getId()));
    }

    public Optional<Adesione> adesione(Long eventoId, Long musicistaId) {
        return adesioneRepository.findByEventoIdAndMusicistaId(eventoId, musicistaId);
    }

    /** Una data di un evento con la risposta del musicista (null = non ha risposto) e la sezione in cui contava. */
    public record PresenzaEvento(Evento evento, EventoData data, Risposta risposta, String nota, Sezione sezione) {
    }

    /** Le date di tutti gli eventi con le risposte del musicista collegato, dalla più recente; vuoto se non è musicista. */
    public List<PresenzaEvento> miePresenze(String username) {
        Optional<Musicista> musicista = musicistaRepository.findByUserUsername(username);
        if (musicista.isEmpty()) {
            return List.of();
        }
        Map<Long, Adesione> mie = mieAdesioni(username);
        List<PresenzaEvento> presenze = new ArrayList<>();
        for (Evento evento : eventoRepository.findAll()) {
            Adesione adesione = mie.get(evento.getId());
            for (EventoData data : evento.getDate()) {
                presenze.add(new PresenzaEvento(evento, data, adesione == null ? null : adesione.risposta(data),
                    adesione == null ? null : adesione.getNota(),
                    adesione == null ? musicista.get().getSezionePrincipale() : adesione.getSezioneEffettiva()));
            }
        }
        presenze.sort(Comparator.comparing((PresenzaEvento p) -> p.data().getData()).reversed());
        return presenze;
    }

    /** Adesioni del musicista collegato, per id dell'evento (vuoto se non è musicista). */
    public Map<Long, Adesione> mieAdesioni(String username) {
        Map<Long, Adesione> mie = new HashMap<>();
        musicistaRepository.findByUserUsername(username).ifPresent(m ->
            adesioneRepository.findByMusicistaId(m.getId()).forEach(a -> mie.put(a.getEvento().getId(), a)));
        return mie;
    }

    /** Perché il musicista non può rispondere all'evento (non musicista, non attivo, annullato, chiuso), o null. */
    public String motivoPerNonRispondere(Evento evento, Optional<Musicista> musicista, LocalDate oggi) {
        if (musicista.isEmpty() || !musicista.get().isSuona()) {
            return "Solo i musicisti della banda rispondono agli eventi";
        }
        if (!musicista.get().isAttivo()) {
            return "Rispondono solo i musicisti attivi: se suoni con noi, contatta la segreteria";
        }
        if (evento.isAnnullato()) {
            return "L'evento è annullato: non si raccolgono più risposte";
        }
        if (evento.isChiuso(oggi)) {
            return "Le adesioni sono chiuse: per cambiare la risposta contatta lo staff della tua sezione";
        }
        return null;
    }

    /** Il musicista collegato risponde per sé, fino alla chiusura dell'evento. */
    @Transactional
    public Adesione rispondi(Long eventoId, String username, Map<Long, Risposta> risposte, String nota, LocalDate oggi) {
        Evento evento = evento(eventoId);
        Optional<Musicista> musicista = musicistaRepository.findByUserUsername(username);
        return rispondiCome(evento, musicista, risposte, nota, oggi, username);
    }

    /** Risposta di un musicista già identificato (dal login o dal link personale). */
    @Transactional
    public Adesione rispondiCome(Evento evento, Optional<Musicista> musicista, Map<Long, Risposta> risposte, String nota,
                                 LocalDate oggi, String autore) {
        String motivo = motivoPerNonRispondere(evento, musicista, oggi);
        if (motivo != null) {
            throw new IllegalStateException(motivo);
        }
        return scrivi(evento, musicista.get(), risposte, nota, autore);
    }

    /** Correzione di staff (sue sezioni), maestro, admin o segreteria, anche dopo la chiusura. */
    @Transactional
    public Adesione correggi(Long eventoId, Long musicistaId, Map<Long, Risposta> risposte, String nota, String username) {
        Evento evento = evento(eventoId);
        Musicista musicista = musicistaRepository.findById(musicistaId).orElseThrow();
        verificaCorrezione(username, sezioneIn(evento, musicista));
        return scrivi(evento, musicista, risposte, nota, username);
    }

    /**
     * Correzione con un tocco (staff delle sue sezioni, maestro, admin, segreteria, anche dopo la chiusura): la risposta
     * del musicista per la data diventa quella scelta (il ciclo Presente → Incerto → Assente lo fa il browser, vedi
     * {@code views.Tocco}); le altre date e la nota restano.
     */
    @Transactional
    public void impostaRisposta(Long eventoId, Long musicistaId, Long dataId, Risposta risposta, String username) {
        Evento evento = evento(eventoId);
        Musicista musicista = musicistaRepository.findById(musicistaId).orElseThrow();
        verificaCorrezione(username, sezioneIn(evento, musicista));
        imposta(evento, musicista, dataId, risposta, username);
    }

    /** Il musicista collegato cambia con un tocco la sua risposta per una data, con le regole di {@link #rispondi}. */
    @Transactional
    public void impostaMiaRisposta(Long eventoId, String username, Long dataId, Risposta risposta, LocalDate oggi) {
        Evento evento = evento(eventoId);
        Optional<Musicista> musicista = musicistaRepository.findByUserUsername(username);
        String motivo = motivoPerNonRispondere(evento, musicista, oggi);
        if (motivo != null) {
            throw new IllegalStateException(motivo);
        }
        imposta(evento, musicista.get(), dataId, risposta, username);
    }

    private void imposta(Evento evento, Musicista musicista, Long dataId, Risposta risposta, String autore) {
        if (risposta == null) {
            throw new IllegalArgumentException("Risposta mancante");
        }
        if (evento.getDate().stream().noneMatch(d -> d.getId().equals(dataId))) {
            throw new IllegalArgumentException("Data non dell'evento");
        }
        Adesione adesione = adesioneRepository.findByEventoIdAndMusicistaId(evento.getId(), musicista.getId())
            .orElseGet(() -> new Adesione(evento, musicista));
        adesione.getRisposte().put(dataId, risposta);
        adesione.aggiornata(autore, LocalDateTime.now());
        adesioneRepository.save(adesione);
    }

    /**
     * Sezione in cui il musicista suona nell'evento (staff o maestro): una delle sue sezioni; {@code null} o la
     * principale tornano alla principale.
     */
    @Transactional
    public void impostaSezione(Long eventoId, Long musicistaId, Long sezioneId, String username) {
        Evento evento = evento(eventoId);
        Musicista musicista = musicistaRepository.findById(musicistaId).orElseThrow();
        verificaCorrezione(username, sezioneIn(evento, musicista));
        Sezione sezione = sezioneId == null ? null : sezioneRepository.findById(sezioneId).orElseThrow();
        if (sezione != null && !musicista.getSezioni().contains(sezione)) {
            throw new IllegalArgumentException(musicista.getNomeCompleto() + " non suona nella sezione " + sezione.getNome());
        }
        Adesione adesione = adesioneRepository.findByEventoIdAndMusicistaId(eventoId, musicistaId)
            .orElseGet(() -> new Adesione(evento, musicista));
        adesione.setSezione(sezione == null || sezione.equals(musicista.getSezionePrincipale()) ? null : sezione);
        adesioneRepository.save(adesione);
    }

    /**
     * Prospetto dell'evento: i musicisti attivi (e chi ha risposto anche se ora non attivo) delle sezioni visibili
     * all'utente, e per ogni sezione il minimo e i conteggi per data.
     */
    public Prospetto prospetto(Long eventoId, String username) {
        if (!permessi.vedeAdesioni(username)) {
            throw new IllegalStateException("Non puoi vedere le adesioni");
        }
        boolean tutte = permessi.gestisceEventi(username);
        return prospetto(eventoId, tutte, tutte ? List.of() : permessi.sezioniStaff(username));
    }

    /**
     * Prospetto con tutte le sezioni, senza controllare chi lo chiede: solo per chi ha già verificato l'accesso (link
     * al riepilogo in sola lettura, {@link LinkRiepilogoService}).
     */
    public Prospetto prospettoCompleto(Long eventoId) {
        return prospetto(eventoId, true, List.of());
    }

    private Prospetto prospetto(Long eventoId, boolean tutte, List<Sezione> sezioniStaff) {
        Evento evento = evento(eventoId);
        List<Sezione> visibili = tutte ? sezioneRepository.findAll().stream().sorted(Sezione.PER_ORDINE).toList()
            : sezioniStaff;

        Map<Long, Adesione> perMusicista = new HashMap<>();
        adesioneRepository.findByEventoId(eventoId).forEach(a -> perMusicista.put(a.getMusicista().getId(), a));
        Map<Long, Musicista> musicisti = new LinkedHashMap<>();
        musicistaRepository.findByAttivoTrue().stream().filter(Musicista::isSuona).forEach(m -> musicisti.put(m.getId(), m));
        perMusicista.values().stream().filter(a -> !a.getRisposte().isEmpty())
            .forEach(a -> musicisti.putIfAbsent(a.getMusicista().getId(), a.getMusicista()));

        List<RigaMusicista> righe = new ArrayList<>();
        for (Musicista musicista : musicisti.values()) {
            Adesione adesione = perMusicista.get(musicista.getId());
            Sezione sezione = adesione != null ? adesione.getSezioneEffettiva() : musicista.getSezionePrincipale();
            if (!tutte && (sezione == null || !visibili.contains(sezione))) {
                continue;
            }
            righe.add(new RigaMusicista(musicista, sezione,
                adesione == null ? Map.of() : Map.copyOf(adesione.getRisposte()),
                adesione == null ? null : adesione.getNota(), true,
                adesione == null ? null : adesione.getAggiornataIl(), adesione == null ? null : adesione.getAggiornataDa()));
        }
        righe.sort(Comparator.comparing(RigaMusicista::sezione, Comparator.nullsLast(Sezione.PER_ORDINE))
            .thenComparing(r -> r.musicista().getNumeroRegistro(), Comparator.nullsLast(Comparator.<Integer>naturalOrder()))
            .thenComparing(r -> r.musicista().getUser().getCognome(), Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
            .thenComparing(r -> r.musicista().getUser().getNome(), Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));

        Set<Sezione> sezioni = new LinkedHashSet<>();
        visibili.stream().filter(Sezione::isAttiva).forEach(sezioni::add);
        righe.stream().map(RigaMusicista::sezione).filter(s -> s != null).forEach(sezioni::add);
        List<RiepilogoSezione> riepilogo = new ArrayList<>();
        for (Sezione sezione : sezioni.stream().sorted(Sezione.PER_ORDINE).toList()) {
            Map<Long, Conteggio> perData = new HashMap<>();
            for (EventoData data : evento.getDate()) {
                Conteggio conteggio = Conteggio.ZERO;
                for (RigaMusicista riga : righe) {
                    if (sezione.equals(riga.sezione()) && (riga.musicista().isAttivo() || riga.risposta(data) != null)) {
                        conteggio = conteggio.con(riga.risposta(data));
                    }
                }
                perData.put(data.getId(), conteggio);
            }
            riepilogo.add(new RiepilogoSezione(sezione, evento.minimo(sezione), perData));
        }
        return new Prospetto(evento, riepilogo, righe);
    }

    /** Musicisti attivi del prospetto che non hanno ancora risposto, se le adesioni sono aperte (da sollecitare). */
    public static List<RigaMusicista> daSollecitare(Prospetto prospetto, LocalDate oggi) {
        if (prospetto.evento().isChiuso(oggi)) {
            return List.of();
        }
        return prospetto.righe().stream().filter(r -> r.musicista().isAttivo() && !r.haRisposto()).toList();
    }

    /**
     * Musicisti presenti o incerti in almeno una data non ancora passata (da ricordare alla vigilia); nessuno per un
     * evento annullato.
     */
    public static List<RigaMusicista> daRicordare(Prospetto prospetto, LocalDate oggi) {
        if (prospetto.evento().isAnnullato()) {
            return List.of();
        }
        return prospetto.righe().stream().filter(r -> prospetto.evento().getDate().stream()
            .anyMatch(d -> !d.getData().isBefore(oggi)
                && (r.risposta(d) == Risposta.PRESENTE || r.risposta(d) == Risposta.INCERTO))).toList();
    }

    /** Toglie le risposte delle date eliminate da un evento (o di tutto l'evento, che viene eliminato). */
    @Override
    @Transactional
    public void eliminate(Evento evento, Set<Long> dateIds) {
        List<Adesione> adesioni = adesioneRepository.findByEventoId(evento.getId());
        boolean tutte = evento.getDate().stream().allMatch(d -> dateIds.contains(d.getId()));
        for (Adesione adesione : adesioni) {
            if (tutte) {
                adesioneRepository.delete(adesione);
            } else {
                adesione.getRisposte().keySet().removeAll(dateIds);
            }
        }
    }

    private Evento evento(Long eventoId) {
        return eventoRepository.findById(eventoId)
            .orElseThrow(() -> new IllegalArgumentException("Evento non trovato: " + eventoId));
    }

    private Sezione sezioneIn(Evento evento, Musicista musicista) {
        return adesioneRepository.findByEventoIdAndMusicistaId(evento.getId(), musicista.getId())
            .map(Adesione::getSezioneEffettiva).orElse(musicista.getSezionePrincipale());
    }

    private void verificaCorrezione(String username, Sezione sezione) {
        if (!permessi.puoCorreggere(username, sezione)) {
            throw new IllegalStateException("Puoi correggere solo i musicisti delle tue sezioni");
        }
    }

    private Adesione scrivi(Evento evento, Musicista musicista, Map<Long, Risposta> risposte, String nota, String autore) {
        Set<Long> date = new LinkedHashSet<>();
        evento.getDate().forEach(d -> date.add(d.getId()));
        if (risposte.keySet().stream().anyMatch(id -> !date.contains(id))) {
            throw new IllegalArgumentException("Data non dell'evento");
        }
        String testo = nota == null || nota.isBlank() ? null : nota.strip();
        if (testo != null && testo.length() > Adesione.LUNGHEZZA_NOTA) {
            throw new IllegalArgumentException("La nota può avere al massimo " + Adesione.LUNGHEZZA_NOTA + " caratteri");
        }
        Adesione adesione = adesioneRepository.findByEventoIdAndMusicistaId(evento.getId(), musicista.getId())
            .orElseGet(() -> new Adesione(evento, musicista));
        adesione.getRisposte().clear();
        risposte.forEach((id, risposta) -> {
            if (risposta != null) {
                adesione.getRisposte().put(id, risposta);
            }
        });
        adesione.setNota(testo);
        adesione.aggiornata(autore, LocalDateTime.now());
        return adesioneRepository.save(adesione);
    }
}
