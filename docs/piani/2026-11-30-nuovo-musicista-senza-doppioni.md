# Piano: nuovo musicista senza doppioni

## Richiesta

Creando un nuovo musicista si scrivono nome e cognome e si verifica che la persona non esista già (iscritti ai corsi,
genitori, insegnanti, altri utenti), con un suggeritore come per gli inserimenti rapidi. Voce
`[F-2026-11-30/MUSICISTI.1]` in `docs/FUNZIONALITA.md`.

## Analisi

- Oggi "Nuovo musicista" apre `musicisti/nuovo` (`MusicistaView`) con un utente nuovo: una persona già presente (es.
  un genitore che suona) finisce con due utenti.
- Ci sono già gli inserimenti rapidi con gli omonimi (`NuovoAllievoRapidoDialog`, `NuovoGenitoreRapidoDialog`,
  confronto esatto di nome e cognome).
- Rendere musicista un utente esistente = aggiungere il ruolo MUSICISTA e creare la scheda con l'anagrafica copiata da
  un'altra scheda dello stesso utente: è già ciò che fa `SchedeRuoliService` (`anagraficaEsistente`).
- `MusicistaService.salva` con un utente esistente: `accessoGeneratoSeManca` non lo tocca, `UtenteFields` mostra lo
  username in sola lettura e non chiede la password.

### Decisioni

- [F-2026-11-30/MUSICISTI.1] "Nuovo musicista" apre un dialog con Nome e Cognome; mentre si scrive elenca le persone già
  presenti (ruoli/schede e data di nascita o contatti) con "Usa questa persona", che apre la scheda del nuovo musicista
  sullo stesso utente con l'anagrafica copiata (si salva solo con *Salva*); chi è già musicista ha "Apri la scheda".
  "Crea nuovo musicista" apre la scheda con nome e cognome già scritti.
- [F-2026-11-30/MUSICISTI.1] Confronto per somiglianza parziale: ogni parola scritta deve comparire in nome o cognome
  (anche invertiti), senza maiuscole e accenti; al massimo 10 persone.
- [F-2026-11-30/MUSICISTI.1] Si possono usare tutti gli utenti: allievi (anche minorenni), genitori, insegnanti, staff.
- Tecnica: indirizzi `musicisti/nuovo?utente=<id>` e `musicisti/nuovo?nome=…&cognome=…`; ricerca in
  `SchedeRuoliService.personeSimili` (ha tutti i repository delle schede).

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | `SchedeRuoliService.personeSimili(nome, cognome)` → `PersonaPresente` (utente, ruoli, data di nascita, id musicista) e `anagraficaDi(userId)` | `SchedeRuoliService` | `SchedeRuoliServiceTest` | [x] |
| 2 | `NuovoMusicistaDialog` da "Nuovo musicista"; `MusicistaView` legge `utente` / `nome` / `cognome` | `admin/NuovoMusicistaDialog`, `MusicistiView`, `MusicistaView` | `BandaViewTest`, `./mvnw test` | [x] |
| 3 | Guida staff, CLAUDE.md, Registro; voce completata | `guida/staff.md`, `CLAUDE.md`, `FUNZIONALITA.md` | `./mvnw test` | [x] |

## Fuori ambito

- Nessuna fusione di utenti già doppi: si evita solo di crearne di nuovi.
- L'anagrafica è copiata nella scheda del musicista, non condivisa: una modifica successiva non aggiorna le altre schede
  della stessa persona (come per i ruoli assegnati da Utenti).

## Registro

- Tutti i passi completati. `./mvnw test`: 432 test, tutti verdi (nuovi: `SchedeRuoliServiceTest.personeSimili_…`,
  `BandaViewTest.segreteria_nuovoMusicistaDaUnaPersonaGiaPresente`; aggiornato `segreteria_creaUnMusicista…` per il
  dialog).
- Nessuna modifica al database: si aggiunge il ruolo MUSICISTA all'utente esistente e si crea la scheda.
- La scheda del nuovo musicista si salva solo con *Salva*: con *Annulla* l'utente scelto resta com'era.
- Non verificato nel browser: resa del dialog su smartphone (righe con il pulsante che va a capo); da provare a mano.
