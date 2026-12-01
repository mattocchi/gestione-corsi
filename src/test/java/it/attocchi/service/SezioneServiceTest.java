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

    @Test
    void ordine_nuovaInFondoEFrecceSuGiu() {
        Sezione prima = sezioneService.salva(new Sezione("Ordine A prova", 1));
        Sezione seconda = sezioneService.salva(new Sezione("Ordine B prova", 1));
        try {
            java.util.List<Sezione> elenco = sezioneService.elenco();
            assertEquals(seconda, elenco.getLast(), "una sezione nuova va in fondo");
            assertEquals(prima, elenco.get(elenco.size() - 2));

            sezioneService.sposta(seconda.getId(), true);
            elenco = sezioneService.elenco();
            assertEquals(prima, elenco.getLast());
            assertEquals(seconda, elenco.get(elenco.size() - 2));
            // Ai bordi non cambia nulla; l'ordine è rinumerato da 1
            sezioneService.sposta(prima.getId(), false);
            assertEquals(prima, sezioneService.elenco().getLast());
            sezioneService.sposta(sezioneService.elenco().getFirst().getId(), true);
            elenco = sezioneService.elenco();
            for (int n = 0; n < elenco.size(); n++) {
                assertEquals(n + 1, elenco.get(n).getOrdine());
            }
        } finally {
            sezioneService.elimina(prima.getId());
            sezioneService.elimina(seconda.getId());
        }
    }

    @Autowired
    private UserService userService;

    @Test
    void staffPrincipale_stessiPermessiPrimoEMaiAncheNellAltroStaff() {
        User capo = new User();
        capo.setUsername("capo.sezioneprova");
        capo.setNome("Carla");
        capo.setCognome("Capo");
        capo.getRoles().add(SezioneService.RUOLO_STAFF);
        capo = userService.save(capo, "password1");
        User aiuto = new User();
        aiuto.setUsername("aiuto.sezioneprova");
        aiuto.setNome("Aldo");
        aiuto.setCognome("Aiuto");
        aiuto.getRoles().add(SezioneService.RUOLO_STAFF);
        aiuto = userService.save(aiuto, "password1");
        Sezione corni = new Sezione("Corni staff prova", 1);
        corni.setStaffPrincipale(capo);
        corni.setStaff(new java.util.HashSet<>(Set.of(capo)));
        Sezione doppia = corni;
        assertThrows(IllegalArgumentException.class, () -> sezioneService.salva(doppia), "principale anche nell'altro staff");
        corni.setStaff(new java.util.HashSet<>(Set.of(aiuto)));
        corni = sezioneService.salva(corni);
        try {
            User principale = capo;
            User altro = aiuto;
            assertEquals(java.util.List.of(principale, altro), corni.getStaffInOrdine());
            assertTrue(corni.haStaff("capo.sezioneprova"));
            assertTrue(corni.haStaff("aiuto.sezioneprova"));
            Long id = corni.getId();
            assertTrue(sezioneService.delloStaff("capo.sezioneprova").stream().anyMatch(s -> s.getId().equals(id)));

            // Senza il ruolo Staff non può essere principale
            User admin = userRepository.findByUsername("admin").orElseThrow();
            corni.setStaffPrincipale(admin);
            Sezione senzaRuolo = corni;
            assertThrows(IllegalArgumentException.class, () -> sezioneService.salva(senzaRuolo));
        } finally {
            Sezione salvata = sezioneService.trova(corni.getId());
            salvata.setStaffPrincipale(null);
            salvata.setStaff(new java.util.HashSet<>());
            sezioneService.salva(salvata);
            sezioneService.elimina(salvata.getId());
            userRepository.deleteById(capo.getId());
            userRepository.deleteById(aiuto.getId());
        }
    }
}
