# Piano: staff principale e secondari della sezione

## Richiesta

Una sezione può avere uno staff principale e altri secondari. Voce `[F-2026-12-01/SEZIONI.1]` in
`docs/FUNZIONALITA.md`.

## Analisi

- `Sezione.staff` (tabella `sezione_staff`) è un insieme di utenti STAFF senza distinzioni; i permessi passano da
  `Sezione.haStaff` (`PermessiBanda.sezioniStaff`, `SezioneService.delloStaff`).
- Eliminando un utente `SchedeRuoliService` lo toglie dallo staff delle sezioni: va tolto anche da principale.
- Produzione: una colonna nuova facoltativa (`sezioni.staff_principale_id`) creata da `ddl-auto=update`; lo staff
  attuale resta in `sezione_staff` come "altro staff".

### Decisioni

- [F-2026-12-01/SEZIONI.1] Stessi permessi per principale e secondari (vedono e correggono le adesioni della sezione); il
  principale è il responsabile e compare per primo con "(principale)".
- [F-2026-12-01/SEZIONI.1] Facoltativo: nel dialog della sezione "Staff principale" (un utente STAFF) e "Altro staff"
  (più utenti); la stessa persona non può essere in entrambi; le sezioni esistenti tengono lo staff attuale come altro
  staff, senza principale.
- [F-2026-12-01/SEZIONI.1] Si vede in Impostazioni › Sezioni e in "Il mio profilo" del musicista (staff della sua
  sezione principale, da contattare); non nella pagina dell'evento (risposta "Profilo del musicista" + "Nessun altro
  posto" letta come: solo il profilo oltre a Impostazioni).
- Tecnica: `Sezione.staffPrincipale` (`@ManyToOne` EAGER, colonna `staff_principale_id`), `Sezione.getStaffInOrdine()`;
  `staff` resta l'altro staff.

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | `Sezione.staffPrincipale`, `haStaff` con il principale, validazione, eliminazione utente; dialog e colonna in Impostazioni › Sezioni; dati demo | `Sezione`, `SezioneService`, `SchedeRuoliService`, `SezioniScheda`, `DatiDemoBanda` | `SezioneServiceTest`, `./mvnw test` | [x] |
| 2 | Staff della sezione nel profilo del musicista | `ProfiloView` | `BandaViewTest` | [x] |
| 3 | Guide, CLAUDE.md, Registro; voce completata | `guida/*.md`, `CLAUDE.md`, `FUNZIONALITA.md` | `./mvnw test` | [x] |

## Fuori ambito

- Permessi diversi tra principale e secondari.
- Staff nella pagina dell'evento.

## Registro

- Tutti i passi completati. `./mvnw test`: 439 test, tutti verdi (nuovo `SezioneServiceTest.staffPrincipale_…`;
  `BandaViewTest` controlla lo staff nel profilo di Luigi Berti).
- Produzione: solo la colonna nuova `sezioni.staff_principale_id`, creata da `ddl-auto=update`; lo staff attuale resta
  "altro staff" finché non scegliete il principale. Nei dati demo Marta Lodi è la principale di Clarinetti e Flauti.
- Eliminando un utente lo si toglie anche da staff principale.
- Non verificato nel browser il dialog della sezione su smartphone.
