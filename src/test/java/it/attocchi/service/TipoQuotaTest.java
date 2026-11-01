package it.attocchi.service;

import it.attocchi.entity.Corso;
import it.attocchi.entity.Iscrizione;
import it.attocchi.entity.TipoQuota;
import it.attocchi.repository.IscrizioneRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Quota piena, pre-iscrizione (segue il prezzo del corso) o personalizzata. */
@SpringBootTest
class TipoQuotaTest {

    @Autowired
    private CorsoService corsoService;

    @Autowired
    private AllievoService allievoService;

    @Autowired
    private PagamentoService pagamentoService;

    @Autowired
    private IscrizioneRepository iscrizioneRepository;

    @Test
    @WithMockUser(roles = "SEGRETERIA")
    void preiscrizione_segueIlPrezzoDelCorso() {
        Corso canto = canto();
        Long allievoId = allievoService.findByUsername("allievo_canto3").orElseThrow().getId();
        // Senza prezzo di pre-iscrizione non si applica
        assertThrows(IllegalStateException.class,
            () -> pagamentoService.impostaTipoQuota(canto.getId(), allievoId, TipoQuota.PREISCRIZIONE));
        canto.setPrezzoPreiscrizione(new BigDecimal("510"));
        corsoService.save(canto);
        try {
            pagamentoService.impostaQuota(canto.getId(), allievoId, new BigDecimal("400"), "fratelli");
            pagamentoService.impostaTipoQuota(canto.getId(), allievoId, TipoQuota.PREISCRIZIONE);
            Iscrizione iscrizione = pagamentoService.findIscrizione(canto.getId(), allievoId);
            assertEquals(TipoQuota.PREISCRIZIONE, iscrizione.getTipoQuota());
            assertNull(iscrizione.getQuotaPersonalizzata());
            assertNull(iscrizione.getNotaQuota());
            assertEquals("pre-iscrizione", iscrizione.getMotivoQuota());
            assertEquals(0, new BigDecimal("510").compareTo(pagamentoService.situazione(canto.getId(), allievoId).quota()));

            // Cambiando il prezzo nel corso cambia la quota
            Corso modificato = corsoService.findById(canto.getId());
            modificato.setPrezzoPreiscrizione(new BigDecimal("500"));
            corsoService.save(modificato);
            assertEquals(0, new BigDecimal("500").compareTo(pagamentoService.situazione(canto.getId(), allievoId).quota()));

            // Il prezzo non si toglie finché qualcuno è in pre-iscrizione
            Corso senzaPrezzo = corsoService.findById(canto.getId());
            senzaPrezzo.setPrezzoPreiscrizione(null);
            assertThrows(IllegalStateException.class, () -> corsoService.save(senzaPrezzo));

            pagamentoService.impostaTipoQuota(canto.getId(), allievoId, TipoQuota.PIENA);
            assertEquals(TipoQuota.PIENA, pagamentoService.findIscrizione(canto.getId(), allievoId).getTipoQuota());
            assertNull(pagamentoService.findIscrizione(canto.getId(), allievoId).getMotivoQuota());
            assertEquals(0, new BigDecimal("600").compareTo(pagamentoService.situazione(canto.getId(), allievoId).quota()));
        } finally {
            pagamentoService.impostaQuota(canto.getId(), allievoId, null, null);
            Corso ripristino = corsoService.findById(canto.getId());
            ripristino.setPrezzoPreiscrizione(null);
            corsoService.save(ripristino);
        }
    }

    @Test
    @WithMockUser(roles = "SEGRETERIA")
    void convertiPreiscrizioni_soloQuoteUgualiAlPrezzoSenzaTipo() {
        Corso canto = canto();
        Long canto3 = allievoService.findByUsername("allievo_canto3").orElseThrow().getId();
        Long canto4 = allievoService.findByUsername("allievo_canto4").orElseThrow().getId();
        Long canto5 = allievoService.findByUsername("allievo_canto5").orElseThrow().getId();
        canto.setPrezzoPreiscrizione(new BigDecimal("510"));
        corsoService.save(canto);
        try {
            // Come prima di questa versione: quota personalizzata senza tipo salvato
            vecchiaQuota(canto.getId(), canto3, "510", "Pre-iscrizione");
            vecchiaQuota(canto.getId(), canto4, "510", "fratelli");
            vecchiaQuota(canto.getId(), canto5, "500", null);
            pagamentoService.convertiPreiscrizioni();
            assertEquals(TipoQuota.PREISCRIZIONE, pagamentoService.findIscrizione(canto.getId(), canto3).getTipoQuota());
            assertEquals(TipoQuota.PERSONALIZZATA, pagamentoService.findIscrizione(canto.getId(), canto4).getTipoQuota());
            assertEquals("fratelli", pagamentoService.findIscrizione(canto.getId(), canto4).getMotivoQuota());
            assertEquals(TipoQuota.PERSONALIZZATA, pagamentoService.findIscrizione(canto.getId(), canto5).getTipoQuota());
        } finally {
            for (Long id : new Long[] {canto3, canto4, canto5}) {
                pagamentoService.impostaQuota(canto.getId(), id, null, null);
            }
            Corso ripristino = corsoService.findById(canto.getId());
            ripristino.setPrezzoPreiscrizione(null);
            corsoService.save(ripristino);
        }
    }

    @Test
    @WithMockUser(roles = "SEGRETERIA")
    void dirittoPreiscrizione_conLaQuotaPersonalizzata() {
        Corso canto = canto();
        Long allievoId = allievoService.findByUsername("allievo_canto3").orElseThrow().getId();
        try {
            // Senza quota personalizzata non si indica; senza prezzo di pre-iscrizione non si spunta
            assertThrows(IllegalStateException.class,
                () -> pagamentoService.impostaDirittoPreiscrizione(canto.getId(), allievoId, true));
            pagamentoService.impostaQuota(canto.getId(), allievoId, new BigDecimal("450"), "fratelli");
            assertFalse(pagamentoService.findIscrizione(canto.getId(), allievoId).isPreiscritto());
            assertThrows(IllegalStateException.class,
                () -> pagamentoService.impostaDirittoPreiscrizione(canto.getId(), allievoId, true));

            canto.setPrezzoPreiscrizione(new BigDecimal("510"));
            corsoService.save(canto);
            pagamentoService.impostaDirittoPreiscrizione(canto.getId(), allievoId, true);
            // Cambiando importo o motivo il diritto resta
            pagamentoService.impostaQuota(canto.getId(), allievoId, new BigDecimal("440"), "fratelli");
            Iscrizione iscrizione = pagamentoService.findIscrizione(canto.getId(), allievoId);
            assertTrue(iscrizione.isDirittoPreiscrizione());
            assertTrue(iscrizione.isPreiscritto());

            // Tornando alla piena si toglie
            pagamentoService.impostaTipoQuota(canto.getId(), allievoId, TipoQuota.PIENA);
            assertFalse(pagamentoService.findIscrizione(canto.getId(), allievoId).isPreiscritto());
            assertFalse(pagamentoService.findIscrizione(canto.getId(), allievoId).isDirittoPreiscrizione());

            // Dalla pre-iscrizione alla personalizzata il diritto resta segnato
            pagamentoService.impostaTipoQuota(canto.getId(), allievoId, TipoQuota.PREISCRIZIONE);
            assertTrue(pagamentoService.findIscrizione(canto.getId(), allievoId).isPreiscritto());
            pagamentoService.impostaQuota(canto.getId(), allievoId, new BigDecimal("400"), "fratelli");
            assertTrue(pagamentoService.findIscrizione(canto.getId(), allievoId).isDirittoPreiscrizione());
            // Si può togliere a mano, e anche senza più il prezzo di pre-iscrizione
            pagamentoService.impostaDirittoPreiscrizione(canto.getId(), allievoId, false);
            assertFalse(pagamentoService.findIscrizione(canto.getId(), allievoId).isPreiscritto());
        } finally {
            pagamentoService.impostaQuota(canto.getId(), allievoId, null, null);
            Corso ripristino = corsoService.findById(canto.getId());
            ripristino.setPrezzoPreiscrizione(null);
            corsoService.save(ripristino);
        }
    }

    private void vecchiaQuota(Long corsoId, Long allievoId, String quota, String nota) {
        Iscrizione iscrizione = pagamentoService.findIscrizione(corsoId, allievoId);
        iscrizione.setTipoQuota(null);
        iscrizione.setQuotaPersonalizzata(new BigDecimal(quota));
        iscrizione.setNotaQuota(nota);
        iscrizioneRepository.save(iscrizione);
    }

    private Corso canto() {
        return corsoService.findAll().stream().filter(c -> c.getNome().equals("Corso di Canto")).findFirst().orElseThrow();
    }
}
