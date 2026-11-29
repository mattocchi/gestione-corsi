# Piano: anagrafica del musicista, tesseramento e quota associativa per anno

## Richiesta

Verificare che inserendo un musicista si crei il suo utente; aggiungere alla scheda del musicista i dati anagrafici
(data e luogo di nascita come per gli allievi); per ogni musicista e anno segnare il tesseramento e il versamento della
quota associativa, il cui importo si imposta anno per anno per tutti (oggi 15 €). Voci
`[F-2026-11-29/MUSICISTI.1-3]` in `docs/FUNZIONALITA.md`, branch `feature/eventi`.

## Analisi

- Utente: `MusicistaService.salva` per un musicista nuovo aggiunge il ruolo MUSICISTA e salva l'utente con
  `UserService.accessoGeneratoSeManca` (username `nome.cognome` generato se vuoto, password casuale, accesso
  disattivato): già presente, da coprire con un test.
- Anagrafica: `Musicista` non implementa `Anagrafica`; allievi/genitori/insegnanti hanno `codiceFiscale`,
  `dataNascita`, `luogoNascita` e `Indirizzo` embedded, campi in `views/AnagraficaFields`. `SchedeRuoliService`
  copia l'anagrafica da un'altra scheda dello stesso utente quando crea quella mancante.
- `Musicista.anniAssociato` (Set di anni, tabella `musicista_anni_associato`) va sostituito da un tesseramento per anno
  con quota versata e data. Il branch non è mai andato in produzione: nessuna migrazione, la vecchia tabella non
  esiste in MySQL.
- `ProfiloView`: un utente con solo MUSICISTA (e STAFF/MAESTRO) oggi cade nel profilo semplice dell'utente.

### Decisioni

- [F-2026-11-29/MUSICISTI.1] Utente creato all'inserimento: verificato (test). Scheda musicista con anagrafica come gli
  allievi (codice fiscale, data e luogo di nascita, indirizzo; tutti facoltativi), copiata da/verso le altre schede
  dello stesso utente alla creazione. Il musicista modifica da sé contatti e anagrafica in "Il mio profilo" (sezioni,
  attivo, tesseramento e quote in sola lettura).
- [F-2026-11-29/MUSICISTI.2] Per anno solare: Tesserato, Quota versata e data del versamento (facoltativa); segnare la
  quota versata segna anche il tesseramento (si può essere tesserati con quota da versare). Elenco Musicisti: scelta
  dell'anno (predefinito il corrente), colonne Tesserato e Quota (Versata / Da versare), filtro "Solo quota da
  versare", totali incassato / da incassare. Li vedono e modificano admin e segreteria; il musicista vede i propri in
  sola lettura nel profilo; maestro e staff non li vedono.
- [F-2026-11-29/MUSICISTI.3] Importo per anno in Impostazioni › Quote associative (admin e segreteria; elimina solo
  admin); all'avvio, a tabella vuota, 15 € per l'anno corrente; un anno senza importo usa quello dell'anno precedente
  più vicino.

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | `Musicista` implementa `Anagrafica`; sezione "Dati anagrafici" nella scheda; copia dell'anagrafica tra schede dello stesso utente; test della creazione dell'utente | `Musicista`, `SchedeRuoliService`, `MusicistaView`, test | `./mvnw test` | [x] |
| 2 | `QuotaAssociativa` (anno, importo) + `QuotaAssociativaService` (`importo(anno)` con l'anno precedente) + valori iniziali + scheda Impostazioni › Quote associative | entity, repository, service, `admin/QuoteAssociativeScheda`, `ImpostazioniView` | test service e browserless | [x] |
| 3 | Tesseramento per anno (`Tesseramento`: quota versata, data) al posto di `anniAssociato`; sezione "Tesseramento e quota associativa" nella scheda | `Musicista`, `MusicistaService`, `MusicistaView`, `TesseramentiFields` | test | [x] |
| 4 | Elenco Musicisti: anno, colonne Tesserato e Quota, filtro "Solo quota da versare", totali (solo admin e segreteria) | `MusicistiView` | test browserless | [x] |
| 5 | "Il mio profilo" del musicista: contatti e anagrafica modificabili, banda e tesseramenti in sola lettura | `ProfiloView`, `MusicistaService.aggiornaProfilo` | test browserless | [x] |
| 6 | Dati demo, guide, CLAUDE.md, Registro; voci completate | `DatiDemoBanda`, `guida/*.md`, `CLAUDE.md` | `./mvnw test` | [x] |

## Fuori ambito

- Ricevute o documenti per la quota associativa; pagamenti parziali (si registra solo versata sì/no).

## Registro

- Tutti i passi completati. `./mvnw test`: 430 test, tutti verdi (nuovi: `QuotaAssociativaServiceTest`; in
  `BandaViewTest` anagrafica e tesseramento nella scheda, quote in Impostazioni, elenco con anno/filtro/totali,
  elenco dello staff senza quote, profilo del musicista; `MusicistaServiceTest` controlla username generato,
  anagrafica e tesseramenti).
- Verificato: inserendo un musicista si crea l'utente (username `nome.cognome` generato se vuoto, password casuale,
  accesso disattivato, ruolo MUSICISTA).
- Il passo 2 ha il riferimento [F-2026-11-29/MUSICISTI.3] nell'oggetto; le tre voci sono segnate nel commit di
  chiusura.
- Produzione: solo tabelle e colonne nuove (`quote_associative`, `musicista_tesseramenti`, colonne anagrafiche di
  `musicisti`) create da `ddl-auto=update`; la vecchia `musicista_anni_associato` non è mai andata in produzione.
  All'avvio la quota del 2026 è 15 €; gli anni passati si aggiungono a mano in Impostazioni se servono.
- Non verificato nel browser: resa su smartphone delle righe dei tesseramenti (vanno a capo con `flex-wrap`).
