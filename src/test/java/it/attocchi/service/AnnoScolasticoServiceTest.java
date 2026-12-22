package it.attocchi.service;

import it.attocchi.entity.AnnoScolastico;
import it.attocchi.entity.Corso;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Elenco degli anni scolastici, popolato all'avvio sui dati di DataInitializer (profilo dev). */
@SpringBootTest
class AnnoScolasticoServiceTest {

    @Autowired
    private AnnoScolasticoService annoScolasticoService;

    @Test
    void avvio_popolaAnniAttorno_aOggiEQuelliDeiCorsi() {
        LocalDate oggi = LocalDate.now();
        List<String> nomi = annoScolasticoService.elenco().stream().map(AnnoScolastico::getNome).toList();
        assertTrue(nomi.containsAll(List.of(AnnoScolastico.di(oggi.minusYears(1)), AnnoScolastico.di(oggi),
            AnnoScolastico.di(oggi.plusYears(1)), "2024/2025")));
        assertTrue(annoScolasticoService.usati().contains("2024/2025"));

        // Già popolato: non aggiunge altro
        int quanti = nomi.size();
        annoScolasticoService.inizializzaSeVuoto(oggi.plusYears(10));
        assertEquals(quanti, annoScolasticoService.elenco().size());
    }

    @Test
    void crea_validaFormatoEUnicita() {
        assertThrows(IllegalArgumentException.class, () -> annoScolasticoService.crea("2030/2032"));
        assertThrows(IllegalArgumentException.class, () -> annoScolasticoService.crea("2024/2025"));

        AnnoScolastico nuovo = annoScolasticoService.crea(" 2040/2041 ");
        try {
            assertEquals("2040/2041", nuovo.getNome());
            assertTrue(nuovo.isAttivo());
            assertTrue(annoScolasticoService.scelteCorso(null).contains("2040/2041"));
        } finally {
            annoScolasticoService.elimina(nuovo.getId(), "admin");
        }
    }

    @Test
    void disattivato_nonSiSceglieMaRestaSulCorsoCheLoHa() {
        AnnoScolastico nuovo = annoScolasticoService.crea("2041/2042");
        try {
            annoScolasticoService.impostaAttivo(nuovo.getId(), false);
            assertFalse(annoScolasticoService.scelteCorso(null).contains("2041/2042"));
            List<String> scelte = annoScolasticoService.scelteCorso("2041/2042");
            assertTrue(scelte.contains("2041/2042"));
            assertEquals(scelte.stream().sorted().toList(), scelte);
        } finally {
            annoScolasticoService.elimina(nuovo.getId(), "admin");
        }
    }

    @Test
    void elimina_bloccatoSeUsatoDaUnCorso() {
        AnnoScolastico usato = annoScolasticoService.elenco().stream()
            .filter(a -> a.getNome().equals("2024/2025")).findFirst().orElseThrow();
        assertThrows(IllegalStateException.class, () -> annoScolasticoService.elimina(usato.getId(), "admin"));
    }

    @Test
    void perFiltro_ancheGliAnniNonAttiviEQuelliDeiDati() {
        AnnoScolastico vecchio = annoScolasticoService.crea("2019/2020");
        annoScolasticoService.impostaAttivo(vecchio.getId(), false);
        try {
            List<String> anni = annoScolasticoService.perFiltro(List.of("2010/2011"));
            assertTrue(anni.contains("2019/2020"), anni.toString());
            assertTrue(anni.contains("2010/2011"), anni.toString());
            assertEquals("2010/2011", anni.getLast());
            assertTrue(annoScolasticoService.nonAttivi().contains("2019/2020"));
            // Per i corsi nuovi solo gli attivi
            assertFalse(annoScolasticoService.scelteCorso(null).contains("2019/2020"));
        } finally {
            annoScolasticoService.elimina(vecchio.getId(), "admin");
        }
    }

    @Test
    void scadenzePagamento_corsoPoiAnnoPoiStandard() {
        AnnoScolastico anno = annoScolasticoService.crea("2042/2043");
        try {
            Corso corso = new Corso();
            corso.setAnnoScolastico("2042/2043");
            ScadenzePagamento standard = annoScolasticoService.scadenzePagamento(corso);
            assertEquals(new ScadenzePagamento(LocalDate.of(2042, 11, 30), LocalDate.of(2043, 1, 31),
                ScadenzePagamento.Origine.STANDARD), standard);

            annoScolasticoService.impostaScadenze(anno.getId(), LocalDate.of(2042, 12, 15), LocalDate.of(2043, 2, 28));
            ScadenzePagamento dellAnno = annoScolasticoService.scadenzePagamento(corso);
            assertEquals(ScadenzePagamento.Origine.ANNO, dellAnno.origine());
            assertEquals("Il pagamento può avvenire in un'unica soluzione entro il 15 dicembre 2042 oppure in due rate: "
                + "la prima entro il 15 dicembre 2042 e la seconda entro il 28 febbraio 2043.", dellAnno.frase());

            corso.setScadenzaPrimaRata(LocalDate.of(2043, 1, 10));
            corso.setScadenzaSecondaRata(LocalDate.of(2043, 3, 10));
            assertEquals(new ScadenzePagamento(LocalDate.of(2043, 1, 10), LocalDate.of(2043, 3, 10),
                ScadenzePagamento.Origine.CORSO), annoScolasticoService.scadenzePagamento(corso));

            annoScolasticoService.impostaScadenze(anno.getId(), null, null);
            assertEquals(ScadenzePagamento.Origine.STANDARD, annoScolasticoService.scadenzeAnno("2042/2043").origine());
        } finally {
            annoScolasticoService.elimina(anno.getId(), "admin");
        }
    }

    @Test
    void impostaScadenze_entrambeELaSecondaDopo() {
        AnnoScolastico anno = annoScolasticoService.crea("2043/2044");
        try {
            assertThrows(IllegalArgumentException.class,
                () -> annoScolasticoService.impostaScadenze(anno.getId(), LocalDate.of(2043, 12, 1), null));
            assertThrows(IllegalArgumentException.class,
                () -> annoScolasticoService.impostaScadenze(anno.getId(), LocalDate.of(2043, 12, 1), LocalDate.of(2043, 12, 1)));
        } finally {
            annoScolasticoService.elimina(anno.getId(), "admin");
        }
    }

    @Test
    void scadenzeStandard_senzaAnnoValidoSenzaDate() {
        ScadenzePagamento senzaAnno = ScadenzePagamento.standard(null);
        assertNull(senzaAnno.primaRata());
        assertEquals("Il pagamento può avvenire in un'unica soluzione entro il 30 novembre oppure in due rate: la prima "
            + "entro il 30 novembre e la seconda entro il 31 gennaio.", senzaAnno.frase());
        assertTrue(senzaAnno.passate(LocalDate.of(2099, 1, 1)).isEmpty());
        assertEquals(List.of("30 novembre 2026"), ScadenzePagamento.standard("2026/2027").passate(LocalDate.of(2026, 12, 1)));
    }
}
