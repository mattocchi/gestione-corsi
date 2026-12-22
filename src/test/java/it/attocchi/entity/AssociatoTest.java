package it.attocchi.entity;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssociatoTest {

    @Test
    void inRegola_quotaVersataOOnorarioAttivo() {
        Musicista ordinario = new Musicista();
        assertEquals(TipoSocio.ORDINARIO, ordinario.getTipoSocio());
        assertTrue(ordinario.isSuona());
        assertFalse(ordinario.isInRegola(2026));
        ordinario.getTesseramenti().put(2026, new Tesseramento(true, null));
        assertTrue(ordinario.isInRegola(2026));
        assertFalse(ordinario.isInRegola(2027));
        ordinario.setAttivo(false);
        assertFalse(ordinario.isInRegola(2026));

        // L'onorario non versa la quota: in regola se attivo, anche con la sola donazione
        Musicista onorario = new Musicista();
        onorario.setTipoSocio(TipoSocio.ONORARIO);
        Tesseramento donazione = new Tesseramento(false, null);
        donazione.setImportoDonazione(new BigDecimal("50"));
        onorario.getTesseramenti().put(2026, donazione);
        assertTrue(onorario.isInRegola(2026));
        assertTrue(onorario.isInRegola(2027));
        assertEquals(0, new BigDecimal("50").compareTo(onorario.donazione(2026).orElseThrow()));

        Musicista sostenitore = new Musicista();
        sostenitore.setTipoSocio(TipoSocio.SOSTENITORE);
        sostenitore.getTesseramenti().put(2026, donazione);
        assertFalse(sostenitore.isInRegola(2026));
    }

    @Test
    void eventoAnnullato_chiusoAncheSenzaTermine() {
        Evento evento = new Evento();
        assertEquals(StatoEvento.DA_CONFERMARE, evento.getStato());
        LocalDate oggi = LocalDate.of(2026, 12, 22);
        assertFalse(evento.isChiuso(oggi));
        evento.setStato(StatoEvento.ANNULLATO);
        assertTrue(evento.isChiuso(oggi));
        // Eventi salvati prima degli stati: confermati
        evento.setStato(null);
        assertEquals(StatoEvento.CONFERMATO, evento.getStato());
    }
}
