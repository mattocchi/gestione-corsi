package it.attocchi.views;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MessaggioErroreTest {

    @Test
    void regoleViolate_conIlLoroMessaggio_altriErroriGenerici() {
        assertEquals("Il corso ha pagamenti", ViewSupport.messaggio(new IllegalStateException("Il corso ha pagamenti")));
        assertEquals("Allievo non trovato", ViewSupport.messaggio(new IllegalArgumentException("Allievo non trovato")));
        assertEquals(GestoreErrori.MESSAGGIO_GENERICO, ViewSupport.messaggio(new NullPointerException()));
        assertEquals(GestoreErrori.MESSAGGIO_GENERICO,
            ViewSupport.messaggio(new RuntimeException("could not execute statement [SQL ...]")));
    }
}
