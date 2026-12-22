# Correzioni dalla revisione del backend — gruppo 1 (errori veri)

## Richiesta

Dalla revisione generale del codice Java/backend del 2026-12-22, correggere il "gruppo 1": gli errori confermati
nel codice (salvataggio utente con dati vecchi, link d'invito annullati dalle conferme, email dentro un'unica
transazione, presenze senza controllo dei permessi, ricevuta senza pagamenti).

## Analisi

- **Utente salvato con dati vecchi** (`UserService.save`): le schede (Allievi, Genitori, Insegnanti, Musicisti, Utenti)
  caricano lo `User` all'apertura e al salvataggio lo riscrivono per intero con `userRepository.save` (merge): tornano
  i valori vecchi di password (hash), `enabled`, `ultimoAccesso`, `sospesoPerInattivita`, `invitatoIl`. Esempio: il
  genitore imposta la password dall'invito mentre la segreteria ha la scheda del figlio aperta; la segreteria salva il
  telefono e l'account torna disattivato con la password casuale. "Attivo" e "Ruoli" si modificano solo in Utenti
  (`UtenteView`); le schede delle persone cambiano nome, cognome, email, telefono e aggiungono il ruolo della scheda.
  `save` resta com'è per la creazione, per `DataInitializer`/`DatiDemo` e per i test (che lo usano per impostare
  stati); le schede passano da metodi che copiano solo i campi del form sull'utente letto dal database.
- **Link d'invito annullati** (`LinkInvitoService.crea`): ogni link creato cancella tutti i link dell'account
  (`deleteByUserId`). Una conferma di iscrizione a chi non è mai entrato crea un link e così annulla i link delle
  conferme precedenti (genitore con due figli nello stesso corso: funziona solo l'ultimo), un invito o un recupero
  password in corso. Al primo uso `reimposta` cancella già tutti i link dell'account, quindi più link validi insieme
  non sono un problema. L'invito esplicito ("Invita ad accedere" / "Reimposta accesso") continua ad annullare i
  precedenti.
- **Email in un'unica transazione** (`EmailService.inviaConferme`, `RecuperoPasswordService.invitaTutti`): tutto il
  ciclo di invii SMTP è una transazione sola; un'eccezione a metà annulla le registrazioni `InvioEmail` e i link
  d'invito delle email già partite (che quindi non funzionano). Ogni invio va in una transazione propria
  (`TransactionTemplate`), così quelli già fatti restano registrati.
- **Presenze senza controllo dei permessi** (`PresenzaService.save`): il registro passa l'entità modificata e il
  servizio controlla solo "corso non attivo", non che chi salva sia l'insegnante del corso o lo staff; inoltre il merge
  riscrive l'intera presenza. Nuovo `LezioneService.salvaPresenza(presenza, username)`: rilegge la presenza, verifica
  come le altre modifiche al registro (`verificaPermesso`) e copia solo stato e note.
- **Ricevuta senza pagamenti** (`DocumentiService.documentoPer`): l'elenco delle famiglie offre la ricevuta solo con
  pagamenti (`ElencoDocumentiService`), ma il PDF non lo ricontrolla. Per genitori e allievi adulti una ricevuta senza
  pagamenti diventa "non trovata", come gli altri documenti non visibili; lo staff resta com'è.

### Decisioni

- Scelte tecniche, senza effetti sul comportamento voluto: nessuna migrazione del database, nessun cambio di interfaccia.
- Più link d'invito validi per lo stesso account (dalle conferme): accettato, si annullano tutti al primo uso.

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | Salvataggio dalle schede: `UserService.aggiorna` (nome, cognome, email, telefono, ruoli aggiunti, password solo se scritta) e `aggiornaDaGestione` (in più ruoli ed "Attivo", per Utenti) sull'utente letto dal database; usati da Allievo/Genitore/Insegnante/Musicista/SchedeRuoli | `UserService`, `AllievoService`, `GenitoreService`, `InsegnanteService`, `MusicistaService`, `SchedeRuoliService`, test | test: salvataggio con oggetto vecchio non riporta indietro password/attivo/ultimo accesso; `./mvnw test` | [x] |
| 2 | Le conferme di iscrizione non annullano i link già inviati (`LinkInvitoService.crea` con `annullaPrecedenti`) | `LinkInvitoService`, `EmailService`, `RecuperoPasswordService`, test | test: due conferme allo stesso genitore, entrambi i link validi; `./mvnw test` | [x] |
| 3 | Un invio = una transazione in `inviaConferme` e `invitaTutti` | `EmailService`, `RecuperoPasswordService` | `./mvnw test` | [x] |
| 4 | Presenze: `LezioneService.salvaPresenza` con controllo dei permessi, usato dal registro (Attuale e Tocco) | `LezioneService`, `RegistroLezioneView`, `RegistroCompatto`, test | test: insegnante di un altro corso rifiutato; `./mvnw test` | [x] |
| 5 | Ricevuta senza pagamenti non disponibile alle famiglie | `DocumentiService`, test | test; `./mvnw test` | [x] |
| 6 | Registro del piano | questo file | — | [x] |

## Fuori ambito

Gruppi 2 (sessioni e permessi lato servizio, eliminazione allievo, limiti ai tentativi), 3 (prestazioni) e 4
(semplificazione) della revisione: piani separati. `@Version` (blocco ottimistico) sulle entità: rimandato al gruppo 2.

## Registro

Eseguito il 2026-12-22, un commit per passo (1-5), `./mvnw test` verde dopo ogni passo: 446 test, nessun errore
(444 all'inizio, +1 `LezioneServiceTest.salvaPresenza_soloChiPuoGestireLaLezione`, +1
`DocumentiServiceTest.ricevuta_allaFamigliaSoloConPagamenti`; aggiunti anche controlli in `UserServiceTest` ed
`EmailServiceTest`).

- I test vanno lanciati con JDK 21 (`JAVA_HOME=~/.sdkman/candidates/java/21.0.8-tem`): la shell ha Java 17 come
  predefinito e il compilatore rifiuta `release 21`.
- Passo 5: due test esistenti usavano una ricevuta senza pagamenti per un genitore e un allievo adulto; ora è "non
  trovata" e i test sono stati allineati (conferma al posto della ricevuta, eccezione "non trovato" nell'invio a sé).
- `UserService.save` resta per creazione, dati demo e test: chi salva un utente esistente da una vista deve usare
  `aggiorna` / `aggiornaDaGestione`. `PresenzaService.save` resta solo per i dati demo e i test.
- Non provato nel browser: le modifiche toccano servizi e il salvataggio del registro, coperti dai test browserless.
- Restano aperti i gruppi 2-4 della revisione (vedi *Fuori ambito*).
