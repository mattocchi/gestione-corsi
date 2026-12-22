# Semplificazione del backend (gruppo 4 della revisione)

## Richiesta

Gruppo 4 della revisione generale del codice Java/backend: semplificare senza cambiare il comportamento (codice non
usato, controlli dei ruoli ripetuti, errori tecnici mostrati all'utente, metodi quasi uguali in `EmailService`).

## Analisi

Dalla revisione (agente di manutenibilità) e ricontrollato con grep sul codice attuale:

- Già risolti nei gruppi 1-2: salvataggio presenze senza controllo (`LezioneService.salvaPresenza`), ricevuta senza
  pagamenti per le famiglie (`DocumentiService.documentoPer`), classe `service/Permessi`.
- **Mai usati** nel codice principale né nei test: `UserRepository.findByEmailIgnoreCaseAndEnabledTrue`,
  `PresenzaService.findByLezioneAndAllievo`, `PermessiBanda.gestisceMusicisti`, `LezioneService.findByCorsoAndPeriodo`
  (e il metodo del repository che resta orfano). Usati **solo dai test**: `PagamentoService.anniDellaFamiglia`,
  `anniDellAllievo`, `anniDiPagamentoPerAllievo`, `SezioneService.delloStaff`, `QuotaAssociativaService.impostata`.
- **Eliminazioni senza controllo**: dopo il gruppo 2 le viste usano le varianti con username; quelle senza
  (`corsoService.delete(corso)`, `XxxService.elimina(id)` di rimborsi, genitori, insegnanti, musicisti, festività,
  luoghi, anni scolastici, sezioni, `pagamentoService.elimina(pagamento)`) restano pubbliche solo per i test (~65
  chiamate). `userService.delete`, `allievoService.delete`, `lezioneService.save` restano: servono a preparare e
  ripulire i dati dei test e alle operazioni interne.
- **Ruoli**: "admin o segreteria" è scritto a mano in 9 servizi (`CalendarioService`, `ElencoDocumentiService`,
  `DocumentiService`, `PubblicazioneDocumentiService`, `LetteraIncaricoService`, `PermessiBanda`, `LezioneService`,
  `EmailService`, `RecuperoPasswordService`) e 9 volte nelle viste con `hasRole("ADMIN") || hasRole("SEGRETERIA")`.
- **Margine dei corsi**: `RiepilogoCorsiService` ha già `margine`/`margineTotale`, ma `HomeView` e
  `RiepilogoIscrittiView` lo ricalcolano a mano (anche la regola "esclusi i corsi senza tariffa").
- **Errori**: le viste catturano `RuntimeException` e mostrano `ex.getMessage()`: un errore imprevisto (NPE, SQL,
  `LazyInitializationException`) arriva all'utente come testo tecnico e non finisce nel log.
- **EmailService**: per conferma/ricevuta, riepilogo, lettera, attestazione e riepilogo corsi si ripetono
  destinatario, invio, anteprima, invio a sé, con la compilazione a mano di `InvioEmail`.

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | Codice mai usato o usato solo dai test: tolti i metodi (e i test che provavano solo quelli) | service/repository citati, test | `./mvnw test` | [x] |
| 2 | Eliminazioni riservate solo con username: tolte le varianti senza controllo, i test passano `"admin"` | Corso, Rimborso, Genitore, Insegnante, Musicista, Festivita, Luogo, AnnoScolastico, Sezione, Pagamento service + test | `./mvnw test` | [x] Varianti senza username rese private (restano il corpo della variante controllata). |
| 3 | Controlli "admin o segreteria" in un posto: `Permessi.isStaff(ruoli)` per i servizi, `SecurityService.isStaff()` per le viste | servizi e viste citati | `./mvnw test` | [x] `Permessi.staff(ruoli)` (statico; `isStaff(String)` resta) e `SecurityService.isStaff()`; i messaggi d'errore dei servizi non cambiano. |
| 4 | Margine dei corsi calcolato una volta sola (servizio), usato da Home, Iscritti e PDF | `RiepilogoCorsiService`/`BilancioService`, `HomeView`, `RiepilogoIscrittiView` | `./mvnw test` | [x] Record `RiepilogoCorsiService.MarginiCorsi`, usato da Home e dalla stampa. Iscritti resta com'è: righe di tipo diverso (`IscrittiCorso`) e totali sulle righe filtrate, il calcolo è una sottrazione. |
| 5 | Errori: messaggio all'utente solo per le regole violate, gli altri nel log con un messaggio generico (gestore di sessione + helper nelle viste) | `views/ViewSupport`, nuovo gestore errori, viste con `ex.getMessage()` | `./mvnw test` | [x] `ViewSupport.messaggio(ex)` in 74 catch delle viste (non in `EmailDiTestDialog`, che deve mostrare l'errore SMTP all'admin), `views/GestoreErrori` per gli errori non catturati; non introdotta un'eccezione di dominio nuova: i servizi usano già `IllegalArgument`/`IllegalState` per le regole. |
| 6 | `EmailService`: invio e registrazione di `InvioEmail` scritti una volta per tutti i documenti | `EmailService` | `./mvnw test` (EmailServiceTest) | [~] Fatto: `nuovoInvio` + un `compila` per documento, condivisi da invio dello staff e "invia a me" (spedizione e registrazione erano già in `spedisciERegistra`). Non fatto: un'interfaccia unica per documento con invio/anteprima/invio a me generici (circa -250 righe), da valutare con la divisione di `DocumentiService`. |
| 7 | CLAUDE.md e Registro | CLAUDE.md, questo piano | — | [x] |
| 8 | Tolta `GruppiIniziali` (`iscrizione_giorni` vuota in produzione) con `CorsoService.convertiGiorniInGruppi` e il suo test; script facoltativo per eliminare la tabella | `GruppiIniziali`, `CorsoService`, `GruppiInizialiTest`, `docs/migrazioni/` | `./mvnw test` | [x] Script `docs/migrazioni/2026-12-22-tabella-iscrizione-giorni.sql` facoltativo. |
| 9 | Tolta `InsegnantiPresentiIniziali` (nessuna lezione senza insegnanti in produzione) con `LezioneService.completaInsegnantiPresenti`, `LezioneRepository.findSenzaInsegnantiPresenti` e il test | idem, `CorsoServiceTest` | `./mvnw test` | [x] |
| 10 | CLAUDE.md e Registro della seconda parte | CLAUDE.md, questo piano | — | [x] |
| 11 | Tolta `QuotePreiscrizioneIniziali` con `PagamentoService.convertiPreiscrizioni` e il suo test: in produzione le sole 2 quote uguali al prezzo di pre-iscrizione hanno un motivo ("sconto fratelli 10% sopra 100€", "con kit"), che la conversione salta | `QuotePreiscrizioneIniziali`, `PagamentoService`, test | `./mvnw test` | [x] Il test ora verifica che una quota senza tipo resti personalizzata anche se uguale al prezzo di pre-iscrizione. |
| 12 | CLAUDE.md e Registro | CLAUDE.md, questo piano | — | [x] |

## Fuori ambito

- **Conversioni a ogni avvio** (`GruppiIniziali`, `QuotePreiscrizioneIniziali`, `InsegnantiPresentiIniziali`,
  `NumerazioneIniziale`): si possono togliere solo dopo aver verificato sul MySQL di produzione che non abbiano più
  nulla da convertire:
  ```sql
  SELECT COUNT(*) FROM iscrizione_giorni;
  SELECT COUNT(*) FROM corso_allievi WHERE tipo_quota IS NULL AND quota_personalizzata IS NOT NULL;
  SELECT COUNT(*) FROM lezioni l WHERE NOT EXISTS (SELECT 1 FROM lezione_insegnanti li WHERE li.lezione_id = l.id);
  ```
  Decisione dell'utente dopo il controllo.
  **Esito 2026-12-22** (query eseguite dall'utente su produzione): `iscrizione_giorni` 0, lezioni senza insegnanti 0
  → passi 8-9. `corso_allievi` con `tipo_quota` nullo e quota personalizzata: 29. È lo stato normale delle iscrizioni
  precedenti (tipo dedotto = Personalizzata); `QuotePreiscrizioneIniziali` converte solo quelle uguali al prezzo di
  pre-iscrizione e senza motivo: resta finché una query più precisa non dice che non ce ne sono. `NumerazioneIniziale`
  resta: non è legata a una query, è idempotente e ripara la numerazione se serve.
- Divisione delle classi grandi (`DocumentiService`, `PagamentoService`, `CorsoService`, `RegistroLezioneView`,
  `DocumentiView`): lavoro più ampio, da pianificare a parte se serve.
- Concorrenza ottimistica (`@Version`): rimandata nel gruppo 2.

## Registro

Eseguito il 2026-12-22, un commit per passo, `./mvnw test` verde dopo ogni passo (JDK 21): 455 test (uno nuovo,
`MessaggioErroreTest`), nessun errore. Nessuna prova nel browser.

- Comportamento invariato tranne il passo 5: un errore imprevisto in una pagina ora mostra "Si è verificato un errore
  imprevisto…" e finisce nel log, invece del testo tecnico dell'eccezione.
- Passo 6 parziale (vedi tabella).
- Restano aperti: conversioni a ogni avvio (controllo su produzione con le query in *Fuori ambito*), divisione delle
  classi grandi, interfaccia unica dei documenti in `EmailService`.

Seconda parte (passi 8-10), dopo le query su produzione: `./mvnw test` verde, 453 test (tolti i due test delle
conversioni rimosse). Passo 11: la query sulle quote uguali al prezzo di pre-iscrizione ha dato 2 righe, entrambe con un motivo, quindi
tolta anche `QuotePreiscrizioneIniziali`; 453 test verdi. All'avvio resta, delle conversioni, solo `NumerazioneIniziale`
(idempotente).
