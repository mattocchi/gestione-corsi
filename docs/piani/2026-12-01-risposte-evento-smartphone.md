# Piano: risposte per sezione dell'evento su smartphone

## Richiesta

Nella pagina dell'evento la tabella a gruppi delle risposte va bene su computer; su smartphone serve qualcosa di più bello
delle card raggruppate, anche diverso dal computer, senza toccare la tabella desktop. Voce `[F-2026-12-01/EVENTI.1]` in
`docs/FUNZIONALITA.md`.

## Analisi

- Oggi `EventoView.risposte` è una `TreeGrid<Voce>` con `CardMobile` (card della sezione con "Mostra musicisti" e card
  rientrate per i musicisti): su smartphone pesanti e lunghe.
- Modello di riga compatta già usato: `RegistroCompatto` (una riga per allievo, tocco sullo stato, `min-h-11`, bordo
  sotto). Il badge a tocco c'è già (`RispostaTocco`).
- Due viste alternative con le classi Tailwind `hidden sm:flex` / `sm:hidden` (come il Calendario): la tabella resta per
  computer, l'elenco compatto per smartphone.

### Decisioni

- [F-2026-12-01/EVENTI.1] Smartphone: elenco unico con un titolo per sezione (nome, "N/M presenti", badge del minimo) e
  sotto le righe compatte dei musicisti: numero di registro, nome, nota in piccolo, badge "Spostato", risposta da toccare
  a destra. Tutte le sezioni sempre aperte.
- [F-2026-12-01/EVENTI.1] Con più date, schede delle date in alto (una data alla volta, conteggi e risposte di quella
  data); con una sola data niente schede.
- [F-2026-12-01/EVENTI.1] Il tocco sul nome apre un menu con "Correggi" (stesso dialog) e "Link personale".
- Tecnica: componente `banda/RisposteCompatte`; la `TreeGrid` perde la card mobile ed è nascosta sotto 640px.

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | `RisposteCompatte` su smartphone, tabella solo su computer, aggiornati insieme dopo un tocco | `banda/RisposteCompatte`, `EventoView` | `BandaViewTest`, `./mvnw test` | [x] |
| 2 | Guide, CLAUDE.md, Registro; voce completata | `guida/*.md`, `CLAUDE.md`, `FUNZIONALITA.md` | `./mvnw test` | [x] |

## Fuori ambito

- Nessuna modifica alla tabella su computer né ai dati.

## Registro

- Tutti i passi completati. `./mvnw test`: 438 test, tutti verdi (nuovo
  `BandaViewTest.segreteria_risposteCompatteSuSmartphoneUnaDataAllaVolta`).
- La tabella su computer non cambia (tolta solo la sua card mobile, non più usata).
- Non verificato nel browser: resa reale a 390px (titoli, righe, menu sul nome) e passaggio computer/smartphone con le
  classi `hidden sm:flex` / `sm:hidden`; da provare a mano.
