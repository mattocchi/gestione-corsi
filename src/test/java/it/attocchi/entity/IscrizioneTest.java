package it.attocchi.entity;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IscrizioneTest {

    @Test
    void orarioDi_ilSuoPoiQuelloDelGruppoPoiQuelloDellaLezione() {
        Corso corso = new Corso();
        corso.setOrarioInizio(LocalTime.of(10, 0));
        Iscrizione iscrizione = new Iscrizione(corso, new Allievo());
        Lezione lezione = new Lezione(corso, LocalDate.of(2026, 10, 24), 1);
        lezione.setOrarioInizio(LocalTime.of(10, 0));
        assertEquals(LocalTime.of(10, 0), iscrizione.orarioDi(lezione));

        iscrizione.setGruppo(new GruppoCorso(corso, "Grandi", DayOfWeek.SATURDAY, LocalTime.of(11, 0)));
        assertEquals(LocalTime.of(11, 0), iscrizione.orarioDi(lezione));

        iscrizione.setOrarioLezione(LocalTime.of(11, 30));
        assertEquals(LocalTime.of(11, 30), iscrizione.orarioDi(lezione));

        // Lezione a un orario diverso da quello del corso (spostata o aggiunta a un'altra ora): il suo orario
        lezione.setOrarioInizio(LocalTime.of(15, 0));
        assertEquals(LocalTime.of(15, 0), iscrizione.orarioDi(lezione));
    }

    @Test
    void quotaDovuta_importoDelleOpzioniSecondoLaPreiscrizione() {
        Corso corso = new Corso();
        corso.setCostoTotale(new BigDecimal("300"));
        corso.setPrezzoPreiscrizione(new BigDecimal("255"));
        OpzioneCorso chitarra = new OpzioneCorso(corso, TipoOpzione.VARIANTE, "Chitarra", new BigDecimal("-20"),
            new BigDecimal("-15"));
        OpzioneCorso kit = new OpzioneCorso(corso, TipoOpzione.AGGIUNTIVA, "Kit", new BigDecimal("30"), null);
        Iscrizione iscrizione = new Iscrizione(corso, new Allievo());
        iscrizione.getOpzioni().add(kit);
        iscrizione.getOpzioni().add(chitarra);
        assertEquals(chitarra, iscrizione.getVariante().orElseThrow());
        assertEquals(List.of(chitarra, kit), iscrizione.getOpzioniOrdinate());

        // Quota piena: importi pieni
        assertEquals(0, new BigDecimal("310").compareTo(iscrizione.getQuotaDovuta()));
        // Pre-iscrizione: importo di pre-iscrizione della variante, il kit senza resta uguale
        iscrizione.setTipoQuota(TipoQuota.PREISCRIZIONE);
        assertEquals(0, new BigDecimal("270").compareTo(iscrizione.getQuotaDovuta()));
        // Personalizzata: la variante resta salvata ma non si applica; il kit sì
        iscrizione.setTipoQuota(TipoQuota.PERSONALIZZATA);
        iscrizione.setQuotaPersonalizzata(new BigDecimal("200"));
        assertEquals(0, new BigDecimal("230").compareTo(iscrizione.getQuotaDovuta()));
        assertEquals(List.of(kit), iscrizione.getOpzioniApplicate());
        assertEquals(chitarra, iscrizione.getVariante().orElseThrow());
        assertTrue(iscrizione.getVarianteApplicata().isEmpty());
        // ...ma è il suo listino: corso con la variante, piena e con la pre-iscrizione
        assertEquals(chitarra, iscrizione.getVarianteNonSommata().orElseThrow());
        assertEquals(0, new BigDecimal("280").compareTo(iscrizione.getListino()));
        assertEquals(0, new BigDecimal("240").compareTo(iscrizione.getListinoPreiscrizione()));
        // Opzioni aggiuntive con importo di pre-iscrizione: secondo il diritto alla pre-iscrizione
        kit.setImportoPreiscrizione(new BigDecimal("25"));
        assertEquals(0, new BigDecimal("230").compareTo(iscrizione.getQuotaDovuta()));
        iscrizione.setDirittoPreiscrizione(true);
        assertEquals(0, new BigDecimal("225").compareTo(iscrizione.getQuotaDovuta()));
    }
}
