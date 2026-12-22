package it.attocchi;

import it.attocchi.entity.Evento;
import it.attocchi.entity.EventoData;
import it.attocchi.entity.MezzoPagamentoQuota;
import it.attocchi.entity.Musicista;
import it.attocchi.entity.Risposta;
import it.attocchi.entity.QuotaAssociativa;
import it.attocchi.entity.Sezione;
import it.attocchi.entity.StatoEvento;
import it.attocchi.entity.Tesseramento;
import it.attocchi.entity.TipoSocio;
import it.attocchi.entity.User;
import it.attocchi.service.AdesioneService;
import it.attocchi.service.EventoService;
import it.attocchi.service.EventoService.DataEvento;
import it.attocchi.service.EventoService.DatiEvento;
import it.attocchi.service.MusicistaService;
import it.attocchi.service.QuotaAssociativaService;
import it.attocchi.service.SezioneService;
import it.attocchi.service.UserService;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Year;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Dati demo della banda: sezioni con minimi, il maestro, una musicista dello staff di Clarinetti e Flauti, musicisti
 * (uno non attivo, uno con una sezione secondaria) con tesseramenti e quote associative di quest'anno e del
 * precedente, eventi prossimi (uno su due giorni) e uno passato, con risposte.
 * Password = username.
 */
@Component
@Profile({"dev", "staging"})
class DatiDemoBanda {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DatiDemoBanda.class);

    private static final String ADMIN = "admin";

    private final UserService userService;
    private final SezioneService sezioneService;
    private final MusicistaService musicistaService;
    private final EventoService eventoService;
    private final AdesioneService adesioneService;
    private final QuotaAssociativaService quotaService;

    DatiDemoBanda(UserService userService, SezioneService sezioneService, MusicistaService musicistaService,
                  EventoService eventoService, AdesioneService adesioneService, QuotaAssociativaService quotaService) {
        this.quotaService = quotaService;
        this.userService = userService;
        this.sezioneService = sezioneService;
        this.musicistaService = musicistaService;
        this.eventoService = eventoService;
        this.adesioneService = adesioneService;
    }

    void crea(LocalDate oggi) {
        Sezione clarinetti = sezioneService.salva(new Sezione("Clarinetti", 3));
        Sezione flauti = sezioneService.salva(new Sezione("Flauti", 2));
        Sezione sassofoni = sezioneService.salva(new Sezione("Sassofoni", 2));
        Sezione trombe = sezioneService.salva(new Sezione("Trombe", 2));
        Sezione tromboni = sezioneService.salva(new Sezione("Tromboni", 1));
        Sezione percussioni = sezioneService.salva(new Sezione("Percussioni", 1));

        utente("Roberto", "Bassi", Set.of("MAESTRO"));
        Musicista marta = musicista("Marta", "Lodi", clarinetti, null, true, Set.of("STAFF"));
        clarinetti.setStaffPrincipale(marta.getUser());
        sezioneService.salva(clarinetti);
        flauti.setStaffPrincipale(marta.getUser());
        sezioneService.salva(flauti);

        Musicista luigi = musicista("Luigi", "Berti", clarinetti, null, true, Set.of());
        Musicista nadia = musicista("Nadia", "Sala", clarinetti, null, true, Set.of());
        Musicista irene = musicista("Irene", "Pace", flauti, null, true, Set.of());
        musicista("Ugo", "Villa", flauti, null, false, Set.of());
        Musicista sofia = musicista("Sofia", "Gatti", sassofoni, clarinetti, true, Set.of());
        Musicista piero = musicista("Piero", "Riva", trombe, tromboni, true, Set.of());
        Musicista aldo = musicista("Aldo", "Monti", trombe, null, true, Set.of());
        Musicista enzo = musicista("Enzo", "Longo", percussioni, null, true, Set.of());
        musicista("Dario", "Sacchi", tromboni, null, true, Set.of());
        tesseramenti(oggi, marta, luigi, irene, sofia, piero);

        Evento festa = eventoService.salva(null, new DatiEvento("Festa patronale", "Piazza del Comune",
            "Servizio con sfilata e concerto in piazza: divisa completa.", oggi.plusDays(7),
            List.of(new DataEvento(oggi.plusDays(10), Set.of(LocalTime.of(10, 0), LocalTime.of(17, 30)))),
            Map.of(clarinetti.getId(), 4)), StatoEvento.CONFERMATO, ADMIN);
        Evento processione = eventoService.salva(null, new DatiEvento("Processione della Madonna", "Chiesa parrocchiale",
            null, null, List.of(new DataEvento(oggi.plusDays(20), Set.of(LocalTime.of(20, 30))),
                new DataEvento(oggi.plusDays(21), Set.of(LocalTime.of(10, 0)))), Map.of()), StatoEvento.DA_CONFERMARE, ADMIN);
        Evento carnevale = eventoService.salva(null, new DatiEvento("Sfilata di Carnevale", "Centro storico", null, null,
            List.of(new DataEvento(oggi.minusDays(30), Set.of(LocalTime.of(14, 30)))), Map.of()), StatoEvento.CONFERMATO,
            ADMIN);
        DatiEvento datiConcerto = new DatiEvento("Concerto all'aperto", "Parco della villa", null, null,
            List.of(new DataEvento(oggi.plusDays(14), Set.of(LocalTime.of(21, 0)))), Map.of());
        Evento concerto = eventoService.salva(null, datiConcerto, StatoEvento.CONFERMATO, ADMIN);

        rispondi(festa, marta, oggi, Risposta.PRESENTE);
        rispondi(festa, luigi, oggi, Risposta.PRESENTE);
        adesioneService.rispondi(festa.getId(), "nadia.sala", risposte(festa, Risposta.INCERTO),
            "Non ce la faccio alle 10:00, ci sono alle 17:30", oggi);
        rispondi(festa, irene, oggi, Risposta.ASSENTE);
        rispondi(festa, piero, oggi, Risposta.PRESENTE);
        rispondi(festa, enzo, oggi, Risposta.PRESENTE);
        rispondi(processione, marta, oggi, Risposta.PRESENTE, Risposta.ASSENTE);
        rispondi(processione, sofia, oggi, Risposta.PRESENTE, Risposta.PRESENTE);
        // Evento passato: risposte registrate dalla segreteria
        for (Musicista m : List.of(marta, luigi, nadia, irene, sofia, piero, aldo, enzo)) {
            adesioneService.correggi(carnevale.getId(), m.getId(),
                risposte(carnevale, m == aldo ? Risposta.ASSENTE : Risposta.PRESENTE), null, ADMIN);
        }
        // Per il Carnevale Sofia ha suonato con i clarinetti
        adesioneService.impostaSezione(carnevale.getId(), sofia.getId(), clarinetti.getId(), ADMIN);
        // Concerto annullato dopo aver raccolto qualche adesione: le risposte restano visibili
        rispondi(concerto, luigi, oggi, Risposta.PRESENTE);
        rispondi(concerto, irene, oggi, Risposta.INCERTO);
        eventoService.salva(concerto.getId(), datiConcerto, StatoEvento.ANNULLATO, ADMIN);
        socioOnorario(oggi);
        log.info("Link pubblico dell'evento demo Festa patronale: /evento/{}", festa.getCodice());
    }

    /** Socio onorario che non suona nella banda: non versa la quota, quest'anno ha fatto una donazione. */
    private void socioOnorario(LocalDate oggi) {
        User user = utente("Giovanni", "Onorati", Set.of());
        Musicista socio = new Musicista();
        socio.setSuona(false);
        socio.setTipoSocio(TipoSocio.ONORARIO);
        Tesseramento tesseramento = new Tesseramento(false, null);
        tesseramento.setImportoDonazione(new java.math.BigDecimal("50"));
        tesseramento.setDataDonazione(oggi.withDayOfYear(1).plusDays(30));
        tesseramento.setMezzoDonazione(MezzoPagamentoQuota.CONTANTI);
        socio.getTesseramenti().put(oggi.getYear(), tesseramento);
        musicistaService.salva(socio, user, null);
    }

    private void rispondi(Evento evento, Musicista musicista, LocalDate oggi, Risposta... perData) {
        adesioneService.rispondi(evento.getId(), musicista.getUser().getUsername(), risposte(evento, perData), null, oggi);
    }

    private Map<Long, Risposta> risposte(Evento evento, Risposta... perData) {
        List<EventoData> date = eventoService.trova(evento.getId()).getDate();
        Map<Long, Risposta> risposte = new HashMap<>();
        for (int i = 0; i < date.size(); i++) {
            risposte.put(date.get(i).getId(), perData[Math.min(i, perData.length - 1)]);
        }
        return risposte;
    }

    private User utente(String nome, String cognome, Set<String> ruoli) {
        String username = (nome + "." + cognome).toLowerCase();
        User user = new User();
        user.setUsername(username);
        user.setNome(nome);
        user.setCognome(cognome);
        user.setEmail(username + "@example.com");
        user.setTelefono("+39 333 000 " + String.format("%04d", Math.abs(username.hashCode()) % 10000));
        user.setRoles(new HashSet<>(ruoli));
        return userService.save(user, username);
    }

    /**
     * Quote associative: anno scorso versata da tutti i musicisti indicati, quest'anno da alcuni (gli altri tesserati
     * con la quota da versare), con bonifico, contanti o PayPal; quota di 15 euro dall'anno scorso.
     */
    private void tesseramenti(LocalDate oggi, Musicista... annoScorso) {
        int anno = oggi.getYear();
        quotaService.salva(new QuotaAssociativa(anno - 1, QuotaAssociativaService.IMPORTO_INIZIALE));
        quotaService.salva(new QuotaAssociativa(anno, QuotaAssociativaService.IMPORTO_INIZIALE));
        for (int i = 0; i < annoScorso.length; i++) {
            Musicista musicista = musicistaService.trova(annoScorso[i].getId());
            MezzoPagamentoQuota mezzo = MezzoPagamentoQuota.values()[i % MezzoPagamentoQuota.values().length];
            musicista.getTesseramenti().put(anno - 1, new Tesseramento(true, LocalDate.of(anno - 1, 2, 10 + i), mezzo));
            if (i % 2 == 0) {
                musicista.getTesseramenti().put(anno, new Tesseramento(true, LocalDate.of(anno, 1, 20 + i), mezzo));
            }
            musicista.setDataNascita(LocalDate.of(1970 + 5 * i, 3 + i, 8));
            musicista.setLuogoNascita("Treviso");
            musicistaService.salva(musicista, musicista.getUser(), null);
        }
    }

    private Musicista musicista(String nome, String cognome, Sezione principale, Sezione secondaria, boolean attivo,
                                Set<String> altriRuoli) {
        User user = utente(nome, cognome, altriRuoli);
        Musicista musicista = new Musicista();
        musicista.setSezionePrincipale(principale);
        if (secondaria != null) {
            musicista.getSezioniSecondarie().add(secondaria);
        }
        musicista.setAttivo(attivo);
        musicista.setNumeroRegistro(musicistaService.prossimoNumeroRegistro());
        musicista.getTesseramenti().put(Year.now().getValue(), new Tesseramento());
        return musicistaService.salva(musicista, user, null);
    }
}
