package it.attocchi.service;

import it.attocchi.entity.Evento;
import it.attocchi.entity.Musicista;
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
class LinkAdesioneServiceTest {

    @Autowired private LinkAdesioneService linkAdesioneService;
    @Autowired private EventoService eventoService;
    @Autowired private MusicistaService musicistaService;

    @Test
    void crea_soloPerLeProprieSezioniEUnSoloLinkValido() {
        Evento evento = eventoService.salva(null, new DatiEvento("Link di prova", null, null, null,
            List.of(new DataEvento(LocalDate.now().plusDays(30), Set.of())), Map.of()), "admin");
        Musicista luigi = musicistaService.perUsername("luigi.berti").orElseThrow();   // Clarinetti
        Musicista piero = musicistaService.perUsername("piero.riva").orElseThrow();    // Trombe
        try {
            // marta.lodi è staff di Clarinetti e Flauti
            String primo = linkAdesioneService.crea(evento.getId(), luigi.getId(), "marta.lodi");
            assertThrows(IllegalStateException.class, () -> linkAdesioneService.crea(evento.getId(), piero.getId(), "marta.lodi"));
            assertEquals(luigi.getId(),
                linkAdesioneService.destinatario(evento.getCodice(), primo).orElseThrow().musicista().getId());
            assertTrue(linkAdesioneService.destinatario("altroCodice", primo).isEmpty());

            String secondo = linkAdesioneService.crea(evento.getId(), luigi.getId(), "roberto.bassi");
            assertTrue(linkAdesioneService.destinatario(evento.getCodice(), primo).isEmpty(), "il nuovo annulla il vecchio");
            assertTrue(linkAdesioneService.destinatario(evento.getCodice(), secondo).isPresent());
        } finally {
            eventoService.elimina(evento.getId(), "admin");
        }
    }
}
