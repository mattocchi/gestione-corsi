package it.attocchi.service;

import it.attocchi.entity.Allievo;
import it.attocchi.entity.Corso;
import it.attocchi.entity.Iscrizione;
import it.attocchi.entity.MetodoPagamento;
import it.attocchi.entity.Pagamento;
import it.attocchi.entity.TipoDocumento;
import it.attocchi.entity.TipoQuota;
import it.attocchi.views.Formati;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Documenti sui dati di DataInitializer, con IBAN e codice fiscale dell'associazione di prova. */
@SpringBootTest(properties = {"app.associazione.iban=IT60X0542811101000000123456", "app.associazione.codice-fiscale=90000000000"})
class DocumentiServiceTest {

    @Autowired
    private DocumentiService documentiService;

    @Autowired
    private CorsoService corsoService;

    @Autowired
    private PagamentoService pagamentoService;

    @Autowired
    private GenitoreService genitoreService;

    @Autowired
    private AllievoService allievoService;

    @Autowired
    private PubblicazioneDocumentiService pubblicazioneDocumentiService;

    @Autowired
    private it.attocchi.repository.OpzioneCorsoRepository opzioneCorsoRepository;

    @Test
    void ricevuta_htmlEPdfConIPagamenti() throws IOException {
        Iscrizione iscrizione = iscrizione();
        Long corsoId = iscrizione.getCorso().getId();
        Long allievoId = iscrizione.getAllievo().getId();
        Pagamento rata = new Pagamento();
        rata.setData(LocalDate.of(2024, 10, 10));
        rata.setImporto(new BigDecimal("150"));
        rata.setMetodo(MetodoPagamento.BONIFICO);
        rata.setNota("prima rata <acconto>");
        pagamentoService.salva(corsoId, allievoId, rata);
        try {
            String html = documentiService.documentoHtml(TipoDocumento.RICEVUTA, corsoId, allievoId);
            assertTrue(html.contains("Ricevuta di pagamento"));
            assertTrue(html.contains(iscrizione.getAllievo().getNomeCompleto()));
            assertTrue(html.contains("150,00 €"));
            // Nei documenti la data ha sempre l'anno
            assertTrue(html.contains("gio 10 ottobre 2024"));
            assertTrue(html.contains("Emessa il " + it.attocchi.views.Formati.dataCompleta(LocalDate.now())));
            assertTrue(html.contains("C.F. 90000000000"));
            // Testo dell'utente sempre escapato
            assertTrue(html.contains("prima rata &lt;acconto&gt;"));

            String testo = testo(documentiService.documentoPdf(TipoDocumento.RICEVUTA, corsoId, allievoId));
            assertTrue(testo.contains("Ricevuta di pagamento"), testo);
            assertTrue(testo.contains("Già pagato"), testo);
            assertTrue(testo.contains("DA PAGARE"), testo);
            assertTrue(testo.contains("150,00 €"), testo);
            assertTrue(testo.contains("450,00 €"), testo);
            // Né la ricevuta né la conferma nominano gli insegnanti
            assertFalse(testo.contains(iscrizione.getCorso().getNomiInsegnanti()), testo);
        } finally {
            pagamentoService.findPagamenti(corsoId, allievoId).forEach(pagamentoService::elimina);
        }
    }

    @Test
    void conferma_importoDaPagareEIstruzioniPerIlBonifico() throws IOException {
        Iscrizione iscrizione = iscrizione();
        Long corsoId = iscrizione.getCorso().getId();
        Long allievoId = iscrizione.getAllievo().getId();

        String testo = testo(documentiService.documentoPdf(TipoDocumento.CONFERMA_ISCRIZIONE, corsoId, allievoId));
        assertTrue(testo.contains("Conferma di iscrizione"), testo);
        assertFalse(testo.contains(iscrizione.getCorso().getNomiInsegnanti()), testo);
        assertTrue(testo.replaceAll("\\s+", " ").contains("con lezione il giovedì"), testo);
        assertTrue(testo.contains("DA PAGARE"), testo);
        assertTrue(testo.contains("QUOTA DOVUTA"), testo);
        // Senza sconto niente listino
        assertFalse(testo.contains("Prezzo di listino"), testo);
        assertTrue(testo.contains("600,00 €"), testo);
        assertTrue(testo.contains("IT60X0542811101000000123456"), testo);
        assertTrue(testo.contains("Già pagato"), testo);
        // Unica soluzione o due rate, con gli anni dell'anno scolastico 2024/2025
        assertTrue(testo.replaceAll("\\s+", " ").contains("in un'unica soluzione entro il 30 novembre 2024 oppure in due rate: "
            + "la prima entro il 30 novembre 2024 e la seconda entro il 31 gennaio 2025."), testo);
        // Regole su recuperi, assenze e rinuncia, uguali nel PDF e nell'email
        String regole = testo.replaceAll("\\s+", " ");
        assertTrue(regole.contains("Lezioni, assenze e recuperi"), testo);
        assertTrue(regole.contains("Se l'insegnante non può fare lezione"), testo);
        assertTrue(regole.contains("al termine del corso: il numero di lezioni previsto è garantito"), testo);
        assertTrue(regole.contains("Assenze dell’allievo (solo lezioni individuali)"), testo);
        assertTrue(regole.contains("sempre tramite la community WhatsApp"), testo);
        assertTrue(regole.contains("Con un preavviso di almeno una settimana, il recupero della lezione è garantito"), testo);
        assertTrue(regole.contains("la lezione verrà comunque conteggiata e dovrà essere pagata"), testo);
        assertTrue(regole.contains("valutate caso per caso dalla segreteria dei corsi."), testo);
        assertFalse(regole.contains("insindacabile"), testo);

        String email = documentiService.emailHtml(TipoDocumento.CONFERMA_ISCRIZIONE, corsoId, allievoId, "Mario Rossi");
        assertTrue(email.contains("Gentile Mario Rossi"));
        assertTrue(email.contains("IT60X0542811101000000123456"));
        assertTrue(email.contains("la seconda entro il 31 gennaio 2025"));
        String regoleEmail = email.replaceAll("\\s+", " ");
        assertTrue(regoleEmail.contains("Lezioni, assenze e recuperi"));
        assertTrue(regoleEmail.contains("Assenze dell’allievo (solo lezioni individuali)"));
        assertTrue(regoleEmail.contains("il recupero sarà difficilmente realizzabile"));
        assertTrue(regoleEmail.contains("Le lezioni non frequentate non vengono rimborsate"));
        assertFalse(email.contains("data:image"));
        assertFalse(email.contains(iscrizione.getCorso().getNomiInsegnanti()));
        assertEquals("conferma-iscrizione-corso-di-canto-" + iscrizione.getAllievo().getNomeCompleto().toLowerCase().replace(' ', '-') + ".pdf",
            documentiService.nomeFile(TipoDocumento.CONFERMA_ISCRIZIONE, iscrizione));
    }

    @Test
    void conferma_suUnaSolaPaginaAncheConScontoGenitoreEBonifico() throws IOException {
        // I casi più lunghi: quota personalizzata con motivo e variante (listino e pre-iscrizione della variante),
        // pre-iscrizione effettuata e due opzioni aggiuntive, oppure pre-iscrizione con variante di prezzo e opzioni;
        // genitore, IBAN, rate e regole
        Iscrizione iscrizione = iscrizione();
        Long corsoId = iscrizione.getCorso().getId();
        Long allievoId = iscrizione.getAllievo().getId();
        it.attocchi.entity.Corso conPreiscrizione = corsoService.findById(corsoId);
        conPreiscrizione.setPrezzoPreiscrizione(new BigDecimal("510.00"));
        corsoService.save(conPreiscrizione);
        pagamentoService.impostaQuota(corsoId, allievoId, new BigDecimal("450"), "fratelli iscritti allo stesso corso");
        pagamentoService.impostaDirittoPreiscrizione(corsoId, allievoId, true);
        corsoService.salva(corsoService.findById(corsoId), List.of(
            new it.attocchi.entity.OpzioneCorso(null, it.attocchi.entity.TipoOpzione.VARIANTE, "Chitarra",
                new BigDecimal("-20"), new BigDecimal("-15")),
            new it.attocchi.entity.OpzioneCorso(null, "Kit strumentario", new BigDecimal("30")),
            new it.attocchi.entity.OpzioneCorso(null, "Gita di fine corso", new BigDecimal("15"))));
        corsoService.opzioni(corsoId).forEach(o -> {
            if (o.isVariante()) {
                corsoService.impostaVariante(corsoId, allievoId, o.getId());
            } else {
                corsoService.impostaOpzione(corsoId, allievoId, o.getId(), true);
            }
        });
        try {
            byte[] pdf = documentiService.documentoPdf(TipoDocumento.CONFERMA_ISCRIZIONE, corsoId, allievoId);
            if (System.getProperty("conferma.pdf") != null) {
                java.nio.file.Files.write(java.nio.file.Path.of(System.getProperty("conferma.pdf")), pdf);
            }
            try (PDDocument documento = Loader.loadPDF(pdf)) {
                assertEquals(1, documento.getNumberOfPages());
            }
            String testo = testo(pdf);
            assertTrue(testo.contains("Genitore"), testo);
            assertTrue(testo.contains("IT60X0542811101000000123456"), testo);
            assertTrue(testo.contains("Data di nascita " + Formati.dataNumerica(iscrizione.getAllievo().getDataNascita())), testo);
            // Quota personalizzata con la variante: il listino dell'iscritto (600 - 20) e, con il diritto, il prezzo con
            // la pre-iscrizione (510 - 15), poi la quota personalizzata senza sommare la variante; le opzioni sì: 450 + 30 + 15
            assertFalse(testo.contains("Variante di prezzo"), testo);
            assertFalse(testo.contains("Sconto applicato"), testo);
            assertTrue(testo.contains("Prezzo di listino (Chitarra) 580,00 €"), testo);
            assertTrue(testo.contains("Prezzo con pre-iscrizione (Chitarra) 495,00 €"), testo);
            assertTrue(testo.contains("Quota personalizzata (fratelli iscritti allo stesso corso) 450,00 €"), testo);
            assertTrue(testo.contains("Opzione: Kit strumentario +30,00 €"), testo);
            assertTrue(testo.contains("Opzione: Gita di fine corso +15,00 €"), testo);
            assertTrue(testo.contains("Pre-iscrizione effettuata entro i termini"), testo);
            assertTrue(testo.contains("QUOTA DOVUTA 495,00 €"), testo);
            // Anche nell'email
            String email = documentiService.emailHtml(TipoDocumento.CONFERMA_ISCRIZIONE, corsoId, allievoId, "Genitore");
            assertTrue(email.contains("Opzione: Kit strumentario"), email);
            assertTrue(email.contains("Pre-iscrizione effettuata entro i termini"), email);
            assertTrue(email.contains("Prezzo di listino (Chitarra)"), email);
            assertTrue(email.contains("Quota personalizzata (fratelli iscritti allo stesso corso)"), email);

            // Pre-iscrizione: listino, sconto, variante con il suo importo di pre-iscrizione e opzioni (510 - 15 + 45)
            pagamentoService.impostaTipoQuota(corsoId, allievoId, TipoQuota.PREISCRIZIONE);
            pdf = documentiService.documentoPdf(TipoDocumento.CONFERMA_ISCRIZIONE, corsoId, allievoId);
            try (PDDocument documento = Loader.loadPDF(pdf)) {
                assertEquals(1, documento.getNumberOfPages());
            }
            testo = testo(pdf);
            assertTrue(testo.contains("Variante di prezzo: Chitarra -15,00 €"), testo);
            assertTrue(testo.contains("QUOTA DOVUTA 540,00 €"), testo);

            // Senza sconto la quota del corso, a cui si sommano le opzioni
            pagamentoService.impostaQuota(corsoId, allievoId, null, null);
            testo = testo(documentiService.documentoPdf(TipoDocumento.CONFERMA_ISCRIZIONE, corsoId, allievoId));
            assertTrue(testo.contains("Quota del corso 600,00 €"), testo);
            assertFalse(testo.contains("Prezzo di listino"), testo);
            assertTrue(testo.contains("Variante di prezzo: Chitarra -20,00 €"), testo);
            assertTrue(testo.contains("QUOTA DOVUTA 625,00 €"), testo);
        } finally {
            pagamentoService.impostaQuota(corsoId, allievoId, null, null);
            corsoService.impostaVariante(corsoId, allievoId, null);
            corsoService.opzioni(corsoId).stream().filter(o -> !o.isVariante())
                .forEach(o -> corsoService.impostaOpzione(corsoId, allievoId, o.getId(), false));
            opzioneCorsoRepository.deleteAll(opzioneCorsoRepository.findByCorsoIdOrderById(corsoId));
            it.attocchi.entity.Corso ripristino = corsoService.findById(corsoId);
            ripristino.setPrezzoPreiscrizione(null);
            corsoService.save(ripristino);
        }
    }

    @Test
    void conferma_senzaCodiceFiscaleDellAllievo_senzaLaRiga() throws IOException {
        Iscrizione iscrizione = iscrizione();
        Allievo allievo = allievoService.findById(iscrizione.getAllievo().getId());
        String codiceFiscale = allievo.getCodiceFiscale();
        allievo.setCodiceFiscale(null);
        allievoService.save(allievo);
        try {
            String testo = testo(documentiService.documentoPdf(TipoDocumento.CONFERMA_ISCRIZIONE,
                iscrizione.getCorso().getId(), allievo.getId()));
            assertFalse(testo.contains(codiceFiscale), testo);
            // Resta solo il codice fiscale del genitore
            assertEquals(1, testo.split("Codice fiscale", -1).length - 1, testo);
        } finally {
            allievo.setCodiceFiscale(codiceFiscale);
            allievoService.save(allievo);
        }
    }

    @Test
    void avvisoDatiMancanti_diceACosaServono() {
        Allievo allievo = allievoService.findById(iscrizione().getAllievo().getId());
        allievo.setCodiceFiscale(null);
        assertEquals("Manca codice fiscale di " + allievo.getNomeCompleto() + ": serve per le ricevute",
            DocumentiService.avvisoDatiMancanti(allievo));
        assertNull(DocumentiService.avvisoDatiMancanti(allievo, TipoDocumento.CONFERMA_ISCRIZIONE));
        allievo.setDataNascita(null);
        assertEquals("Mancano codice fiscale e data di nascita di " + allievo.getNomeCompleto() + ": la data di nascita "
            + "serve per conferme e ricevute, il codice fiscale per le ricevute", DocumentiService.avvisoDatiMancanti(allievo));
    }

    @Test
    void scontoApplicato_listinoBarratoScontoEQuotaDovuta() throws IOException {
        Iscrizione iscrizione = iscrizione();
        Long corsoId = iscrizione.getCorso().getId();
        Long allievoId = iscrizione.getAllievo().getId();
        pagamentoService.impostaQuota(corsoId, allievoId, new BigDecimal("450"), "fratelli");
        try {
            String testo = testo(documentiService.documentoPdf(TipoDocumento.CONFERMA_ISCRIZIONE, corsoId, allievoId))
                .replaceAll("\\s+", " ");
            assertTrue(testo.contains("Prezzo di listino del corso 600,00 €"), testo);
            assertTrue(testo.contains("Sconto applicato (fratelli) -150,00 €"), testo);
            assertTrue(testo.contains("QUOTA DOVUTA 450,00 €"), testo);
            assertFalse(testo.contains("solo un riferimento"), testo);
            assertFalse(testo.contains("Pre-iscrizione effettuata"), testo);

            String email = documentiService.emailHtml(TipoDocumento.RICEVUTA, corsoId, allievoId, "Mario Rossi");
            assertTrue(email.contains("<s>600,00 €</s>"));
            assertTrue(email.contains("Sconto applicato (fratelli)"));

            // Personalizzata senza motivo: lo sconto senza nota
            pagamentoService.impostaQuota(corsoId, allievoId, new BigDecimal("500"), null);
            String senzaMotivo = testo(documentiService.documentoPdf(TipoDocumento.CONFERMA_ISCRIZIONE, corsoId, allievoId))
                .replaceAll("\\s+", " ");
            assertTrue(senzaMotivo.contains("Sconto applicato -100,00 €"), senzaMotivo);

            // Pre-iscrizione (510 €): la nota sulla quota è "pre-iscrizione", nell'email e nel PDF
            it.attocchi.entity.Corso corso = corsoService.findById(corsoId);
            corso.setPrezzoPreiscrizione(new BigDecimal("510.00"));
            corsoService.save(corso);
            pagamentoService.impostaTipoQuota(corsoId, allievoId, TipoQuota.PREISCRIZIONE);
            String preiscrizione = documentiService.emailHtml(TipoDocumento.CONFERMA_ISCRIZIONE, corsoId, allievoId, "Mario Rossi");
            assertTrue(preiscrizione.contains("Sconto applicato (pre-iscrizione)"), preiscrizione);
            assertTrue(preiscrizione.contains("-90,00 €"));
            String pdf = testo(documentiService.documentoPdf(TipoDocumento.CONFERMA_ISCRIZIONE, corsoId, allievoId))
                .replaceAll("\\s+", " ");
            assertTrue(pdf.contains("Sconto applicato (pre-iscrizione) -90,00 €"), pdf);
            assertTrue(pdf.contains("QUOTA DOVUTA 510,00 €"), pdf);

            // Personalizzata uguale al listino a chi aveva diritto alla pre-iscrizione: solo la riga della pre-iscrizione
            pagamentoService.impostaQuota(corsoId, allievoId, new BigDecimal("600"), null);
            pagamentoService.impostaDirittoPreiscrizione(corsoId, allievoId, true);
            String diritto = testo(documentiService.documentoPdf(TipoDocumento.RICEVUTA, corsoId, allievoId))
                .replaceAll("\\s+", " ");
            assertTrue(diritto.contains("Pre-iscrizione effettuata entro i termini"), diritto);
            assertFalse(diritto.contains("Sconto"), diritto);
            assertTrue(documentiService.emailHtml(TipoDocumento.RICEVUTA, corsoId, allievoId, "Mario Rossi")
                .contains("Pre-iscrizione effettuata entro i termini"));

            // Quota piena: nessuna riga in più
            pagamentoService.impostaTipoQuota(corsoId, allievoId, TipoQuota.PIENA);
            String piena = testo(documentiService.documentoPdf(TipoDocumento.CONFERMA_ISCRIZIONE, corsoId, allievoId))
                .replaceAll("\\s+", " ");
            assertFalse(piena.contains("Prezzo di listino"), piena);
            assertFalse(piena.contains("Sconto"), piena);
            assertFalse(piena.contains("Pre-iscrizione effettuata"), piena);
            assertTrue(piena.contains("QUOTA DOVUTA 600,00 €"), piena);
        } finally {
            pagamentoService.impostaQuota(corsoId, allievoId, null, null);
            it.attocchi.entity.Corso corso = corsoService.findById(corsoId);
            corso.setPrezzoPreiscrizione(null);
            corsoService.save(corso);
        }
    }

    @Test
    void esempio_templateCompilatiConDatiFittizi() throws IOException {
        String email = documentiService.emailEsempioHtml(TipoDocumento.RICEVUTA, "Prova");
        assertTrue(email.contains("Gentile Prova"));
        assertTrue(email.contains("Anna Esempio"));
        assertTrue(email.contains("350,00 €"));

        String conferma = documentiService.emailEsempioHtml(TipoDocumento.CONFERMA_ISCRIZIONE, "Prova");
        assertTrue(conferma.contains("Anna Esempio"));
        // L'insegnante non è nella conferma
        assertFalse(conferma.contains("Luca Esempio"));
        assertTrue(conferma.contains("190,00 €"));

        String testo = testo(documentiService.documentoEsempioPdf(TipoDocumento.RICEVUTA));
        assertTrue(testo.contains("Ricevuta di pagamento"), testo);
        assertTrue(testo.contains("Maria Esempio"), testo);
        assertTrue(testo.contains("sconto fratelli"), testo);
        assertEquals("ricevuta-corso-di-esempio-anna-esempio.pdf", documentiService.nomeFileEsempio(TipoDocumento.RICEVUTA));

        String prova = documentiService.emailProvaHtml("Prova");
        assertTrue(prova.contains("Gentile Prova"));
        assertTrue(prova.contains("email di prova"));
    }

    @Test
    void conferma_vistaDalGenitoreDelFiglioEDalloStaff() throws IOException {
        it.attocchi.entity.Allievo allievo = allievoService.findByUsername("allievo_canto3").orElseThrow();
        Long cantoId = iscrizione().getCorso().getId();
        DocumentiService.Pdf pdf = documentiService.confermaPer(cantoId, allievo.getId(), "genitore3");
        assertTrue(pdf.nomeFile().startsWith("conferma-iscrizione-"), pdf.nomeFile());
        assertTrue(testo(pdf.contenuto()).contains("Allievo Canto3"));
        assertNotNull(documentiService.confermaPer(cantoId, allievo.getId(), "segreteria"));
        // Un altro genitore, l'insegnante e l'allievo con genitore no
        assertThrows(IllegalArgumentException.class, () -> documentiService.confermaPer(cantoId, allievo.getId(), "genitore1"));
        assertThrows(IllegalArgumentException.class, () -> documentiService.confermaPer(cantoId, allievo.getId(), "insegnante1"));
        assertThrows(IllegalArgumentException.class, () -> documentiService.confermaPer(cantoId, allievo.getId(), "allievo_canto3"));
        assertThrows(IllegalArgumentException.class,
            () -> documentiService.documentoPer(TipoDocumento.RIEPILOGO, cantoId, allievo.getId(), "segreteria"));
    }

    @Test
    void ricevuta_allaFamigliaSoloConPagamenti() {
        // Un'iscrizione dei figli di un genitore con e una senza pagamenti
        List<PagamentoService.RigaPagamento> righe = genitoreService.findAll().stream()
            .flatMap(g -> pagamentoService.righePagamentiDeiFigli(g.getUser().getUsername()).stream())
            .filter(r -> r.corso().isPubblicato())
            .toList();
        PagamentoService.RigaPagamento senza = righe.stream()
            .filter(r -> !pagamentoService.haPagamenti(r.corso().getId(), r.allievo().getId())).findFirst().orElseThrow();
        PagamentoService.RigaPagamento con = righe.stream()
            .filter(r -> pagamentoService.haPagamenti(r.corso().getId(), r.allievo().getId())).findFirst().orElseThrow();
        String genitoreSenza = senza.allievo().getGenitore().getUser().getUsername();
        String genitoreCon = con.allievo().getGenitore().getUser().getUsername();

        assertThrows(IllegalArgumentException.class,
            () -> documentiService.ricevutaPer(senza.corso().getId(), senza.allievo().getId(), genitoreSenza));
        assertNotNull(documentiService.confermaPer(senza.corso().getId(), senza.allievo().getId(), genitoreSenza));
        assertNotNull(documentiService.ricevutaPer(con.corso().getId(), con.allievo().getId(), genitoreCon));
        // Lo staff la vede comunque
        assertNotNull(documentiService.ricevutaPer(senza.corso().getId(), senza.allievo().getId(), "segreteria"));
    }

    @Test
    void allievoAdulto_vedeIPropriPagamentiERiepilogo() throws IOException {
        it.attocchi.entity.Allievo allievo = allievoService.findByUsername("allievo_canto1").orElseThrow();
        it.attocchi.entity.Genitore genitore = allievo.getGenitore();
        Long cantoId = iscrizione().getCorso().getId();
        // Con il genitore: niente pagamenti propri, ricevuta solo al genitore
        assertFalse(allievoService.gestisceDaSe("allievo_canto1"));
        assertTrue(pagamentoService.righePagamentiPropri("allievo_canto1").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> documentiService.ricevutaPer(cantoId, allievo.getId(), "allievo_canto1"));
        allievo.setGenitore(null);
        allievoService.save(allievo);
        try {
            assertTrue(allievoService.gestisceDaSe("allievo_canto1"));
            assertEquals(1, pagamentoService.righePagamentiPropri("allievo_canto1").size());
            assertEquals(0, new BigDecimal("600").compareTo(pagamentoService.situazionePropria("allievo_canto1").orElseThrow().quota()));
            assertEquals(java.util.List.of("2024/2025"), pagamentoService.anniDellAllievo(allievo.getId()));
            assertNotNull(documentiService.confermaPer(cantoId, allievo.getId(), "allievo_canto1"));
            // Senza pagamenti non c'è la ricevuta
            assertThrows(IllegalArgumentException.class, () -> documentiService.ricevutaPer(cantoId, allievo.getId(), "allievo_canto1"));
            // Un altro allievo non vede i suoi documenti
            assertThrows(IllegalArgumentException.class, () -> documentiService.confermaPer(cantoId, allievo.getId(), "allievo_canto2"));

            DocumentiService.Pdf pdf = documentiService.riepilogoAllievoPer(allievo.getId(), "2024/2025", "allievo_canto1");
            assertEquals("riepilogo-pagamenti-allievo-canto1-2024-2025.pdf", pdf.nomeFile());
            String testo = testo(pdf.contenuto()).replaceAll("\\s+", " ");
            assertTrue(testo.contains("Riepilogo pagamenti"), testo);
            assertTrue(testo.contains("Allievo Allievo Canto1"), testo);
            assertTrue(testo.contains("Totale spesa (1 corso)"), testo);
            assertThrows(IllegalArgumentException.class,
                () -> documentiService.riepilogoAllievoPer(allievo.getId(), "2024/2025", "allievo_canto2"));
        } finally {
            it.attocchi.entity.Allievo ripristino = allievoService.findById(allievo.getId());
            ripristino.setGenitore(genitore);
            allievoService.save(ripristino);
        }
    }

    @Test
    void riepilogoFamiglia_corsiDeiFigliConTotaliDellAnno() throws IOException {
        // genitore3: Allievo Canto3 al Corso di Canto e Allievo Chitarra1 al Corso di Chitarra (600 € ciascuno, 2024/2025)
        Long genitoreId = genitoreService.findByUsername("genitore3").orElseThrow().getId();
        assertEquals(List.of("2024/2025"), pagamentoService.anniDellaFamiglia(genitoreId));
        PagamentoService.RigaPagamento chitarra = pagamentoService.righePagamentiDeiFigli("genitore3").stream()
            .filter(r -> r.corso().getNome().equals("Corso di Chitarra")).findFirst().orElseThrow();
        Long corsoId = chitarra.corso().getId();
        Long allievoId = chitarra.allievo().getId();
        Pagamento rata = new Pagamento();
        rata.setData(LocalDate.now());
        rata.setImporto(new BigDecimal("100"));
        rata.setMetodo(MetodoPagamento.CASSA);
        pagamentoService.salva(corsoId, allievoId, rata);
        try {
            PagamentoService.RiepilogoFamiglia riepilogo = pagamentoService.riepilogoFamiglia(genitoreId, "2024/2025");
            assertEquals(2, riepilogo.righe().size());
            assertEquals(0, new BigDecimal("1200").compareTo(riepilogo.quota()));
            assertEquals(0, new BigDecimal("1100").compareTo(riepilogo.residuo()));
            assertTrue(pagamentoService.riepilogoFamiglia(genitoreId, "2023/2024").righe().isEmpty());

            DocumentiService.Pdf pdf = documentiService.riepilogoFamigliaPer(genitoreId, "2024/2025", "genitore3");
            assertEquals("riepilogo-famiglia-genitore3-cognome3-2024-2025.pdf", pdf.nomeFile());
            String testo = testo(pdf.contenuto());
            assertTrue(testo.contains("Riepilogo famiglia"), testo);
            assertTrue(testo.contains("Anno scolastico 2024/2025"), testo);
            assertTrue(testo.contains("Allievo Canto3"), testo);
            assertTrue(testo.contains("Allievo Chitarra1"), testo);
            assertTrue(testo.contains("1.200,00 €"), testo);
            assertTrue(testo.contains("1.100,00 €"), testo);
            // Sotto ogni corso l'anno scolastico, non gli insegnanti
            assertEquals(3, testo.split("Anno scolastico 2024/2025", -1).length - 1, testo);
            assertFalse(testo.contains(chitarra.corso().getNomiInsegnanti()), testo);

            // Admin e segreteria ogni famiglia, il genitore solo la propria
            documentiService.riepilogoFamigliaPer(genitoreId, "2024/2025", "segreteria");
            documentiService.riepilogoFamigliaPer(genitoreId, "2024/2025", "admin");
            assertThrows(IllegalArgumentException.class, () -> documentiService.riepilogoFamigliaPer(genitoreId, "2024/2025", "genitore1"));
            assertThrows(IllegalArgumentException.class, () -> documentiService.riepilogoFamigliaPer(genitoreId, "2024/2025", "insegnante1"));
            assertThrows(IllegalArgumentException.class, () -> documentiService.riepilogoFamigliaPer(-1L, "2024/2025", "admin"));
        } finally {
            pagamentoService.findPagamenti(corsoId, allievoId).forEach(pagamentoService::elimina);
        }
    }

    @Test
    void attestazione_pagamentiDellAnnoSolareDiTuttiICorsi() throws IOException {
        // genitore3: Allievo Chitarra1 al Corso di Chitarra; due rate in anni solari diversi
        PagamentoService.RigaPagamento chitarra = pagamentoService.righePagamentiDeiFigli("genitore3").stream()
            .filter(r -> r.corso().getNome().equals("Corso di Chitarra")).findFirst().orElseThrow();
        Long corsoId = chitarra.corso().getId();
        Long allievoId = chitarra.allievo().getId();
        Pagamento dicembre = rata(LocalDate.of(2024, 12, 15), "150");
        Pagamento gennaio = rata(LocalDate.of(2025, 1, 20), "250");
        pagamentoService.salva(corsoId, allievoId, dicembre);
        pagamentoService.salva(corsoId, allievoId, gennaio);
        // Il contante ("Cassa") non è tracciabile: non entra nella dichiarazione
        Pagamento contanti = rata(LocalDate.of(2025, 2, 1), "70");
        contanti.setMetodo(MetodoPagamento.CASSA);
        pagamentoService.salva(corsoId, allievoId, contanti);
        try {
            PagamentoService.Attestazione attestazione = pagamentoService.attestazione(allievoId, 2025);
            assertTrue(attestazione.inEta());
            assertTrue(attestazione.datiMancanti().isEmpty(), attestazione.datiMancanti().toString());
            assertEquals(1, attestazione.pagamenti().size());
            assertEquals(0, new BigDecimal("250").compareTo(attestazione.totale()));
            assertEquals("genitore3", attestazione.genitore().getUser().getUsername());
            assertEquals(List.of(2025, 2024), pagamentoService.anniDiPagamentoPerAllievo().get(allievoId));

            // Finché lo staff non pubblica il 2025 il genitore non la vede; lo staff sì (i dati demo lo pubblicano all'avvio)
            pubblicazioneDocumentiService.pubblicaAttestazioni(2025, false, LocalDate.now(), "admin");
            assertThrows(IllegalArgumentException.class, () -> documentiService.attestazionePer(allievoId, 2025, "genitore3"));
            documentiService.attestazionePer(allievoId, 2025, "segreteria");
            pubblicazioneDocumentiService.pubblicaAttestazioni(2025, true, LocalDate.now(), "admin");

            DocumentiService.Pdf pdf = documentiService.attestazionePer(allievoId, 2025, "genitore3");
            assertEquals("attestazione-spese-2025-allievo-chitarra1.pdf", pdf.nomeFile());
            String testo = testo(pdf.contenuto());
            // Secondo il fac-simile del vademecum: intestatario, minore con nascita, codice fiscale e residenza, periodo,
            // importo tracciabile in numeri e lettere, requisiti dell'associazione
            assertTrue(testo.contains("Ricevuta spese per corsi musicali"), testo);
            assertTrue(testo.contains("per ragazzi di età compresa tra 5 e 18 anni"), testo);
            assertTrue(testo.contains("il minore"), testo);
            assertTrue(testo.contains("nato a Roma il"), testo);
            assertTrue(testo.contains("nel periodo 2025"), testo);
            assertTrue(testo.contains("modalità tracciabile"), testo);
            assertTrue(testo.contains("duecentocinquanta/00 euro"), testo);
            assertTrue(testo.contains("detrazioni d'imposta del 19%"), testo);
            assertFalse(testo.contains("70,00"), testo);
            assertTrue(testo.contains("il minore Chitarra1 Allievo"), testo);
            assertTrue(testo.contains("importo complessivo di 250,00 €"), testo);
            assertTrue(testo.contains("Genitore3 Cognome3"), testo);
            assertTrue(testo.contains("20/01/2025"), testo);
            assertFalse(testo.contains("15/12/2024"), testo);
            assertTrue(testo.contains("250,00 €"), testo);

            // Admin e segreteria ogni allievo, il genitore solo i figli
            documentiService.attestazionePer(allievoId, 2025, "segreteria");
            assertThrows(IllegalArgumentException.class, () -> documentiService.attestazionePer(allievoId, 2025, "genitore1"));
            assertThrows(IllegalArgumentException.class, () -> documentiService.attestazionePer(allievoId, 2025, "insegnante1"));
        } finally {
            pubblicazioneDocumentiService.pubblicaAttestazioni(2025, false, LocalDate.now(), "admin");
            pagamentoService.findPagamenti(corsoId, allievoId).forEach(pagamentoService::elimina);
        }
    }

    @Test
    void attestazione_intestataAChiIndicaIlGenitore() throws IOException {
        // genitore3 detrae tramite il coniuge: nome, cognome e codice fiscale dell'intestazione; indirizzo del genitore
        PagamentoService.RigaPagamento chitarra = pagamentoService.righePagamentiDeiFigli("genitore3").stream()
            .filter(r -> r.corso().getNome().equals("Corso di Chitarra")).findFirst().orElseThrow();
        Long corsoId = chitarra.corso().getId();
        Long allievoId = chitarra.allievo().getId();
        pagamentoService.salva(corsoId, allievoId, rata(LocalDate.of(2025, 1, 20), "250"));
        pubblicazioneDocumentiService.pubblicaAttestazioni(2025, true, LocalDate.now(), "admin");
        var genitore = genitoreService.findByUsername("genitore3").orElseThrow();
        String codiceFiscale = genitore.getCodiceFiscale();
        try {
            genitore.setIntestazioneNome("Anna");
            genitore.setIntestazioneCodiceFiscale("BNCNNA80A41H501R");
            genitoreService.save(genitore);
            String testo = testo(documentiService.attestazionePer(allievoId, 2025, "genitore3").contenuto());
            // Il cognome non indicato resta quello dell'utente
            assertTrue(testo.contains("Anna Cognome3"), testo);
            assertTrue(testo.contains("BNCNNA80A41H501R"), testo);
            assertFalse(testo.contains("Genitore3 Cognome3"), testo);

            genitore.setIntestazioneCodiceFiscale(null);
            genitoreService.save(genitore);
            assertEquals(List.of("codice fiscale dell'intestatario"), pagamentoService.attestazione(allievoId, 2025).datiMancanti());
        } finally {
            genitore.setIntestazioneNome(null);
            genitore.setCodiceFiscale(codiceFiscale);
            genitoreService.save(genitore);
            pubblicazioneDocumentiService.pubblicaAttestazioni(2025, false, LocalDate.now(), "admin");
            pagamentoService.findPagamenti(corsoId, allievoId).forEach(pagamentoService::elimina);
        }
    }

    @Test
    void tipoNonPubblicato_soloLoStaffVedeIlDocumento() {
        it.attocchi.entity.Allievo allievo = allievoService.findByUsername("allievo_canto3").orElseThrow();
        Long cantoId = iscrizione().getCorso().getId();
        Long genitoreId = genitoreService.findByUsername("genitore3").orElseThrow().getId();
        try {
            pubblicazioneDocumentiService.imposta(TipoDocumento.CONFERMA_ISCRIZIONE, false, "admin");
            pubblicazioneDocumentiService.imposta(TipoDocumento.RIEPILOGO, false, "admin");
            assertThrows(IllegalArgumentException.class, () -> documentiService.confermaPer(cantoId, allievo.getId(), "genitore3"));
            assertThrows(IllegalArgumentException.class, () -> documentiService.riepilogoFamigliaPer(genitoreId, "2024/2025", "genitore3"));
            assertNotNull(documentiService.confermaPer(cantoId, allievo.getId(), "segreteria"));
            assertNotNull(documentiService.riepilogoFamigliaPer(genitoreId, "2024/2025", "segreteria"));
        } finally {
            pubblicazioneDocumentiService.imposta(TipoDocumento.CONFERMA_ISCRIZIONE, true, "admin");
            pubblicazioneDocumentiService.imposta(TipoDocumento.RIEPILOGO, true, "admin");
        }
        assertNotNull(documentiService.confermaPer(cantoId, allievo.getId(), "genitore3"));
    }

    private static Pagamento rata(LocalDate data, String importo) {
        Pagamento rata = new Pagamento();
        rata.setData(data);
        rata.setImporto(new BigDecimal(importo));
        rata.setMetodo(MetodoPagamento.BONIFICO);
        return rata;
    }

    @Test
    void conferma_conIGiorniDelPartecipante() {
        PagamentoService.RigaPagamento chitarra = pagamentoService.righePagamentiDeiFigli("genitore3").stream()
            .filter(r -> r.corso().getNome().equals("Corso di Chitarra")).findFirst().orElseThrow();
        Long corsoId = chitarra.corso().getId();
        Long allievoId = chitarra.allievo().getId();
        assertTrue(documentiService.emailHtml(TipoDocumento.CONFERMA_ISCRIZIONE, corsoId, allievoId, "Prova")
            .contains("con lezione il martedì e sabato"));
        var gruppo = corsoService.salvaGruppo(corsoId, new it.attocchi.entity.GruppoCorso(null, null,
            java.time.DayOfWeek.SATURDAY, java.time.LocalTime.of(10, 0)));
        corsoService.assegnaGruppo(corsoId, allievoId, gruppo.getId());
        try {
            assertTrue(documentiService.emailHtml(TipoDocumento.CONFERMA_ISCRIZIONE, corsoId, allievoId, "Prova")
                .contains("con lezione il sabato alle 10:00."));
        } finally {
            corsoService.assegnaGruppo(corsoId, allievoId, null);
            corsoService.impostaOrario(corsoId, allievoId, null);
            corsoService.eliminaGruppo(gruppo.getId());
        }
    }

    @Test
    void riepilogoCorsi_sezioniDellaDashboardEIscrittiSoloPerLoStaff() throws IOException {
        DocumentiService.Pdf pdf = documentiService.riepilogoCorsiPer("segreteria");
        assertTrue(pdf.nomeFile().startsWith("riepilogo-corsi-attivi-"), pdf.nomeFile());
        String testo = testo(pdf.contenuto()).replaceAll("\\s+", " ");
        assertTrue(testo.contains("Riepilogo dei corsi attivi"), testo);
        assertFalse(testo.contains("Riepilogo generale"), testo);
        assertFalse(testo.contains("Età media"), testo);
        assertTrue(testo.contains("Pagamenti dei corsi attivi"), testo);
        assertTrue(testo.contains("Costo insegnanti previsto"), testo);
        assertTrue(testo.contains("Gruppi dei corsi attivi"), testo);
        assertTrue(testo.contains("Iscritti dei corsi attivi"), testo);
        assertTrue(testo.contains("Corso di Canto"), testo);
        assertTrue(testo.contains("Allievo Canto3"), testo);
        assertTrue(testo.contains("Totale del corso"), testo);
        assertTrue(testo.contains("Pagina 1 di"), testo);
        assertNotNull(documentiService.riepilogoCorsiPer("admin"));
        for (String altri : List.of("insegnante1", "genitore3", "allievo_canto3", "sconosciuto")) {
            assertThrows(IllegalArgumentException.class, () -> documentiService.riepilogoCorsiPer(altri), altri);
        }
    }

    private Iscrizione iscrizione() {
        Corso canto = corsoService.findAll().stream().filter(c -> c.getNome().equals("Corso di Canto")).findFirst().orElseThrow();
        return corsoService.findPartecipanti(canto.getId()).getFirst();
    }

    private static String testo(byte[] pdf) throws IOException {
        assertEquals("%PDF", new String(pdf, 0, 4));
        try (PDDocument documento = Loader.loadPDF(pdf)) {
            // In ordine di posizione: senza, i tratti in grassetto finiscono in fondo alla riga
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            return stripper.getText(documento);
        }
    }
}
