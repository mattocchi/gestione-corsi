package it.attocchi;

import it.attocchi.service.SezioneService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * All'avvio (tutti i profili) assegna l'ordine alle sezioni che non lo hanno ancora (colonna {@code ordine} nuova):
 * la prima volta in ordine alfabetico, poi si cambia con le frecce in Impostazioni › Sezioni.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class SezioniOrdineIniziali implements CommandLineRunner {

    private final SezioneService sezioneService;

    public SezioniOrdineIniziali(SezioneService sezioneService) {
        this.sezioneService = sezioneService;
    }

    @Override
    public void run(String... args) {
        sezioneService.inizializzaOrdine();
    }
}
