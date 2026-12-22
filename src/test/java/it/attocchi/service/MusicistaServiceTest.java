package it.attocchi.service;

import it.attocchi.entity.Musicista;
import it.attocchi.entity.Sezione;
import it.attocchi.entity.User;
import it.attocchi.repository.MusicistaRepository;
import it.attocchi.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class MusicistaServiceTest {

    @Autowired
    private MusicistaService musicistaService;

    @Autowired
    private SezioneService sezioneService;

    @Autowired
    private SchedeRuoliService schedeRuoliService;

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MusicistaRepository musicistaRepository;

    private static User utente(String nome, String cognome) {
        User user = new User();
        user.setNome(nome);
        user.setCognome(cognome);
        return user;
    }

    @Test
    void salva_principaleObbligatoriaEVisibilitaPerStaffEMaestro() {
        Sezione corni = sezioneService.salva(new Sezione("Corni di prova", 2));
        Sezione tube = sezioneService.salva(new Sezione("Tube di prova", 1));
        User staff = utente("Sara", "Staffprova");
        staff.setUsername("staff.prova");
        staff.getRoles().add("STAFF");
        staff = userService.save(staff, "password1");
        User maestro = utente("Marco", "Maestroprova");
        maestro.setUsername("maestro.prova");
        maestro.getRoles().add("MAESTRO");
        maestro = userService.save(maestro, "password1");
        Musicista corno = null;
        Musicista tuba = null;
        try {
            corni.setStaff(new HashSet<>(Set.of(staff)));
            sezioneService.salva(corni);

            Musicista senzaSezione = new Musicista();
            assertThrows(IllegalArgumentException.class,
                () -> musicistaService.salva(senzaSezione, utente("Nessuna", "Sezione"), null));

            corno = new Musicista();
            corno.setSezionePrincipale(corni);
            corno.getSezioniSecondarie().add(corni);
            corno.getTesseramenti().put(2026, new it.attocchi.entity.Tesseramento(false, java.time.LocalDate.of(2026, 3, 1),
                it.attocchi.entity.MezzoPagamentoQuota.CONTANTI));
            corno.getTesseramenti().put(2025, new it.attocchi.entity.Tesseramento(true, java.time.LocalDate.of(2025, 2, 10),
                it.attocchi.entity.MezzoPagamentoQuota.PAYPAL));
            corno.setDataNascita(java.time.LocalDate.of(1990, 4, 12));
            corno.setLuogoNascita("Treviso");
            corno.getIndirizzo().setComune("Mosson");
            corno = musicistaService.salva(corno, utente("Carla", "Cornoprova"), null);
            assertEquals("carla.cornoprova", corno.getUser().getUsername(), "utente creato con username generato");
            Musicista riletto = musicistaService.trova(corno.getId());
            assertEquals(java.time.LocalDate.of(1990, 4, 12), riletto.getDataNascita());
            assertEquals("Treviso", riletto.getLuogoNascita());
            assertEquals("Mosson", riletto.getIndirizzo().getComune());
            assertTrue(corno.getUser().getRoles().contains("MUSICISTA"));
            assertFalse(corno.getUser().isEnabled(), "accesso generato e disattivato");
            assertTrue(corno.getSezioniSecondarie().isEmpty(), "la principale non è anche secondaria");
            assertTrue(corno.isTesserato(2026));
            assertFalse(corno.isQuotaVersata(2026));
            assertTrue(corno.isQuotaVersata(2025));
            assertFalse(corno.isTesserato(2024));
            assertEquals(null, riletto.tesseramento(2026).orElseThrow().getDataVersamento(), "data solo con quota versata");
            assertEquals(java.time.LocalDate.of(2025, 2, 10), riletto.tesseramento(2025).orElseThrow().getDataVersamento());
            assertEquals(it.attocchi.entity.MezzoPagamentoQuota.PAYPAL, riletto.tesseramento(2025).orElseThrow().getMezzo());
            assertEquals(null, riletto.tesseramento(2026).orElseThrow().getMezzo(), "mezzo solo con quota versata");
            assertTrue(sezioneService.usata(corni.getId()));
            assertThrows(IllegalStateException.class, () -> sezioneService.elimina(corni.getId(), "admin"));

            tuba = new Musicista();
            tuba.setSezionePrincipale(tube);
            tuba = musicistaService.salva(tuba, utente("Tullio", "Tubaprova"), null);

            Long cornoId = corno.getId();
            Long tubaId = tuba.getId();
            assertTrue(musicistaService.visibiliA("staff.prova").stream().anyMatch(m -> m.getId().equals(cornoId)));
            assertFalse(musicistaService.visibiliA("staff.prova").stream().anyMatch(m -> m.getId().equals(tubaId)));
            assertTrue(musicistaService.visibiliA("maestro.prova").stream().anyMatch(m -> m.getId().equals(tubaId)));
            assertTrue(musicistaService.visibiliA(corno.getUser().getUsername()).isEmpty());
        } finally {
            if (corno != null) {
                musicistaService.elimina(corno.getId(), "admin");
                userRepository.deleteById(corno.getUser().getId());
            }
            if (tuba != null) {
                musicistaService.elimina(tuba.getId(), "admin");
                userRepository.deleteById(tuba.getUser().getId());
            }
            corni.setStaff(new HashSet<>());
            sezioneService.salva(corni);
            sezioneService.elimina(corni.getId(), "admin");
            sezioneService.elimina(tube.getId(), "admin");
            userRepository.deleteById(staff.getId());
            userRepository.deleteById(maestro.getId());
        }
    }

    @Test
    void ruoloMusicista_creaLaSchedaMancante() {
        User user = utente("Rita", "Ruoloprova");
        user.setUsername("rita.ruoloprova");
        user.getRoles().add("MUSICISTA");
        User salvato = schedeRuoliService.salvaUtente(user, "password1");
        try {
            assertTrue(musicistaRepository.findByUserId(salvato.getId()).isPresent());
            assertEquals(java.util.List.of("scheda musicista con le sue adesioni agli eventi"),
                schedeRuoliService.verificaEliminazione(salvato.getId(), "admin").schede());
        } finally {
            schedeRuoliService.eliminaUtente(salvato.getId(), "admin");
        }
        assertTrue(userRepository.findByUsername("rita.ruoloprova").isEmpty());
    }

    @Test
    void numeroRegistro_propostoPositivoESenzaDoppioni() {
        Sezione corni = sezioneService.salva(new Sezione("Corni registro prova", 1));
        Musicista primo = new Musicista();
        Musicista secondo = new Musicista();
        try {
            int proposto = musicistaService.prossimoNumeroRegistro();
            primo.setSezionePrincipale(corni);
            primo.setNumeroRegistro(proposto);
            primo = musicistaService.salva(primo, utente("Remo", "Registroprova"), null);
            assertEquals(proposto + 1, musicistaService.prossimoNumeroRegistro());

            secondo.setSezionePrincipale(corni);
            secondo.setNumeroRegistro(proposto);
            Musicista doppio = secondo;
            assertThrows(IllegalArgumentException.class,
                () -> musicistaService.salva(doppio, utente("Rina", "Registroprova"), null));
            secondo.setNumeroRegistro(0);
            assertThrows(IllegalArgumentException.class,
                () -> musicistaService.salva(doppio, utente("Rina", "Registroprova"), null));
            assertFalse(musicistaService.numeroRegistroLibero(proposto, null));
            assertTrue(musicistaService.numeroRegistroLibero(proposto, primo.getId()), "il proprio numero è libero");
            // Facoltativo
            secondo.setNumeroRegistro(null);
            secondo = musicistaService.salva(secondo, utente("Rina", "Registroprova"), null);
            assertEquals(null, secondo.getNumeroRegistro());
        } finally {
            for (Musicista m : java.util.List.of(primo, secondo)) {
                if (m.getId() != null) {
                    musicistaRepository.deleteById(m.getId());
                    userRepository.deleteById(m.getUser().getId());
                }
            }
            userRepository.findAll().stream().filter(u -> "Registroprova".equals(u.getCognome()))
                .forEach(u -> userRepository.deleteById(u.getId()));
            sezioneService.elimina(corni.getId(), "admin");
        }
    }
}
