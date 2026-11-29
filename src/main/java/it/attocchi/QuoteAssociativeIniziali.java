package it.attocchi;

import it.attocchi.service.QuotaAssociativaService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.Year;

/** All'avvio (tutti i profili) imposta la quota associativa dell'anno corrente (15 €) se non ce n'è nessuna. */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class QuoteAssociativeIniziali implements CommandLineRunner {

    private final QuotaAssociativaService quotaAssociativaService;

    public QuoteAssociativeIniziali(QuotaAssociativaService quotaAssociativaService) {
        this.quotaAssociativaService = quotaAssociativaService;
    }

    @Override
    public void run(String... args) {
        quotaAssociativaService.inizializzaSeVuoto(Year.now().getValue());
    }
}
