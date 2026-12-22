package it.attocchi.service;

import it.attocchi.entity.Corso;
import it.attocchi.entity.Pagamento;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Le eliminazioni riservate rifiutano lato servizio chi non ha il ruolo, prima di toccare i dati. */
@SpringBootTest
class PermessiTest {

    @Autowired private Permessi permessi;
    @Autowired private CorsoService corsoService;
    @Autowired private PagamentoService pagamentoService;
    @Autowired private RimborsoService rimborsoService;
    @Autowired private GenitoreService genitoreService;
    @Autowired private InsegnanteService insegnanteService;
    @Autowired private MusicistaService musicistaService;
    @Autowired private FestivitaService festivitaService;
    @Autowired private LuogoService luogoService;
    @Autowired private AnnoScolasticoService annoScolasticoService;
    @Autowired private SezioneService sezioneService;
    @Autowired private SchedeRuoliService schedeRuoliService;

    @Test
    void ruoli() {
        assertTrue(permessi.isAdmin("admin"));
        assertTrue(permessi.isStaff("admin"));
        assertTrue(permessi.isStaff("segreteria"));
        assertFalse(permessi.isAdmin("segreteria"));
        assertFalse(permessi.isStaff("insegnante1"));
        assertFalse(permessi.isStaff("nessuno"));
        assertFalse(permessi.isStaff(null));
    }

    @Test
    void eliminazioniSoloAdmin_rifiutateAllaSegreteria() {
        Corso corso = corsoService.findAll().getFirst();
        int corsi = corsoService.findAll().size();
        for (String utente : new String[] {"segreteria", "insegnante1", "genitore1"}) {
            assertThrows(IllegalStateException.class, () -> corsoService.delete(corso, utente));
            assertThrows(IllegalStateException.class, () -> corsoService.eliminaGruppo(-1L, utente));
            assertThrows(IllegalStateException.class, () -> rimborsoService.elimina(-1L, utente));
            assertThrows(IllegalStateException.class, () -> genitoreService.elimina(-1L, utente));
            assertThrows(IllegalStateException.class, () -> insegnanteService.elimina(-1L, utente));
            assertThrows(IllegalStateException.class, () -> musicistaService.elimina(-1L, utente));
            assertThrows(IllegalStateException.class, () -> festivitaService.elimina(-1L, utente));
            assertThrows(IllegalStateException.class, () -> luogoService.elimina(-1L, utente));
            assertThrows(IllegalStateException.class, () -> annoScolasticoService.elimina(-1L, utente));
            assertThrows(IllegalStateException.class, () -> sezioneService.elimina(-1L, utente));
            assertThrows(IllegalStateException.class, () -> schedeRuoliService.eliminaUtente(-1L, utente));
        }
        assertEquals(corsi, corsoService.findAll().size());
    }

    @Test
    void eliminaPagamento_staffSi_altriNo() {
        Pagamento pagamento = new Pagamento();
        assertThrows(IllegalStateException.class, () -> pagamentoService.elimina(pagamento, "insegnante1"));
        assertThrows(IllegalStateException.class, () -> pagamentoService.elimina(pagamento, "genitore1"));
    }
}
