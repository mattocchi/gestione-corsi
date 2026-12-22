package it.attocchi.service;

import it.attocchi.entity.LetteraIncarico;
import it.attocchi.service.PagamentoService.Attestazione;
import it.attocchi.config.MailProperties;
import it.attocchi.entity.Allievo;
import it.attocchi.entity.Genitore;
import it.attocchi.entity.InvioEmail;
import it.attocchi.entity.InvioEmail.Esito;
import it.attocchi.entity.Iscrizione;
import it.attocchi.entity.TipoDocumento;
import it.attocchi.entity.User;
import it.attocchi.repository.InvioEmailRepository;
import it.attocchi.repository.IscrizioneRepository;
import it.attocchi.repository.PagamentoRepository;
import it.attocchi.repository.UserRepository;
import it.attocchi.service.DocumentiService.Accesso;
import it.attocchi.service.DocumentiService.Pdf;
import it.attocchi.service.RiepilogoCorsiService.RiepilogoCorsi;
import it.attocchi.views.Formati;
import it.attocchi.service.PagamentoService.RiepilogoFamiglia;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Invio per email di conferme di iscrizione, ricevute e riepiloghi annuali (admin e segreteria), con il PDF allegato. Senza SMTP
 * configurato l'invio è simulato. Ogni tentativo è registrato in {@link InvioEmail} con il suo esito.
 */
@Service
@Transactional(readOnly = true)
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    /** Destinatario dell'email: il genitore o, in mancanza di un genitore con email, l'allievo. */
    public record Destinatario(String nome, String email) {
    }

    /** Esito di un invio multiplo. */
    /** Anteprima di un'email dell'iscrizione: com'è costruita dall'invio, senza inviarla né registrarla. */
    public record Anteprima(Destinatario destinatario, String oggetto, String corpoHtml, String allegato, byte[] pdf) {
    }

    /** Partecipante dell'invio delle conferme a tutti: il destinatario, o il motivo per cui è saltato. */
    public record DestinatarioConferma(Long allievoId, String allievo, Destinatario destinatario, String motivoEsclusione) {

        public boolean riceve() {
            return motivoEsclusione == null;
        }
    }

    public record Riepilogo(int inviate, int simulate, int errori, int senzaEmail, int datiMancanti) {
    }

    /** Configurazione SMTP in uso, mai con la password; {@code reale} è {@code false} se l'invio è simulato. */
    public record ConfigurazioneSmtp(String host, int port, String username, String from, boolean starttls, boolean reale) {
    }

    /** Esito di un'email di test; {@code errore} (con le cause) solo con esito {@link Esito#ERRORE}. */
    public record EsitoTest(Esito esito, String oggetto, String errore) {
    }

    /** Giorni di validità del link per impostare la password nel piede della conferma di iscrizione. */
    public static final int VALIDITA_LINK_CONFERMA_GIORNI = 30;

    private final PagamentoService pagamentoService;
    private final DocumentiService documentiService;
    private final IscrizioneRepository iscrizioneRepository;
    private final PagamentoRepository pagamentoRepository;
    private final InvioEmailRepository invioEmailRepository;
    private final UserRepository userRepository;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final MailProperties mail;
    private final LetteraIncaricoService letteraIncaricoService;
    private final LinkInvitoService linkInvitoService;
    /** Transazioni per gli invii multipli: una per invio ({@link #inviaConferme}). */
    private final TransactionTemplate scrittura;
    private final TransactionTemplate lettura;

    public EmailService(PagamentoService pagamentoService, DocumentiService documentiService,
                        IscrizioneRepository iscrizioneRepository, PagamentoRepository pagamentoRepository,
                        InvioEmailRepository invioEmailRepository, UserRepository userRepository,
                        ObjectProvider<JavaMailSender> mailSender, MailProperties mail,
                        LetteraIncaricoService letteraIncaricoService, LinkInvitoService linkInvitoService,
                        PlatformTransactionManager transactionManager) {
        this.scrittura = new TransactionTemplate(transactionManager);
        this.lettura = new TransactionTemplate(transactionManager);
        this.lettura.setReadOnly(true);
        this.letteraIncaricoService = letteraIncaricoService;
        this.linkInvitoService = linkInvitoService;
        this.pagamentoService = pagamentoService;
        this.documentiService = documentiService;
        this.iscrizioneRepository = iscrizioneRepository;
        this.pagamentoRepository = pagamentoRepository;
        this.invioEmailRepository = invioEmailRepository;
        this.userRepository = userRepository;
        this.mailSender = mailSender;
        this.mail = mail;
    }

    /** {@code true} se l'invio è reale (SMTP configurato), {@code false} se simulato. */
    public boolean invioReale() {
        return mailSender.getIfAvailable() != null;
    }

    /** Configurazione SMTP in uso, per verificarla dall'email di test. */
    public ConfigurazioneSmtp configurazione() {
        return new ConfigurazioneSmtp(mail.host(), mail.port(), mail.username(), mail.from(), mail.starttls(), invioReale());
    }

    /**
     * Email di test (solo admin) a un indirizzo qualunque, per verificare l'SMTP e la resa dei template: con
     * {@code tipo} il template di quel documento compilato con dati fittizi e il PDF allegato, con {@code null} un
     * semplice messaggio di prova. Non è registrata tra gli invii; un errore di invio è restituito nell'esito.
     */
    public EsitoTest inviaTest(String destinatario, TipoDocumento tipo, String username) {
        verificaAdmin(username);
        String indirizzo = destinatario != null ? destinatario.strip() : "";
        try {
            new InternetAddress(indirizzo, true).validate();
        } catch (AddressException ex) {
            throw new IllegalArgumentException("Indirizzo email non valido: " + indirizzo);
        }
        String oggetto = "[TEST] " + (tipo != null ? tipo.getTitolo() + " – esempio" : "Email di prova");
        try {
            String corpo = tipo != null ? documentiService.emailEsempioHtml(tipo, "Maria Esempio") : documentiService.emailProvaHtml(indirizzo);
            String allegato = tipo != null ? documentiService.nomeFileEsempio(tipo) : null;
            byte[] pdf = tipo != null ? documentiService.documentoEsempioPdf(tipo) : null;
            JavaMailSender sender = mailSender.getIfAvailable();
            if (sender == null) {
                log.info("Email di test simulata (SMTP non configurato): {} a {}", oggetto, indirizzo);
                return new EsitoTest(Esito.SIMULATA, oggetto, null);
            }
            spedisci(sender, indirizzo, oggetto, corpo, allegato, pdf);
            log.info("Email di test inviata da {}: {} a {}", username, oggetto, indirizzo);
            return new EsitoTest(Esito.INVIATA, oggetto, null);
        } catch (Exception ex) {
            log.warn("Email di test non riuscita: {} a {}", oggetto, indirizzo, ex);
            return new EsitoTest(Esito.ERRORE, oggetto, cause(ex));
        }
    }

    /**
     * Email di servizio senza allegati (recupero password, avvisi all'utente), non registrata tra gli invii: con l'SMTP
     * non configurato è simulata. Gli errori di invio vengono scritti nel log e restituiti come {@link Esito#ERRORE}.
     */
    public Esito inviaMessaggio(String a, String oggetto, String corpoHtml) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.info("Email simulata (SMTP non configurato): {} a {}", oggetto, a);
            return Esito.SIMULATA;
        }
        try {
            spedisci(sender, a, oggetto, corpoHtml, null, null);
            log.info("Email inviata: {} a {}", oggetto, a);
            return Esito.INVIATA;
        } catch (Exception ex) {
            log.warn("Email non riuscita: {} a {}", oggetto, a, ex);
            return Esito.ERRORE;
        }
    }

    /** Destinatario dell'iscrizione, vuoto se né il genitore né l'allievo hanno un'email. */
    public Optional<Destinatario> destinatario(Long corsoId, Long allievoId) {
        return destinatarioDi(pagamentoService.findIscrizione(corsoId, allievoId).getAllievo());
    }

    /** {@code true} se l'iscrizione ha pagamenti, e quindi una ricevuta da inviare. */
    public boolean haPagamenti(Long corsoId, Long allievoId) {
        return pagamentoRepository.existsByIscrizione(corsoId, allievoId);
    }

    /**
     * Invia il documento dell'iscrizione e registra il tentativo; un errore di invio non solleva eccezioni ma è
     * registrato con esito {@link Esito#ERRORE}. Senza destinatario, o una ricevuta senza pagamenti,
     * {@link IllegalStateException} (nessun invio da registrare).
     */
    @Transactional
    public InvioEmail invia(TipoDocumento tipo, Long corsoId, Long allievoId, String username) {
        verificaPermesso(username);
        Iscrizione iscrizione = pagamentoService.findIscrizione(corsoId, allievoId);
        Destinatario destinatario = verificaInviabile(tipo, iscrizione);

        InvioEmail invio = new InvioEmail();
        invio.setDataOra(LocalDateTime.now());
        invio.setTipo(tipo);
        invio.setCorsoId(corsoId);
        invio.setCorsoNome(iscrizione.getCorso().getNome());
        invio.setAllievoId(allievoId);
        invio.setAllievoNome(iscrizione.getAllievo().getNomeCompleto());
        invio.setDestinatario(destinatario.email());
        invio.setDestinatarioNome(destinatario.nome());
        invio.setOggetto(oggetto(tipo, iscrizione));
        invio.setAllegato(documentiService.nomeFile(tipo, iscrizione));
        invio.setInviatoDa(username);

        Accesso accesso = accesso(tipo, iscrizione, false);
        InvioEmail registrato = spedisciERegistra(invio,
            () -> documentiService.emailHtml(tipo, corsoId, allievoId, destinatario.nome(), accesso),
            () -> documentiService.documentoPdf(tipo, corsoId, allievoId));
        if (accesso != null && accesso.primoAccesso() && registrato.getEsito() == Esito.SIMULATA) {
            log.info("Link d'accesso nella conferma per {} (invio simulato): {}", accesso.username(), accesso.link());
        }
        return registrato;
    }

    /**
     * Accesso del destinatario per il piede della conferma di iscrizione (null per gli altri documenti): a chi non è
     * mai entrato ({@link RecuperoPasswordService#invitabile}) un nuovo link d'invito valido
     * {@link #VALIDITA_LINK_CONFERMA_GIORNI} giorni, senza annullare i link già inviati ({@code esempio}: link d'esempio per
     * l'anteprima, senza creare nulla).
     */
    private Accesso accesso(TipoDocumento tipo, Iscrizione iscrizione, boolean esempio) {
        if (tipo != TipoDocumento.CONFERMA_ISCRIZIONE) {
            return null;
        }
        User user = utenteDestinatario(iscrizione.getAllievo()).orElse(null);
        if (user == null || !RecuperoPasswordService.invitabile(user)) {
            return Accesso.GIA_ENTRATO;
        }
        // L'email vale per entrare solo se è di un unico account (UserDetailsServiceImpl)
        String email = user.getEmail().strip();
        boolean emailUnica = userRepository.findByEmailIgnoreCase(email).size() == 1;
        String link = esempio ? linkInvitoService.esempio()
            : linkInvitoService.crea(user, VALIDITA_LINK_CONFERMA_GIORNI, false);
        return Accesso.primo(user.getUsername(), emailUnica ? email : null, link, VALIDITA_LINK_CONFERMA_GIORNI);
    }

    /** Corpo e PDF di un invio, calcolati solo al momento di spedire (un errore diventa l'esito dell'invio). */
    private interface Contenuto<T> {
        T get() throws Exception;
    }

    /** Spedisce (o simula) l'email dell'invio già compilato e lo registra con l'esito. */
    private InvioEmail spedisciERegistra(InvioEmail invio, Contenuto<String> corpo, Contenuto<byte[]> pdf) {
        try {
            String testo = corpo.get();
            byte[] allegato = pdf.get();
            JavaMailSender sender = mailSender.getIfAvailable();
            if (sender == null) {
                log.info("Invio email simulato (SMTP non configurato): {} a {}", invio.getOggetto(), invio.getDestinatario());
                invio.setEsito(Esito.SIMULATA);
            } else {
                spedisci(sender, invio.getDestinatario(), invio.getOggetto(), testo, invio.getAllegato(), allegato);
                invio.setEsito(Esito.INVIATA);
            }
        } catch (Exception ex) {
            log.warn("Invio email non riuscito: {} a {}", invio.getOggetto(), invio.getDestinatario(), ex);
            invio.setEsito(Esito.ERRORE);
            String messaggio = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            invio.setErrore(messaggio.length() > 1000 ? messaggio.substring(0, 1000) : messaggio);
        }
        return invioEmailRepository.save(invio);
    }

    /**
     * Destinatario del riepilogo annuale: il genitore ({@code genitoreId}) o l'allievo adulto ({@code allievoId}), se
     * ha un'email.
     */
    public Optional<Destinatario> destinatarioRiepilogo(Long genitoreId, Long allievoId, String anno) {
        return destinatario(riepilogo(genitoreId, allievoId, anno));
    }

    /**
     * Invia il riepilogo annuale della famiglia ({@code genitoreId}) o dell'allievo adulto ({@code allievoId}) e
     * registra il tentativo come {@link #invia}; senza destinatario o senza corsi nell'anno {@link IllegalStateException}.
     */
    @Transactional
    public InvioEmail inviaRiepilogo(Long genitoreId, Long allievoId, String anno, String username) {
        verificaPermesso(username);
        RiepilogoFamiglia riepilogo = riepilogo(genitoreId, allievoId, anno);
        Destinatario destinatario = verificaInviabile(riepilogo);

        InvioEmail invio = new InvioEmail();
        invio.setDataOra(LocalDateTime.now());
        invio.setTipo(TipoDocumento.RIEPILOGO);
        invio.setGenitoreId(genitoreId);
        invio.setAllievoId(allievoId);
        invio.setAllievoNome(riepilogo.intestatario());
        invio.setAnno(anno);
        invio.setCorsoNome(anno != null ? "Anno " + anno : "Senza anno scolastico");
        invio.setDestinatario(destinatario.email());
        invio.setDestinatarioNome(destinatario.nome());
        invio.setOggetto(oggetto(riepilogo));
        Pdf pdf = documentiService.riepilogoPdf(riepilogo);
        invio.setAllegato(pdf.nomeFile());
        invio.setInviatoDa(username);
        return spedisciERegistra(invio, () -> documentiService.emailRiepilogoHtml(riepilogo, destinatario.nome()), pdf::contenuto);
    }

    /** Anteprima dell'email del riepilogo, con gli stessi controlli di {@link #inviaRiepilogo}, senza inviarla. */
    public Anteprima anteprimaRiepilogo(Long genitoreId, Long allievoId, String anno, String username) {
        verificaPermesso(username);
        RiepilogoFamiglia riepilogo = riepilogo(genitoreId, allievoId, anno);
        Destinatario destinatario = verificaInviabile(riepilogo);
        Pdf pdf = documentiService.riepilogoPdf(riepilogo);
        return new Anteprima(destinatario, oggetto(riepilogo), documentiService.emailRiepilogoHtml(riepilogo, destinatario.nome()),
            pdf.nomeFile(), pdf.contenuto());
    }

    /** Destinatario della lettera di incarico: l'insegnante, se ha un'email. */
    public Optional<Destinatario> destinatarioLettera(Long letteraId, String username) {
        return destinatario(letteraIncaricoService.lettera(letteraId, username));
    }

    /**
     * Invia la lettera di incarico all'insegnante e registra il tentativo come {@link #invia} (insegnante nella colonna
     * "Allievo o insegnante"); senza email {@link IllegalStateException}.
     */
    @Transactional
    public InvioEmail inviaLettera(Long letteraId, String username) {
        verificaPermesso(username);
        LetteraIncarico lettera = letteraIncaricoService.lettera(letteraId, username);
        Destinatario destinatario = verificaInviabile(lettera);

        InvioEmail invio = new InvioEmail();
        invio.setDataOra(LocalDateTime.now());
        invio.setTipo(TipoDocumento.LETTERA_INCARICO);
        invio.setCorsoId(lettera.getCorso().getId());
        invio.setCorsoNome(lettera.getCorso().getNome());
        invio.setAllievoNome(lettera.getInsegnante().getNomeCompleto());
        invio.setAnno(lettera.getAnnoScolastico());
        invio.setDestinatario(destinatario.email());
        invio.setDestinatarioNome(destinatario.nome());
        invio.setOggetto(oggetto(lettera));
        Pdf pdf = documentiService.letteraPdf(lettera);
        invio.setAllegato(pdf.nomeFile());
        invio.setInviatoDa(username);
        return spedisciERegistra(invio, () -> documentiService.emailLetteraHtml(lettera, destinatario.nome()), pdf::contenuto);
    }

    /** Anteprima dell'email della lettera di incarico, con gli stessi controlli di {@link #inviaLettera}, senza inviarla. */
    public Anteprima anteprimaLettera(Long letteraId, String username) {
        verificaPermesso(username);
        LetteraIncarico lettera = letteraIncaricoService.lettera(letteraId, username);
        Destinatario destinatario = verificaInviabile(lettera);
        Pdf pdf = documentiService.letteraPdf(lettera);
        return new Anteprima(destinatario, oggetto(lettera), documentiService.emailLetteraHtml(lettera, destinatario.nome()),
            pdf.nomeFile(), pdf.contenuto());
    }

    private static Optional<Destinatario> destinatario(LetteraIncarico lettera) {
        User user = lettera.getInsegnante().getUser();
        return user != null && conEmail(user)
            ? Optional.of(new Destinatario(lettera.getInsegnante().getNomeCompleto(), user.getEmail().strip()))
            : Optional.empty();
    }

    private static Destinatario verificaInviabile(LetteraIncarico lettera) {
        return destinatario(lettera).orElseThrow(() -> new IllegalStateException("L'insegnante non ha un indirizzo email"));
    }

    private static String oggetto(LetteraIncarico lettera) {
        return TipoDocumento.LETTERA_INCARICO.getTitolo() + " – " + lettera.getCorso().getNome()
            + (lettera.getAnnoScolastico() != null ? " " + lettera.getAnnoScolastico() : "");
    }

    /** Destinatario dell'attestazione: il genitore dell'allievo, o l'allievo adulto, se ha un'email. */
    public Optional<Destinatario> destinatarioAttestazione(Long allievoId, int anno) {
        return destinatario(pagamentoService.attestazione(allievoId, anno));
    }

    /**
     * Invia l'attestazione delle spese dell'allievo nell'anno solare e registra il tentativo come {@link #invia}; senza
     * destinatario o senza pagamenti nell'anno {@link IllegalStateException}.
     */
    @Transactional
    public InvioEmail inviaAttestazione(Long allievoId, int anno, String username) {
        verificaPermesso(username);
        Attestazione attestazione = pagamentoService.attestazione(allievoId, anno);
        Destinatario destinatario = verificaInviabile(attestazione);

        InvioEmail invio = new InvioEmail();
        invio.setDataOra(LocalDateTime.now());
        invio.setTipo(TipoDocumento.ATTESTAZIONE);
        invio.setGenitoreId(attestazione.genitore() != null ? attestazione.genitore().getId() : null);
        invio.setAllievoId(allievoId);
        invio.setAllievoNome(attestazione.allievo().getNomeCompleto());
        invio.setAnno(String.valueOf(anno));
        invio.setCorsoNome("Anno solare " + anno);
        invio.setDestinatario(destinatario.email());
        invio.setDestinatarioNome(destinatario.nome());
        invio.setOggetto(oggetto(attestazione));
        Pdf pdf = documentiService.attestazionePdf(attestazione);
        invio.setAllegato(pdf.nomeFile());
        invio.setInviatoDa(username);
        return spedisciERegistra(invio, () -> documentiService.emailAttestazioneHtml(attestazione, destinatario.nome()),
            pdf::contenuto);
    }

    /** Anteprima dell'email dell'attestazione, con gli stessi controlli di {@link #inviaAttestazione}, senza inviarla. */
    public Anteprima anteprimaAttestazione(Long allievoId, int anno, String username) {
        verificaPermesso(username);
        Attestazione attestazione = pagamentoService.attestazione(allievoId, anno);
        Destinatario destinatario = verificaInviabile(attestazione);
        Pdf pdf = documentiService.attestazionePdf(attestazione);
        return new Anteprima(destinatario, oggetto(attestazione),
            documentiService.emailAttestazioneHtml(attestazione, destinatario.nome()), pdf.nomeFile(), pdf.contenuto());
    }

    private static Optional<Destinatario> destinatario(Attestazione attestazione) {
        Genitore genitore = attestazione.genitore();
        return destinatarioRiepilogoDi(genitore, genitore == null ? attestazione.allievo() : null);
    }

    private static Destinatario verificaInviabile(Attestazione attestazione) {
        if (attestazione.pagamenti().isEmpty()) {
            throw new IllegalStateException("Nessun pagamento con bonifico nell'anno " + attestazione.anno());
        }
        String mancanti = DocumentiService.avvisoDatiMancanti(attestazione);
        if (mancanti != null) {
            throw new IllegalStateException(mancanti);
        }
        return destinatario(attestazione).orElseThrow(() -> new IllegalStateException(
            (attestazione.genitore() != null ? "Il genitore" : "L'allievo") + " non ha un indirizzo email"));
    }

    private static String oggetto(Attestazione attestazione) {
        return TipoDocumento.ATTESTAZIONE.getTitolo() + " " + attestazione.anno() + " – " + attestazione.allievo().getNomeCompleto();
    }

    private RiepilogoFamiglia riepilogo(Long genitoreId, Long allievoId, String anno) {
        if ((genitoreId == null) == (allievoId == null)) {
            throw new IllegalArgumentException("Indicare il genitore o l'allievo del riepilogo");
        }
        return genitoreId != null ? pagamentoService.riepilogoFamiglia(genitoreId, anno) : pagamentoService.riepilogoAllievo(allievoId, anno);
    }

    private static Optional<Destinatario> destinatario(RiepilogoFamiglia riepilogo) {
        return destinatarioRiepilogoDi(riepilogo.genitore(), riepilogo.allievo());
    }

    /** Destinatario del riepilogo: il genitore se indicato, altrimenti l'allievo adulto; vuoto se non ha un'email. */
    public static Optional<Destinatario> destinatarioRiepilogoDi(Genitore genitore, Allievo allievo) {
        User user = genitore != null ? genitore.getUser() : allievo.getUser();
        if (user == null || !conEmail(user)) {
            return Optional.empty();
        }
        return Optional.of(new Destinatario(genitore != null ? genitore.getNomeCompleto() : allievo.getNomeCompleto(),
            user.getEmail().strip()));
    }

    private static Destinatario verificaInviabile(RiepilogoFamiglia riepilogo) {
        if (riepilogo.righe().isEmpty()) {
            throw new IllegalStateException("Nessun corso nell'anno scolastico scelto");
        }
        return destinatario(riepilogo).orElseThrow(() -> new IllegalStateException(
            (riepilogo.genitore() != null ? "Il genitore" : "L'allievo") + " non ha un indirizzo email"));
    }

    private static String oggetto(RiepilogoFamiglia riepilogo) {
        return TipoDocumento.RIEPILOGO.getTitolo() + (riepilogo.anno() != null ? " " + riepilogo.anno() : "")
            + " – " + riepilogo.intestatario();
    }

    /**
     * Anteprima dell'email che {@link #invia} manderebbe (stessi controlli, destinatario, oggetto, testo e PDF), senza
     * inviarla né registrarla.
     */
    public Anteprima anteprima(TipoDocumento tipo, Long corsoId, Long allievoId, String username) {
        verificaPermesso(username);
        Iscrizione iscrizione = pagamentoService.findIscrizione(corsoId, allievoId);
        Destinatario destinatario = verificaInviabile(tipo, iscrizione);
        return new Anteprima(destinatario, oggetto(tipo, iscrizione),
            documentiService.emailHtml(tipo, corsoId, allievoId, destinatario.nome(), accesso(tipo, iscrizione, true)),
            documentiService.nomeFile(tipo, iscrizione), documentiService.documentoPdf(tipo, corsoId, allievoId));
    }

    /**
     * Partecipanti del corso nell'ordine dei partecipanti, con chi riceverebbe la conferma di iscrizione da
     * {@link #inviaConferme} e chi verrebbe saltato (e perché).
     */
    public List<DestinatarioConferma> destinatariConferme(Long corsoId, String username) {
        verificaPermesso(username);
        return iscrizioneRepository.findByCorsoIdWithAllievo(corsoId).stream()
            .sorted(Iscrizione.ORDINE)
            .map(iscrizione -> {
                Allievo allievo = iscrizione.getAllievo();
                Destinatario destinatario = destinatarioDi(allievo).orElse(null);
                String motivo = !iscrizione.getCorso().isPubblicato() ? "corso non pubblicato"
                    : !allievo.isDatiPer(TipoDocumento.CONFERMA_ISCRIZIONE) ? "senza data di nascita"
                    : destinatario == null ? "senza email" : null;
                return new DestinatarioConferma(allievo.getId(), allievo.getNomeCompleto(), destinatario, motivo);
            })
            .toList();
    }

    /**
     * Invia la conferma di iscrizione a tutti i partecipanti del corso che hanno un destinatario e i dati per i
     * documenti (la data di nascita); gli altri sono solo contati.
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public Riepilogo inviaConferme(Long corsoId, String username) {
        // Prima chi riceve e chi no, poi un invio per transazione: un errore a metà non annulla la registrazione (e i
        // link d'invito) delle email già partite
        DaInviare daInviare = lettura.execute(stato -> {
            verificaPermesso(username);
            List<Iscrizione> iscrizioni = iscrizioneRepository.findByCorsoIdWithAllievo(corsoId);
            if (iscrizioni.stream().anyMatch(i -> !i.getCorso().isPubblicato())) {
                throw new IllegalStateException("Il corso non è pubblicato: le famiglie non lo vedono ancora");
            }
            List<Long> allievi = new ArrayList<>();
            int senzaEmail = 0;
            int datiMancanti = 0;
            for (Iscrizione iscrizione : iscrizioni) {
                if (!iscrizione.getAllievo().isDatiPer(TipoDocumento.CONFERMA_ISCRIZIONE)) {
                    datiMancanti++;
                } else if (destinatarioDi(iscrizione.getAllievo()).isEmpty()) {
                    senzaEmail++;
                } else {
                    allievi.add(iscrizione.getAllievo().getId());
                }
            }
            return new DaInviare(allievi, senzaEmail, datiMancanti);
        });
        int inviate = 0;
        int simulate = 0;
        int errori = 0;
        for (Long allievoId : daInviare.allievi()) {
            InvioEmail invio = scrittura.execute(stato -> invia(TipoDocumento.CONFERMA_ISCRIZIONE, corsoId, allievoId, username));
            switch (invio.getEsito()) {
                case INVIATA -> inviate++;
                case SIMULATA -> simulate++;
                case ERRORE -> errori++;
            }
        }
        return new Riepilogo(inviate, simulate, errori, daInviare.senzaEmail(), daInviare.datiMancanti());
    }

    private record DaInviare(List<Long> allievi, int senzaEmail, int datiMancanti) {
    }

    /** Invii di un'iscrizione, dal più recente. */
    public List<InvioEmail> invii(Long corsoId, Long allievoId) {
        return invioEmailRepository.findByCorsoIdAndAllievoIdOrderByDataOraDesc(corsoId, allievoId);
    }

    /** Tutti gli invii, dal più recente. */
    public List<InvioEmail> tuttiGliInvii() {
        return invioEmailRepository.findAllByOrderByDataOraDesc();
    }

    /** Email del profilo dell'utente, l'unico indirizzo a cui genitori, allievi adulti e insegnanti si inviano i documenti. */
    public Optional<Destinatario> destinatarioProprio(String username) {
        return userRepository.findByUsername(username).filter(EmailService::conEmail)
            .map(user -> new Destinatario(user.getNomeCompleto(), user.getEmail().strip()));
    }

    /**
     * Invia all'email del profilo dell'utente un documento dell'iscrizione che può vedere (stessi permessi
     * dell'anteprima, {@link DocumentiService#documentoPer}) e registra il tentativo come {@link #invia}, con
     * l'utente come mittente. Senza email nel profilo, ricevuta senza pagamenti o dati mancanti {@link IllegalStateException}.
     */
    @Transactional
    public InvioEmail inviaAMe(TipoDocumento tipo, Long corsoId, Long allievoId, String username) {
        Pdf pdf = documentiService.documentoPer(tipo, corsoId, allievoId, username);
        Iscrizione iscrizione = pagamentoService.findIscrizione(corsoId, allievoId);
        if (tipo == TipoDocumento.RICEVUTA && !haPagamenti(corsoId, allievoId)) {
            throw new IllegalStateException("Nessun pagamento registrato: non c'è una ricevuta da inviare");
        }
        String datiMancanti = DocumentiService.avvisoDatiMancanti(iscrizione.getAllievo(), tipo);
        if (datiMancanti != null) {
            throw new IllegalStateException(datiMancanti);
        }
        Destinatario destinatario = verificaDestinatarioProprio(username);
        InvioEmail invio = nuovoInvio(tipo, destinatario, oggetto(tipo, iscrizione), pdf, username);
        invio.setCorsoId(corsoId);
        invio.setCorsoNome(iscrizione.getCorso().getNome());
        invio.setAllievoId(allievoId);
        invio.setAllievoNome(iscrizione.getAllievo().getNomeCompleto());
        // Chi si invia il documento è già entrato: nel piede solo il link all'Area Corsi
        return spedisciERegistra(invio, () -> documentiService.emailHtml(tipo, corsoId, allievoId, destinatario.nome(),
            tipo == TipoDocumento.CONFERMA_ISCRIZIONE ? Accesso.GIA_ENTRATO : null), pdf::contenuto);
    }

    /** Come {@link #inviaAMe} per il riepilogo annuale del genitore ({@code genitoreId}) o dell'allievo adulto. */
    @Transactional
    public InvioEmail inviaRiepilogoAMe(Long genitoreId, Long allievoId, String anno, String username) {
        Pdf pdf = genitoreId != null ? documentiService.riepilogoFamigliaPer(genitoreId, anno, username)
            : documentiService.riepilogoAllievoPer(allievoId, anno, username);
        RiepilogoFamiglia riepilogo = riepilogo(genitoreId, allievoId, anno);
        if (riepilogo.righe().isEmpty()) {
            throw new IllegalStateException("Nessun corso nell'anno scolastico scelto");
        }
        Destinatario destinatario = verificaDestinatarioProprio(username);
        InvioEmail invio = nuovoInvio(TipoDocumento.RIEPILOGO, destinatario, oggetto(riepilogo), pdf, username);
        invio.setGenitoreId(genitoreId);
        invio.setAllievoId(allievoId);
        invio.setAllievoNome(riepilogo.intestatario());
        invio.setAnno(anno);
        invio.setCorsoNome(anno != null ? "Anno " + anno : "Senza anno scolastico");
        return spedisciERegistra(invio, () -> documentiService.emailRiepilogoHtml(riepilogo, destinatario.nome()),
            pdf::contenuto);
    }

    /** Come {@link #inviaAMe} per l'attestazione delle spese dell'allievo nell'anno solare. */
    @Transactional
    public InvioEmail inviaAttestazioneAMe(Long allievoId, int anno, String username) {
        Pdf pdf = documentiService.attestazionePer(allievoId, anno, username);
        Attestazione attestazione = pagamentoService.attestazione(allievoId, anno);
        if (attestazione.pagamenti().isEmpty()) {
            throw new IllegalStateException("Nessun pagamento con bonifico nell'anno " + anno);
        }
        Destinatario destinatario = verificaDestinatarioProprio(username);
        InvioEmail invio = nuovoInvio(TipoDocumento.ATTESTAZIONE, destinatario, oggetto(attestazione), pdf, username);
        invio.setGenitoreId(attestazione.genitore() != null ? attestazione.genitore().getId() : null);
        invio.setAllievoId(allievoId);
        invio.setAllievoNome(attestazione.allievo().getNomeCompleto());
        invio.setAnno(String.valueOf(anno));
        invio.setCorsoNome("Anno solare " + anno);
        return spedisciERegistra(invio, () -> documentiService.emailAttestazioneHtml(attestazione, destinatario.nome()),
            pdf::contenuto);
    }

    /** Come {@link #inviaAMe} per la lettera di incarico (l'insegnante le proprie, {@link LetteraIncaricoService#lettera}). */
    @Transactional
    public InvioEmail inviaLetteraAMe(Long letteraId, String username) {
        LetteraIncarico lettera = letteraIncaricoService.lettera(letteraId, username);
        Pdf pdf = documentiService.letteraPdf(lettera);
        Destinatario destinatario = verificaDestinatarioProprio(username);
        InvioEmail invio = nuovoInvio(TipoDocumento.LETTERA_INCARICO, destinatario, oggetto(lettera), pdf, username);
        invio.setCorsoId(lettera.getCorso().getId());
        invio.setCorsoNome(lettera.getCorso().getNome());
        invio.setAllievoNome(lettera.getInsegnante().getNomeCompleto());
        invio.setAnno(lettera.getAnnoScolastico());
        return spedisciERegistra(invio, () -> documentiService.emailLetteraHtml(lettera, destinatario.nome()), pdf::contenuto);
    }

    /**
     * Invia all'email del profilo di admin o segreteria il riepilogo dei corsi attivi in PDF e registra il tentativo
     * (corso "Corsi attivi"). Altri utenti {@link IllegalArgumentException}, senza email nel profilo {@link IllegalStateException}.
     */
    @Transactional
    public InvioEmail inviaRiepilogoCorsiAMe(String username) {
        RiepilogoCorsi riepilogo = documentiService.riepilogoCorsi(username);
        Pdf pdf = documentiService.riepilogoCorsiPdf(riepilogo);
        Destinatario destinatario = verificaDestinatarioProprio(username);
        TipoDocumento tipo = TipoDocumento.RIEPILOGO_CORSI;
        InvioEmail invio = nuovoInvio(tipo, destinatario, tipo.getTitolo() + " – " + Formati.dataCompleta(riepilogo.data()),
            pdf, username);
        invio.setCorsoNome("Corsi attivi");
        return spedisciERegistra(invio, () -> documentiService.emailRiepilogoCorsiHtml(riepilogo, destinatario.nome()),
            pdf::contenuto);
    }

    /** Ultimo invio non in errore del riepilogo dei corsi, di chiunque. */
    public Optional<InvioEmail> ultimoInvioRiepilogoCorsi() {
        return invioEmailRepository.findByTipoAndEsitoNotOrderByDataOraDesc(TipoDocumento.RIEPILOGO_CORSI, Esito.ERRORE)
            .stream().findFirst();
    }

    private Destinatario verificaDestinatarioProprio(String username) {
        return destinatarioProprio(username).orElseThrow(() -> new IllegalStateException(
            "Nel tuo profilo non c'è un indirizzo email a cui inviare il documento"));
    }

    private static InvioEmail nuovoInvio(TipoDocumento tipo, Destinatario destinatario, String oggetto, Pdf pdf,
                                         String username) {
        InvioEmail invio = new InvioEmail();
        invio.setDataOra(LocalDateTime.now());
        invio.setTipo(tipo);
        invio.setDestinatario(destinatario.email());
        invio.setDestinatarioNome(destinatario.nome());
        invio.setOggetto(oggetto);
        invio.setAllegato(pdf.nomeFile());
        invio.setInviatoDa(username);
        return invio;
    }

    /** Messaggio HTML con l'eventuale PDF allegato ({@code allegato} null = nessun allegato). */
    private void spedisci(JavaMailSender sender, String a, String oggetto, String corpo, String allegato, byte[] pdf)
            throws MessagingException {
        MimeMessage messaggio = sender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(messaggio, true, "UTF-8");
        helper.setTo(a);
        if (mail.from() != null && !mail.from().isBlank()) {
            helper.setFrom(mail.from());
        }
        helper.setSubject(oggetto);
        helper.setText(corpo, true);
        if (allegato != null) {
            helper.addAttachment(allegato, new ByteArrayResource(pdf), "application/pdf");
        }
        sender.send(messaggio);
    }

    /** Messaggi dell'eccezione e delle sue cause, per capire un errore SMTP (es. autenticazione, TLS, host). */
    private static String cause(Throwable ex) {
        Set<String> messaggi = new LinkedHashSet<>();
        for (Throwable t = ex; t != null && messaggi.size() < 5; t = t.getCause()) {
            messaggi.add(t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName());
        }
        return String.join(" ← ", messaggi);
    }

    /** Destinatario dei documenti dell'allievo: il genitore con email o, in mancanza, l'allievo. */
    public static Optional<Destinatario> destinatarioDi(Allievo allievo) {
        Genitore genitore = allievo.getGenitore();
        if (genitore != null && genitore.getUser() != null && conEmail(genitore.getUser())) {
            return Optional.of(new Destinatario(genitore.getNomeCompleto(), genitore.getUser().getEmail().strip()));
        }
        if (allievo.getUser() != null && conEmail(allievo.getUser())) {
            return Optional.of(new Destinatario(allievo.getNomeCompleto(), allievo.getUser().getEmail().strip()));
        }
        return Optional.empty();
    }

    /** Account del destinatario dei documenti dell'allievo, scelto come {@link #destinatarioDi}. */
    private static Optional<User> utenteDestinatario(Allievo allievo) {
        Genitore genitore = allievo.getGenitore();
        if (genitore != null && genitore.getUser() != null && conEmail(genitore.getUser())) {
            return Optional.of(genitore.getUser());
        }
        return Optional.ofNullable(allievo.getUser()).filter(EmailService::conEmail);
    }

    private static boolean conEmail(User user) {
        return user.getEmail() != null && !user.getEmail().isBlank();
    }

    private void verificaAdmin(String username) {
        if (!userRepository.findByUsername(username).map(User::getRoles).orElse(Set.of()).contains("ADMIN")) {
            throw new IllegalStateException("Solo l'admin può inviare email di test");
        }
    }

    /** Destinatario dell'email, se l'iscrizione la può ricevere; altrimenti {@link IllegalStateException}. */
    private Destinatario verificaInviabile(TipoDocumento tipo, Iscrizione iscrizione) {
        if (!iscrizione.getCorso().isPubblicato()) {
            throw new IllegalStateException("Il corso non è pubblicato: le famiglie non lo vedono ancora");
        }
        Destinatario destinatario = destinatarioDi(iscrizione.getAllievo())
            .orElseThrow(() -> new IllegalStateException("Né il genitore né l'allievo hanno un indirizzo email"));
        if (tipo == TipoDocumento.RICEVUTA
                && !haPagamenti(iscrizione.getCorso().getId(), iscrizione.getAllievo().getId())) {
            throw new IllegalStateException("Nessun pagamento registrato: non c'è una ricevuta da inviare");
        }
        String datiMancanti = DocumentiService.avvisoDatiMancanti(iscrizione.getAllievo(), tipo);
        if (datiMancanti != null) {
            throw new IllegalStateException(datiMancanti);
        }
        return destinatario;
    }

    private static String oggetto(TipoDocumento tipo, Iscrizione iscrizione) {
        return tipo.getTitolo() + " – " + iscrizione.getCorso().getNome()
            + (iscrizione.getCorso().getAnnoScolastico() != null ? " " + iscrizione.getCorso().getAnnoScolastico() : "")
            + " – " + iscrizione.getAllievo().getNomeCompleto();
    }

    private void verificaPermesso(String username) {
        Set<String> ruoli = userRepository.findByUsername(username).map(User::getRoles).orElse(Set.of());
        if (!ruoli.contains("ADMIN") && !ruoli.contains("SEGRETERIA")) {
            throw new IllegalStateException("Solo admin e segreteria possono inviare email");
        }
    }
}
