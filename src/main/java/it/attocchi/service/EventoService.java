package it.attocchi.service;

import it.attocchi.entity.Evento;
import it.attocchi.entity.StatoEvento;
import it.attocchi.entity.EventoData;
import it.attocchi.repository.EventoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * Eventi della banda: li creano e modificano admin, segreteria e maestro; li vedono tutti i ruoli della banda.
 */
@Service
@Transactional(readOnly = true)
public class EventoService {

    /** In alto i prossimi (dal più vicino), poi i passati (dal più recente). */
    public static Comparator<Evento> perData(LocalDate oggi) {
        Comparator<Evento> prossimi = Comparator.comparing(Evento::getUltimaData, Comparator.nullsLast(Comparator.naturalOrder()));
        return Comparator.comparing((Evento e) -> e.isConcluso(oggi))
            .thenComparing((a, b) -> a.isConcluso(oggi) ? prossimi.compare(b, a) : prossimi.compare(a, b));
    }

    private static final SecureRandom CASUALE = new SecureRandom();

    /** Una data dell'evento con i suoi orari (facoltativi). */
    public record DataEvento(LocalDate data, Set<LocalTime> orari) {
    }

    /** Dati dell'evento dal modulo di modifica; {@code minimi} per id della sezione, solo quelli diversi dal predefinito. */
    public record DatiEvento(String nome, String luogo, String descrizione, LocalDate termineAdesioni,
                             List<DataEvento> date, Map<Long, Integer> minimi) {
    }

    private final EventoRepository eventoRepository;
    private final PermessiBanda permessi;
    private final List<DateEliminate> dateEliminate;

    /** Chi deve sapere che delle date di un evento sono state tolte (es. per cancellarne le risposte). */
    public interface DateEliminate {
        void eliminate(Evento evento, Set<Long> dateIds);
    }

    public EventoService(EventoRepository eventoRepository, PermessiBanda permessi, List<DateEliminate> dateEliminate) {
        this.eventoRepository = eventoRepository;
        this.permessi = permessi;
        this.dateEliminate = dateEliminate;
    }

    public List<Evento> elenco(LocalDate oggi) {
        return eventoRepository.findAll().stream().sorted(perData(oggi)).toList();
    }

    public Evento trova(Long id) {
        return eventoRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Evento non trovato: " + id));
    }

    public Optional<Evento> findById(Long id) {
        return eventoRepository.findById(id);
    }

    public Optional<Evento> perCodice(String codice) {
        return codice == null || codice.isBlank() ? Optional.empty() : eventoRepository.findByCodice(codice);
    }

    /** Crea ({@code id} null) o modifica un evento; solo admin, segreteria e maestro. */
    @Transactional
    public Evento salva(Long id, DatiEvento dati, String username) {
        if (!permessi.gestisceEventi(username)) {
            throw new IllegalStateException("Solo admin, segreteria e maestro gestiscono gli eventi");
        }
        String nome = dati.nome() == null ? "" : dati.nome().strip();
        if (nome.isEmpty()) {
            throw new IllegalArgumentException("Inserisci il nome dell'evento");
        }
        if (nome.length() > Evento.LUNGHEZZA_NOME) {
            throw new IllegalArgumentException("Il nome può avere al massimo " + Evento.LUNGHEZZA_NOME + " caratteri");
        }
        List<DataEvento> date = dati.date() == null ? List.of() : dati.date();
        if (date.isEmpty() || date.stream().anyMatch(d -> d.data() == null)) {
            throw new IllegalArgumentException("Indica almeno una data");
        }
        if (date.stream().map(DataEvento::data).distinct().count() < date.size()) {
            throw new IllegalArgumentException("La stessa data è indicata due volte");
        }
        LocalDate ultima = date.stream().map(DataEvento::data).max(Comparator.naturalOrder()).orElseThrow();
        if (dati.termineAdesioni() != null && dati.termineAdesioni().isAfter(ultima)) {
            throw new IllegalArgumentException("Il termine adesioni non può essere dopo l'ultima data");
        }
        Map<Long, Integer> minimi = dati.minimi() == null ? Map.of() : dati.minimi();
        if (minimi.values().stream().anyMatch(m -> m == null || m < 0)) {
            throw new IllegalArgumentException("I minimi per sezione non possono essere negativi");
        }

        Evento evento = id == null ? new Evento() : trova(id);
        if (evento.getCodice() == null) {
            evento.setCodice(nuovoCodice());
        }
        evento.setNome(nome);
        evento.setLuogo(vuotoNull(dati.luogo()));
        evento.setDescrizione(vuotoNull(dati.descrizione()));
        evento.setTermineAdesioni(dati.termineAdesioni());
        evento.getMinimi().clear();
        evento.getMinimi().putAll(new HashMap<>(minimi));

        Map<LocalDate, DataEvento> nuove = new HashMap<>();
        date.forEach(d -> nuove.put(d.data(), d));
        Set<Long> tolte = new HashSet<>();
        for (EventoData esistente : new ArrayList<>(evento.getDate())) {
            DataEvento nuova = nuove.remove(esistente.getData());
            if (nuova == null) {
                tolte.add(esistente.getId());
                evento.rimuoviData(esistente);
            } else {
                esistente.setOrari(orari(nuova));
            }
        }
        nuove.values().forEach(d -> evento.aggiungiData(new EventoData(d.data(), orari(d).toArray(LocalTime[]::new))));
        Evento salvato = eventoRepository.save(evento);
        if (!tolte.isEmpty()) {
            dateEliminate.forEach(d -> d.eliminate(salvato, tolte));
        }
        return salvato;
    }

    /**
     * Come {@link #salva(Long, DatiEvento, String)}, impostando anche lo stato (da confermare, confermato, annullato:
     * un evento annullato non raccoglie più risposte, che restano visibili); {@code null} lo lascia com'è.
     */
    @Transactional
    public Evento salva(Long id, DatiEvento dati, StatoEvento stato, String username) {
        Evento evento = salva(id, dati, username);
        if (stato != null) {
            evento.setStato(stato);
        }
        return evento;
    }

    /** Elimina l'evento con le sue risposte; solo admin, segreteria e maestro. */
    @Transactional
    public void elimina(Long id, String username) {
        if (!permessi.gestisceEventi(username)) {
            throw new IllegalStateException("Solo admin, segreteria e maestro gestiscono gli eventi");
        }
        Evento evento = trova(id);
        Set<Long> tutte = new HashSet<>();
        evento.getDate().forEach(d -> tutte.add(d.getId()));
        dateEliminate.forEach(d -> d.eliminate(evento, tutte));
        eventoRepository.delete(evento);
    }

    private static Set<LocalTime> orari(DataEvento data) {
        return data.orari() == null ? new TreeSet<>() : new TreeSet<>(data.orari());
    }

    private static String vuotoNull(String testo) {
        return testo == null || testo.isBlank() ? null : testo.strip();
    }

    private String nuovoCodice() {
        String codice;
        do {
            byte[] byteCasuali = new byte[12];
            CASUALE.nextBytes(byteCasuali);
            codice = Base64.getUrlEncoder().withoutPadding().encodeToString(byteCasuali);
        } while (eventoRepository.existsByCodice(codice));
        return codice;
    }
}
