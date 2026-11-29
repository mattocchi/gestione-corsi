package it.attocchi.service;

import it.attocchi.entity.Evento;
import it.attocchi.service.EventoService.DataEvento;
import it.attocchi.service.EventoService.DatiEvento;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class EventoServiceTest {

    private static final LocalDate GIORNO = LocalDate.of(2030, 6, 2);

    @Autowired
    private EventoService eventoService;

    private static DatiEvento dati(LocalDate termine, DataEvento... date) {
        return new DatiEvento("Festa di prova", "Piazza", null, termine, List.of(date), Map.of());
    }

    @Test
    void salva_dateOrariCodiceEChiusura() {
        Evento evento = eventoService.salva(null, dati(null,
            new DataEvento(GIORNO, Set.of(LocalTime.of(15, 30), LocalTime.of(14, 0))),
            new DataEvento(GIORNO.plusDays(1), Set.of())), "admin");
        try {
            assertNotNull(evento.getCodice());
            assertEquals(evento.getId(), eventoService.perCodice(evento.getCodice()).orElseThrow().getId());
            Evento letto = eventoService.trova(evento.getId());
            assertEquals(2, letto.getDate().size());
            assertEquals(List.of(LocalTime.of(14, 0), LocalTime.of(15, 30)), letto.getDate().getFirst().getOrari());
            // Senza termine si risponde fino al giorno prima dell'ultima data
            assertEquals(GIORNO, letto.getChiusura());
            assertFalse(letto.isChiuso(GIORNO));
            assertTrue(letto.isChiuso(GIORNO.plusDays(1)));
            assertFalse(letto.isConcluso(GIORNO.plusDays(1)));
            assertTrue(letto.isConcluso(GIORNO.plusDays(2)));

            // Una data tolta, il codice resta
            Evento modificato = eventoService.salva(evento.getId(), dati(GIORNO.minusDays(3),
                new DataEvento(GIORNO, Set.of(LocalTime.of(16, 0)))), "segreteria");
            assertEquals(evento.getCodice(), modificato.getCodice());
            assertEquals(1, eventoService.trova(evento.getId()).getDate().size());
            assertEquals(GIORNO.minusDays(3), eventoService.trova(evento.getId()).getChiusura());
        } finally {
            eventoService.elimina(evento.getId(), "admin");
        }
    }

    @Test
    void salva_validazioniEPermessi() {
        assertThrows(IllegalStateException.class,
            () -> eventoService.salva(null, dati(null, new DataEvento(GIORNO, Set.of())), "insegnante1"));
        assertThrows(IllegalArgumentException.class, () -> eventoService.salva(null, dati(null), "admin"));
        assertThrows(IllegalArgumentException.class, () -> eventoService.salva(null,
            dati(null, new DataEvento(GIORNO, Set.of()), new DataEvento(GIORNO, Set.of())), "admin"));
        assertThrows(IllegalArgumentException.class, () -> eventoService.salva(null,
            dati(GIORNO.plusDays(1), new DataEvento(GIORNO, Set.of())), "admin"));
        assertThrows(IllegalArgumentException.class, () -> eventoService.salva(null,
            new DatiEvento(" ", null, null, null, List.of(new DataEvento(GIORNO, Set.of())), Map.of()), "admin"));
    }
}
