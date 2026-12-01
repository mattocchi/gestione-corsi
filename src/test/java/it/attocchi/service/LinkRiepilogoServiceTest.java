package it.attocchi.service;

import it.attocchi.entity.Evento;
import it.attocchi.repository.LinkRiepilogoRepository;
import it.attocchi.service.EventoService.DataEvento;
import it.attocchi.service.EventoService.DatiEvento;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class LinkRiepilogoServiceTest {

    @Autowired private LinkRiepilogoService linkRiepilogoService;
    @Autowired private EventoService eventoService;
    @Autowired private LinkRiepilogoRepository linkRiepilogoRepository;

    @Test
    void crea_soloChiGestisceGliEventiUnLinkValidoFinoASetteGiorniDopo() {
        LocalDate ultima = LocalDate.now().plusDays(31);
        Evento evento = eventoService.salva(null, new DatiEvento("Riepilogo di prova", null, null, null,
            List.of(new DataEvento(ultima.minusDays(1), Set.of()), new DataEvento(ultima, Set.of())), Map.of()), "admin");
        try {
            assertThrows(IllegalStateException.class, () -> linkRiepilogoService.crea(evento.getId(), "marta.lodi"),
                "lo staff no");
            assertThrows(IllegalStateException.class, () -> linkRiepilogoService.crea(evento.getId(), "luigi.berti"));
            assertTrue(linkRiepilogoService.stato(evento.getId()).isEmpty());

            String primo = linkRiepilogoService.crea(evento.getId(), "roberto.bassi");
            assertEquals("roberto.bassi", linkRiepilogoService.stato(evento.getId()).orElseThrow().creatoDa());
            LocalDate oggi = LocalDate.now();
            var prospetto = linkRiepilogoService.prospetto(primo, oggi).orElseThrow();
            assertEquals(evento.getId(), prospetto.evento().getId());
            // Tutte le sezioni, anche se il link non è di nessun utente
            assertTrue(prospetto.sezioni().size() >= 6);
            assertTrue(linkRiepilogoService.prospetto("sbagliato", oggi).isEmpty());

            // Scade 7 giorni dopo l'ultima data
            assertEquals(ultima.plusDays(7), LinkRiepilogoService.scadenza(eventoService.trova(evento.getId())));
            assertTrue(linkRiepilogoService.evento(primo, ultima.plusDays(7)).isPresent());
            assertTrue(linkRiepilogoService.evento(primo, ultima.plusDays(8)).isEmpty());

            // Un nuovo link annulla il precedente
            String secondo = linkRiepilogoService.crea(evento.getId(), "segreteria");
            assertTrue(linkRiepilogoService.evento(primo, oggi).isEmpty());
            assertTrue(linkRiepilogoService.evento(secondo, oggi).isPresent());
        } finally {
            eventoService.elimina(evento.getId(), "admin");
        }
        assertTrue(linkRiepilogoRepository.findByEventoId(evento.getId()).isEmpty(), "eliminato con l'evento");
    }
}
