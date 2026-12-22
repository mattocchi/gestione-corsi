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

    @Autowired
    private AdesioneService adesioneService;

    @Test
    void associatoCheNonSuona_senzaSezioniRuoloNeEventi() {
        Sezione corni = sezioneService.salva(new Sezione("Corni associati prova", 1));
        Musicista socio = new Musicista();
        try {
            // Socio onorario che non suona: niente sezione, niente ruolo MUSICISTA
            socio.setSuona(false);
            socio.setTipoSocio(it.attocchi.entity.TipoSocio.ONORARIO);
            socio.setSezionePrincipale(corni);
            it.attocchi.entity.Tesseramento donazione = new it.attocchi.entity.Tesseramento(false, null);
            donazione.setImportoDonazione(new java.math.BigDecimal("40"));
            donazione.setMezzoDonazione(it.attocchi.entity.MezzoPagamentoQuota.CONTANTI);
            socio.getTesseramenti().put(2026, donazione);
            socio = musicistaService.salva(socio, utente("Olga", "Onorariaprova"), null);
            Long id = socio.getId();
            Musicista riletto = musicistaService.trova(id);
            assertFalse(riletto.isSuona());
            assertEquals(it.attocchi.entity.TipoSocio.ONORARIO, riletto.getTipoSocio());
            assertEquals(null, riletto.getSezionePrincipale());
            assertFalse(riletto.getUser().getRoles().contains("MUSICISTA"));
            assertEquals(0, new java.math.BigDecimal("40").compareTo(riletto.donazione(2026).orElseThrow()));
            assertTrue(riletto.isInRegola(2026));
            assertFalse(musicistaService.attivi().stream().anyMatch(m -> m.getId().equals(id)), "non risponde agli eventi");
            assertEquals("Solo i musicisti della banda rispondono agli eventi",
                adesioneService.motivoPerNonRispondere(new it.attocchi.entity.Evento(), java.util.Optional.of(riletto),
                    java.time.LocalDate.now()));
            // Lo vedono admin e segreteria, non lo staff delle sezioni né il maestro
            assertTrue(musicistaService.visibiliA("admin").stream().anyMatch(m -> m.getId().equals(id)));
            assertFalse(schedeRuoliService.incongruenze().containsKey(riletto.getUser().getId()), "scheda senza ruolo voluta");

            // Donazione non positiva rifiutata; data e mezzo solo con la donazione
            riletto.tesseramento(2026).orElseThrow().setImportoDonazione(java.math.BigDecimal.ZERO);
            Musicista conZero = riletto;
            assertThrows(IllegalArgumentException.class, () -> musicistaService.salva(conZero, conZero.getUser(), null));
            riletto.tesseramento(2026).orElseThrow().setImportoDonazione(null);

            // Ora suona: sezione obbligatoria, poi riceve il ruolo
            riletto.setSuona(true);
            riletto.setSezionePrincipale(null);
            assertThrows(IllegalArgumentException.class, () -> musicistaService.salva(conZero, conZero.getUser(), null));
            riletto.setSezionePrincipale(corni);
            Musicista suona = musicistaService.salva(riletto, riletto.getUser(), null);
            assertTrue(suona.getUser().getRoles().contains("MUSICISTA"));
            assertEquals(null, musicistaService.trova(id).tesseramento(2026).orElseThrow().getMezzoDonazione(),
                "mezzo solo con la donazione");

            // Non suona più: perde il ruolo e la sezione
            suona.setSuona(false);
            Musicista smette = musicistaService.salva(suona, suona.getUser(), null);
            assertFalse(userRepository.findById(smette.getUser().getId()).orElseThrow().getRoles().contains("MUSICISTA"));
            assertEquals(null, musicistaService.trova(id).getSezionePrincipale());

            // Ruolo dato da Utenti: torna a suonare
            User utente = userRepository.findById(smette.getUser().getId()).orElseThrow();
            utente.getRoles().add("MUSICISTA");
            schedeRuoliService.salvaUtente(utente, null);
            assertTrue(musicistaService.trova(id).isSuona());
            // Ruolo tolto da Utenti: resta associato che non suona
            utente = userRepository.findById(smette.getUser().getId()).orElseThrow();
            utente.getRoles().remove("MUSICISTA");
            schedeRuoliService.salvaUtente(utente, null);
            assertFalse(musicistaService.trova(id).isSuona());
        } finally {
            if (socio.getId() != null) {
                musicistaService.elimina(socio.getId(), "admin");
                userRepository.deleteById(socio.getUser().getId());
            }
            sezioneService.elimina(corni.getId(), "admin");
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
