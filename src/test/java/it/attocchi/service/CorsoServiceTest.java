package it.attocchi.service;

import it.attocchi.entity.Allievo;
import it.attocchi.entity.Corso;
import it.attocchi.entity.GruppoCorso;
import it.attocchi.entity.Insegnante;
import it.attocchi.entity.Iscrizione;
import it.attocchi.entity.Lezione;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.DayOfWeek;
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

/**
 * Verifica la generazione delle lezioni sui dati di test creati da DataInitializer (profilo dev).
 */
@SpringBootTest
class CorsoServiceTest {

    @Autowired
    private InsegnanteService insegnanteService;

    @Autowired
    private FestivitaService festivitaService;

    @Autowired
    private CorsoService corsoService;

    @Autowired
    private LezioneService lezioneService;

    @Autowired
    private PresenzaService presenzaService;

    @Autowired
    private AllievoService allievoService;

    @Autowired
    private PagamentoService pagamentoService;

    @Test
    void aggiornaLezioni_festivitaNuovaToglieLaLezioneESlittaLaFine() {
        Corso canto = corsoService.findAll().stream().filter(c -> c.getNome().equals("Corso di Canto")).findFirst().orElseThrow();
        List<Lezione> prima = lezioneService.findByCorso(canto.getId());
        Lezione quinta = prima.get(4);
        Lezione terza = prima.get(2);
        LocalDate ultima = prima.getLast().getData();
        lezioneService.impostaNote(terza.getId(), "Portare il leggio", null, "admin");

        // Nessun cambiamento finché il calendario è lo stesso
        assertFalse(corsoService.anteprimaAggiornamento(canto.getId()).cambia());

        it.attocchi.entity.Festivita ponte = new it.attocchi.entity.Festivita();
        ponte.setNome("Ponte di prova");
        ponte.setTipo(it.attocchi.entity.Festivita.Tipo.DATE);
        ponte.setDataInizio(quinta.getData());
        festivitaService.salva(ponte);
        try {
            CorsoService.AggiornamentoLezioni anteprima = corsoService.anteprimaAggiornamento(canto.getId());
            assertEquals(List.of(quinta.getData()), anteprima.tolte());
            assertEquals(List.of(ultima.plusWeeks(1)), anteprima.aggiunte());

            corsoService.aggiornaLezioni(canto.getId());
            List<Lezione> dopo = lezioneService.findByCorso(canto.getId());
            assertEquals(30, dopo.size());
            assertTrue(dopo.stream().noneMatch(l -> l.getData().equals(quinta.getData())));
            // La lezione rimasta conserva la sua nota e le sue presenze; i numeri restano 1..30
            assertEquals("Portare il leggio", lezioneService.findById(terza.getId()).getNote());
            assertEquals(7, presenzaService.findByLezione(terza.getId()).size());
            assertEquals(java.util.stream.IntStream.rangeClosed(1, 30).boxed().toList(),
                dopo.stream().map(Lezione::getNumeroLezione).sorted().toList());
        } finally {
            festivitaService.elimina(ponte.getId(), "admin");
            corsoService.aggiornaLezioni(canto.getId());
            lezioneService.impostaNote(terza.getId(), null, null, "admin");
        }
        assertEquals(prima.stream().map(Lezione::getData).toList(),
            lezioneService.findByCorso(canto.getId()).stream().map(Lezione::getData).toList());
    }

    @Test
    void duplica_impostazioniPerLAnnoSuccessivoSenzaPersone() {
        Corso canto = corsoService.findAll().stream().filter(c -> c.getNome().equals("Corso di Canto")).findFirst().orElseThrow();
        Corso copia = corsoService.duplica(canto.getId());
        try {
            assertEquals("Corso di Canto", copia.getNome());
            assertEquals("2025/2026", copia.getAnnoScolastico());
            assertEquals(canto.getDataInizio().getDayOfWeek(), copia.getDataInizio().getDayOfWeek());
            assertEquals(canto.getDataInizio().plusWeeks(52), copia.getDataInizio());
            assertEquals(canto.getNumeroLezioni(), copia.getNumeroLezioni());
            assertEquals(canto.getGiorniSettimana(), copia.getGiorniSettimana());
            assertEquals(canto.getInsegnante(), copia.getInsegnante());
            assertEquals("Aula 1", copia.getLuogo().getNome());
            assertTrue(copia.isAttivo());
            assertFalse(copia.isPubblicato());
            assertTrue(corsoService.findPartecipanti(copia.getId()).isEmpty());
            assertTrue(lezioneService.findByCorso(copia.getId()).isEmpty());
        } finally {
            corsoService.delete(corsoService.findById(copia.getId()), "admin");
        }
    }

    @Test
    void scadenzePagamento_inCoppiaEDuplicateDiUnAnno() {
        Corso canto = corsoService.findAll().stream().filter(c -> c.getNome().equals("Corso di Canto")).findFirst().orElseThrow();
        canto.setScadenzaPrimaRata(LocalDate.of(2024, 12, 15));
        assertThrows(IllegalArgumentException.class, () -> corsoService.save(canto));
        canto.setScadenzaSecondaRata(LocalDate.of(2024, 12, 1));
        assertThrows(IllegalArgumentException.class, () -> corsoService.save(canto));
        canto.setScadenzaSecondaRata(LocalDate.of(2025, 2, 28));
        corsoService.save(canto);
        Corso copia = corsoService.duplica(canto.getId());
        try {
            assertEquals(LocalDate.of(2025, 12, 15), copia.getScadenzaPrimaRata());
            assertEquals(LocalDate.of(2026, 2, 28), copia.getScadenzaSecondaRata());
        } finally {
            corsoService.delete(corsoService.findById(copia.getId()), "admin");
            Corso ripristino = corsoService.findById(canto.getId());
            ripristino.setScadenzaPrimaRata(null);
            ripristino.setScadenzaSecondaRata(null);
            corsoService.save(ripristino);
        }
    }

    @Test
    void dataFine_lezioniFinoAllaFineOAlPrimoLimite() {
        Corso pulizia = new Corso();
        pulizia.setNome("Pulizia");
        pulizia.setDataInizio(LocalDate.of(2025, 9, 2));
        pulizia.setAnnoScolastico("2025/2026");
        pulizia.setDurataLezioneMinuti(120);
        pulizia.setGiorniSettimana(new java.util.HashSet<>(Set.of(DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)));
        pulizia.setInsegnante(insegnanteService.findByUsername("insegnante1").orElseThrow());
        // Serve il numero di lezioni o la data di fine, non prima dell'inizio
        assertThrows(IllegalArgumentException.class, () -> corsoService.save(pulizia));
        pulizia.setDataFine(LocalDate.of(2025, 9, 1));
        assertThrows(IllegalArgumentException.class, () -> corsoService.save(pulizia));

        pulizia.setDataFine(LocalDate.of(2025, 9, 14));
        Corso salvato = corsoService.save(pulizia);
        try {
            assertEquals(6, salvato.getLezioniPreviste());
            corsoService.generaLezioni(salvato);
            assertEquals(List.of(2, 3, 5, 9, 10, 12), lezioneService.findByCorso(salvato.getId()).stream()
                .map(l -> l.getData().getDayOfMonth()).toList());

            // Con entrambi vale il primo limite raggiunto
            Corso conNumero = corsoService.findById(salvato.getId());
            conNumero.setNumeroLezioni(4);
            corsoService.save(conNumero);
            corsoService.generaLezioni(conNumero);
            assertEquals(4, lezioneService.findByCorso(salvato.getId()).size());
        } finally {
            corsoService.delete(corsoService.findById(salvato.getId()), "admin");
        }
    }

    @Test
    void save_prezzoConPreiscrizioneTraZeroECostoTotale() {
        Corso canto = corso("Corso di Canto");
        canto.setPrezzoPreiscrizione(new java.math.BigDecimal("600.01"));
        assertThrows(IllegalArgumentException.class, () -> corsoService.save(canto));
        canto.setPrezzoPreiscrizione(new java.math.BigDecimal("-1"));
        assertThrows(IllegalArgumentException.class, () -> corsoService.save(canto));
    }

    @Test
    void generaLezioni_rispettaNumeroLezioniEGiorniSettimana() {
        Corso chitarra = corso("Corso di Chitarra");

        // Rigenera partendo da un'istanza detached, come avviene dalla UI
        corsoService.generaLezioni(chitarra);

        List<Lezione> lezioni = lezioneService.findByCorso(chitarra.getId());
        assertEquals(30, lezioni.size());
        Set<DayOfWeek> giorni = lezioni.stream().map(l -> l.getData().getDayOfWeek()).collect(Collectors.toSet());
        assertEquals(Set.of(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY), giorni);
        assertEquals(1, lezioni.getFirst().getNumeroLezione());
        assertEquals(chitarra.getOrarioInizio().plusMinutes(40), lezioni.getFirst().getOrarioFine());
    }

    @Test
    void generaLezioni_creaUnaPresenzaPerAllievo() {
        Corso canto = corso("Corso di Canto");

        corsoService.generaLezioni(canto);

        List<Lezione> lezioni = lezioneService.findByCorso(canto.getId());
        assertTrue(lezioni.stream().allMatch(l -> l.getData().getDayOfWeek() == DayOfWeek.THURSDAY));
        lezioni.forEach(l -> assertEquals(7, presenzaService.findByLezione(l.getId()).size()));
    }

    @Test
    void generaLezioni_saltaLeFestivitaSenzaPerdereLezioni() {
        // Canto: il giovedì dal 3/10/2024; Santo Stefano (26/12/2024) e Festa del Lavoro (1/5/2025) sono giovedì
        Corso canto = corso("Corso di Canto");

        corsoService.generaLezioni(canto);

        List<LocalDate> date = lezioneService.findByCorso(canto.getId()).stream().map(Lezione::getData).toList();
        assertEquals(30, date.size());
        assertFalse(date.contains(LocalDate.of(2024, 12, 26)));
        assertTrue(date.containsAll(List.of(LocalDate.of(2024, 12, 19), LocalDate.of(2025, 1, 2))));
        CalendarioFestivita festivita = festivitaService.calendario();
        assertTrue(date.stream().noneMatch(festivita::festivo));
    }

    @Test
    void generaLezioni_ogniDueSettimane_festivitaSpostaAllaSettimanaDopo() {
        // Canto: il giovedì dal 3/10/2024 a settimane alterne; Santo Stefano (26/12/2024) slitta al 2/1/2025
        Corso canto = corso("Corso di Canto");
        canto.setCadenzaSettimane(3);
        assertThrows(IllegalArgumentException.class, () -> corsoService.save(canto));
        canto.setCadenzaSettimane(2);
        corsoService.save(canto);
        try {
            corsoService.generaLezioni(canto);

            List<LocalDate> date = lezioneService.findByCorso(canto.getId()).stream().map(Lezione::getData).toList();
            assertEquals(30, date.size());
            assertEquals(LocalDate.of(2024, 10, 3), date.getFirst());
            assertTrue(date.containsAll(List.of(LocalDate.of(2024, 12, 12), LocalDate.of(2025, 1, 2),
                LocalDate.of(2025, 1, 16))));
            assertFalse(date.contains(LocalDate.of(2024, 12, 26)));
            for (int i = 1; i < date.size(); i++) {
                long giorni = date.get(i - 1).until(date.get(i), java.time.temporal.ChronoUnit.DAYS);
                assertEquals(date.get(i).equals(LocalDate.of(2025, 1, 2)) ? 21 : 14, giorni, "dopo " + date.get(i - 1));
            }
        } finally {
            Corso ripristino = corso("Corso di Canto");
            ripristino.setCadenzaSettimane(1);
            corsoService.save(ripristino);
            corsoService.generaLezioni(ripristino);
        }
        assertEquals(1, corso("Corso di Canto").getCadenzaSettimane());
    }

    @Test
    void secondoInsegnante_aggiornaSoloLeLezioniDaFare() {
        Corso canto = corso("Corso di Canto");
        corsoService.generaLezioni(canto);
        Insegnante maria = canto.getInsegnante();
        Insegnante marco = insegnanteService.findByUsername("insegnante2").orElseThrow();
        Lezione prima = lezioneService.findByCorso(canto.getId()).getFirst();
        assertEquals(Set.of(maria), prima.getInsegnantiPresenti());
        prima.setCompletata(true);
        lezioneService.save(prima);

        canto.setInsegnantiFacoltativi(java.util.List.of(maria));
        assertThrows(IllegalArgumentException.class, () -> corsoService.save(canto));
        // Al massimo 3 oltre al titolare, tutti diversi
        canto.setInsegnantiFacoltativi(java.util.List.of(marco, marco));
        assertThrows(IllegalArgumentException.class, () -> corsoService.save(canto));
        canto.setInsegnantiFacoltativi(java.util.List.of(marco, marco, marco, marco));
        assertEquals("Al massimo 3 insegnanti oltre al titolare",
            assertThrows(IllegalArgumentException.class, () -> corsoService.save(canto)).getMessage());
        canto.setInsegnantiFacoltativi(java.util.List.of(marco));
        corsoService.save(canto);
        try {
            List<Lezione> lezioni = lezioneService.findByCorso(canto.getId());
            assertEquals(Set.of(maria), lezioni.getFirst().getInsegnantiPresenti());
            assertTrue(lezioni.stream().skip(1).allMatch(l -> l.getInsegnantiPresenti().equals(Set.of(maria, marco))));
            assertEquals("Maria Verdi, Marco Rossi", corso("Corso di Canto").getNomiInsegnanti());
        } finally {
            Corso ripristino = corso("Corso di Canto");
            ripristino.setInsegnantiFacoltativi(java.util.List.of());
            corsoService.save(ripristino);
            Lezione completata = lezioneService.findById(prima.getId());
            completata.setCompletata(false);
            lezioneService.save(completata);
        }
        assertTrue(lezioneService.findByCorso(canto.getId()).stream()
            .allMatch(l -> l.getInsegnantiPresenti().equals(Set.of(maria))));
    }

    @Test
    void avvio_completaLeLezioniSenzaInsegnanti() {
        Corso chitarra = corso("Corso di Chitarra");
        Lezione lezione = lezioneService.findByCorso(chitarra.getId()).getFirst();
        lezione.getInsegnantiPresenti().clear();
        lezioneService.save(lezione);

        assertEquals(1, lezioneService.completaInsegnantiPresenti());
        assertEquals(Set.of(chitarra.getInsegnante()), lezioneService.findById(lezione.getId()).getInsegnantiPresenti());
        assertEquals(0, lezioneService.completaInsegnantiPresenti());
    }

    @Test
    void gruppoDelPartecipante_presenzeSoloNelSuoGiorno() {
        // Chitarra: martedì e sabato, 6 iscritti senza orario
        Corso chitarra = corso("Corso di Chitarra");
        corsoService.generaLezioni(chitarra);
        Allievo allievo = allievoService.findByUsername("allievo_chitarra1").orElseThrow();
        GruppoCorso gruppo = corsoService.salvaGruppo(chitarra.getId(),
            new GruppoCorso(null, "  ", DayOfWeek.TUESDAY, LocalTime.of(17, 0)));
        Long nuovaSabato = null;
        Long nuovaLunedi = null;
        try {
            assertNull(gruppo.getNome());
            assertEquals(List.of(gruppo), corsoService.gruppi(chitarra.getId()));
            corsoService.assegnaGruppo(chitarra.getId(), allievo.getId(), gruppo.getId());
            assertEquals(Set.of(DayOfWeek.TUESDAY), giorniConPresenza(chitarra, allievo));
            assertEquals(gruppo, iscrizione(chitarra, allievo).getGruppo());
            // Senza orario prende quello del gruppo
            assertEquals(LocalTime.of(17, 0), iscrizione(chitarra, allievo).getOrarioLezione());

            // Solo giorni del corso, orario obbligatorio; un giorno usato da un gruppo non si toglie dal corso
            assertThrows(IllegalArgumentException.class, () -> corsoService.salvaGruppo(chitarra.getId(),
                new GruppoCorso(null, null, DayOfWeek.MONDAY, LocalTime.of(17, 0))));
            assertThrows(IllegalArgumentException.class, () -> corsoService.salvaGruppo(chitarra.getId(),
                new GruppoCorso(null, null, DayOfWeek.SATURDAY, null)));
            Corso senzaMartedi = corsoService.findById(chitarra.getId());
            senzaMartedi.getGiorniSettimana().remove(DayOfWeek.TUESDAY);
            assertThrows(IllegalArgumentException.class, () -> corsoService.save(senzaMartedi));

            // Lezione aggiunta di sabato: non è sua; di lunedì (non è un giorno del corso): di tutti
            nuovaSabato = lezioneService.aggiungi(chitarra.getId(), LocalDate.of(2025, 8, 2), null, null, "admin").getId();
            nuovaLunedi = lezioneService.aggiungi(chitarra.getId(), LocalDate.of(2025, 8, 4), null, null, "admin").getId();
            assertEquals(5, presenzaService.findByLezione(nuovaSabato).size());
            assertEquals(6, presenzaService.findByLezione(nuovaLunedi).size());

            // Il gruppo passa al sabato: le presenze da fare lo seguono
            gruppo.setGiorno(DayOfWeek.SATURDAY);
            gruppo = corsoService.salvaGruppo(chitarra.getId(), gruppo);
            assertEquals(Set.of(DayOfWeek.SATURDAY, DayOfWeek.MONDAY), giorniConPresenza(chitarra, allievo));

            // Gruppo eliminato: di nuovo tutti i giorni
            corsoService.eliminaGruppo(gruppo.getId(), "admin");
            assertNull(iscrizione(chitarra, allievo).getGruppo());
            assertTrue(corsoService.gruppi(chitarra.getId()).isEmpty());
            assertEquals(Set.of(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY, DayOfWeek.MONDAY), giorniConPresenza(chitarra, allievo));
        } finally {
            corsoService.assegnaGruppo(chitarra.getId(), allievo.getId(), null);
            corsoService.impostaOrario(chitarra.getId(), allievo.getId(), null);
            corsoService.gruppi(chitarra.getId()).forEach(g -> corsoService.eliminaGruppo(g.getId(), "admin"));
            if (nuovaSabato != null) {
                lezioneService.eliminaAggiunta(nuovaSabato, "admin");
            }
            if (nuovaLunedi != null) {
                lezioneService.eliminaAggiunta(nuovaLunedi, "admin");
            }
        }
    }

    @Test
    void partecipanti_perGruppoOrarioEOrdineDiInserimento() {
        Corso chitarra = corso("Corso di Chitarra");
        java.util.function.IntFunction<Allievo> allievo = n -> allievoService.findByUsername("allievo_chitarra" + n).orElseThrow();
        // Iscritto per ultimo: dopo gli altri senza gruppo né orario, anche se il nome viene prima in ordine alfabetico
        Allievo nuovo = allievoService.creaRapido("Aaron", "Abate", null, null);
        corsoService.iscrivi(chitarra.getId(), nuovo.getId());
        try {
            GruppoCorso sabato = corsoService.salvaGruppo(chitarra.getId(),
                new GruppoCorso(null, "Piccoli", DayOfWeek.SATURDAY, LocalTime.of(10, 0)));
            GruppoCorso martedi = corsoService.salvaGruppo(chitarra.getId(),
                new GruppoCorso(null, null, DayOfWeek.TUESDAY, LocalTime.of(17, 0)));
            corsoService.assegnaGruppo(chitarra.getId(), allievo.apply(5).getId(), sabato.getId());
            corsoService.assegnaGruppo(chitarra.getId(), allievo.apply(3).getId(), sabato.getId());
            corsoService.impostaOrario(chitarra.getId(), allievo.apply(3).getId(), LocalTime.of(9, 30));
            corsoService.assegnaGruppo(chitarra.getId(), allievo.apply(2).getId(), martedi.getId());
            corsoService.impostaOrario(chitarra.getId(), allievo.apply(6).getId(), LocalTime.of(16, 0));

            List<String> ordine = corsoService.findPartecipanti(chitarra.getId()).stream()
                .map(i -> i.getAllievo().getNomeCompleto()).toList();
            assertEquals(List.of(
                "Allievo Chitarra2",                      // gruppo del martedì
                "Allievo Chitarra3", "Allievo Chitarra5", // gruppo del sabato: 9:30, poi 10:00
                "Allievo Chitarra6",                      // senza gruppo, con orario
                "Allievo Chitarra1", "Allievo Chitarra4", "Aaron Abate"), ordine);

            // Stesso ordine nel Riepilogo Iscritti e nelle presenze di una lezione del martedì (gruppo del sabato escluso)
            assertEquals(ordine, pagamentoService.iscrittiPerCorso().stream()
                .filter(c -> c.corso().getId().equals(chitarra.getId())).findFirst().orElseThrow()
                .iscritti().stream().map(r -> r.allievo().getNomeCompleto()).toList());
            Lezione martediDaFare = lezioneService.findByCorso(chitarra.getId()).stream()
                .filter(l -> l.isDaFare() && l.getData().getDayOfWeek() == DayOfWeek.TUESDAY).findFirst().orElseThrow();
            assertEquals(List.of("Allievo Chitarra2", "Allievo Chitarra6", "Allievo Chitarra1", "Allievo Chitarra4", "Aaron Abate"),
                lezioneService.presenzeInOrdine(martediDaFare.getId()).stream()
                    .map(p -> p.getAllievo().getNomeCompleto()).toList());
        } finally {
            for (int n = 1; n <= 6; n++) {
                corsoService.assegnaGruppo(chitarra.getId(), allievo.apply(n).getId(), null);
                corsoService.impostaOrario(chitarra.getId(), allievo.apply(n).getId(), null);
            }
            corsoService.gruppi(chitarra.getId()).forEach(g -> corsoService.eliminaGruppo(g.getId(), "admin"));
            corsoService.rimuoviIscrizione(chitarra.getId(), nuovo.getId());
            allievoService.delete(allievoService.findById(nuovo.getId()));
        }
    }

    @Test
    void generaLezioni_numeroLezioniPerOgniAllievoNelGiornoDelSuoGruppo() {
        // Chitarra (martedì e sabato, 30 lezioni): Chitarra1..3 nel gruppo del martedì, Chitarra4..6 in quello del sabato
        Corso chitarra = corso("Corso di Chitarra");
        List<Allievo> allievi = java.util.stream.IntStream.rangeClosed(1, 6)
            .mapToObj(n -> allievoService.findByUsername("allievo_chitarra" + n).orElseThrow()).toList();
        GruppoCorso martedi = corsoService.salvaGruppo(chitarra.getId(),
            new GruppoCorso(null, null, DayOfWeek.TUESDAY, LocalTime.of(17, 0)));
        GruppoCorso sabato = corsoService.salvaGruppo(chitarra.getId(),
            new GruppoCorso(null, "Principianti", DayOfWeek.SATURDAY, LocalTime.of(10, 0)));
        try {
            for (int n = 0; n < 6; n++) {
                corsoService.assegnaGruppo(chitarra.getId(), allievi.get(n).getId(), (n < 3 ? martedi : sabato).getId());
            }
            corsoService.generaLezioni(chitarra);

            List<Lezione> lezioni = lezioneService.findByCorso(chitarra.getId());
            assertEquals(60, lezioni.size());
            // Numerazione per giorno: martedì 1..30 e sabato 1..30 (la lezione 1 è della prima settimana per entrambi)
            List<Integer> uno30 = java.util.stream.IntStream.rangeClosed(1, 30).boxed().toList();
            assertEquals(uno30, numeri(lezioni, DayOfWeek.TUESDAY));
            assertEquals(uno30, numeri(lezioni, DayOfWeek.SATURDAY));
            lezioni.forEach(l -> assertEquals(3, presenzaService.findByLezione(l.getId()).size()));

            // Il gruppo del martedì salta la lezione 3 e la recupera di giovedì: il recupero è la lezione 3
            Lezione terza = lezioni.stream().filter(l -> l.getData().getDayOfWeek() == DayOfWeek.TUESDAY)
                .sorted(java.util.Comparator.comparing(Lezione::getData)).skip(2).findFirst().orElseThrow();
            lezioneService.segnaNonEffettuata(terza.getId(), "insegnante malato", "admin");
            Lezione recupero = lezioneService.aggiungi(chitarra.getId(), terza.getData().plusDays(2), null, terza.getId(), "admin");
            assertEquals(3, lezioneService.findById(recupero.getId()).getNumeroLezione());
            assertEquals(uno30, numeri(lezioneService.findByCorso(chitarra.getId()), DayOfWeek.TUESDAY));
            lezioneService.eliminaAggiunta(recupero.getId(), "admin");
            lezioneService.ripristina(terza.getId(), "admin");
            for (int n = 0; n < 6; n++) {
                Allievo allievo = allievi.get(n);
                assertEquals(30, presenzaService.findByCorsoAndAllievo(chitarra.getId(), allievo.getId()).size());
                assertEquals(Set.of(n < 3 ? DayOfWeek.TUESDAY : DayOfWeek.SATURDAY), giorniConPresenza(chitarra, allievo));
            }

            // Lezioni svolte conservate: contano e non si ripetono
            Lezione prima = lezioni.getFirst();
            prima.setCompletata(true);
            lezioneService.save(prima);
            corsoService.generaLezioni(chitarra);
            List<Lezione> rigenerate = lezioneService.findByCorso(chitarra.getId());
            assertEquals(60, rigenerate.size());
            assertEquals(1, rigenerate.stream().filter(l -> l.getData().equals(prima.getData())).count());
        } finally {
            Lezione prima = lezioneService.findByCorso(chitarra.getId()).getFirst();
            prima.setCompletata(false);
            lezioneService.save(prima);
            allievi.forEach(a -> {
                corsoService.assegnaGruppo(chitarra.getId(), a.getId(), null);
                corsoService.impostaOrario(chitarra.getId(), a.getId(), null);
            });
            corsoService.eliminaGruppo(martedi.getId(), "admin");
            corsoService.eliminaGruppo(sabato.getId(), "admin");
            corsoService.generaLezioni(chitarra);
        }
        // Senza gruppi: come prima, 30 date con tutti gli iscritti e un contatore unico
        List<Lezione> lezioni = lezioneService.findByCorso(chitarra.getId());
        assertEquals(30, lezioni.size());
        lezioni.forEach(l -> assertEquals(6, presenzaService.findByLezione(l.getId()).size()));
        assertEquals(java.util.stream.IntStream.rangeClosed(1, 30).boxed().toList(),
            lezioni.stream().map(Lezione::getNumeroLezione).sorted().toList());
    }

    /** Numeri delle lezioni di un giorno della settimana, in ordine di data (senza i recuperi). */
    private static List<Integer> numeri(List<Lezione> lezioni, DayOfWeek giorno) {
        return lezioni.stream().filter(l -> l.getData().getDayOfWeek() == giorno && l.getRecuperoDi() == null)
            .sorted(java.util.Comparator.comparing(Lezione::getData)).map(Lezione::getNumeroLezione).toList();
    }

    private Iscrizione iscrizione(Corso corso, Allievo allievo) {
        return corsoService.findPartecipanti(corso.getId()).stream()
            .filter(i -> i.getAllievo().equals(allievo)).findFirst().orElseThrow();
    }

    private Set<DayOfWeek> giorniConPresenza(Corso corso, Allievo allievo) {
        return presenzaService.findByCorsoAndAllievo(corso.getId(), allievo.getId()).stream()
            .map(p -> p.getLezione().getData().getDayOfWeek()).collect(Collectors.toSet());
    }

    private Corso corso(String nome) {
        return corsoService.findAll().stream()
            .filter(c -> c.getNome().equals(nome))
            .findFirst()
            .orElseThrow();
    }
}
