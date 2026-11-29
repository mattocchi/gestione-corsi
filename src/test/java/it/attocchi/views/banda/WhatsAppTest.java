package it.attocchi.views.banda;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class WhatsAppTest {

    @Test
    void numero_prefissoItalianoAiCellulariSenzaPrefisso() {
        assertEquals("393331234567", WhatsApp.numero("333 123 4567"));
        assertEquals("393331234567", WhatsApp.numero("+39 333 1234567"));
        assertEquals("41791234567", WhatsApp.numero("0041 79 123 45 67"));
        assertNull(WhatsApp.numero(""));
        assertNull(WhatsApp.numero(null));
        assertEquals("https://wa.me/?text=Ci%20sei%3F", WhatsApp.link(null, "Ci sei?"));
    }
}
