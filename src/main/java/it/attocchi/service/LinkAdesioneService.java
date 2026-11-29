package it.attocchi.service;

import it.attocchi.entity.Adesione;
import it.attocchi.entity.Evento;
import it.attocchi.entity.LinkAdesione;
import it.attocchi.entity.Musicista;
import it.attocchi.entity.Sezione;
import it.attocchi.repository.AdesioneRepository;
import it.attocchi.repository.EventoRepository;
import it.attocchi.repository.LinkAdesioneRepository;
import it.attocchi.repository.MusicistaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;
import java.util.Set;

/**
 * Link personali di riserva: chi può correggere il musicista (staff della sua sezione, maestro, admin, segreteria) crea
 * un link che apre la sua risposta all'evento senza login. Creare di nuovo il link annulla il precedente.
 */
@Service
@Transactional(readOnly = true)
public class LinkAdesioneService implements EventoService.DateEliminate {

    /** Nome del parametro dell'indirizzo pubblico con il token personale. */
    public static final String PARAMETRO = "p";

    /** Chi usa il link personale, come autore della risposta. */
    public static final String AUTORE = "link personale";

    private static final SecureRandom CASUALE = new SecureRandom();

    private final LinkAdesioneRepository linkRepository;
    private final EventoRepository eventoRepository;
    private final MusicistaRepository musicistaRepository;
    private final AdesioneRepository adesioneRepository;
    private final PermessiBanda permessi;

    public LinkAdesioneService(LinkAdesioneRepository linkRepository, EventoRepository eventoRepository,
                               MusicistaRepository musicistaRepository, AdesioneRepository adesioneRepository,
                               PermessiBanda permessi) {
        this.linkRepository = linkRepository;
        this.eventoRepository = eventoRepository;
        this.musicistaRepository = musicistaRepository;
        this.adesioneRepository = adesioneRepository;
        this.permessi = permessi;
    }

    /** Evento e musicista di un link personale valido. */
    public record Destinatario(Evento evento, Musicista musicista) {
    }

    /**
     * Crea (o rinnova) il link personale del musicista per l'evento e restituisce il token da mettere nell'indirizzo
     * ({@code evento/<codice>?p=<token>}); il token non si può più rileggere.
     */
    @Transactional
    public String crea(Long eventoId, Long musicistaId, String username) {
        Evento evento = eventoRepository.findById(eventoId).orElseThrow();
        Musicista musicista = musicistaRepository.findById(musicistaId).orElseThrow();
        Sezione sezione = adesioneRepository.findByEventoIdAndMusicistaId(eventoId, musicistaId)
            .map(Adesione::getSezioneEffettiva).orElse(musicista.getSezionePrincipale());
        if (!permessi.puoCorreggere(username, sezione)) {
            throw new IllegalStateException("Puoi mandare il link solo ai musicisti delle tue sezioni");
        }
        if (!musicista.isAttivo()) {
            throw new IllegalStateException(musicista.getNomeCompleto() + " non è attivo");
        }
        byte[] byteCasuali = new byte[32];
        CASUALE.nextBytes(byteCasuali);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(byteCasuali);
        LinkAdesione link = linkRepository.findByEventoIdAndMusicistaId(eventoId, musicistaId)
            .orElseGet(() -> new LinkAdesione(evento, musicista));
        link.rinnova(RecuperoPasswordService.hash(token), username, LocalDateTime.now());
        linkRepository.save(link);
        return token;
    }

    /** Destinatario del link, se il token è valido per l'evento con quel codice. */
    public Optional<Destinatario> destinatario(String codiceEvento, String token) {
        if (token == null || token.isBlank() || codiceEvento == null) {
            return Optional.empty();
        }
        return linkRepository.findByTokenHash(RecuperoPasswordService.hash(token))
            .filter(l -> codiceEvento.equals(l.getEvento().getCodice()))
            .map(l -> new Destinatario(l.getEvento(), l.getMusicista()));
    }

    /** Evento eliminato: via anche i suoi link. */
    @Override
    @Transactional
    public void eliminate(Evento evento, Set<Long> dateIds) {
        if (evento.getDate().stream().allMatch(d -> dateIds.contains(d.getId()))) {
            linkRepository.deleteByEventoId(evento.getId());
        }
    }
}
