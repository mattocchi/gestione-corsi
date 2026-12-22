package it.attocchi.prestazioni;

import it.attocchi.entity.TipoDocumento;
import it.attocchi.service.AllievoService;
import it.attocchi.service.BilancioService;
import it.attocchi.service.CalendarioService;
import it.attocchi.service.CorsoService;
import it.attocchi.service.DashboardService;
import it.attocchi.service.ElencoDocumentiService;
import it.attocchi.service.GenitoreService;
import it.attocchi.service.PagamentoService;
import it.attocchi.service.RiepilogoCorsiService;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Query SQL eseguite dai servizi che caricano le pagine principali, sui dati demo: misura per il piano sulle
 * prestazioni (stampa i conteggi).
 */
@SpringBootTest
class QueryPerPaginaTest {

    @Autowired private EntityManagerFactory entityManagerFactory;
    @Autowired private PagamentoService pagamentoService;
    @Autowired private DashboardService dashboardService;
    @Autowired private BilancioService bilancioService;
    @Autowired private CalendarioService calendarioService;
    @Autowired private CorsoService corsoService;
    @Autowired private AllievoService allievoService;
    @Autowired private GenitoreService genitoreService;
    @Autowired private ElencoDocumentiService elencoDocumentiService;
    @Autowired private RiepilogoCorsiService riepilogoCorsiService;

    private Statistics statistiche;

    @BeforeEach
    void attiva() {
        statistiche = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistiche.setStatisticsEnabled(true);
    }

    @AfterEach
    void disattiva() {
        statistiche.setStatisticsEnabled(false);
    }

    @Test
    void conteggi() {
        Map<String, Long> query = new LinkedHashMap<>();
        String genitore = "laura.ferri";
        YearMonth mese = YearMonth.now();
        query.put("Pagamenti (staff)", conta(() -> pagamentoService.righePagamenti()));
        query.put("Home staff", conta(() -> {
            dashboardService.riepilogoGenerale();
            pagamentoService.riepilogoCorsiAttivi();
            bilancioService.costiPrevistiPerCorso();
            bilancioService.oreDonateTotali();
            dashboardService.riepilogoGruppi();
        }));
        query.put("  riepilogoGenerale", conta(() -> dashboardService.riepilogoGenerale()));
        query.put("  riepilogoCorsiAttivi", conta(() -> pagamentoService.riepilogoCorsiAttivi()));
        query.put("  costiPrevistiPerCorso", conta(() -> bilancioService.costiPrevistiPerCorso()));
        query.put("  oreDonateTotali", conta(() -> bilancioService.oreDonateTotali()));
        query.put("  riepilogoGruppi", conta(() -> dashboardService.riepilogoGruppi()));
        query.put("  iscrittiPerCorso", conta(() -> pagamentoService.iscrittiPerCorso()));
        query.put("Iscritti", conta(() -> {
            pagamentoService.iscrittiPerCorso();
            bilancioService.costiPrevistiPerCorso();
        }));
        query.put("Riepilogo corsi (PDF)", conta(() -> riepilogoCorsiService.riepilogo()));
        query.put("Allievi", conta(() -> {
            allievoService.findAll();
            corsoService.elenco();
        }));
        query.put("Corsi", conta(() -> {
            corsoService.elenco();
            corsoService.numeroIscritti();
            corsoService.numeroGruppi();
        }));
        query.put("Genitori", conta(() -> {
            genitoreService.findAllWithFigli();
            pagamentoService.spesaFamiglie();
        }));
        query.put("Rimborsi", conta(() -> bilancioService.prospetto("2026/2027")));
        query.put("Documenti conferme", conta(() -> elencoDocumentiService.documentiIscrizioni(TipoDocumento.CONFERMA_ISCRIZIONE, "admin")));
        query.put("Documenti attestazioni", conta(() -> elencoDocumentiService.attestazioni("admin")));
        query.put("Home genitore", conta(() -> {
            dashboardService.prossimeLezioniDeiFigli(genitore);
            pagamentoService.situazioneDeiFigli(genitore);
        }));
        query.put("Calendario genitore", conta(() -> calendarioService.lezioniDelMese(genitore, mese, null)));
        query.put("Calendario staff", conta(() -> calendarioService.lezioniDelMese("admin", mese, null)));
        query.put("Pagamenti genitore", conta(() -> pagamentoService.righePagamentiDeiFigli(genitore)));
        query.forEach((pagina, n) -> System.out.printf("QUERY %-26s %5d%n", pagina, n));
    }

    private long conta(Runnable pagina) {
        statistiche.clear();
        pagina.run();
        return statistiche.getPrepareStatementCount();
    }
}
