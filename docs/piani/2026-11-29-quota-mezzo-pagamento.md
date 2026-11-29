# Piano: mezzo di pagamento della quota associativa

## Richiesta

Il musicista può pagare il tesseramento (quota associativa) con bonifico, contanti o PayPal: va registrato anche il
mezzo. Voce `[F-2026-11-29/MUSICISTI.4]` in `docs/FUNZIONALITA.md`, branch `feature/eventi`.

## Analisi

- Il tesseramento per anno è `Tesseramento` (embeddable in `musicista_tesseramenti`: quota versata, data), modificato
  da `admin/TesseramentiFields`, mostrato in `MusicistiView` (colonna Quota, filtro, riepilogo) e nel profilo.
- I pagamenti dei corsi usano `MetodoPagamento` (BONIFICO / CASSA), che conta per le attestazioni fiscali: non si
  tocca, serve un enum a parte.
- Scelta brevi a 2-4 opzioni: `views/SegmentedControl` (convenzione del progetto).

### Decisioni

- [F-2026-11-29/MUSICISTI.4] Nuovo enum `MezzoPagamentoQuota` (Bonifico, Contanti, PayPal), solo per la quota
  associativa; `Tesseramento.mezzo` facoltativo come la data, solo con la quota versata. Elenco Musicisti: mezzo nella
  colonna Quota, versamenti per mezzo nel riepilogo, filtro per mezzo. I pagamenti dei corsi restano Bonifico / Cassa.

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | `MezzoPagamentoQuota`, `Tesseramento.mezzo` (azzerato senza quota versata), scelta nella scheda e nel profilo (sola lettura) | entity, `MusicistaService`, `TesseramentiFields`, test | `./mvnw test` | [x] |
| 2 | Elenco Musicisti: mezzo nella colonna Quota, filtro per mezzo, riepilogo per mezzo; dati demo, guida, CLAUDE.md, Registro | `MusicistiView`, `DatiDemoBanda`, `guida/staff.md`, `CLAUDE.md` | `./mvnw test` | [x] |

## Fuori ambito

- PayPal o contanti per i pagamenti dei corsi.

## Registro

- Tutti i passi completati. `./mvnw test`: 430 test, tutti verdi (`MusicistaServiceTest`: mezzo salvato con la quota
  versata e azzerato senza; `BandaViewTest`: scelta di PayPal nella scheda, mezzo disattivato senza quota versata,
  filtro per mezzo e riepilogo nell'elenco).
- Produzione: solo la colonna nuova `mezzo` in `musicista_tesseramenti`, creata da `ddl-auto=update` (testo, non enum
  MySQL).
- Il mezzo scelto non si toglie se non togliendo la quota versata (il controllo a pulsanti non ha una scelta vuota).
- Non verificato nel browser: resa su smartphone della riga dei tesseramenti con i tre pulsanti del mezzo.
