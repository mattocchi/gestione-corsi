package it.attocchi.service;

import it.attocchi.entity.Evento;
import it.attocchi.entity.EventoData;
import it.attocchi.entity.Musicista;
import it.attocchi.entity.Risposta;
import it.attocchi.entity.Sezione;
import it.attocchi.entity.User;
import it.attocchi.repository.AdesioneRepository;
import it.attocchi.repository.UserRepository;
import it.attocchi.service.AdesioneService.Prospetto;
import it.attocchi.service.AdesioneService.RiepilogoSezione;
import it.attocchi.service.EventoService.DataEvento;
import it.attocchi.service.EventoService.DatiEvento;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class AdesioneServiceTest {

    private static final LocalDate PRIMA = LocalDate.of(2030, 9, 7);
    private static final LocalDate SECONDA = PRIMA.plusDays(1);
    private static final LocalDate OGGI = PRIMA.minusDays(10);

    @Autowired private AdesioneService adesioneService;
    @Autowired private EventoService eventoService;
    @Autowired private MusicistaService musicistaService;
    @Autowired private SezioneService sezioneService;
    @Autowired private UserService userService;
    @Autowired private UserRepository userRepository;
    @Autowired private AdesioneRepository adesioneRepository;

    private Sezione clarinetti;
    private Sezione sax;
    private User staff;
    private Musicista carlo;
    private Musicista sara;
    private Musicista inattivo;
    private Evento evento;
    private final List<Long> utenti = new ArrayList<>();

    private User utente(String username, String ruolo) {
        User user = new User();
        user.setUsername(username);
        user.setNome(username);
        user.setCognome("Prova");
        user.getRoles().add(ruolo);
        User salvato = userService.save(user, "password1");
        utenti.add(salvato.getId());
        return salvato;
    }

    private Musicista musicista(String username, Sezione principale, Sezione secondaria, boolean attivo) {
        Musicista m = new Musicista();
        m.setSezionePrincipale(principale);
        if (secondaria != null) {
            m.getSezioniSecondarie().add(secondaria);
        }
        m.setAttivo(attivo);
        User user = new User();
        user.setUsername(username);
        user.setNome(username);
        user.setCognome("Prova");
        Musicista salvato = musicistaService.salva(m, user, "password1");
        utenti.add(salvato.getUser().getId());
        return salvato;
    }

    @BeforeEach
    void prepara() {
        clarinetti = sezioneService.salva(new Sezione("Clarinetti prova", 2));
        sax = sezioneService.salva(new Sezione("Sax prova", 1));
        staff = utente("staff.adesioni", "STAFF");
        clarinetti.setStaff(new HashSet<>(Set.of(staff)));
        clarinetti = sezioneService.salva(clarinetti);
        carlo = musicista("carlo.adesioni", clarinetti, sax, true);
        sara = musicista("sara.adesioni", sax, null, true);
        inattivo = musicista("ivo.adesioni", clarinetti, null, false);
        evento = eventoService.salva(null, new DatiEvento("Processione prova", null, null, null,
            List.of(new DataEvento(PRIMA, Set.of()), new DataEvento(SECONDA, Set.of())), Map.of(sax.getId(), 2)), "admin");
    }

    @AfterEach
    void pulisci() {
        eventoService.elimina(evento.getId(), "admin");
        for (Musicista m : List.of(carlo, sara, inattivo)) {
            musicistaService.elimina(m.getId(), "admin");
        }
        clarinetti.setStaff(new HashSet<>());
        sezioneService.salva(clarinetti);
        utenti.forEach(userRepository::deleteById);
        sezioneService.elimina(clarinetti.getId(), "admin");
        sezioneService.elimina(sax.getId(), "admin");
    }

    private Map<Long, Risposta> risposte(Risposta prima, Risposta seconda) {
        List<EventoData> date = eventoService.trova(evento.getId()).getDate();
        Map<Long, Risposta> risposte = new java.util.HashMap<>();
        if (prima != null) {
            risposte.put(date.get(0).getId(), prima);
        }
        if (seconda != null) {
            risposte.put(date.get(1).getId(), seconda);
        }
        return risposte;
    }

    @Test
    void rispondi_soloMusicistiAttiviFinoAllaChiusura() {
        adesioneService.rispondi(evento.getId(), "carlo.adesioni", risposte(Risposta.PRESENTE, Risposta.INCERTO),
            " ci sono se suoniamo alle 15:30 ", OGGI);
        var mia = adesioneService.mia(evento.getId(), "carlo.adesioni").orElseThrow();
        assertEquals("ci sono se suoniamo alle 15:30", mia.getNota());
        assertEquals(2, mia.getRisposte().size());
        assertEquals("carlo.adesioni", mia.getAggiornataDa());

        assertThrows(IllegalStateException.class, () -> adesioneService.rispondi(evento.getId(), "ivo.adesioni",
            risposte(Risposta.PRESENTE, null), null, OGGI));
        assertThrows(IllegalStateException.class, () -> adesioneService.rispondi(evento.getId(), "admin",
            risposte(Risposta.PRESENTE, null), null, OGGI));
        // Senza termine si chiude il giorno prima dell'ultima data
        assertThrows(IllegalStateException.class, () -> adesioneService.rispondi(evento.getId(), "carlo.adesioni",
            risposte(Risposta.ASSENTE, null), null, SECONDA));
    }

    @Test
    void eventoAnnullato_risposteChiuseEVisibiliSenzaSollecitiNePromemoria() {
        assertEquals(it.attocchi.entity.StatoEvento.DA_CONFERMARE, eventoService.trova(evento.getId()).getStato(),
            "un evento nuovo è da confermare");
        adesioneService.rispondi(evento.getId(), "carlo.adesioni", risposte(Risposta.PRESENTE, Risposta.PRESENTE), null, OGGI);
        assertEquals(1, AdesioneService.daRicordare(adesioneService.prospetto(evento.getId(), "admin"), OGGI).size());
        assertTrue(AdesioneService.daSollecitare(adesioneService.prospetto(evento.getId(), "admin"), OGGI).stream()
            .anyMatch(r -> r.musicista().getId().equals(sara.getId())), "sara non ha risposto");

        DatiEvento dati = new DatiEvento("Processione prova", null, null, null,
            List.of(new DataEvento(PRIMA, Set.of()), new DataEvento(SECONDA, Set.of())), Map.of(sax.getId(), 2));
        assertThrows(IllegalStateException.class, () -> eventoService.salva(evento.getId(), dati,
            it.attocchi.entity.StatoEvento.ANNULLATO, "carlo.adesioni"), "solo chi gestisce gli eventi");
        eventoService.salva(evento.getId(), dati, it.attocchi.entity.StatoEvento.ANNULLATO, "admin");
        Evento annullato = eventoService.trova(evento.getId());
        assertTrue(annullato.isAnnullato());
        assertEquals("L'evento è annullato: non si raccolgono più risposte", adesioneService
            .motivoPerNonRispondere(annullato, musicistaService.perUsername("sara.adesioni"), OGGI));
        assertThrows(IllegalStateException.class, () -> adesioneService.rispondi(evento.getId(), "sara.adesioni",
            risposte(Risposta.PRESENTE, null), null, OGGI));
        var prospetto = adesioneService.prospetto(evento.getId(), "admin");
        assertTrue(prospetto.righe().stream().anyMatch(r -> r.musicista().getId().equals(carlo.getId()) && r.haRisposto()),
            "le adesioni raccolte restano visibili");
        assertTrue(AdesioneService.daRicordare(prospetto, OGGI).isEmpty());
        assertTrue(AdesioneService.daSollecitare(prospetto, OGGI).isEmpty());
        // Lo stato resta se si salva senza indicarlo
        eventoService.salva(evento.getId(), dati, "admin");
        assertTrue(eventoService.trova(evento.getId()).isAnnullato());
    }

    @Test
    void correggi_staffSoloDelleSueSezioniAncheDopoLaChiusura() {
        adesioneService.correggi(evento.getId(), carlo.getId(), risposte(Risposta.ASSENTE, null), null, "staff.adesioni");
        assertEquals("staff.adesioni", adesioneService.mia(evento.getId(), "carlo.adesioni").orElseThrow().getAggiornataDa());
        assertThrows(IllegalStateException.class, () -> adesioneService.correggi(evento.getId(), sara.getId(),
            risposte(Risposta.ASSENTE, null), null, "staff.adesioni"));
        assertThrows(IllegalStateException.class, () -> adesioneService.correggi(evento.getId(), carlo.getId(),
            risposte(Risposta.ASSENTE, null), null, "carlo.adesioni"));

        // Sezione nell'evento: solo una delle sue
        adesioneService.impostaSezione(evento.getId(), carlo.getId(), sax.getId(), "staff.adesioni");
        assertEquals(sax, adesioneService.mia(evento.getId(), "carlo.adesioni").orElseThrow().getSezioneEffettiva());
        assertThrows(IllegalArgumentException.class,
            () -> adesioneService.impostaSezione(evento.getId(), sara.getId(), clarinetti.getId(), "admin"));
        // Ora è nei sax: lo staff dei clarinetti non lo corregge più, il maestro sì
        assertThrows(IllegalStateException.class, () -> adesioneService.correggi(evento.getId(), carlo.getId(),
            risposte(Risposta.PRESENTE, null), null, "staff.adesioni"));
        adesioneService.impostaSezione(evento.getId(), carlo.getId(), clarinetti.getId(), "segreteria");
        assertNull(adesioneService.mia(evento.getId(), "carlo.adesioni").orElseThrow().getSezione());
    }

    @Test
    void impostaRisposta_unToccoSalvaLaRispostaSceltaETieneIlResto() {
        List<EventoData> date = eventoService.trova(evento.getId()).getDate();
        Long prima = date.get(0).getId();
        Long seconda = date.get(1).getId();
        adesioneService.rispondi(evento.getId(), "carlo.adesioni", risposte(null, Risposta.ASSENTE), "nota", OGGI);

        // Correzione: la risposta scelta (anche la stessa due volte, es. tocchi ripetuti); l'altra data e la nota restano
        adesioneService.impostaRisposta(evento.getId(), carlo.getId(), prima, Risposta.INCERTO, "staff.adesioni");
        adesioneService.impostaRisposta(evento.getId(), carlo.getId(), prima, Risposta.PRESENTE, "admin");
        adesioneService.impostaRisposta(evento.getId(), carlo.getId(), prima, Risposta.PRESENTE, "admin");
        var adesione = adesioneService.mia(evento.getId(), "carlo.adesioni").orElseThrow();
        assertEquals(Risposta.PRESENTE, adesione.getRisposte().get(prima));
        assertEquals(Risposta.ASSENTE, adesione.getRisposte().get(seconda));
        assertEquals("nota", adesione.getNota());
        assertEquals("admin", adesione.getAggiornataDa());
        assertThrows(IllegalArgumentException.class,
            () -> adesioneService.impostaRisposta(evento.getId(), carlo.getId(), prima, null, "admin"));
        // Lo staff solo nelle sue sezioni, il musicista non corregge gli altri
        assertThrows(IllegalStateException.class,
            () -> adesioneService.impostaRisposta(evento.getId(), sara.getId(), prima, Risposta.PRESENTE, "staff.adesioni"));
        assertThrows(IllegalStateException.class,
            () -> adesioneService.impostaRisposta(evento.getId(), sara.getId(), prima, Risposta.PRESENTE, "carlo.adesioni"));

        // Il musicista per sé, fino alla chiusura; l'inattivo no
        adesioneService.impostaMiaRisposta(evento.getId(), "sara.adesioni", seconda, Risposta.INCERTO, OGGI);
        assertEquals(Risposta.INCERTO, adesioneService.mia(evento.getId(), "sara.adesioni").orElseThrow()
            .getRisposte().get(seconda));
        assertThrows(IllegalStateException.class,
            () -> adesioneService.impostaMiaRisposta(evento.getId(), "sara.adesioni", seconda, Risposta.PRESENTE, SECONDA));
        assertThrows(IllegalStateException.class,
            () -> adesioneService.impostaMiaRisposta(evento.getId(), "ivo.adesioni", seconda, Risposta.PRESENTE, OGGI));
        assertThrows(IllegalArgumentException.class,
            () -> adesioneService.impostaMiaRisposta(evento.getId(), "sara.adesioni", -1L, Risposta.PRESENTE, OGGI));
    }

    @Test
    void prospetto_conteggiPerSezioneMinimiEVisibilitaDelloStaff() {
        adesioneService.rispondi(evento.getId(), "carlo.adesioni", risposte(Risposta.PRESENTE, Risposta.ASSENTE), null, OGGI);
        adesioneService.rispondi(evento.getId(), "sara.adesioni", risposte(Risposta.PRESENTE, Risposta.INCERTO), null, OGGI);
        EventoData prima = eventoService.trova(evento.getId()).getDate().get(0);

        Prospetto tutto = adesioneService.prospetto(evento.getId(), "admin");
        RiepilogoSezione cl = tutto.sezioni().stream().filter(s -> s.sezione().equals(clarinetti)).findFirst().orElseThrow();
        RiepilogoSezione sx = tutto.sezioni().stream().filter(s -> s.sezione().equals(sax)).findFirst().orElseThrow();
        assertEquals(1, cl.conteggio(prima).presenti());
        assertEquals(0, cl.conteggio(prima).senzaRisposta(), "l'inattivo senza risposta non conta");
        assertEquals(2, cl.minimo());
        assertTrue(cl.sottoMinimo(prima));
        assertEquals(2, sx.minimo(), "minimo dell'evento al posto di quello della sezione");
        assertTrue(sx.sottoMinimo(prima));

        Prospetto delloStaff = adesioneService.prospetto(evento.getId(), "staff.adesioni");
        assertEquals(List.of(clarinetti), delloStaff.sezioni().stream().map(RiepilogoSezione::sezione).toList());
        assertTrue(delloStaff.righe().stream().allMatch(r -> clarinetti.equals(r.sezione())));
        assertThrows(IllegalStateException.class, () -> adesioneService.prospetto(evento.getId(), "carlo.adesioni"));

        // Promemoria: Carlo (presente il primo giorno) e Sara da ricordare; da sollecitare solo chi non ha risposto
        List<Long> daRicordare = AdesioneService.daRicordare(tutto, OGGI).stream().map(r -> r.musicista().getId()).toList();
        assertTrue(daRicordare.containsAll(List.of(carlo.getId(), sara.getId())));
        List<Long> daSollecitare = AdesioneService.daSollecitare(tutto, OGGI).stream().map(r -> r.musicista().getId()).toList();
        assertFalse(daSollecitare.contains(carlo.getId()));
        assertFalse(daSollecitare.contains(inattivo.getId()));
        assertTrue(AdesioneService.daSollecitare(tutto, SECONDA).isEmpty(), "adesioni chiuse");
        assertTrue(AdesioneService.daRicordare(tutto, SECONDA.plusDays(1)).isEmpty(), "evento passato");
    }

    @Test
    void dataTolta_cancellaLeSueRisposte() {
        adesioneService.rispondi(evento.getId(), "carlo.adesioni", risposte(Risposta.PRESENTE, Risposta.ASSENTE), null, OGGI);
        eventoService.salva(evento.getId(), new DatiEvento("Processione prova", null, null, null,
            List.of(new DataEvento(PRIMA, Set.of())), Map.of()), "admin");
        Optional<it.attocchi.entity.Adesione> adesione = adesioneService.mia(evento.getId(), "carlo.adesioni");
        assertEquals(1, adesione.orElseThrow().getRisposte().size());
        assertFalse(adesioneRepository.findByEventoId(evento.getId()).isEmpty());
    }
}
