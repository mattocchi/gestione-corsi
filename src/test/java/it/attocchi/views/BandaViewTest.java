package it.attocchi.views;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.textfield.TextField;
import it.attocchi.entity.Musicista;
import it.attocchi.entity.Sezione;
import it.attocchi.repository.MusicistaRepository;
import it.attocchi.repository.UserRepository;
import it.attocchi.service.SezioneService;
import it.attocchi.views.admin.MusicistaView;
import it.attocchi.views.admin.MusicistiView;
import it.attocchi.views.admin.NuovoMusicistaDialog;
import it.attocchi.entity.Allievo;
import it.attocchi.service.AllievoService;
import it.attocchi.service.MusicistaService;
import it.attocchi.views.banda.EventiView;
import it.attocchi.views.banda.EventoFormView;
import it.attocchi.views.banda.EventoView;
import it.attocchi.views.banda.RispostaTocco;
import it.attocchi.views.banda.RisposteTabella;
import it.attocchi.views.banda.EventoPubblicoView;
import it.attocchi.views.banda.AnteprimaEvento;
import com.vaadin.flow.component.html.Anchor;
import it.attocchi.entity.Evento;
import it.attocchi.entity.Risposta;
import it.attocchi.service.AdesioneService;
import it.attocchi.service.EventoService;
import it.attocchi.service.EventoService.DataEvento;
import it.attocchi.service.EventoService.DatiEvento;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.html.H3;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.BigDecimalField;
import it.attocchi.entity.QuotaAssociativa;
import it.attocchi.views.admin.ImpostazioniView;
import it.attocchi.views.admin.QuoteAssociativeScheda;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.html.Span;
import it.attocchi.entity.Tesseramento;
import it.attocchi.entity.MezzoPagamentoQuota;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithUserDetails;

import java.time.Year;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Test browserless delle pagine della banda (musicisti, eventi). */
@SpringBootTest
class BandaViewTest extends SpringBrowserlessTest {

    @Autowired
    private SezioneService sezioneService;

    @Autowired
    private MusicistaRepository musicistaRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventoService eventoService;

    @Autowired
    private AllievoService allievoService;

    @Autowired
    private AdesioneService adesioneService;

    private Evento eventoDiProva() {
        return eventoService.salva(null, new DatiEvento("Concerto di prova", "Teatro", null, null,
            List.of(new DataEvento(LocalDate.now().plusDays(40), Set.of(LocalTime.of(21, 0)))), Map.of()), "admin");
    }

    @Autowired
    private AnteprimaEvento anteprimaEvento;

    @Test
    void anteprima_metaOpenGraphConIlNomeDellEvento() {
        Evento evento = eventoService.salva(null, new DatiEvento("Concerto \"Estate\" & amici", "Teatro", null, null,
            List.of(new DataEvento(LocalDate.now().plusDays(40), Set.of())), Map.of()), "admin");
        try {
            String meta = anteprimaEvento.meta("/evento/" + evento.getCodice()).orElseThrow();
            assertTrue(meta.contains("<meta property=\"og:title\" content=\"Concerto &quot;Estate&quot; &amp; amici\">"), meta);
            assertTrue(meta.contains("og:description"));
            assertTrue(anteprimaEvento.meta("/evento/inesistente").isEmpty());
            assertTrue(anteprimaEvento.meta("/eventi").isEmpty());
        } finally {
            eventoService.elimina(evento.getId(), "admin");
        }
    }

    @Test
    void anonimo_linkPubblicoMostraLEventoEInvitaAdAccedere() {
        Evento evento = eventoDiProva();
        try {
            navigate("evento/" + evento.getCodice(), EventoPubblicoView.class);
            Anchor accedi = find(Anchor.class).withText("Accedi per rispondere").single();
            assertEquals("eventi/" + evento.getId(), accedi.getHref());
            navigate("evento/sbagliato", EventoPubblicoView.class);
            assertFalse(find(Anchor.class).withText("Accedi per rispondere").exists());
        } finally {
            eventoService.elimina(evento.getId(), "admin");
        }
    }

    @Autowired
    private it.attocchi.service.LinkAdesioneService linkAdesioneService;

    @Autowired
    private it.attocchi.service.MusicistaService musicistaService;

    @Autowired
    private it.attocchi.service.LinkRiepilogoService linkRiepilogoService;

    @Test
    @WithUserDetails("roberto.bassi")
    void maestro_creaIlLinkAlRiepilogoInSolaLettura() {
        Evento evento = eventoDiProva();
        try {
            navigate("eventi/" + evento.getId(), EventoView.class);
            test(find(Button.class).withText("Crea il link al riepilogo").single()).click();
            String link = find(TextField.class).withLabel("Link").single().getValue();
            assertTrue(link.contains("/riepilogo-evento/"), link);
            Anchor whatsapp = find(Anchor.class).withText("Manda con WhatsApp").single();
            assertTrue(whatsapp.getHref().startsWith("https://wa.me/?text="));
            // "Copia" accanto a WhatsApp: copia solo l'indirizzo (nel browser); anche per il link del gruppo
            List<Button> copia = find(Button.class).withText("Copia").all();
            assertTrue(copia.stream().anyMatch(b -> link.equals(b.getElement().getAttribute("data-copia"))));
            String gruppo = find(TextField.class).withLabel("Link per il gruppo").single().getValue();
            assertTrue(copia.stream().anyMatch(b -> gruppo.equals(b.getElement().getAttribute("data-copia"))));
            // Ora c'è un link: si può solo crearne uno nuovo
            assertTrue(find(Button.class).withText("Nuovo link al riepilogo").exists());
            String token = link.substring(link.lastIndexOf('/') + 1);
            assertEquals(evento.getId(), linkRiepilogoService.evento(token, LocalDate.now()).orElseThrow().getId());
            // Anteprima su WhatsApp: nome dell'evento, fuori dai motori di ricerca
            String meta = anteprimaEvento.meta("/riepilogo-evento/" + token).orElseThrow();
            assertTrue(meta.contains("Presenze – Concerto di prova"), meta);
            assertTrue(meta.contains("noindex"));
        } finally {
            eventoService.elimina(evento.getId(), "admin");
        }
    }

    @Test
    @WithUserDetails("marta.lodi")
    void staff_nonCondivideIlRiepilogo() {
        Evento evento = eventoDiProva();
        try {
            navigate("eventi/" + evento.getId(), EventoView.class);
            assertFalse(find(Button.class).withText("Crea il link al riepilogo").exists());
        } finally {
            eventoService.elimina(evento.getId(), "admin");
        }
    }

    @Test
    void anonimo_riepilogoInSolaLetturaSenzaLogin() {
        Evento evento = eventoDiProva();
        try {
            Long luigi = musicistaService.perUsername("luigi.berti").orElseThrow().getId();
            adesioneService.correggi(evento.getId(), luigi,
                Map.of(evento.getDate().getFirst().getId(), Risposta.INCERTO), "arrivo tardi", "admin");
            String token = linkRiepilogoService.crea(evento.getId(), "admin");
            navigate("riepilogo-evento/" + token, it.attocchi.views.banda.RiepilogoEventoView.class);
            assertTrue(find(com.vaadin.flow.component.html.H1.class).withText("Concerto di prova").exists());
            var tabella = tabellaRisposte();
            boolean trovato = false;
            for (int i = 0; i < tabella.size(); i++) {
                RisposteTabella.Voce voce = tabella.getRow(i);
                if (!voce.isSezione() && voce.riga().musicista().getId().equals(luigi)) {
                    assertEquals(Risposta.INCERTO, voce.riga().risposta(evento.getDate().getFirst()));
                    assertEquals("arrivo tardi", voce.riga().nota());
                    trovato = true;
                }
            }
            assertTrue(trovato);
            // Sola lettura: niente risposte da toccare, matite o link
            assertFalse(find(RispostaTocco.class).exists());
            assertFalse(find(Button.class).withText("Correggi").exists());

            linkRiepilogoService.crea(evento.getId(), "admin");
            navigate("riepilogo-evento/" + token, it.attocchi.views.banda.RiepilogoEventoView.class);
            assertTrue(find(com.vaadin.flow.component.html.H1.class).withText("Riepilogo non disponibile").exists(),
                "il nuovo link annulla il vecchio");
        } finally {
            eventoService.elimina(evento.getId(), "admin");
        }
    }

    @Test
    void anonimo_linkPersonaleRispondeSenzaLogin() {
        Evento evento = eventoDiProva();
        try {
            Long luigi = musicistaService.perUsername("luigi.berti").orElseThrow().getId();
            String token = linkAdesioneService.crea(evento.getId(), luigi, "admin");
            navigate("evento/" + evento.getCodice() + "?p=" + token, EventoPubblicoView.class);
            // Salvata subito al tocco, il modulo resta per cambiarla
            test(find(Button.class).withText("Presente").single()).click();
            assertTrue(find(Button.class).withText("Incerto").exists());
            var adesione = adesioneService.adesione(evento.getId(), luigi).orElseThrow();
            assertEquals(Risposta.PRESENTE, adesione.getRisposte().values().iterator().next());
            assertEquals("link personale", adesione.getAggiornataDa());

            navigate("evento/" + evento.getCodice() + "?p=sbagliato", EventoPubblicoView.class);
            assertTrue(find(Anchor.class).withText("Accedi per rispondere").exists());
        } finally {
            eventoService.elimina(evento.getId(), "admin");
        }
    }

    @Test
    @WithUserDetails("luigi.berti")
    void musicistaCollegato_linkPubblicoApreLaPaginaDellEvento() {
        Evento evento = eventoDiProva();
        try {
            navigate("evento/" + evento.getCodice(), EventoView.class);
            assertTrue(find(Button.class).withText("Presente").exists());
        } finally {
            eventoService.elimina(evento.getId(), "admin");
        }
    }

    @Test
    @WithUserDetails("luigi.berti")
    @SuppressWarnings("unchecked")
    void musicista_homeConIProssimiEventiELeMiePresenze() {
        navigate(HomeView.class);
        assertTrue(find(com.vaadin.flow.component.card.Card.class).all().stream()
            .anyMatch(c -> String.valueOf(c.getElement().getAttribute("aria-label")).startsWith("Festa patronale")));

        navigate(it.attocchi.views.banda.MiePresenzeView.class);
        com.vaadin.flow.component.select.Select<Integer> anno = find(com.vaadin.flow.component.select.Select.class).single();
        anno.setValue(LocalDate.now().minusDays(30).getYear());
        Grid<AdesioneService.PresenzaEvento> grid = find(Grid.class).single();
        boolean carnevale = false;
        for (int i = 0; i < test(grid).size(); i++) {
            var p = test(grid).getRow(i);
            if (p.evento().getNome().equals("Sfilata di Carnevale")) {
                assertEquals(Risposta.PRESENTE, p.risposta());
                carnevale = true;
            }
        }
        assertTrue(carnevale);

        navigate(GuidaView.class);
        assertTrue(find(com.vaadin.flow.component.markdown.Markdown.class).single().getContent().contains("Le mie presenze"));
    }

    @Test
    @WithUserDetails("roberto.bassi")
    void maestro_creaUnEventoConDateEOrari() {
        navigate(EventiView.class);
        test(find(Button.class).withText("Nuovo evento").single()).click();
        EventoFormView form = find(EventoFormView.class).single();
        Button salva = find(Button.class).from(form).withText("Salva").single();
        // Nome e data obbligatori
        test(salva).click();
        assertInstanceOf(EventoFormView.class, getCurrentView());

        test(find(TextField.class).from(form).withLabel("Nome dell'evento").single()).setValue("Raduno di prova");
        find(DatePicker.class).from(form).withLabel("Data").single().setValue(LocalDate.now().plusDays(50));
        test(find(TextField.class).from(form).withLabel("Orari (facoltativi)").single()).setValue("15, 9.30");
        test(salva).click();
        assertInstanceOf(EventoView.class, getCurrentView());
        Evento creato = eventoService.elenco(LocalDate.now()).stream().filter(e -> e.getNome().equals("Raduno di prova"))
            .findFirst().orElseThrow();
        try {
            assertEquals(List.of(LocalTime.of(9, 30), LocalTime.of(15, 0)), creato.getDate().getFirst().getOrari());
            assertTrue(find(Button.class).withText("Modifica").exists());
            // Nuovo evento: da confermare
            assertEquals(it.attocchi.entity.StatoEvento.DA_CONFERMARE, creato.getStato());
            assertTrue(find(com.vaadin.flow.component.badge.Badge.class)
                .withCondition(b -> "Da confermare".equals(b.getText())).exists());

            // Annullato dal modulo: badge, risposte chiuse, solo il messaggio di annullamento da condividere
            test(find(Button.class).withText("Modifica").single()).click();
            EventoFormView modifica = find(EventoFormView.class).single();
            SegmentedControl stato = find(SegmentedControl.class).from(modifica).single();
            assertEquals(it.attocchi.entity.StatoEvento.DA_CONFERMARE, stato.getValue());
            test(find(Button.class).from(stato).withText("Annullato").single()).click();
            test(find(Button.class).from(modifica).withText("Salva").single()).click();
            assertInstanceOf(EventoView.class, getCurrentView());
            assertTrue(eventoService.trova(creato.getId()).isAnnullato());
            assertTrue(find(com.vaadin.flow.component.badge.Badge.class)
                .withCondition(b -> "Evento annullato".equals(b.getText())).exists());
            Anchor avviso = find(Anchor.class).withText("Avvisa il gruppo su WhatsApp").single();
            assertTrue(avviso.getHref().contains("annullato"), avviso.getHref());
            assertFalse(find(Anchor.class).withText("Condividi su WhatsApp").exists());
        } finally {
            eventoService.elimina(creato.getId(), "admin");
        }
    }

    @Test
    @WithUserDetails("luigi.berti")
    void musicista_rispondeConUnaNotaENonGestisce() {
        Evento evento = eventoDiProva();
        try {
            navigate(EventiView.class);
            assertFalse(find(Button.class).withText("Nuovo evento").exists());
            navigate("eventi/" + evento.getId(), EventoView.class);
            assertFalse(find(Button.class).withText("Modifica").exists());
            assertFalse(find(H3.class).withText("Riepilogo per sezione").exists());
            // Salvata subito: prima la risposta, poi la nota
            test(find(Button.class).withText("Assente").single()).click();
            assertEquals(Risposta.ASSENTE, adesioneService.mia(evento.getId(), "luigi.berti").orElseThrow()
                .getRisposte().values().iterator().next());
            test(find(TextArea.class).withLabel("Nota").single()).setValue("Sono in ferie");
            var adesione = adesioneService.mia(evento.getId(), "luigi.berti").orElseThrow();
            assertEquals(Risposta.ASSENTE, adesione.getRisposte().values().iterator().next());
            assertEquals("Sono in ferie", adesione.getNota());

            // Dalla Home con un tocco sulla card dell'evento: Assente → Presente, senza aprire l'evento
            navigate(HomeView.class);
            RispostaTocco tocco = find(RispostaTocco.class).all().stream()
                .filter(t -> String.valueOf(t.getElement().getAttribute("aria-label"))
                    .startsWith("La tua risposta per Concerto di prova")).findFirst().orElseThrow();
            assertEquals(Risposta.ASSENTE, tocco.getRisposta());
            tocca(tocco);
            assertInstanceOf(HomeView.class, getCurrentView());
            assertEquals(Risposta.PRESENTE, adesioneService.mia(evento.getId(), "luigi.berti").orElseThrow()
                .getRisposte().values().iterator().next());
        } finally {
            eventoService.elimina(evento.getId(), "admin");
        }
    }

    @SuppressWarnings("unchecked")
    private com.vaadin.flow.component.treegrid.TreeGridTester<?, RisposteTabella.Voce> tabellaRisposte() {
        return new com.vaadin.flow.component.treegrid.TreeGridTester<>(
            (com.vaadin.flow.component.treegrid.TreeGrid<RisposteTabella.Voce>)
                find(com.vaadin.flow.component.treegrid.TreeGrid.class).single());
    }

    /** Un tocco su un {@link it.attocchi.views.Tocco}: lo stato successivo, come lo manda il browser. */
    private static void tocca(it.attocchi.views.Tocco tocco) {
        com.vaadin.flow.component.ComponentUtil.fireEvent(tocco,
            new it.attocchi.views.Tocco.ToccoEvent(tocco, true, tocco.getSuccessivo()));
    }

    @Test
    @WithUserDetails("segreteria")
    @SuppressWarnings("unchecked")
    void segreteria_cambiaLeRisposteConUnTocco() {
        Evento evento = eventoDiProva();
        try {
            navigate("eventi/" + evento.getId(), EventoView.class);
            String luigi = "Luigi Berti, " + it.attocchi.views.banda.BandaUI.data(evento.getDate().getFirst());
            // Colonne: Sezione / Musicista, Risposta…
            var tabella = tabellaRisposte();
            java.util.function.Supplier<RispostaTocco> badge = () -> {
                for (int i = 0; i < tabella.size(); i++) {
                    RisposteTabella.Voce voce = tabella.getRow(i);
                    if (!voce.isSezione() && voce.riga().musicista().getUser().getUsername().equals("luigi.berti")) {
                        return (RispostaTocco) tabella.getCellComponent(i, 1);
                    }
                }
                throw new AssertionError("Luigi Berti non trovato");
            };
            assertTrue(badge.get().getElement().getAttribute("aria-label").startsWith(luigi));
            assertTrue(badge.get().getElement().getAttribute("aria-label").contains("nessuna risposta"));
            RispostaTocco toccato = badge.get();
            tocca(toccato);
            tocca(toccato);
            assertEquals(Risposta.INCERTO, badge.get().getRisposta());
            // La riga toccata non si ridisegna (tocchi rapidi sullo stesso badge), l'elenco su smartphone si allinea
            org.junit.jupiter.api.Assertions.assertSame(toccato, badge.get());
            assertEquals(Risposta.INCERTO, find(RispostaTocco.class)
                .from(find(it.attocchi.views.banda.RisposteCompatte.class).single()).all().stream()
                .filter(t -> t.getElement().getAttribute("aria-label").startsWith(luigi)).findFirst().orElseThrow()
                .getRisposta());
            Long luigiId = musicistaRepository.findAll().stream()
                .filter(m -> "luigi.berti".equals(m.getUser().getUsername())).findFirst().orElseThrow().getId();
            assertEquals(Risposta.INCERTO, adesioneService.adesione(evento.getId(), luigiId).orElseThrow()
                .getRisposte().values().iterator().next());
            // La riga della sezione si aggiorna (Clarinetti, prima di Luigi)
            int incerti = 0;
            for (int i = 0; i < tabella.size(); i++) {
                RisposteTabella.Voce voce = tabella.getRow(i);
                if (voce.isSezione() && voce.riepilogo() != null) {
                    incerti += voce.riepilogo().conteggio(evento.getDate().getFirst()).incerti();
                }
            }
            assertEquals(1, incerti);
            // Numero di registro davanti al nome, sezioni chiuse restano chiuse dopo un tocco
            assertTrue(badge.get().getElement().getAttribute("aria-label").startsWith(luigi));
            tocca(badge.get());
            tocca(badge.get());
            assertEquals(Risposta.PRESENTE, badge.get().getRisposta(), "dopo Assente si torna a Presente");
        } finally {
            eventoService.elimina(evento.getId(), "admin");
        }
    }

    @Test
    @WithUserDetails("segreteria")
    @SuppressWarnings("unchecked")
    void segreteria_risposteCompatteSuSmartphoneUnaDataAllaVolta() {
        Evento evento = eventoService.salva(null, new DatiEvento("Processione di prova", null, null, null,
            List.of(new DataEvento(LocalDate.now().plusDays(40), Set.of()),
                new DataEvento(LocalDate.now().plusDays(41), Set.of())), Map.of()), "admin");
        try {
            navigate("eventi/" + evento.getId(), EventoView.class);
            it.attocchi.views.banda.RisposteCompatte compatte =
                find(it.attocchi.views.banda.RisposteCompatte.class).single();
            // Titolo della sezione con presenti sul totale e badge del minimo
            assertTrue(find(Span.class).from(compatte).withText("Clarinetti").exists());
            assertTrue(find(Span.class).from(compatte).withCondition(t -> t.getElement().getTextRecursively().matches("0/\\d+ presenti")).exists());
            java.util.function.Supplier<RispostaTocco> luigi = () -> find(RispostaTocco.class).from(compatte).all().stream()
                .filter(t -> t.getElement().getAttribute("aria-label").startsWith("Luigi Berti")).findFirst().orElseThrow();
            // Prima data: un tocco → Presente, solo per quella data; la riga non si ridisegna (la pagina non salta)
            RispostaTocco toccato = luigi.get();
            tocca(toccato);
            assertEquals(Risposta.PRESENTE, toccato.getRisposta());
            // La tabella su computer si allinea
            var tabella = tabellaRisposte();
            boolean allineata = false;
            for (int i = 0; i < tabella.size(); i++) {
                RisposteTabella.Voce voce = tabella.getRow(i);
                if (!voce.isSezione() && voce.riga().musicista().getUser().getUsername().equals("luigi.berti")) {
                    allineata = ((RispostaTocco) tabella.getCellComponent(i, 1)).getRisposta() == Risposta.PRESENTE;
                }
            }
            assertTrue(allineata);
            org.junit.jupiter.api.Assertions.assertSame(toccato, luigi.get());
            assertTrue(toccato.isAttached());
            assertTrue(find(Span.class).from(compatte).withCondition(t -> t.getElement().getTextRecursively().matches("1/\\d+ presenti")).exists());
            // Il numero dei presenti è uno Span a sé, con il peso del nome della sezione
            assertTrue(find(Span.class).from(compatte).withText("1")
                .withCondition(t -> t.hasClassName("font-(--aura-font-weight-semibold)")).exists());
            // Seconda data dalle schede: ancora senza risposta
            it.attocchi.views.Schede<it.attocchi.entity.EventoData> date =
                find(it.attocchi.views.Schede.class).from(compatte).single();
            date.setValue(eventoService.trova(evento.getId()).getDate().get(1));
            assertEquals(null, luigi.get().getRisposta());
            assertTrue(luigi.get().getElement().getAttribute("aria-label")
                .contains(it.attocchi.views.banda.BandaUI.data(eventoService.trova(evento.getId()).getDate().get(1))));

            // Tocco sul nome: menu con Correggi e Link personale
            Long luigiId = musicistaService.perUsername("luigi.berti").orElseThrow().getId();
            var menu = compatte.menu(luigiId);
            assertEquals("Berti Luigi: correggi o link personale", menu.getTarget().getElement().getAttribute("aria-label"));
            assertEquals(List.of("Correggi", "Link personale"), menu.getItems().stream()
                .map(i -> i.getText()).toList());
            test(menu).open();
            test(menu).clickItem("Correggi");
            assertTrue(find(com.vaadin.flow.component.dialog.Dialog.class).all().stream()
                .anyMatch(d -> "Luigi Berti".equals(d.getHeaderTitle())));
        } finally {
            eventoService.elimina(evento.getId(), "admin");
        }
    }

    @Test
    @WithUserDetails("marta.lodi")
    @SuppressWarnings("unchecked")
    void staff_vedeSoloLeSueSezioniELeCorregge() {
        Evento evento = eventoDiProva();
        try {
            navigate("eventi/" + evento.getId(), EventoView.class);
            assertFalse(find(Button.class).withText("Modifica").exists());
            var tabella = tabellaRisposte();
            // Solo le sue sezioni, nell'ordine configurato, ognuna con i suoi musicisti sotto
            List<String> sezioni = new java.util.ArrayList<>();
            String corrente = null;
            int ultimoNumero = 0;
            for (int i = 0; i < tabella.size(); i++) {
                RisposteTabella.Voce voce = tabella.getRow(i);
                if (voce.isSezione()) {
                    corrente = voce.riepilogo().sezione().getNome();
                    sezioni.add(corrente);
                    ultimoNumero = 0;
                } else {
                    assertEquals(corrente, voce.riga().sezione().getNome());
                    // Nella sezione per numero di registro, scritto davanti al nome
                    int numero = voce.riga().musicista().getNumeroRegistro();
                    assertTrue(numero > ultimoNumero);
                    ultimoNumero = numero;
                    assertTrue(tabella.getCellComponent(i, 0).getElement().getTextRecursively().startsWith(numero + " · "));
                }
            }
            assertEquals(List.of("Clarinetti", "Flauti"), sezioni);
            // Comprimi tutti: restano le sezioni
            test(find(Button.class).withText("Comprimi tutti").single()).click();
            assertEquals(2, tabella.size());
            test(find(Button.class).withText("Espandi tutti").single()).click();
            assertTrue(tabella.size() > 2);
            // Anche la propria risposta
            assertTrue(find(Button.class).withText("Presente").exists());
            // Link per il gruppo e promemoria
            Anchor condividi = find(Anchor.class).withText("Condividi su WhatsApp").single();
            assertTrue(condividi.getHref().startsWith("https://wa.me/?text="));
            assertTrue(condividi.getHref().contains(evento.getCodice()));
        } finally {
            eventoService.elimina(evento.getId(), "admin");
        }
    }

    @Test
    @WithUserDetails("segreteria")
    @SuppressWarnings("unchecked")
    void segreteria_creaUnSocioOnorarioCheNonSuonaConDonazione() {
        try {
            navigate(MusicistiView.class);
            test(find(Button.class).withText("Nuovo associato").single()).click();
            NuovoMusicistaDialog dialog = find(NuovoMusicistaDialog.class).single();
            test(find(TextField.class).from(dialog).withLabel("Nome").single()).setValue("Onorio");
            test(find(TextField.class).from(dialog).withLabel("Cognome").single()).setValue("Onorarioprova");
            test(find(Button.class).from(dialog).withText("Crea nuovo associato").single()).click();
            MusicistaView scheda = find(MusicistaView.class).single();
            // Non suona: le sezioni spariscono e non servono
            Checkbox suona = find(Checkbox.class).from(scheda).withCaption("Suona nella banda").single();
            assertTrue(suona.getValue());
            test(suona).click();
            assertFalse(find(ComboBox.class).from(scheda).withLabel("Sezione principale").exists());
            SegmentedControl tipo = find(SegmentedControl.class).from(scheda).all().getFirst();
            test(find(Button.class).from(tipo).withText("Onorario").single()).click();
            int anno = Year.now().getValue();
            BigDecimalField donazione = find(BigDecimalField.class).from(scheda).withAriaLabel("Donazione " + anno).single();
            test(donazione).setValue(new java.math.BigDecimal("25"));
            assertEquals(java.time.LocalDate.now(),
                find(DatePicker.class).from(scheda).withAriaLabel("Data della donazione " + anno).single().getValue());
            test(find(Button.class).from(scheda).withText("Salva").single()).click();
            assertInstanceOf(MusicistiView.class, getCurrentView());

            Musicista salvato = musicistaRepository.findAll().stream()
                .filter(m -> "Onorarioprova".equals(m.getUser().getCognome())).findFirst().orElseThrow();
            assertFalse(salvato.isSuona());
            assertEquals(it.attocchi.entity.TipoSocio.ONORARIO, salvato.getTipoSocio());
            assertEquals(null, salvato.getSezionePrincipale());
            assertFalse(salvato.getUser().getRoles().contains("MUSICISTA"));
            assertEquals(0, new java.math.BigDecimal("25").compareTo(salvato.donazione(anno).orElseThrow()));
            assertEquals(java.time.LocalDate.now(), salvato.tesseramento(anno).orElseThrow().getDataDonazione());
            assertFalse(salvato.isQuotaVersata(anno));
            assertTrue(salvato.isInRegola(anno));
        } finally {
            musicistaRepository.findAll().stream().filter(m -> "Onorarioprova".equals(m.getUser().getCognome()))
                .forEach(m -> {
                    musicistaRepository.delete(m);
                    userRepository.deleteById(m.getUser().getId());
                });
        }
    }

    @Test
    @WithUserDetails("segreteria")
    @SuppressWarnings("unchecked")
    void segreteria_creaUnMusicistaConSezioneEAssociatoQuestAnno() {
        Sezione oboi = sezioneService.salva(new Sezione("Oboi di prova", 1));
        try {
            navigate(MusicistiView.class);
            test(find(Button.class).withText("Nuovo associato").single()).click();
            // Prima nome e cognome nel dialog: nessuna persona simile, si crea un musicista nuovo
            NuovoMusicistaDialog dialog = find(NuovoMusicistaDialog.class).single();
            test(find(Button.class).from(dialog).withText("Crea nuovo associato").single()).click();
            assertInstanceOf(MusicistiView.class, getCurrentView(), "senza nome e cognome si resta nel dialog");
            test(find(TextField.class).from(dialog).withLabel("Nome").single()).setValue("Olga");
            test(find(TextField.class).from(dialog).withLabel("Cognome").single()).setValue("Oboeprova");
            assertFalse(find(Button.class).from(dialog).withText("Usa questa persona").exists());
            test(find(Button.class).from(dialog).withText("Crea nuovo associato").single()).click();
            MusicistaView scheda = find(MusicistaView.class).single();
            assertEquals("Olga", find(TextField.class).from(scheda).withLabel("Nome").single().getValue());
            assertEquals("Oboeprova", find(TextField.class).from(scheda).withLabel("Cognome").single().getValue());
            // Numero di registro proposto: il primo libero
            assertEquals(musicistaService.prossimoNumeroRegistro(), find(IntegerField.class).from(scheda)
                .withLabel("Numero di registro").single().getValue());
            test(find(TextField.class).from(scheda).withLabel("Luogo di nascita").single()).setValue("Treviso");
            find(DatePicker.class).from(scheda).withLabel("Data di nascita").single()
                .setValue(java.time.LocalDate.of(1985, 6, 1));
            Button salva = find(Button.class).from(scheda).withText("Salva").single();
            // Senza sezione principale si resta sulla scheda
            test(salva).click();
            assertInstanceOf(MusicistaView.class, getCurrentView());

            ComboBox<Sezione> principale = find(ComboBox.class).from(scheda).withLabel("Sezione principale").single();
            principale.setValue(oboi);
            // L'anno corrente è già tesserato; l'anno scorso con la quota versata (che segna anche il tesseramento)
            int anno = Year.now().getValue();
            find(ComboBox.class).from(scheda).withLabel("Aggiungi un anno").single().setValue(anno - 1);
            Checkbox versata = find(Checkbox.class).from(scheda).withAriaLabel("Quota versata " + (anno - 1)).single();
            test(versata).click();
            assertTrue(find(Checkbox.class).from(scheda).withAriaLabel("Tesserato " + (anno - 1)).single().getValue());
            assertEquals(java.time.LocalDate.now(),
                find(DatePicker.class).from(scheda).withAriaLabel("Data del versamento " + (anno - 1)).single().getValue());
            // Mezzo: si sceglie solo con la quota versata. In ordine: tipo di socio, poi per ogni anno (dal più
            // recente) mezzo della quota e mezzo della donazione
            List<SegmentedControl> mezzi = find(SegmentedControl.class).from(scheda).all();
            assertFalse(mezzi.get(1).isEnabled());
            assertFalse(mezzi.get(2).isEnabled(), "mezzo della donazione solo con la donazione");
            test(find(Button.class).from(mezzi.get(3)).withText("PayPal").single()).click();
            test(salva).click();
            assertInstanceOf(MusicistiView.class, getCurrentView());

            Musicista salvato = musicistaRepository.findAll().stream()
                .filter(m -> "Oboeprova".equals(m.getUser().getCognome())).findFirst().orElseThrow();
            assertTrue(salvato.isAttivo());
            assertEquals("oboeprova", salvato.getUser().getUsername().substring(5), "utente creato: olga.oboeprova");
            assertEquals("Treviso", salvato.getLuogoNascita());
            assertEquals(java.time.LocalDate.of(1985, 6, 1), salvato.getDataNascita());
            assertTrue(salvato.isTesserato(Year.now().getValue()));
            assertFalse(salvato.isQuotaVersata(Year.now().getValue()));
            assertTrue(salvato.isQuotaVersata(Year.now().getValue() - 1));
            assertEquals(MezzoPagamentoQuota.PAYPAL, salvato.tesseramento(Year.now().getValue() - 1).orElseThrow().getMezzo());
            assertFalse(salvato.getUser().isEnabled());
            Grid<Musicista> grid = find(Grid.class).single();
            assertTrue(test(grid).size() >= 1);
        } finally {
            musicistaRepository.findAll().stream().filter(m -> "Oboeprova".equals(m.getUser().getCognome()))
                .forEach(m -> {
                    musicistaRepository.delete(m);
                    userRepository.deleteById(m.getUser().getId());
                });
            sezioneService.elimina(oboi.getId(), "admin");
        }
    }

    @Test
    @WithUserDetails("segreteria")
    @SuppressWarnings("unchecked")
    void segreteria_nuovoMusicistaDaUnaPersonaGiaPresente() {
        Sezione oboi = sezioneService.salva(new Sezione("Oboi di prova", 1));
        Allievo allievo = allievoService.creaRapido("Ottavio", "Doppioprova", null, null);
        allievo.setDataNascita(LocalDate.of(2009, 9, 9));
        allievo.setLuogoNascita("Padova");
        allievoService.save(allievo);
        Long userId = allievo.getUser().getId();
        try {
            navigate(MusicistiView.class);
            test(find(Button.class).withText("Nuovo associato").single()).click();
            NuovoMusicistaDialog dialog = find(NuovoMusicistaDialog.class).single();
            // Basta una parte del nome, anche invertito
            test(find(TextField.class).from(dialog).withLabel("Nome").single()).setValue("doppio");
            test(find(TextField.class).from(dialog).withLabel("Cognome").single()).setValue("ottav");
            assertTrue(find(Span.class).from(dialog)
                .withCondition(t -> t.getText().equals("Ottavio Doppioprova · Allievo · nascita 09/09/2009")).exists());
            test(find(Button.class).from(dialog).withAriaLabel("Usa questa persona Ottavio Doppioprova").single()).click();

            MusicistaView scheda = find(MusicistaView.class).single();
            TextField username = find(TextField.class).from(scheda).withLabel("Username").single();
            assertEquals(allievo.getUser().getUsername(), username.getValue());
            assertTrue(username.isReadOnly());
            assertEquals("Padova", find(TextField.class).from(scheda).withLabel("Luogo di nascita").single().getValue());
            assertTrue(find(Span.class).from(scheda).withCondition(t -> t.getText().startsWith("Persona già presente (Allievo)")).exists());
            find(ComboBox.class).from(scheda).withLabel("Sezione principale").single().setValue(oboi);
            test(find(Button.class).from(scheda).withText("Salva").single()).click();
            assertInstanceOf(MusicistiView.class, getCurrentView());

            Musicista salvato = musicistaRepository.findByUserId(userId).orElseThrow();
            assertEquals(LocalDate.of(2009, 9, 9), salvato.getDataNascita());
            assertTrue(salvato.getUser().getRoles().containsAll(Set.of("ALLIEVO", "MUSICISTA")));
            assertEquals(1, userRepository.findAll().stream().filter(u -> "Doppioprova".equals(u.getCognome())).count(),
                "nessun utente in più");

            // Ora è già musicista: il dialog propone di aprire la sua scheda
            test(find(Button.class).withText("Nuovo associato").single()).click();
            dialog = find(NuovoMusicistaDialog.class).single();
            test(find(TextField.class).from(dialog).withLabel("Cognome").single()).setValue("Doppioprova");
            assertTrue(find(Span.class).from(dialog)
                .withCondition(t -> t.getText().startsWith("Ottavio Doppioprova · Allievo, Musicista")).exists());
            test(find(Button.class).from(dialog).withAriaLabel("Apri la scheda Ottavio Doppioprova").single()).click();
            assertEquals("Ottavio Doppioprova", find(MusicistaView.class).single().getPageTitle());
        } finally {
            musicistaRepository.findByUserId(userId).ifPresent(m -> musicistaService.elimina(m.getId(), "admin"));
            allievoService.delete(allievoService.findById(allievo.getId()));
            userRepository.deleteById(userId);
            sezioneService.elimina(oboi.getId(), "admin");
        }
    }

    @Test
    @WithUserDetails("segreteria")
    @SuppressWarnings("unchecked")
    void segreteria_musicistiOrdinatiPerNomeCognomeRegistroESezione() {
        navigate(MusicistiView.class);
        Select<MusicistiView.Ordinamento> ordina = find(Select.class).withAriaLabel("Ordina per").single();
        assertEquals(MusicistiView.Ordinamento.SEZIONE, ordina.getValue());
        Grid<Musicista> grid = find(Grid.class).single();
        java.util.function.Supplier<List<Musicista>> righe = () -> {
            List<Musicista> elenco = new java.util.ArrayList<>();
            for (int i = 0; i < test(grid).size(); i++) {
                elenco.add(test(grid).getRow(i));
            }
            return elenco;
        };
        // Per sezione: nell'ordine configurato delle sezioni
        List<Integer> ordini = righe.get().stream().filter(m -> m.getSezionePrincipale() != null)
            .map(m -> m.getSezionePrincipale().getOrdine()).toList();
        assertEquals(ordini.stream().sorted().toList(), ordini);

        ordina.setValue(MusicistiView.Ordinamento.NOME);
        List<String> nomi = righe.get().stream().map(m -> m.getUser().getNome().toLowerCase()).toList();
        assertEquals(nomi.stream().sorted().toList(), nomi);
        assertEquals("Aldo Monti", test(grid).getCellText(0, 1));

        ordina.setValue(MusicistiView.Ordinamento.COGNOME);
        List<String> cognomi = righe.get().stream().map(m -> m.getUser().getCognome().toLowerCase()).toList();
        assertEquals(cognomi.stream().sorted().toList(), cognomi);
        assertTrue(test(grid).getCellText(0, 1).startsWith(test(grid).getRow(0).getUser().getCognome()));

        ordina.setValue(MusicistiView.Ordinamento.REGISTRO);
        List<Integer> numeri = righe.get().stream().map(Musicista::getNumeroRegistro).filter(n -> n != null).toList();
        assertEquals(numeri.stream().sorted().toList(), numeri);
        assertTrue(numeri.size() >= 9, "musicisti demo numerati");
    }

    @Test
    @WithUserDetails("segreteria")
    @SuppressWarnings("unchecked")
    void segreteria_quoteAssociativeInImpostazioni() {
        navigate(ImpostazioniView.QUOTE_ASSOCIATIVE, ImpostazioniView.class);
        QuoteAssociativeScheda scheda = find(QuoteAssociativeScheda.class).single();
        Grid<QuotaAssociativa> grid = find(Grid.class).from(scheda).single();
        assertEquals(Year.now().getValue(), test(grid).getRow(0).getAnno());
        assertEquals("15,00 €", test(grid).getCellText(0, 1));
        test(find(Button.class).from(scheda).withText("Nuova quota").single()).click();
        IntegerField anno = find(IntegerField.class).withLabel("Anno").single();
        assertEquals(Year.now().getValue() + 1, anno.getValue(), "proposto l'anno dopo con lo stesso importo");
        assertEquals(0, new java.math.BigDecimal("15").compareTo(
            find(BigDecimalField.class).withLabel("Importo").single().getValue()));
    }

    @Test
    @WithUserDetails("segreteria")
    @SuppressWarnings("unchecked")
    void segreteria_musicistiConTesseramentoEQuotaDellAnno() {
        int anno = Year.now().getValue();
        Musicista luigi = musicistaRepository.findByUserUsername("luigi.berti").orElseThrow();
        Map<Integer, Tesseramento> prima = new java.util.HashMap<>(luigi.getTesseramenti());
        luigi.getTesseramenti().put(anno, new Tesseramento(true, LocalDate.now(), MezzoPagamentoQuota.PAYPAL));
        musicistaRepository.save(luigi);
        try {
            navigate(MusicistiView.class);
            Grid<Musicista> grid = find(Grid.class).single();
            ComboBox<Integer> filtroAnno = find(ComboBox.class).withAriaLabel("Anno del tesseramento").single();
            assertEquals(anno, filtroAnno.getValue());
            Span riepilogo = find(Span.class).withCondition(t -> t.getText().startsWith("Quota " + anno + ": 15,00 €")).single();
            assertTrue(riepilogo.getText().contains("Versata da "), riepilogo.getText());

            Select<MusicistiView.FiltroQuota> filtroQuota = find(Select.class)
                .withAriaLabel("Filtra per quota associativa").single();
            filtroQuota.setValue(MusicistiView.FiltroQuota.DA_VERSARE);
            for (int r = 0; r < test(grid).size(); r++) {
                Musicista m = test(grid).getRow(r);
                assertTrue(m.isTesserato(anno) && !m.isQuotaVersata(anno), m.getNomeCompleto());
            }
            filtroQuota.setValue(MusicistiView.FiltroQuota.VERSATA);
            assertTrue(java.util.stream.IntStream.range(0, test(grid).size())
                .anyMatch(r -> test(grid).getRow(r).getUser().getUsername().equals("luigi.berti")));
            assertTrue(riepilogo.getText().contains("PayPal "), riepilogo.getText());
            Select<MezzoPagamentoQuota> filtroMezzo = find(Select.class)
                .withAriaLabel("Filtra per mezzo di pagamento").single();
            filtroMezzo.setValue(MezzoPagamentoQuota.PAYPAL);
            assertTrue(test(grid).size() >= 1);
            for (int r = 0; r < test(grid).size(); r++) {
                assertEquals(MezzoPagamentoQuota.PAYPAL, test(grid).getRow(r).tesseramento(anno).orElseThrow().getMezzo());
            }
        } finally {
            Musicista riletto = musicistaRepository.findByUserUsername("luigi.berti").orElseThrow();
            riletto.setTesseramenti(prima);
            musicistaRepository.save(riletto);
        }
    }

    /** Socio onorario che non suona, con una donazione quest'anno (per i test dell'elenco degli associati). */
    private Musicista socioOnorario() {
        Musicista socio = new Musicista();
        socio.setSuona(false);
        socio.setTipoSocio(it.attocchi.entity.TipoSocio.ONORARIO);
        Tesseramento tesseramento = new Tesseramento(false, null);
        tesseramento.setImportoDonazione(new java.math.BigDecimal("30"));
        socio.getTesseramenti().put(Year.now().getValue(), tesseramento);
        it.attocchi.entity.User user = new it.attocchi.entity.User();
        user.setNome("Ornella");
        user.setCognome("Onorariaelenco");
        return musicistaService.salva(socio, user, null);
    }

    private void eliminaSocio(Musicista socio) {
        musicistaRepository.deleteById(socio.getId());
        userRepository.deleteById(socio.getUser().getId());
    }

    @Test
    @WithUserDetails("segreteria")
    @SuppressWarnings("unchecked")
    void segreteria_associatiFiltratiPerSuonaTipoInRegolaEDonazione() {
        Musicista socio = socioOnorario();
        try {
            navigate(MusicistiView.class);
            Grid<Musicista> grid = find(Grid.class).single();
            java.util.function.Predicate<Musicista> eSocio = m -> m.getId().equals(socio.getId());
            java.util.function.Supplier<List<Musicista>> righe = () -> java.util.stream.IntStream
                .range(0, test(grid).size()).mapToObj(r -> test(grid).getRow(r)).toList();
            assertTrue(righe.get().stream().anyMatch(eSocio), "admin e segreteria vedono anche chi non suona");

            Select<MusicistiView.FiltroSuona> suona = find(Select.class).withAriaLabel("Filtra per chi suona nella banda").single();
            suona.setValue(MusicistiView.FiltroSuona.SUONA);
            assertTrue(righe.get().stream().allMatch(Musicista::isSuona));
            suona.setValue(MusicistiView.FiltroSuona.NON_SUONA);
            assertTrue(righe.get().stream().anyMatch(eSocio));
            assertTrue(righe.get().stream().noneMatch(Musicista::isSuona));
            suona.clear();

            Select<it.attocchi.entity.TipoSocio> tipo = find(Select.class).withAriaLabel("Filtra per tipo di socio").single();
            tipo.setValue(it.attocchi.entity.TipoSocio.ONORARIO);
            assertTrue(righe.get().stream().anyMatch(eSocio));
            assertTrue(righe.get().stream().allMatch(m -> m.getTipoSocio() == it.attocchi.entity.TipoSocio.ONORARIO));
            tipo.clear();

            Select<MusicistiView.FiltroAttivo> attivi = find(Select.class).withAriaLabel("Filtra per stato").single();
            attivi.setValue(MusicistiView.FiltroAttivo.NON_ATTIVI);
            assertTrue(righe.get().stream().noneMatch(Musicista::isAttivo));
            attivi.clear();

            int anno = Year.now().getValue();
            Select<MusicistiView.FiltroQuota> quota = find(Select.class).withAriaLabel("Filtra per quota associativa").single();
            quota.setValue(MusicistiView.FiltroQuota.IN_REGOLA);
            assertTrue(righe.get().stream().anyMatch(eSocio), "l'onorario attivo è in regola senza quota");
            assertTrue(righe.get().stream().allMatch(m -> m.isInRegola(anno)));
            quota.setValue(MusicistiView.FiltroQuota.DA_VERSARE);
            assertTrue(righe.get().stream().noneMatch(eSocio), "l'onorario non deve la quota");
            quota.setValue(MusicistiView.FiltroQuota.CON_DONAZIONE);
            assertTrue(righe.get().stream().anyMatch(eSocio));
            assertTrue(righe.get().stream().allMatch(m -> m.donazione(anno).isPresent()));

            Span riepilogo = find(Span.class).withCondition(t -> t.getText().startsWith("Quota " + anno)).single();
            assertTrue(riepilogo.getText().contains("in regola"), riepilogo.getText());
            assertTrue(riepilogo.getText().contains("Donazioni "), riepilogo.getText());
        } finally {
            eliminaSocio(socio);
        }
    }

    @Test
    @WithUserDetails("roberto.bassi")
    @SuppressWarnings("unchecked")
    void maestro_vedeSoloGliAssociatiCheSuonano() {
        Musicista socio = socioOnorario();
        try {
            navigate(MusicistiView.class);
            Grid<Musicista> grid = find(Grid.class).single();
            assertTrue(test(grid).size() > 0);
            for (int r = 0; r < test(grid).size(); r++) {
                assertTrue(test(grid).getRow(r).isSuona(), test(grid).getRow(r).getNomeCompleto());
            }
            assertFalse(find(Select.class).withAriaLabel("Filtra per chi suona nella banda").exists());
            assertTrue(find(Select.class).withAriaLabel("Filtra per stato").exists());
        } finally {
            eliminaSocio(socio);
        }
    }

    @Test
    @WithUserDetails("marta.lodi")
    void staff_musicistiSenzaTesseramentoNeQuote() {
        navigate(MusicistiView.class);
        assertFalse(find(Select.class).withAriaLabel("Filtra per quota associativa").exists());
        assertFalse(find(Span.class).withCondition(t -> t.getText().startsWith("Quota ")).exists());
    }

    @Test
    @WithUserDetails("luigi.berti")
    void musicista_profiloConAnagraficaETesseramentoInSolaLettura() {
        Musicista prima = musicistaRepository.findByUserUsername("luigi.berti").orElseThrow();
        String luogoPrima = prima.getLuogoNascita();
        try {
            navigate(ProfiloView.class);
            assertEquals("Marta Lodi (principale)",
                find(TextField.class).withLabel("Staff della tua sezione").single().getValue());
            test(find(TextField.class).withLabel("Luogo di nascita").single()).setValue("Castelfranco Veneto");
            test(find(Button.class).withText("Salva").single()).click();
            assertEquals("Castelfranco Veneto",
                musicistaRepository.findByUserUsername("luigi.berti").orElseThrow().getLuogoNascita());

            int anno = Year.now().getValue();
            Checkbox tesserato = find(Checkbox.class).withAriaLabel("Tesserato " + anno).single();
            assertTrue(tesserato.getValue());
            assertTrue(tesserato.isReadOnly());
            assertFalse(find(ComboBox.class).withLabel("Aggiungi un anno").exists(), "niente anni da aggiungere");
            assertTrue(find(TextField.class).withLabel("Sezione principale").single().isReadOnly());
        } finally {
            Musicista dopo = musicistaRepository.findByUserUsername("luigi.berti").orElseThrow();
            dopo.setLuogoNascita(luogoPrima);
            musicistaRepository.save(dopo);
        }
    }
}
