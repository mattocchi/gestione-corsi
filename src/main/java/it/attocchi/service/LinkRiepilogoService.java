package it.attocchi.service;

import it.attocchi.entity.Evento;
import it.attocchi.entity.LinkRiepilogo;
import it.attocchi.repository.EventoRepository;
import it.attocchi.repository.LinkRiepilogoRepository;
import it.attocchi.service.AdesioneService.Prospetto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;
import java.util.Set;

/**
 * Link al riepilogo dell'evento in sola lettura, da condividere su WhatsApp senza login (es. con chi dirige o organizza):
 * lo creano admin, segreteria e maestro; mostra tutte le sezioni con presenze e note. Un nuovo link annulla il
 * precedente; scade {@value #GIORNI_DOPO_EVENTO} giorni dopo l'ultima data dell'evento.
 */
@Service
@Transactional(readOnly = true)
public class LinkRiepilogoService implements EventoService.DateEliminate {

    /** Giorni dopo l'ultima data in cui il link funziona ancora. */
    public static final int GIORNI_DOPO_EVENTO = 7;

    private static final SecureRandom CASUALE = new SecureRandom();

    private final LinkRiepilogoRepository linkRepository;
    private final EventoRepository eventoRepository;
    private final AdesioneService adesioneService;
    private final PermessiBanda permessi;

    public LinkRiepilogoService(LinkRiepilogoRepository linkRepository, EventoRepository eventoRepository,
                                AdesioneService adesioneService, PermessiBanda permessi) {
        this.linkRepository = linkRepository;
        this.eventoRepository = eventoRepository;
        this.adesioneService = adesioneService;
        this.permessi = permessi;
    }

    /** Link già creato per l'evento: da chi e quando (il token non si può rileggere). */
    public record StatoLink(String creatoDa, LocalDateTime creatoIl) {
    }

    /** Ultimo giorno in cui il link dell'evento funziona. */
    public static LocalDate scadenza(Evento evento) {
        return evento.getUltimaData().plusDays(GIORNI_DOPO_EVENTO);
    }

    /**
     * Crea (o rinnova, annullando il precedente) il link al riepilogo e restituisce il token da mettere nell'indirizzo;
     * solo admin, segreteria e maestro.
     */
    @Transactional
    public String crea(Long eventoId, String username) {
        if (!permessi.gestisceEventi(username)) {
            throw new IllegalStateException("Solo admin, segreteria e maestro condividono il riepilogo dell'evento");
        }
        Evento evento = eventoRepository.findById(eventoId).orElseThrow();
        byte[] byteCasuali = new byte[32];
        CASUALE.nextBytes(byteCasuali);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(byteCasuali);
        LinkRiepilogo link = linkRepository.findByEventoId(eventoId).orElseGet(() -> new LinkRiepilogo(evento));
        link.rinnova(RecuperoPasswordService.hash(token), username, LocalDateTime.now());
        linkRepository.save(link);
        return token;
    }

    public Optional<StatoLink> stato(Long eventoId) {
        return linkRepository.findByEventoId(eventoId).map(l -> new StatoLink(l.getCreatoDa(), l.getCreatoIl()));
    }

    /** Evento del link, se il token è valido e non scaduto. */
    public Optional<Evento> evento(String token, LocalDate oggi) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return linkRepository.findByTokenHash(RecuperoPasswordService.hash(token))
            .map(LinkRiepilogo::getEvento)
            .filter(e -> !oggi.isAfter(scadenza(e)));
    }

    /** Riepilogo completo (tutte le sezioni) dell'evento del link, se valido e non scaduto. */
    public Optional<Prospetto> prospetto(String token, LocalDate oggi) {
        return evento(token, oggi).map(e -> adesioneService.prospettoCompleto(e.getId()));
    }

    /** Evento eliminato: via anche il suo link. */
    @Override
    @Transactional
    public void eliminate(Evento evento, Set<Long> dateIds) {
        if (evento.getDate().stream().allMatch(d -> dateIds.contains(d.getId()))) {
            linkRepository.deleteByEventoId(evento.getId());
        }
    }
}
