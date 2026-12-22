package it.attocchi.views;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import it.attocchi.entity.Genitore;
import it.attocchi.entity.Insegnante;
import it.attocchi.entity.Allievo;
import it.attocchi.entity.Musicista;
import it.attocchi.entity.Sezione;
import it.attocchi.entity.User;
import it.attocchi.security.SecurityService;
import it.attocchi.views.admin.TesseramentiFields;
import it.attocchi.service.GenitoreService;
import it.attocchi.service.InsegnanteService;
import it.attocchi.service.AllievoService;
import it.attocchi.service.MusicistaService;
import it.attocchi.service.QuotaAssociativaService;
import it.attocchi.service.UserService;
import jakarta.annotation.security.RolesAllowed;

import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Profilo personale.
 * <ul>
 *   <li>Insegnante: aggiorna contatti, specializzazione, biografia e dati anagrafici; username e tariffa oraria
 *       sono in sola lettura (li gestiscono admin e segreteria).</li>
 *   <li>Genitore: aggiorna contatti e dati anagrafici (i dati dei figli si modificano da I miei figli).</li>
 *   <li>Allievo: sola lettura, con l'indirizzo del genitore se non ne ha uno proprio.</li>
 *   <li>Musicista (senza le schede sopra): aggiorna contatti e dati anagrafici.</li>
 *   <li>Admin e segreteria (senza scheda): nome, cognome, email e telefono; username e ruoli in sola lettura.</li>
 * </ul>
 * Chi ha la scheda musicista vede in fondo, in sola lettura, sezioni, stato e tesseramenti con la quota associativa.
 * Tutti tranne l'allievo senza altri ruoli possono cambiare la password.
 */
@Route(value = "profilo", layout = MainLayout.class)
@PageTitle("Il mio profilo")
@Menu(title = "Il mio profilo", order = 90, icon = "vaadin:user-card")
@RolesAllowed({"ADMIN", "SEGRETERIA", "INSEGNANTE", "GENITORE", "ALLIEVO", "MUSICISTA", "STAFF", "MAESTRO"})
public class ProfiloView extends VerticalLayout {

    private final UserService userService;
    private final String username;

    public ProfiloView(SecurityService securityService, UserService userService, InsegnanteService insegnanteService,
                       GenitoreService genitoreService, AllievoService allievoService,
                       MusicistaService musicistaService, QuotaAssociativaService quotaService) {
        this.userService = userService;
        this.username = securityService.getUsername().orElseThrow();
        setMaxWidth("800px");

        Optional<Insegnante> insegnante = insegnanteService.findByUsername(username);
        Optional<Genitore> genitore = genitoreService.findByUsername(username);
        Optional<Allievo> allievo = allievoService.findByUsername(username);
        Optional<Musicista> musicista = musicistaService.perUsername(username);
        if (insegnante.isPresent()) {
            profiloInsegnante(insegnante.get(), insegnanteService);
        } else if (genitore.isPresent()) {
            profiloGenitore(genitore.get(), genitoreService);
        } else if (allievo.isPresent()) {
            profiloAllievo(allievo.get(), allievoService);
        } else if (musicista.isPresent()) {
            profiloMusicista(musicista.get(), musicistaService);
        } else {
            // Admin e segreteria (o un utente senza scheda): i soli dati dell'utente
            profiloUtente(userService.findByUsername(username));
        }
        musicista.ifPresent(m -> banda(m, quotaService));
        if (allievo.isEmpty() || insegnante.isPresent() || genitore.isPresent()) {
            add(ViewSupport.sezione("Cambia password"), cambioPassword());
        }
    }

    private void profiloMusicista(Musicista musicista, MusicistaService musicistaService) {
        User user = musicista.getUser();
        UtenteFields utente = new UtenteFields(user, userService);
        Binder<Musicista> binder = new Binder<>(Musicista.class);
        AnagraficaFields<Musicista> anagrafica = new AnagraficaFields<>(binder, false);
        binder.readBean(musicista);

        Button salva = new Button("Salva", e -> {
            boolean valido = binder.validate().isOk() & utente.validate();
            if (!valido || !binder.writeBeanIfValid(musicista) || !utente.writeBeanIfValid(user)) {
                return;
            }
            try {
                musicistaService.aggiornaProfilo(username, musicista, user);
                Notification.show("Profilo salvato");
            } catch (RuntimeException ex) {
                Notification.show("Errore nel salvataggio del profilo: " + ViewSupport.messaggio(ex));
            }
        });
        salva.addThemeVariants(ButtonVariant.PRIMARY);
        add(ViewSupport.sezione("Utente e contatti"), new FormLayout(utente.getComponents()),
            ViewSupport.sezione("Dati anagrafici"), new FormLayout(anagrafica.getComponents()), salva);
    }

    /** Dati della banda in sola lettura: li gestiscono admin e segreteria. */
    private void banda(Musicista musicista, QuotaAssociativaService quotaService) {
        TextField sezione = new TextField("Sezione principale");
        sezione.setValue(musicista.getSezionePrincipale() == null ? "" : musicista.getSezionePrincipale().getNome());
        TextField altre = new TextField("Altre sezioni");
        altre.setValue(musicista.getSezioniSecondarie().stream().map(Sezione::getNome).sorted()
            .collect(Collectors.joining(", ")));
        TextField stato = new TextField("Stato");
        stato.setValue(musicista.isAttivo() ? "Attivo" : "Non attivo");
        TextField tipo = new TextField("Tipo di socio");
        tipo.setValue(musicista.getTipoSocio().getDescrizione() + (musicista.isSuona() ? "" : " · non suona nella banda"));
        tipo.setReadOnly(true);
        TextField numero = new TextField("Numero di registro");
        numero.setValue(musicista.getNumeroRegistro() == null ? "" : musicista.getNumeroRegistro().toString());
        numero.setReadOnly(true);
        // Chi contattare per la propria sezione (es. per cambiare una risposta a evento chiuso)
        TextField staff = new TextField("Staff della tua sezione");
        Sezione principale = musicista.getSezionePrincipale();
        staff.setValue(principale == null ? "" : principale.getStaffInOrdine().stream()
            .map(u -> u.equals(principale.getStaffPrincipale()) ? u.getNomeCompleto() + " (principale)" : u.getNomeCompleto())
            .collect(Collectors.joining(", ")));
        staff.setPlaceholder("Nessuno");
        staff.setReadOnly(true);
        sezione.setReadOnly(true);
        altre.setReadOnly(true);
        stato.setReadOnly(true);
        TesseramentiFields tesseramenti = new TesseramentiFields(quotaService);
        tesseramenti.leggi(musicista.getTesseramenti());
        tesseramenti.setSolaLettura(true);
        Span avviso = new Span("Tipo di socio, numero di registro, sezioni, stato e tesseramento li aggiorna la segreteria.");
        avviso.addClassNames(Stili.TESTO_SECONDARIO);
        FormLayout dati = musicista.isSuona() ? new FormLayout(tipo, numero, stato, sezione, altre, staff)
            : new FormLayout(tipo, numero, stato);
        add(ViewSupport.sezione("Associazione e banda"), avviso, dati,
            ViewSupport.sezione("Tesseramento, quota associativa e donazioni"), tesseramenti);
    }

    private void profiloInsegnante(Insegnante insegnante, InsegnanteService insegnanteService) {
        User user = insegnante.getUser();
        UtenteFields utente = new UtenteFields(user, userService);

        Binder<Insegnante> binder = new Binder<>(Insegnante.class);
        TextField specializzazione = new TextField("Specializzazione");
        TextArea biografia = new TextArea("Biografia");
        BigDecimalField tariffa = new BigDecimalField("Tariffa oraria");
        tariffa.setLocale(Locale.ITALY);
        tariffa.setPrefixComponent(new Span("€"));
        tariffa.setSuffixComponent(new Span("/ora"));
        tariffa.setHelperText("Impostata dalla segreteria");
        tariffa.setValue(insegnante.getTariffaOraria());
        tariffa.setReadOnly(true);
        BigDecimalField forfait = new BigDecimalField("Rimborso forfettario annuo");
        forfait.setLocale(Locale.ITALY);
        forfait.setPrefixComponent(new Span("€"));
        forfait.setSuffixComponent(new Span("/anno"));
        forfait.setHelperText("Impostato dalla segreteria");
        forfait.setValue(insegnante.getRimborsoForfettario());
        forfait.setReadOnly(true);
        binder.forField(specializzazione).withNullRepresentation("")
            .bind(Insegnante::getSpecializzazione, Insegnante::setSpecializzazione);
        binder.forField(biografia).withNullRepresentation("").bind(Insegnante::getBiografia, Insegnante::setBiografia);
        AnagraficaFields<Insegnante> anagrafica = new AnagraficaFields<>(binder, false);
        binder.readBean(insegnante);

        Button salva = new Button("Salva", e -> {
            boolean valido = binder.validate().isOk() & utente.validate();
            if (!valido || !binder.writeBeanIfValid(insegnante) || !utente.writeBeanIfValid(user)) {
                return;
            }
            try {
                insegnanteService.aggiornaProfilo(username, insegnante, user);
                Notification.show("Profilo salvato");
            } catch (RuntimeException ex) {
                Notification.show("Errore nel salvataggio del profilo: " + ViewSupport.messaggio(ex));
            }
        });
        salva.addThemeVariants(ButtonVariant.PRIMARY);

        FormLayout insegnamento = new FormLayout(specializzazione, tariffa, forfait, biografia);
        insegnamento.setColspan(biografia, 2);
        add(ViewSupport.sezione("Utente e contatti"), new FormLayout(utente.getComponents()),
            ViewSupport.sezione("Insegnamento"), insegnamento,
            ViewSupport.sezione("Dati anagrafici"), new FormLayout(anagrafica.getComponents()),
            salva);
    }

    private void profiloGenitore(Genitore genitore, GenitoreService genitoreService) {
        User user = genitore.getUser();
        UtenteFields utente = new UtenteFields(user, userService);
        Binder<Genitore> binder = new Binder<>(Genitore.class);
        AnagraficaFields<Genitore> anagrafica = new AnagraficaFields<>(binder, false, false);
        IntestazioneFields<Genitore> intestazione = new IntestazioneFields<>(binder, user, IntestazioneFields.AIUTO_GENITORE);
        binder.readBean(genitore);

        Button salva = new Button("Salva", e -> {
            boolean valido = binder.validate().isOk() & utente.validate();
            if (!valido || !binder.writeBeanIfValid(genitore) || !utente.writeBeanIfValid(user)) {
                return;
            }
            try {
                genitoreService.aggiornaProfilo(username, genitore, user);
                Notification.show("Profilo salvato");
            } catch (RuntimeException ex) {
                Notification.show("Errore nel salvataggio del profilo: " + ViewSupport.messaggio(ex));
            }
        });
        salva.addThemeVariants(ButtonVariant.PRIMARY);

        add(ViewSupport.sezione("Utente e contatti"), new FormLayout(utente.getComponents()),
            ViewSupport.sezione("Dati anagrafici"), new FormLayout(anagrafica.getComponents()));
        add(intestazione.getSezione());
        add(salva);
    }

    /**
     * Profilo dell'allievo in sola lettura; se non ha un indirizzo proprio si mostra quello del genitore. L'allievo
     * adulto modifica solo l'intestazione dei documenti fiscali.
     */
    private void profiloAllievo(Allievo allievo, AllievoService allievoService) {
        UtenteFields utente = new UtenteFields(allievo.getUser(), userService);
        utente.setReadOnly(true);
        Binder<Allievo> binder = new Binder<>(Allievo.class);
        AnagraficaFields<Allievo> anagrafica = new AnagraficaFields<>(binder, true);
        binder.readBean(allievo);
        binder.setReadOnly(true);

        Span avviso = new Span("Per modificare i dati rivolgiti alla segreteria"
            + (allievo.getGenitore() != null ? " o al genitore."
            : "; puoi cambiare da te solo a chi intestare l'attestazione delle spese, in \"Dati per i documenti\"."));
        avviso.addClassNames(Stili.TESTO_SECONDARIO);
        // Stessa scheda di Gestione Allievi, in sola lettura e con lo username
        SchedaAllievo scheda = new SchedaAllievo(utente, anagrafica, null, true);
        // L'allievo adulto modifica solo l'intestatario dell'attestazione (riquadro nei dati per i documenti)
        Binder<Allievo> binderIntestazione = new Binder<>(Allievo.class);
        if (allievo.getGenitore() == null) {
            IntestazioneFields<Allievo> intestazione = new IntestazioneFields<>(binderIntestazione, allievo.getUser(),
                IntestazioneFields.AIUTO_ALLIEVO);
            binderIntestazione.readBean(allievo);
            scheda.conIntestazione(intestazione);
        }
        scheda.mostraGenitore(allievo.getGenitore());
        add(avviso, scheda);
        if (allievo.getGenitore() == null) {
            Button salva = new Button("Salva", e -> {
                if (!binderIntestazione.writeBeanIfValid(allievo)) {
                    return;
                }
                try {
                    allievoService.aggiornaIntestazione(username, allievo);
                    Notification.show("Intestazione salvata");
                } catch (RuntimeException ex) {
                    Notification.show("Errore nel salvataggio: " + ViewSupport.messaggio(ex));
                }
            });
            salva.addThemeVariants(ButtonVariant.PRIMARY);
            add(salva);
        }
    }

    /** Utente senza scheda (admin, segreteria): nome, cognome e contatti modificabili; username e ruoli in sola lettura. */
    private void profiloUtente(User user) {
        UtenteFields utente = new UtenteFields(user, userService);
        TextField ruoli = new TextField("Ruoli");
        ruoli.setValue(String.join(", ", user.getRoles()));
        ruoli.setReadOnly(true);
        Button salva = new Button("Salva", e -> {
            if (!utente.validate() || !utente.writeBeanIfValid(user)) {
                return;
            }
            try {
                userService.aggiornaContatti(username, user);
                Notification.show("Profilo salvato");
            } catch (RuntimeException ex) {
                Notification.show("Errore nel salvataggio del profilo: " + ViewSupport.messaggio(ex));
            }
        });
        salva.addThemeVariants(ButtonVariant.PRIMARY);
        FormLayout campi = new FormLayout(utente.getComponents());
        campi.add(ruoli);
        add(ViewSupport.sezione("Utente e contatti"), campi, salva);
    }

    /** Nuova password con conferma. */
    private VerticalLayout cambioPassword() {
        PasswordField nuova = new PasswordField("Nuova password");
        nuova.setHelperText("Almeno " + UserService.PASSWORD_MINIMA + " caratteri");
        PasswordField conferma = new PasswordField("Conferma password");
        Button cambia = new Button("Cambia password", e -> {
            boolean lunga = nuova.getValue().length() >= UserService.PASSWORD_MINIMA;
            nuova.setInvalid(!lunga);
            nuova.setErrorMessage("La password deve avere almeno " + UserService.PASSWORD_MINIMA + " caratteri");
            boolean uguali = nuova.getValue().equals(conferma.getValue());
            conferma.setInvalid(!uguali);
            conferma.setErrorMessage("Le password non coincidono");
            if (!lunga || !uguali) {
                return;
            }
            try {
                userService.cambiaPassword(username, nuova.getValue());
                nuova.clear();
                conferma.clear();
                Notification.show("Password cambiata");
            } catch (RuntimeException ex) {
                Notification.show("Errore nel cambio della password: " + ViewSupport.messaggio(ex));
            }
        });
        VerticalLayout layout = new VerticalLayout(new FormLayout(nuova, conferma), cambia);
        layout.addClassNames("p-0");
        return layout;
    }
}
