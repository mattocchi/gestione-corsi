# Piano: sezioni ordinate, numero di registro e risposte all'evento per sezione

## Richiesta

Elenco dei musicisti dell'evento in ordine di sezione, con l'ordine delle sezioni configurabile in Impostazioni; numero
di registro per ogni musicista; elenco Musicisti ordinabile per cognome e nome, nome e cognome, numero di registro,
sezione; nell'evento una tabella a gruppi per sezione. Voci `[F-2026-12-01/MUSICISTI.1-4]` in `docs/FUNZIONALITA.md`.

## Analisi

- `Sezione` non ha un ordine: elenchi e riepiloghi usano il nome (`SezioneRepository.findAllByOrderByNomeAsc`,
  `SezioneService.PER_NOME`, `AdesioneService.prospetto`, `PermessiBanda.sezioniStaff`, `MusicistaService.PER_SEZIONE`,
  `EventoView` nella correzione).
- `Musicista` non ha un numero di registro; `MusicistiView` ordina sempre per sezione (nome), cognome e nome.
- `EventoView`: due tabelle, "Riepilogo per sezione" (`RiepilogoSezione`) e "Risposte dei musicisti"
  (`RigaMusicista`, badge a tocco, Correggi, Link personale). Il raggruppamento a più livelli c'è già in
  `RiepilogoIscrittiView` (`TreeGrid`, righe di gruppo, `CardMobile.classi` per rientrare le card).
- Produzione: due colonne nuove facoltative (`sezioni.ordine`, `musicisti.numero_registro` unica) create da
  `ddl-auto=update`; l'ordine delle sezioni esistenti si assegna all'avvio in ordine alfabetico.

### Decisioni

- [F-2026-12-01/MUSICISTI.1] Ordine delle sezioni con frecce Su/Giù nell'elenco di Impostazioni › Sezioni, salvato
  subito; le esistenti partono in ordine alfabetico, una nuova va in fondo. Vale ovunque (evento, riepilogo, elenco
  Musicisti, scelte delle sezioni).
- [F-2026-12-01/MUSICISTI.2] Numero di registro intero, facoltativo, senza doppioni; per un nuovo musicista si propone il
  primo libero dopo l'ultimo (modificabile); gli esistenti restano senza finché non si scrive; il musicista lo vede in
  sola lettura nel profilo. Lo gestiscono admin e segreteria nella scheda.
- [F-2026-12-01/MUSICISTI.3] Select "Ordina per" nell'elenco Musicisti: Sezione (predefinito: ordine delle sezioni, poi
  cognome e nome), Cognome e nome, Nome e cognome, Numero di registro (senza numero in fondo); nell'indirizzo come gli
  altri filtri; colonna "N. registro"; il nome segue l'ordine ("Rossi Mario" / "Mario Rossi").
- [F-2026-12-01/MUSICISTI.4] Nell'evento una sola tabella a gruppi al posto di "Riepilogo per sezione" e "Risposte dei
  musicisti": riga di sezione (ordine configurato) con presenti/incerti/assenti per data, minimo e "Sotto il minimo",
  sotto i suoi musicisti aperti, per numero di registro e cognome; tocco sulla risposta, Correggi e Link personale
  restano; "Espandi tutti / Comprimi tutti"; su smartphone card rientrate.
- Tecnica: `Sezione.ordine` (Integer) + `Sezione.PER_ORDINE`, `SezioneService.sposta`, `SezioniOrdineIniziali`;
  `Musicista.numeroRegistro` (Integer, unico); `MusicistiView.Ordinamento`; `TreeGrid` in `EventoView`.

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | `Sezione.ordine`, `PER_ORDINE`, `sposta`, ordine iniziale all'avvio; frecce in Impostazioni › Sezioni; ordine usato ovunque | `Sezione`, `SezioneRepository`, `SezioneService`, `SezioniOrdineIniziali`, `SezioniScheda`, `AdesioneService`, `PermessiBanda`, `MusicistaService`, `EventoView` | `SezioneServiceTest`, `./mvnw test` | [x] |
| 2 | `Musicista.numeroRegistro` (unico, proposto), scheda musicista, profilo in lettura, dati demo | `Musicista`, `MusicistaService`, `MusicistaView`, `ProfiloView`, `DatiDemoBanda` | `MusicistaServiceTest`, `BandaViewTest` | [x] |
| 3 | Elenco Musicisti: "Ordina per" e colonna N. registro | `MusicistiView` | `BandaViewTest` | [x] |
| 4 | Evento: tabella a gruppi per sezione con riepilogo nella riga di gruppo | `AdesioneService`, `EventoView` | `BandaViewTest`, `./mvnw test` | [x] |
| 5 | Guide, CLAUDE.md, Registro; voci completate | `guida/*.md`, `CLAUDE.md`, `FUNZIONALITA.md` | `./mvnw test` | [x] |

## Fuori ambito

- Ordinamento per trascinamento (solo frecce).
- Numerazione automatica dei musicisti già presenti.

## Registro

- Tutti i passi completati. `./mvnw test`: 437 test, tutti verdi (nuovi: `SezioneServiceTest.ordine_…`,
  `MusicistaServiceTest.numeroRegistro_…`, `BandaViewTest.segreteria_musicistiOrdinati…`; riscritti per la tabella a
  gruppi i test dello staff e del tocco nell'evento).
- Produzione: solo colonne nuove create da `ddl-auto=update` (`sezioni.ordine`, `musicisti.numero_registro` unica);
  all'avvio `SezioniOrdineIniziali` numera le sezioni esistenti in ordine alfabetico. Nessuno script di migrazione.
- Il badge della sezione ora dice il minimo ("Sotto il minimo di 3" / "Minimo di 3 raggiunto").
- Non verificato nel browser: resa della tabella a gruppi (desktop e card rientrate su smartphone); da provare a mano.
