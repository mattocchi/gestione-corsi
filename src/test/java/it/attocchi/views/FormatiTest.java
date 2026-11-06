package it.attocchi.views;

import it.attocchi.entity.Allievo;
import it.attocchi.entity.Corso;
import it.attocchi.entity.GruppoCorso;
import it.attocchi.entity.Lezione;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Year;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FormatiTest {

    private static final Year ANNO_CORRENTE = Year.of(2026);

    @Test
    void data_nellAnnoCorrente_senzaAnno() {
        assertEquals("mer 7 ottobre", Formati.data(LocalDate.of(2026, 10, 7), ANNO_CORRENTE));
        assertEquals("lun 2 marzo", Formati.data(LocalDate.of(2026, 3, 2), ANNO_CORRENTE));
    }

    @Test
    void dataNumerica_inCifre() {
        assertEquals("05/03/2012", Formati.dataNumerica(LocalDate.of(2012, 3, 5)));
        assertEquals("", Formati.dataNumerica(null));
    }

    @Test
    void eta_anniCompiutiAOggi() {
        Allievo allievo = new Allievo();
        assertEquals("", Formati.eta(allievo));
        allievo.setDataNascita(LocalDate.now().minusYears(14));
        assertEquals("14", Formati.eta(allievo));
        // Il compleanno è domani: ancora 13
        allievo.setDataNascita(LocalDate.now().minusYears(14).plusDays(1));
        assertEquals("13", Formati.eta(allievo));
    }

    @Test
    void data_diAltroAnno_conAnno() {
        assertEquals("gio 3 ottobre 2024", Formati.data(LocalDate.of(2024, 10, 3), ANNO_CORRENTE));
    }

    @Test
    void data_nulla_stringaVuota() {
        assertEquals("", Formati.data(null, ANNO_CORRENTE));
    }

    @Test
    void euro_formatoItaliano() {
        assertEquals("1.250,50 €", Formati.euro(new BigDecimal("1250.5")));
        assertEquals("0,00 €", Formati.euro(BigDecimal.ZERO));
        assertEquals("", Formati.euro(null));
    }

    @Test
    void giorniECadenza_cadenzaSoloSeNonSettimanale() {
        Corso corso = new Corso();
        corso.setGiorniSettimana(Set.of(DayOfWeek.SATURDAY, DayOfWeek.TUESDAY));
        assertEquals("mar, sab", Formati.giorniECadenza(corso));
        corso.setCadenzaSettimane(2);
        assertEquals("mar, sab, ogni 2 settimane", Formati.giorniECadenza(corso));
        corso.setGiorniSettimana(Set.of());
        assertEquals("ogni 2 settimane", Formati.giorniECadenza(corso));
    }

    @Test
    void numeroLezione_conIlGruppoOIlGiornoNeiCorsiConGruppi() {
        Corso corso = new Corso();
        // Lunedì 6 e venerdì 10 ottobre 2025
        Lezione lunedi = new Lezione(corso, LocalDate.of(2025, 10, 6), 5);
        Lezione venerdi = new Lezione(corso, LocalDate.of(2025, 10, 10), 5);
        assertEquals("5", Formati.numeroLezione(lunedi, List.of()));
        List<GruppoCorso> gruppi = List.of(new GruppoCorso(corso, "Piccoli", DayOfWeek.MONDAY, LocalTime.of(10, 0)),
            new GruppoCorso(corso, null, DayOfWeek.FRIDAY, LocalTime.of(17, 0)));
        assertEquals("5 · Piccoli", Formati.numeroLezione(lunedi, gruppi));
        assertEquals("5 · ven", Formati.numeroLezione(venerdi, gruppi));
        // Un recupero di mercoledì della lezione del lunedì resta del gruppo del lunedì
        Lezione recupero = new Lezione(corso, LocalDate.of(2025, 10, 8), 5);
        recupero.setRecuperoDi(lunedi);
        assertEquals("5 · Piccoli", Formati.numeroLezione(recupero, gruppi));
    }

    @Test
    void inLettere_importiComeNelleRicevute() {
        assertEquals("centoventi/00", Formati.inLettere(new java.math.BigDecimal("120")));
        assertEquals("milleduecentotrentaquattro/50", Formati.inLettere(new java.math.BigDecimal("1234.5")));
        assertEquals("centottantuno/00", Formati.inLettere(new java.math.BigDecimal("181")));
        assertEquals("ventitré/05", Formati.inLettere(new java.math.BigDecimal("23.05")));
        assertEquals("duemilaotto/00", Formati.inLettere(new java.math.BigDecimal("2008")));
        assertEquals("zero/90", Formati.inLettere(new java.math.BigDecimal("0.90")));
    }

    @Test
    void oreIntere_arrotondateAllOraPiuVicina() {
        assertEquals("0 ore", Formati.oreIntere(0));
        assertEquals("meno di 1 ora", Formati.oreIntere(20));
        assertEquals("1 ora", Formati.oreIntere(30));
        assertEquals("1 ora", Formati.oreIntere(89));
        assertEquals("2 ore", Formati.oreIntere(90));
        assertEquals("12 ore", Formati.oreIntere(12 * 60 + 20));
        assertEquals("13 ore", Formati.oreIntere(12 * 60 + 40));
    }
}
