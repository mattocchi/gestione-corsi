package it.attocchi.service;

import it.attocchi.entity.Sezione;
import it.attocchi.entity.User;
import it.attocchi.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class SezioneServiceTest {

    @Autowired
    private SezioneService sezioneService;

    @Autowired
    private UserRepository userRepository;

    @Test
    void salva_nomeUnicoMinimoNonNegativoEStaffSoloConRuolo() {
        Sezione flauti = sezioneService.salva(new Sezione("  Flauti di prova ", 2));
        try {
            assertEquals("Flauti di prova", flauti.getNome());
            assertThrows(IllegalArgumentException.class, () -> sezioneService.salva(new Sezione("FLAUTI DI PROVA", 1)));
            assertThrows(IllegalArgumentException.class, () -> sezioneService.salva(new Sezione(" ", 1)));
            assertThrows(IllegalArgumentException.class, () -> sezioneService.salva(new Sezione("Ottavini di prova", -1)));

            User admin = userRepository.findByUsername("admin").orElseThrow();
            flauti.setStaff(Set.of(admin));
            assertThrows(IllegalArgumentException.class, () -> sezioneService.salva(flauti));

            sezioneService.impostaAttiva(flauti.getId(), false);
            assertFalse(sezioneService.attive().stream().anyMatch(s -> s.getId().equals(flauti.getId())));
            assertTrue(sezioneService.elenco().stream().anyMatch(s -> s.getId().equals(flauti.getId())));
        } finally {
            sezioneService.elimina(flauti.getId());
        }
    }
}
