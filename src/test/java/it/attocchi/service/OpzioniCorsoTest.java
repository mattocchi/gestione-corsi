package it.attocchi.service;

import it.attocchi.entity.Corso;
import it.attocchi.entity.OpzioneCorso;
import it.attocchi.entity.TipoOpzione;
import it.attocchi.entity.TipoQuota;
import it.attocchi.service.PagamentoService.Situazione;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithMockUser;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Opzioni aggiuntive del corso (es. il kit) attivate per iscritto: si sommano alla quota del corso. */
@SpringBootTest
class OpzioniCorsoTest {

    @Autowired
    private CorsoService corsoService;

    @Autowired
    private AllievoService allievoService;

    @Autowired
    private PagamentoService pagamentoService;

    @Test
    @WithMockUser(roles = "SEGRETERIA")
    void opzioni_siSommanoAllaQuotaDiChiLeAttiva() {
        Corso canto = canto();
        Long canto3 = allievoService.findByUsername("allievo_canto3").orElseThrow().getId();
        Long canto4 = allievoService.findByUsername("allievo_canto4").orElseThrow().getId();
        try {
            corsoService.salva(canto, List.of(new OpzioneCorso(null, " Kit ", new BigDecimal("30")),
                new OpzioneCorso(null, "Gita", new BigDecimal("15"))));
            List<OpzioneCorso> opzioni = corsoService.opzioni(canto.getId());
            assertEquals(List.of("Kit", "Gita"), opzioni.stream().map(OpzioneCorso::getDescrizione).toList());
            OpzioneCorso kit = opzioni.getFirst();

            corsoService.impostaOpzione(canto.getId(), canto3, kit.getId(), true);
            Situazione situazione = pagamentoService.situazione(canto.getId(), canto3);
            assertEquals(0, new BigDecimal("630").compareTo(situazione.quota()));
            assertEquals(0, new BigDecimal("600").compareTo(situazione.quotaCorso()));
            assertEquals(List.of(new PagamentoService.OpzioneApplicata("Kit", new BigDecimal("30.00"), false)),
                situazione.opzioni());
            // Chi non l'attiva paga la quota del corso
            assertEquals(0, new BigDecimal("600").compareTo(pagamentoService.situazione(canto.getId(), canto4).quota()));

            // Con la quota personalizzata (es. pre-iscrizione) l'opzione si somma
            pagamentoService.impostaQuota(canto.getId(), canto3, new BigDecimal("510"), "Pre-iscrizione");
            assertEquals(0, new BigDecimal("540").compareTo(pagamentoService.situazione(canto.getId(), canto3).quota()));

            // L'importo è quello del corso: cambiandolo cambia per chi l'ha attiva
            List<OpzioneCorso> modificate = new ArrayList<>(corsoService.opzioni(canto.getId()));
            modificate.getFirst().setImporto(new BigDecimal("35"));
            corsoService.salva(corsoService.findById(canto.getId()), modificate);
            assertEquals(0, new BigDecimal("545").compareTo(pagamentoService.situazione(canto.getId(), canto3).quota()));

            // Importo e descrizione obbligatori; la segreteria non elimina
            assertThrows(IllegalArgumentException.class, () -> corsoService.salva(corsoService.findById(canto.getId()),
                List.of(new OpzioneCorso(null, "Senza importo", null))));
            assertThrows(IllegalArgumentException.class, () -> corsoService.salva(corsoService.findById(canto.getId()),
                List.of(new OpzioneCorso(null, " ", BigDecimal.ONE))));
            assertThrows(IllegalStateException.class, () -> corsoService.salva(corsoService.findById(canto.getId()),
                List.of(modificate.getFirst())));
            assertEquals(2, corsoService.opzioni(canto.getId()).size());
        } finally {
            pagamentoService.impostaQuota(canto.getId(), canto3, null, null);
            corsoService.opzioni(canto.getId()).forEach(o -> corsoService.impostaOpzione(canto.getId(), canto3, o.getId(), false));
            eliminaOpzioni(canto);
        }
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void admin_eliminaSoloLeOpzioniNonAttive_eDuplicaLeCopia() {
        Corso canto = canto();
        Long canto3 = allievoService.findByUsername("allievo_canto3").orElseThrow().getId();
        corsoService.salva(canto, List.of(new OpzioneCorso(null, "Kit", new BigDecimal("30"))));
        OpzioneCorso kit = corsoService.opzioni(canto.getId()).getFirst();
        Corso copia = null;
        try {
            corsoService.impostaOpzione(canto.getId(), canto3, kit.getId(), true);
            IllegalStateException attiva = assertThrows(IllegalStateException.class,
                () -> corsoService.salva(corsoService.findById(canto.getId()), List.of()));
            assertTrue(attiva.getMessage().contains("attiva per 1 iscritto"), attiva.getMessage());

            copia = corsoService.duplica(canto.getId());
            List<OpzioneCorso> copiate = corsoService.opzioni(copia.getId());
            assertEquals(1, copiate.size());
            assertEquals("Kit", copiate.getFirst().getDescrizione());
            assertTrue(copiate.getFirst().getId() > kit.getId());
        } finally {
            if (copia != null) {
                // Il corso si elimina con le sue opzioni
                corsoService.delete(corsoService.findById(copia.getId()), "admin");
            }
            corsoService.impostaOpzione(canto.getId(), canto3, kit.getId(), false);
            eliminaOpzioni(canto);
        }
        assertTrue(corsoService.opzioni(canto.getId()).isEmpty());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void varianti_unaPerIscritto_importoSecondoLaPreiscrizione_eQuotaMaiNegativa() {
        Corso canto = canto();
        Long canto3 = allievoService.findByUsername("allievo_canto3").orElseThrow().getId();
        Corso copia = null;
        try {
            canto.setPrezzoPreiscrizione(new BigDecimal("510"));
            corsoService.salva(canto, List.of(
                new OpzioneCorso(null, TipoOpzione.VARIANTE, "Chitarra", new BigDecimal("-100"), new BigDecimal("-90")),
                new OpzioneCorso(null, TipoOpzione.VARIANTE, "Basso", new BigDecimal("-50"), null),
                new OpzioneCorso(null, "Kit", new BigDecimal("30"))));
            List<OpzioneCorso> opzioni = corsoService.opzioni(canto.getId());
            OpzioneCorso chitarra = opzioni.get(0);
            OpzioneCorso basso = opzioni.get(1);
            assertTrue(chitarra.isVariante());

            // Una sola variante: la seconda sostituisce la prima
            corsoService.impostaVariante(canto.getId(), canto3, chitarra.getId());
            corsoService.impostaVariante(canto.getId(), canto3, basso.getId());
            assertEquals(0, new BigDecimal("550").compareTo(pagamentoService.situazione(canto.getId(), canto3).quota()));
            corsoService.impostaVariante(canto.getId(), canto3, chitarra.getId());
            assertEquals(0, new BigDecimal("500").compareTo(pagamentoService.situazione(canto.getId(), canto3).quota()));
            // Con la pre-iscrizione l'importo di pre-iscrizione: 510 - 90
            pagamentoService.impostaTipoQuota(canto.getId(), canto3, TipoQuota.PREISCRIZIONE);
            assertEquals(0, new BigDecimal("420").compareTo(pagamentoService.situazione(canto.getId(), canto3).quota()));
            // Le varianti non si attivano come opzioni aggiuntive
            assertThrows(IllegalArgumentException.class,
                () -> corsoService.impostaOpzione(canto.getId(), canto3, basso.getId(), true));

            // Quota sotto zero: rifiutato cambiando gli importi del corso
            List<OpzioneCorso> modificate = new ArrayList<>(corsoService.opzioni(canto.getId()));
            modificate.getFirst().setImportoPreiscrizione(new BigDecimal("-600"));
            assertThrows(IllegalStateException.class,
                () -> corsoService.salva(corsoService.findById(canto.getId()), modificate));
            assertEquals(0, new BigDecimal("420").compareTo(pagamentoService.situazione(canto.getId(), canto3).quota()));

            // Con la quota personalizzata la variante resta salvata ma non si applica
            pagamentoService.impostaQuota(canto.getId(), canto3, new BigDecimal("50"), "Sconto");
            Situazione personalizzata = pagamentoService.situazione(canto.getId(), canto3);
            assertEquals(0, new BigDecimal("50").compareTo(personalizzata.quota()));
            assertTrue(personalizzata.opzioni().isEmpty());
            pagamentoService.impostaTipoQuota(canto.getId(), canto3, TipoQuota.PREISCRIZIONE);
            assertEquals(0, new BigDecimal("420").compareTo(pagamentoService.situazione(canto.getId(), canto3).quota()));

            // Duplica copia tipo e importi
            copia = corsoService.duplica(canto.getId());
            OpzioneCorso copiata = corsoService.opzioni(copia.getId()).getFirst();
            assertTrue(copiata.isVariante());
            assertEquals(0, new BigDecimal("-90").compareTo(copiata.getImportoPreiscrizione()));

            corsoService.impostaVariante(canto.getId(), canto3, null);
            assertTrue(pagamentoService.situazione(canto.getId(), canto3).opzioni().isEmpty());
        } finally {
            if (copia != null) {
                corsoService.delete(corsoService.findById(copia.getId()), "admin");
            }
            corsoService.impostaVariante(canto.getId(), canto3, null);
            pagamentoService.impostaTipoQuota(canto.getId(), canto3, TipoQuota.PIENA);
            Corso pulito = corsoService.findById(canto.getId());
            pulito.setPrezzoPreiscrizione(null);
            corsoService.salva(pulito, List.of());
        }
        assertTrue(corsoService.opzioni(canto.getId()).isEmpty());
    }

    private void eliminaOpzioni(Corso canto) {
        // Solo l'admin elimina: il test lo imposta per pulire
        SecurityContext prima = SecurityContextHolder.getContext();
        SecurityContext admin = SecurityContextHolder.createEmptyContext();
        admin.setAuthentication(new UsernamePasswordAuthenticationToken("admin", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
        SecurityContextHolder.setContext(admin);
        try {
            corsoService.salva(corsoService.findById(canto.getId()), List.of());
        } finally {
            SecurityContextHolder.setContext(prima);
        }
    }

    private Corso canto() {
        return corsoService.findAll().stream().filter(c -> c.getNome().equals("Corso di Canto")).findFirst().orElseThrow();
    }
}
