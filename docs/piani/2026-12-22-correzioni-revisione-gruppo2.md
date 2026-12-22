# Correzioni dalla revisione del backend — gruppo 2 (sessioni e permessi)

## Richiesta

Dalla revisione generale del backend del 2026-12-22, gruppo 2: chiudere le sessioni di chi viene disattivato,
perde un ruolo o viene eliminato; controllare lato servizio le eliminazioni riservate; eliminare un allievo con le
stesse regole di Utenti; limitare i tentativi di login e le richieste di recupero password.

## Analisi

- **Sessioni** (`security/SessioniUtenti.chiudi`): oggi solo per l'allineamento degli username e "Reimposta accesso".
  `@RolesAllowed` e `SecurityService.hasRole` leggono i ruoli fissati nella sessione, che l'heartbeat di Vaadin tiene
  viva: chi viene disattivato o perde un ruolo continua a lavorare finché ha la scheda aperta. Da 25.4 Vaadin gestisce
  la sessione scaduta portando alla pagina di accesso.
- **Eliminazioni senza controllo lato servizio**: `CorsoService.delete`/`eliminaGruppo`, `PagamentoService.elimina`,
  `RimborsoService.elimina`, `AllievoService.delete`, `GenitoreService.elimina`, `InsegnanteService.elimina`,
  `MusicistaService.elimina`, `FestivitaService`/`LuogoService`/`AnnoScolasticoService`/`SezioneService.elimina`,
  `SchedeRuoliService.salvaUtente` (Utenti è solo admin). Oggi solo le viste nascondono i pulsanti. Sono usati anche
  dai test per ripulire i dati (oltre 100 chiamate): restano come sono, senza controlli, per servizi e test; le viste
  passano da nuove varianti con lo username che verificano il ruolo (`service/Permessi`). Tutte solo admin, tranne
  l'eliminazione di un pagamento, che fa anche la segreteria (`QuotaPagamenti`).
- **Eliminare un allievo** (`AllievoService.delete`): controlla solo i pagamenti; con iscrizioni o presenze esce
  l'errore SQL; se riesce l'utente resta attivo con il ruolo ALLIEVO. Le regole complete sono già in
  `SchedeRuoliService.verificaEliminazione`.
- **Tentativi di login** (`SecurityConfig.authenticationProvider`): nessun limite. Username `nome.cognome`
  prevedibili. **Recupero password** (`RecuperoPasswordService.richiedi`): nessun limite alle email per account.

### Decisioni

- Eliminare un allievo come in Utenti: rifiutato con un messaggio chiaro se ha pagamenti, iscrizioni o presenze; se va
  a buon fine si elimina anche l'utente quando non ha altre schede, altrimenti gli si toglie solo il ruolo ALLIEVO.
- Login: dopo 5 password sbagliate per lo stesso nome utente (o email) il login è bloccato 15 minuti, messaggio "troppi
  tentativi"; "Password dimenticata?": al massimo 3 email per account all'ora. Contatori in memoria (un solo server; si
  azzerano al riavvio).
- Password impostate dallo staff: nessun minimo (resta com'è).
- Controllo di versione (`@Version`) contro le modifiche concorrenti: rimandato a un piano a parte.
- Le sessioni si chiudono quando un utente viene disattivato, sospeso per inattività, eliminato o perde un ruolo (non
  quando ne riceve uno). Scelta tecnica: dopo il commit della transazione.

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | `service/Permessi` (ruoli dell'utente, admin, staff) e varianti con lo username delle eliminazioni riservate, usate dalle viste; `salvaUtente` solo admin | `Permessi`, servizi elencati, viste admin, test | test: segreteria e insegnante rifiutati, admin sì; `./mvnw test` | [x] |
| 2 | Eliminare un allievo come in Utenti (`SchedeRuoliService.eliminaAllievo`) | `SchedeRuoliService`, `AllieviView`, test | test: con iscrizioni rifiutato; senza altre schede utente eliminato; con altre schede solo ruolo tolto | [x] Aggiunta la finestra di conferma in Allievi (prima eliminava al clic). |
| 3 | Chiusura delle sessioni dopo disattivazione, sospensione, eliminazione, ruolo tolto | `SessioniUtenti`, `UserService`, `SchedeRuoliService`, `GenitoreService`, `InsegnanteService`, `MusicistaService`, test | test sul registro delle sessioni; `./mvnw test` | [x] Evento `AccessoRevocato` dai servizi, `SessioniUtenti` chiude dopo il commit. |
| 4 | Blocco del login dopo 5 tentativi sbagliati per 15 minuti, messaggio in `LoginView` | `security/TentativiAccesso`, `SecurityConfig`, `LoginView`, test | test MockMvc sul filtro di login (come `LoginTest`) | [x] Test sull'`AuthenticationManager` del form, come gli altri di `LoginTest`. |
| 5 | Recupero password: al massimo 3 email per account all'ora | `RecuperoPasswordService`, test | test | [x] |
| 6 | CLAUDE.md e registro del piano | `CLAUDE.md`, questo file | — | [x] Aggiornato anche con le correzioni del gruppo 1. |

## Fuori ambito

`@Version` (decisione sopra); gruppi 3 (prestazioni) e 4 (semplificazione) della revisione; rimozione dei metodi
senza controllo usati dai test (gruppo 4); avviso al vecchio indirizzo quando cambia l'email e richiesta della password
attuale nel profilo (rafforzamenti minori della revisione, da decidere).

## Registro

Eseguito il 2026-12-22, un commit per passo, `./mvnw test` verde dopo ogni passo (con JDK 21): 453 test, nessun
errore (446 all'inizio; nuovi `PermessiTest`, `SchedeRuoliServiceTest.eliminaAllievo_comeInUtenti`,
`SessioniUtentiTest.disattivatoOConUnRuoloInMeno_…`, `LoginTest.troppiTentativi_…`,
`RecuperoPasswordServiceTest.richiesta_alMassimoTreEmailAllOraPerAccount`).

- Passo 1: i metodi di eliminazione senza username restano pubblici senza controlli, perché i test li usano per
  ripulire (oltre 100 chiamate); toglierli o renderli interni è nel gruppo 4 (semplificazione).
- Passo 2: Allievi eliminava al primo clic, senza conferma: aggiunta la finestra di conferma, che dice se si elimina
  anche l'utente.
- Passo 4: il conteggio è per nome scritto nel form, quindi username ed email dello stesso account hanno contatori
  separati (al massimo 10 tentativi alternandoli). Il blocco vale anche per l'utente vero: chi conosce un username può
  bloccarlo per 15 minuti (scelta accettata).
- Passi 4 e 5: contatori in memoria, si azzerano al riavvio (un solo server).
- Non provato nel browser: il messaggio "Troppi tentativi" usa lo stesso meccanismo già provato per "Account sospeso".
- Restano fuori: `@Version`, gruppi 3 e 4 della revisione.
