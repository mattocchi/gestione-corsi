package it.attocchi.service;

import it.attocchi.entity.Luogo;
import it.attocchi.entity.Corso;
import it.attocchi.entity.Lezione;
import it.attocchi.entity.Presenza;
import it.attocchi.repository.LezioneRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Lezioni non effettuate e lezioni aggiunte, sui dati di DataInitializer (profilo dev). */
@SpringBootTest
class LezioneServiceTest {

    @Autowired
    private LezioneService lezioneService;

    @Autowired
    private CorsoService corsoService;

    @Autowired
    private PresenzaService presenzaService;

    @Autowired
    private InsegnanteService insegnanteService;

    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private LuogoService luogoService;

    @Autowired
    private LezioneRepository lezioneRepository;

    @Autowired
    private BilancioService bilancioService;

    @Test
    void perRegistro_soloChiPuoGestireLaLezione() {
        Corso canto = corsoService.findAll().stream().filter(c -> c.getNome().equals("Corso di Canto")).findFirst().orElseThrow();
        Lezione lezione = lezioneService.findByCorso(canto.getId()).getFirst();
        assertTrue(lezioneService.perRegistro(lezione.getId(), "insegnante1").isPresent());
        assertTrue(lezioneService.perRegistro(lezione.getId(), "segreteria").isPresent());
        assertTrue(lezioneService.perRegistro(lezione.getId(), "admin").isPresent());
        assertTrue(lezioneService.perRegistro(lezione.getId(), "insegnante2").isEmpty());
        assertTrue(lezioneService.perRegistro(-1L, "admin").isEmpty());
        assertTrue(lezioneService.recuperoDi(lezione.getId()).isEmpty());
    }

    @Test
    void salvaPresenza_soloChiPuoGestireLaLezione() {
        Corso canto = corsoService.findAll().stream().filter(c -> c.getNome().equals("Corso di Canto")).findFirst().orElseThrow();
        Lezione lezione = lezioneService.findByCorso(canto.getId()).getFirst();
        Presenza presenza = presenzaService.findByLezione(lezione.getId()).getFirst();
        Presenza.StatoPresenza stato = presenza.getStato();
        String note = presenza.getNote();
        try {
            presenza.setStato(Presenza.StatoPresenza.ASSENTE_GIUSTIFICATA);
            presenza.setNote("Avvisato");
            // Un insegnante di un altro corso, un genitore: rifiutati
            assertThrows(IllegalStateException.class, () -> lezioneService.salvaPresenza(presenza, "insegnante2"));
            assertThrows(IllegalStateException.class, () -> lezioneService.salvaPresenza(presenza, "genitore1"));
            assertEquals(stato, presenzaService.findById(presenza.getId()).getStato());

            lezioneService.salvaPresenza(presenza, "insegnante1");
            Presenza salvata = presenzaService.findById(presenza.getId());
            assertEquals(Presenza.StatoPresenza.ASSENTE_GIUSTIFICATA, salvata.getStato());
            assertEquals("Avvisato", salvata.getNote());
        } finally {
            presenza.setStato(stato);
            presenza.setNote(note);
            lezioneService.salvaPresenza(presenza, "admin");
        }
    }

    @Test
    void impostaLuogo_insegnanteDelCorsoQualsiasiLuogoAttivo() {
        Corso canto = corsoService.findAll().stream().filter(c -> c.getNome().equals("Corso di Canto")).findFirst().orElseThrow();
        Lezione lezione = lezioneService.findByCorso(canto.getId()).getFirst();
        Luogo aula2 = luogoService.elenco().stream().filter(l -> l.getNome().equals("Aula 2")).findFirst().orElseThrow();
        Luogo aula1 = canto.getLuogo();
        // Le scelte: prima i luoghi del corso (predefinito in testa), poi gli altri attivi
        assertEquals(List.of("Aula 1", "Palestra", "Aula 2"),
            luogoService.sceltePerLezione(lezione).stream().map(Luogo::getNome).toList());
        assertThrows(IllegalStateException.class, () -> lezioneService.impostaLuogo(lezione.getId(), aula2.getId(), "insegnante2"));
        try {
            // Aula 2 non è tra gli abilitati di Canto ma è attivo: permesso
            lezioneService.impostaLuogo(lezione.getId(), aula2.getId(), "insegnante1");
            Lezione spostata = lezioneService.findById(lezione.getId());
            assertEquals(aula2, spostata.getLuogoEffettivo());
            assertTrue(spostata.isLuogoDiverso());
            assertTrue(luogoService.usati().contains(aula2.getId()));

            // Il luogo del corso equivale a nessun luogo sulla lezione
            lezioneService.impostaLuogo(lezione.getId(), aula1.getId(), "segreteria");
            Lezione ripristinata = lezioneService.findById(lezione.getId());
            assertNull(ripristinata.getLuogo());
            assertEquals(aula1, ripristinata.getLuogoEffettivo());
            assertFalse(ripristinata.isLuogoDiverso());
        } finally {
            lezioneService.impostaLuogo(lezione.getId(), null, "admin");
        }
    }

    @Test
    void nonEffettuata_insegnanteDelCorsoOSegreteria_eRipristino() {
        Lezione lezione = lezioniDi("Corso di Canto").get(3);
        var prima = dashboardService.riepilogoInsegnante("insegnante1");

        assertThrows(IllegalStateException.class, () -> lezioneService.segnaNonEffettuata(lezione.getId(), null, "insegnante2"));
        assertThrows(IllegalStateException.class, () -> lezioneService.segnaNonEffettuata(lezione.getId(), null, "genitore1"));
        lezioneService.segnaNonEffettuata(lezione.getId(), "  insegnante assente ", "insegnante1");
        try {
            Lezione salvata = lezioneService.findById(lezione.getId());
            assertTrue(salvata.isNonEffettuata());
            assertFalse(salvata.isDaFare());
            assertEquals("insegnante assente", salvata.getMotivoNonEffettuata());
            var dopo = dashboardService.riepilogoInsegnante("insegnante1");
            assertEquals(prima.lezioniDaFare() - 1, dopo.lezioniDaFare());
            assertEquals(prima.lezioniNonEffettuate() + 1, dopo.lezioniNonEffettuate());
            assertThrows(IllegalStateException.class, () -> lezioneService.completa(lezione.getId(), "insegnante1"));
        } finally {
            lezioneService.ripristina(lezione.getId(), "segreteria");
        }
        Lezione ripristinata = lezioneService.findById(lezione.getId());
        assertTrue(ripristinata.isDaFare());
        assertNull(ripristinata.getMotivoNonEffettuata());
        assertEquals(7, presenzaService.findByLezione(lezione.getId()).size());
    }

    @Test
    void recupero_prendeIlNumeroEHaLePresenze_eSiEliminaPrimaDiRipristinare() {
        Lezione saltata = lezioniDi("Corso di Canto").get(4);
        Corso canto = saltata.getCorso();
        lezioneService.segnaNonEffettuata(saltata.getId(), null, "insegnante1");
        Lezione recupero = lezioneService.aggiungi(canto.getId(), LocalDate.of(2025, 6, 10), null, saltata.getId(), "segreteria");
        try {
            assertTrue(recupero.isAggiunta());
            assertEquals(saltata.getNumeroLezione(), recupero.getNumeroLezione());
            assertEquals(canto.getOrarioInizio(), recupero.getOrarioInizio());
            assertEquals(7, presenzaService.findByLezione(recupero.getId()).size());
            // Un solo recupero; il ripristino richiede di eliminarlo prima
            assertThrows(IllegalStateException.class,
                () -> lezioneService.aggiungi(canto.getId(), LocalDate.of(2025, 6, 11), null, saltata.getId(), "insegnante1"));
            assertThrows(IllegalStateException.class, () -> lezioneService.ripristina(saltata.getId(), "insegnante1"));
            // La segreteria non elimina
            assertThrows(IllegalStateException.class, () -> lezioneService.eliminaAggiunta(recupero.getId(), "segreteria"));
        } finally {
            lezioneService.eliminaAggiunta(recupero.getId(), "insegnante1");
            lezioneService.ripristina(saltata.getId(), "insegnante1");
        }
        assertNull(lezioneService.findById(recupero.getId()));
    }

    @Test
    void lezioneLibera_numeroSuccessivoEOrarioScelto_eLeProgrammateNonSiEliminano() {
        Corso canto = lezioniDi("Corso di Canto").getFirst().getCorso();
        int massimo = lezioniDi("Corso di Canto").stream().mapToInt(Lezione::getNumeroLezione).max().orElseThrow();
        Lezione extra = lezioneService.aggiungi(canto.getId(), LocalDate.of(2025, 6, 12), LocalTime.of(18, 0), null, "admin");
        try {
            assertEquals(massimo + 1, extra.getNumeroLezione());
            assertEquals(LocalTime.of(18, 40), extra.getOrarioFine());
            Lezione programmata = lezioniDi("Corso di Canto").getFirst();
            assertThrows(IllegalStateException.class, () -> lezioneService.eliminaAggiunta(programmata.getId(), "admin"));
        } finally {
            lezioneService.eliminaAggiunta(extra.getId(), "admin");
        }
    }

    @Test
    void generaLezioni_conservaNonEffettuateEAggiunteSenzaDoppioni() {
        Corso chitarra = lezioniDi("Corso di Chitarra").getFirst().getCorso();
        List<Lezione> lezioni = lezioniDi("Corso di Chitarra");
        Lezione completata = lezioni.get(0);
        Lezione saltata = lezioni.get(1);
        lezioneService.completa(completata.getId(), "insegnante2");
        lezioneService.segnaNonEffettuata(saltata.getId(), "festività", "insegnante2");
        Lezione extra = lezioneService.aggiungi(chitarra.getId(), LocalDate.of(2025, 6, 14), null, null, "insegnante2");
        try {
            corsoService.generaLezioni(chitarra);

            List<Lezione> dopo = lezioniDi("Corso di Chitarra");
            assertEquals(31, dopo.size());
            assertTrue(dopo.stream().anyMatch(l -> l.getId().equals(completata.getId()) && l.isCompletata()));
            assertTrue(dopo.stream().anyMatch(l -> l.getId().equals(saltata.getId()) && l.isNonEffettuata()));
            assertTrue(dopo.stream().anyMatch(l -> l.getId().equals(extra.getId())));
            Set<Integer> numeriProgrammati = dopo.stream().filter(l -> !l.isAggiunta())
                .map(Lezione::getNumeroLezione).collect(Collectors.toSet());
            assertEquals(30, numeriProgrammati.size());
        } finally {
            lezioneService.eliminaAggiunta(extra.getId(), "insegnante2");
            lezioneService.ripristina(saltata.getId(), "insegnante2");
            Lezione daRiaprire = lezioneService.findById(completata.getId());
            daRiaprire.setCompletata(false);
            lezioneService.save(daRiaprire);
        }
    }

    @Test
    void sposta_tienePartecipantiENumero_eGeneraLezioniLaConserva() {
        Corso chitarra = lezioniDi("Corso di Chitarra").getFirst().getCorso();
        Lezione lezione = lezioniDi("Corso di Chitarra").get(2);
        LocalDate originale = lezione.getData();
        LocalDate nuova = originale.plusDays(1);
        int presenze = presenzaService.findByLezione(lezione.getId()).size();
        Lezione successiva = lezioniDi("Corso di Chitarra").get(3);

        assertThrows(IllegalStateException.class, () -> lezioneService.sposta(lezione.getId(), nuova, null, "insegnante1"));
        assertThrows(IllegalStateException.class, () -> lezioneService.sposta(lezione.getId(), nuova, null, "genitore1"));
        assertThrows(IllegalArgumentException.class, () -> lezioneService.sposta(lezione.getId(), null, null, "admin"));
        // Il corso ha già una lezione in quel giorno
        assertThrows(IllegalStateException.class,
            () -> lezioneService.sposta(lezione.getId(), successiva.getData(), null, "segreteria"));

        // Nemmeno l'insegnante del corso
        assertThrows(IllegalStateException.class, () -> lezioneService.sposta(lezione.getId(), nuova, null, "insegnante2"));
        assertFalse(lezioneService.puoSpostare("insegnante2"));
        assertTrue(lezioneService.puoSpostare("segreteria"));

        lezioneService.sposta(lezione.getId(), nuova, LocalTime.of(16, 30), "segreteria");
        try {
            Lezione spostata = lezioneService.findById(lezione.getId());
            assertEquals(nuova, spostata.getData());
            assertEquals(originale, spostata.getDataOriginale());
            assertEquals(LocalTime.of(17, 10), spostata.getOrarioFine());
            assertEquals(lezione.getNumeroLezione(), spostata.getNumeroLezione());
            assertEquals(presenze, presenzaService.findByLezione(lezione.getId()).size());

            // Rigenerando resta spostata e non si ricrea una lezione alla data originale
            corsoService.generaLezioni(chitarra);
            List<Lezione> dopo = lezioniDi("Corso di Chitarra");
            assertEquals(30, dopo.size());
            assertTrue(dopo.stream().anyMatch(l -> l.getId().equals(lezione.getId()) && l.getData().equals(nuova)));
            assertTrue(dopo.stream().noneMatch(l -> l.getData().equals(originale)));

            // Spostata di nuovo conserva la data del calendario
            lezioneService.sposta(lezione.getId(), nuova.plusDays(1), LocalTime.of(16, 30), "segreteria");
            assertEquals(originale, lezioneService.findById(lezione.getId()).getDataOriginale());
        } finally {
            lezioneService.sposta(lezione.getId(), originale, LocalTime.of(18, 0), "admin");
        }
        Lezione riportata = lezioneService.findById(lezione.getId());
        assertFalse(riportata.isSpostata());
        assertEquals(LocalTime.of(18, 40), riportata.getOrarioFine());

        // Solo le lezioni da fare
        lezioneService.completa(lezione.getId(), "insegnante2");
        try {
            assertThrows(IllegalStateException.class, () -> lezioneService.sposta(lezione.getId(), nuova, null, "admin"));
        } finally {
            riportata.setCompletata(false);
            lezioneService.save(riportata);
        }
    }

    @Test
    void note_staffEPubbliche_ancheSuLezioniCompletate() {
        Lezione lezione = lezioniDi("Corso di Canto").get(6);
        assertThrows(IllegalStateException.class,
            () -> lezioneService.impostaNote(lezione.getId(), "x", "y", "insegnante2"));
        assertThrows(IllegalStateException.class,
            () -> lezioneService.impostaNote(lezione.getId(), "x", "y", "allievo_canto1"));
        lezioneService.completa(lezione.getId(), "insegnante1");
        try {
            lezioneService.impostaNote(lezione.getId(), "  ripassare la scala ", "Portare lo spartito", "insegnante1");
            Lezione salvata = lezioneService.findById(lezione.getId());
            assertEquals("ripassare la scala", salvata.getNote());
            assertEquals("Portare lo spartito", salvata.getNotePubbliche());
            assertThrows(IllegalArgumentException.class,
                () -> lezioneService.impostaNote(lezione.getId(), "a".repeat(256), null, "admin"));
            lezioneService.impostaNote(lezione.getId(), " ", null, "segreteria");
            salvata = lezioneService.findById(lezione.getId());
            assertNull(salvata.getNote());
            assertNull(salvata.getNotePubbliche());
        } finally {
            Lezione daRiaprire = lezioneService.findById(lezione.getId());
            daRiaprire.setCompletata(false);
            daRiaprire.setNote(null);
            daRiaprire.setNotePubbliche(null);
            lezioneService.save(daRiaprire);
        }
    }

    private List<Lezione> lezioniDi(String nomeCorso) {
        Corso corso = corsoService.findAll().stream().filter(c -> c.getNome().equals(nomeCorso)).findFirst().orElseThrow();
        return lezioneService.findByCorso(corso.getId());
    }

    @Test
    void secondoInsegnante_vedeEGestisceLeLezioniDelCorso() {
        Corso canto = corsoService.findAll().stream().filter(c -> c.getNome().equals("Corso di Canto")).findFirst().orElseThrow();
        var marco = insegnanteService.findByUsername("insegnante2").orElseThrow();
        assertEquals(1, dashboardService.corsiInsegnante("insegnante2"));
        canto.setInsegnantiFacoltativi(java.util.List.of(marco));
        corsoService.save(canto);
        Lezione lezione = lezioneService.findByCorso(canto.getId()).getFirst();
        try {
            assertEquals(2, dashboardService.corsiInsegnante("insegnante2"));
            assertTrue(lezioneService.findByInsegnante(marco.getId()).stream()
                .anyMatch(l -> l.getCorso().getId().equals(canto.getId())));
            assertEquals(2, corsoService.findByInsegnante(marco.getId()).size());

            lezioneService.completa(lezione.getId(), "insegnante2");
            assertTrue(lezioneService.findById(lezione.getId()).isCompletata());
        } finally {
            Lezione ripristino = lezioneService.findById(lezione.getId());
            ripristino.setCompletata(false);
            lezioneService.save(ripristino);
            canto.setInsegnantiFacoltativi(java.util.List.of());
            corsoService.save(canto);
        }
        assertEquals(1, dashboardService.corsiInsegnante("insegnante2"));
        assertThrows(IllegalStateException.class, () -> lezioneService.completa(lezione.getId(), "insegnante2"));
    }

    @Test
    void insegnantiPresenti_soloInsegnantiDelCorsoSegreteriaEAdmin() {
        Corso canto = corsoService.findAll().stream().filter(c -> c.getNome().equals("Corso di Canto")).findFirst().orElseThrow();
        var maria = canto.getInsegnante();
        var marco = insegnanteService.findByUsername("insegnante2").orElseThrow();
        Lezione lezione = lezioneService.findByCorso(canto.getId()).getFirst();
        // Corso con un solo insegnante: Marco non è del corso
        assertThrows(IllegalArgumentException.class,
            () -> lezioneService.impostaInsegnantiPresenti(lezione.getId(), Set.of(marco.getId()), "admin"));
        canto.setInsegnantiFacoltativi(java.util.List.of(marco));
        corsoService.save(canto);
        try {
            assertThrows(IllegalStateException.class,
                () -> lezioneService.impostaInsegnantiPresenti(lezione.getId(), Set.of(maria.getId()), "genitore1"));
            assertThrows(IllegalStateException.class,
                () -> lezioneService.impostaInsegnantiPresenti(lezione.getId(), Set.of(maria.getId()), "allievo_canto1"));
            assertThrows(IllegalArgumentException.class,
                () -> lezioneService.impostaInsegnantiPresenti(lezione.getId(), Set.of(), "admin"));

            lezioneService.impostaInsegnantiPresenti(lezione.getId(), Set.of(marco.getId()), "segreteria");
            assertEquals(Set.of(marco), lezioneService.findById(lezione.getId()).getInsegnantiPresenti());
            lezioneService.impostaInsegnantiPresenti(lezione.getId(), Set.of(maria.getId(), marco.getId()), "insegnante1");
            assertEquals(Set.of(maria, marco), lezioneService.findById(lezione.getId()).getInsegnantiPresenti());
        } finally {
            canto.setInsegnantiFacoltativi(java.util.List.of());
            corsoService.save(canto);
        }
        assertEquals(Set.of(maria), lezioneService.findById(lezione.getId()).getInsegnantiPresenti());
    }

    @Test
    void selezioneMultipla_completaENonEffettuate_aggiunteSaltate_tutteONessuna() {
        Corso canto = corsoService.findAll().stream().filter(c -> c.getNome().equals("Corso di Canto")).findFirst().orElseThrow();
        List<Lezione> lezioni = lezioniDi("Corso di Canto");
        Lezione prima = lezioni.get(5);
        Lezione seconda = lezioni.get(6);
        Lezione terza = lezioni.get(7);
        Lezione extra = lezioneService.aggiungi(canto.getId(), LocalDate.of(2025, 6, 20), null, null, "admin");
        try {
            // Non effettuate: stesso motivo, l'aggiunta è saltata
            assertEquals(2, lezioneService.segnaNonEffettuate(List.of(prima.getId(), seconda.getId(), extra.getId()),
                "sede chiusa", "segreteria"));
            assertEquals("sede chiusa", lezioneService.findById(prima.getId()).getMotivoNonEffettuata());
            assertTrue(lezioneService.findById(seconda.getId()).isNonEffettuata());
            assertTrue(lezioneService.findById(extra.getId()).isDaFare());

            // Una lezione non effettuata nella selezione blocca tutte
            assertThrows(IllegalStateException.class,
                () -> lezioneService.completaTutte(List.of(terza.getId(), prima.getId()), "segreteria"));
            assertTrue(lezioneService.findById(terza.getId()).isDaFare());

            assertEquals(2, lezioneService.completaTutte(List.of(terza.getId(), extra.getId()), "segreteria"));
            assertTrue(lezioneService.findById(terza.getId()).isCompletata());
            assertTrue(lezioneService.findById(extra.getId()).isCompletata());

            // Stessi permessi della singola lezione
            assertThrows(IllegalStateException.class,
                () -> lezioneService.completaTutte(List.of(lezioni.get(8).getId()), "insegnante2"));
        } finally {
            lezioneService.ripristina(prima.getId(), "admin");
            lezioneService.ripristina(seconda.getId(), "admin");
            for (Long id : List.of(terza.getId(), extra.getId())) {
                Lezione l = lezioneRepository.findById(id).orElseThrow();
                l.setCompletata(false);
                lezioneRepository.save(l);
            }
            lezioneService.eliminaAggiunta(extra.getId(), "admin");
        }
    }

    @Test
    void prova_aggiuntaETolta_contaNelCostoEnonTraGliIscritti() {
        Lezione lezione = lezioniDi("Corso di Canto").get(9);
        Long insegnanteId = insegnanteService.findByUsername("insegnante1").orElseThrow().getId();
        java.time.YearMonth mese = java.time.YearMonth.from(lezione.getData());
        long minutiPrima = bilancioService.lezioniDelMese(insegnanteId, mese).minuti();
        int presenzePrima = presenzaService.findByLezione(lezione.getId()).size();

        // Permessi del registro: l'insegnante di un altro corso no
        assertThrows(IllegalStateException.class,
            () -> lezioneService.aggiungiProva(lezione.getId(), "Marco", "Bianchi", "insegnante2"));
        assertThrows(IllegalArgumentException.class,
            () -> lezioneService.aggiungiProva(lezione.getId(), " ", "Bianchi", "insegnante1"));
        var prova = lezioneService.aggiungiProva(lezione.getId(), " Marco ", "Bianchi", "insegnante1");
        var seconda = lezioneService.aggiungiProva(lezione.getId(), "Sara", "Verdi", "segreteria");
        try {
            assertEquals(List.of("Marco Bianchi", "Sara Verdi"),
                lezioneService.prove(lezione.getId()).stream().map(p -> p.getNomeCompleto()).toList());
            assertEquals(2L, lezioneService.provePerLezione().get(lezione.getId()));
            assertEquals(presenzePrima, presenzaService.findByLezione(lezione.getId()).size());
            // Conta come un allievo presente: 2 × 40 minuti in più
            assertEquals(minutiPrima + 2 * 40, bilancioService.lezioniDelMese(insegnanteId, mese).minuti());

            // Aggiorna lezioni non tocca le prove delle lezioni che restano
            corsoService.aggiornaLezioni(lezione.getCorso().getId());
            assertEquals(2, lezioneService.prove(lezione.getId()).size());

            assertThrows(IllegalStateException.class, () -> lezioneService.eliminaProva(prova.getId(), "insegnante2"));
            lezioneService.eliminaProva(prova.getId(), "insegnante1");
            assertEquals(List.of("Sara Verdi"),
                lezioneService.prove(lezione.getId()).stream().map(p -> p.getNomeCompleto()).toList());

            // Non sulle lezioni non effettuate
            lezioneService.segnaNonEffettuata(lezione.getId(), null, "admin");
            try {
                assertThrows(IllegalStateException.class,
                    () -> lezioneService.aggiungiProva(lezione.getId(), "Luca", "Neri", "admin"));
            } finally {
                lezioneService.ripristina(lezione.getId(), "admin");
            }
        } finally {
            lezioneService.prove(lezione.getId()).forEach(p -> lezioneService.eliminaProva(p.getId(), "admin"));
        }
        assertEquals(minutiPrima, bilancioService.lezioniDelMese(insegnanteId, mese).minuti());
    }

    @Test
    void prova_siCancellaConLaLezioneAggiunta() {
        Corso canto = corsoService.findAll().stream().filter(c -> c.getNome().equals("Corso di Canto")).findFirst().orElseThrow();
        Lezione extra = lezioneService.aggiungi(canto.getId(), LocalDate.of(2025, 6, 21), null, null, "admin");
        lezioneService.aggiungiProva(extra.getId(), "Marco", "Bianchi", "admin");
        lezioneService.eliminaAggiunta(extra.getId(), "admin");
        assertNull(lezioneService.provePerLezione().get(extra.getId()));
    }
}
