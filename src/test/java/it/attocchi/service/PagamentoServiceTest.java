package it.attocchi.service;

import it.attocchi.entity.Corso;
import it.attocchi.entity.MetodoPagamento;
import it.attocchi.entity.Pagamento;
import it.attocchi.service.PagamentoService.StatoPagamento;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Quote e rate sui dati di test (Corso di Canto, quota piena 600 €).
 */
@SpringBootTest
class PagamentoServiceTest {

    @Autowired
    private PagamentoService pagamentoService;

    @Autowired
    private CorsoService corsoService;

    @Autowired
    private AllievoService allievoService;

    @Test
    void quotaPersonalizzataERateDeterminanoLaSituazione() {
        Corso canto = corsoService.findAll().stream().filter(c -> c.getNome().equals("Corso di Canto")).findFirst().orElseThrow();
        Long allievo = allievoService.findByUsername("allievo_canto2").orElseThrow().getId();
        try {
            var iniziale = pagamentoService.situazione(canto.getId(), allievo);
            assertEquals(0, new BigDecimal("600").compareTo(iniziale.quota()));
            assertEquals(StatoPagamento.NESSUN_PAGAMENTO, iniziale.stato());

            pagamentoService.impostaQuota(canto.getId(), allievo, new BigDecimal("500"), "fratelli");
            assertEquals("fratelli", pagamentoService.findIscrizione(canto.getId(), allievo).getNotaQuota());

            Pagamento rata = new Pagamento();
            rata.setData(LocalDate.of(2026, 10, 1));
            rata.setImporto(new BigDecimal("200"));
            pagamentoService.salva(canto.getId(), allievo, rata);
            var parziale = pagamentoService.situazione(canto.getId(), allievo);
            assertEquals(StatoPagamento.PARZIALE, parziale.stato());
            assertEquals(0, new BigDecimal("300").compareTo(parziale.residuo()));
            assertEquals(40, parziale.percentualePagata());
            assertEquals(MetodoPagamento.BONIFICO, pagamentoService.findPagamenti(canto.getId(), allievo).getFirst().getMetodo());

            Pagamento saldo = new Pagamento();
            saldo.setData(LocalDate.of(2026, 11, 1));
            saldo.setImporto(new BigDecimal("300"));
            saldo.setMetodo(MetodoPagamento.CASSA);
            pagamentoService.salva(canto.getId(), allievo, saldo);
            assertEquals(StatoPagamento.SALDATO, pagamentoService.situazioniDelCorso(canto.getId()).get(allievo).stato());

            Pagamento negativo = new Pagamento();
            negativo.setData(LocalDate.now());
            negativo.setImporto(new BigDecimal("-1"));
            assertThrows(IllegalArgumentException.class, () -> pagamentoService.salva(canto.getId(), allievo, negativo));
        } finally {
            pagamentoService.findPagamenti(canto.getId(), allievo).forEach(p -> pagamentoService.elimina(p, "admin"));
            pagamentoService.impostaQuota(canto.getId(), allievo, null, null);
        }
    }

    @Test
    void righePagamenti_tutteLeIscrizioni_eSoloIFigliPerIlGenitore() {
        var righe = pagamentoService.righePagamenti();
        long iscrizioni = corsoService.findAll().stream().mapToLong(c -> c.getAllievi().size()).sum();
        assertEquals(iscrizioni, righe.size());
        // Per nome del corso: Batteria (dati demo) per prima
        assertEquals("Batteria", righe.getFirst().corso().getNome());

        String genitore = righe.stream().filter(r -> r.corso().getNome().equals("Corso di Canto")).findFirst().orElseThrow()
            .genitore().getUser().getUsername();
        var figli = pagamentoService.righePagamentiDeiFigli(genitore);
        assertFalse(figli.isEmpty());
        assertTrue(figli.stream().allMatch(r -> r.genitore().getUser().getUsername().equals(genitore)));
        assertEquals(righe.stream().filter(r -> r.genitore() != null && r.genitore().getUser().getUsername().equals(genitore)).count(),
            figli.size());
    }

    @Test
    void spesaFamiglie_iscrizioniDeiFigliAiCorsiAttivi() {
        var righe = pagamentoService.righePagamenti();
        var spese = pagamentoService.spesaFamiglie();
        assertFalse(spese.isEmpty());
        // Un genitore con figli anche in un corso archiviato (Pianoforte 2025/2026, dati demo): non conta
        assertTrue(righe.stream().anyMatch(r -> !r.corso().isAttivo() && r.genitore() != null));
        for (var voce : spese.entrySet()) {
            var attive = righe.stream().filter(r -> r.corso().isAttivo() && r.genitore() != null
                && r.genitore().getId().equals(voce.getKey())).toList();
            var spesa = voce.getValue();
            assertEquals(attive.size(), spesa.corsi());
            assertEquals(0, attive.stream().map(r -> r.situazione().quota()).reduce(BigDecimal.ZERO, BigDecimal::add)
                .compareTo(spesa.quota()));
            assertEquals(0, attive.stream().map(r -> r.situazione().pagato()).reduce(BigDecimal.ZERO, BigDecimal::add)
                .compareTo(spesa.pagato()));
            assertEquals(0, attive.stream().map(r -> r.situazione().residuo()).reduce(BigDecimal.ZERO, BigDecimal::add)
                .compareTo(spesa.residuo()));

            // Per figlio: la somma è la spesa della famiglia, i figli in ordine di nome
            var perFiglio = pagamentoService.spesaPerFiglio(voce.getKey());
            assertEquals(spesa, perFiglio.values().stream().reduce(PagamentoService.SpesaFamiglia.NESSUNA,
                PagamentoService.SpesaFamiglia::piu));
            var nomi = perFiglio.keySet().stream().map(a -> a.getNomeCompleto()).toList();
            assertEquals(nomi.stream().sorted(String.CASE_INSENSITIVE_ORDER).toList(), nomi);
        }
        // Un genitore senza figli in corsi attivi non c'è
        assertTrue(righe.stream().filter(r -> r.genitore() != null && !r.corso().isAttivo())
            .map(r -> r.genitore().getId())
            .filter(id -> righe.stream().noneMatch(r -> r.corso().isAttivo() && r.genitore() != null
                && r.genitore().getId().equals(id)))
            .noneMatch(spese::containsKey));
    }

    @Test
    void conPagamentiNonSiRimuoveNeSiEliminaNulla() {
        Corso canto = corsoService.findAll().stream().filter(c -> c.getNome().equals("Corso di Canto")).findFirst().orElseThrow();
        var allievo = allievoService.findByUsername("allievo_canto4").orElseThrow();
        Pagamento rata = new Pagamento();
        rata.setData(LocalDate.of(2026, 10, 1));
        rata.setImporto(new BigDecimal("100"));
        pagamentoService.salva(canto.getId(), allievo.getId(), rata);
        try {
            assertThrows(IllegalStateException.class, () -> corsoService.rimuoviIscrizione(canto.getId(), allievo.getId()));
            assertThrows(IllegalStateException.class, () -> corsoService.delete(canto, "admin"));
            assertThrows(IllegalStateException.class, () -> allievoService.delete(allievo));
            assertEquals(7, corsoService.findPartecipanti(canto.getId()).size());
        } finally {
            pagamentoService.findPagamenti(canto.getId(), allievo.getId()).forEach(p -> pagamentoService.elimina(p, "admin"));
        }
    }

    @Test
    void iscrittiPerCorso_conIPagamentiFinoAOggi() {
        Corso canto = corsoService.findAll().stream().filter(c -> c.getNome().equals("Corso di Canto")).findFirst().orElseThrow();
        Long allievo = allievoService.findByUsername("allievo_canto2").orElseThrow().getId();
        Pagamento rata = new Pagamento();
        rata.setData(LocalDate.now());
        rata.setImporto(new BigDecimal("600"));
        pagamentoService.salva(canto.getId(), allievo, rata);
        try {
            var corsi = pagamentoService.iscrittiPerCorso();
            // Per nome, con i corsi dei dati demo (anche il Pianoforte archiviato)
            assertEquals(java.util.List.of("Batteria", "Corso di Canto", "Corso di Chitarra", "Pianoforte", "Pianoforte",
                "Propedeutica musicale", "Pulizia sede", "Ukulele"), corsi.stream().map(c -> c.corso().getNome()).toList());
            var iscrittiCanto = corsi.get(1);
            assertEquals(7, iscrittiCanto.iscritti().size());
            assertEquals(0, new BigDecimal("4200").compareTo(iscrittiCanto.quota()));
            assertEquals(0, new BigDecimal("600").compareTo(iscrittiCanto.pagato()));
            assertEquals(0, new BigDecimal("3600").compareTo(iscrittiCanto.residuo()));
            assertEquals(1, iscrittiCanto.saldati());
            // Iscritti per orario (Canto5 alle 17:00 … Canto1 alle 19:40), poi senza orario in ordine di inserimento
            var nomi = iscrittiCanto.iscritti().stream().map(r -> r.allievo().getNomeCompleto()).toList();
            assertEquals(java.util.List.of("Allievo Canto5", "Allievo Canto4", "Allievo Canto3", "Allievo Canto2",
                "Allievo Canto1", "Allievo Canto6", "Allievo Canto7"), nomi);
        } finally {
            pagamentoService.findPagamenti(canto.getId(), allievo).forEach(p -> pagamentoService.elimina(p, "admin"));
        }
    }
}
