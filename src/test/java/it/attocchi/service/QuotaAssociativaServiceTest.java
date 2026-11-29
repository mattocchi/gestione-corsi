package it.attocchi.service;

import it.attocchi.entity.QuotaAssociativa;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.Year;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class QuotaAssociativaServiceTest {

    @Autowired
    private QuotaAssociativaService quotaService;

    @Test
    void allAvvio_15EuroPerLAnnoCorrente() {
        assertEquals(0, new BigDecimal("15").compareTo(quotaService.importo(Year.now().getValue()).orElseThrow()));
    }

    @Test
    void importo_annoSenzaRigaUsaQuelloPrecedente_annoUnico() {
        QuotaAssociativa q2101 = quotaService.salva(new QuotaAssociativa(2101, new BigDecimal("18")));
        QuotaAssociativa q2103 = quotaService.salva(new QuotaAssociativa(2103, new BigDecimal("20")));
        try {
            assertEquals(Optional.of(new BigDecimal("18.00")), quotaService.importo(2102));
            assertFalse(quotaService.impostata(2102));
            assertTrue(quotaService.impostata(2103));
            assertEquals(0, new BigDecimal("20").compareTo(quotaService.importo(2150).orElseThrow()));
            assertTrue(quotaService.importo(1800).isEmpty());
            assertThrows(IllegalArgumentException.class,
                () -> quotaService.salva(new QuotaAssociativa(2101, new BigDecimal("1"))));
            assertThrows(IllegalArgumentException.class,
                () -> quotaService.salva(new QuotaAssociativa(2104, new BigDecimal("-1"))));
            q2101.setImporto(new BigDecimal("19"));
            quotaService.salva(q2101);
            assertEquals(0, new BigDecimal("19").compareTo(quotaService.importo(2102).orElseThrow()));
        } finally {
            quotaService.elimina(q2101.getId());
            quotaService.elimina(q2103.getId());
        }
    }
}
