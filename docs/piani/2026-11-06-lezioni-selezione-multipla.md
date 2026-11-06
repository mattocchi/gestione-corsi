# Lezioni: selezione multipla per segnarle effettuate o non effettuate

## Richiesta

Per admin e segreteria, nella pagina Lezioni, selezionare più lezioni insieme e segnarle come effettuate o non effettuate ([F-2026-11-06/LEZIONI.1]).

## Analisi

- `admin/LezioniView` (admin/segreteria) usa `views/ElencoLezioni` con `tuttiICorsi = true`; "Le mie lezioni" dell'insegnante usa lo stesso componente con `false`.
- Oggi si segna una lezione alla volta da "Gestisci presenze": `LezioneService.completa` e `segnaNonEffettuata(id, motivo, username)` (motivo facoltativo); le lezioni aggiunte a mano (`isAggiunta()`) non si segnano non effettuate (si eliminano).
- Selezione multipla già usata in Utenti (`Grid.SelectionMode.MULTI` + pulsante abilitato dal `SelectionListener`); su smartphone la colonna di selezione resta accanto alla card.
- La scheda di stato è `Schede<FiltroLezioni>` (Da fare / Completate / Non effettuate / Tutte).

### Decisioni

- [F-2026-11-06/LEZIONI.1] Solo nella vista Lezioni di admin e segreteria; "Le mie lezioni" degli insegnanti non cambia.
- [F-2026-11-06/LEZIONI.1] Selezione multipla solo nella scheda "Da fare" (nelle altre schede la griglia torna a selezione singola e la selezione si azzera); cambiando scheda o corso la selezione si svuota.
- [F-2026-11-06/LEZIONI.1] Due pulsanti "Segna effettuate" e "Segna non effettuate" (attivi con almeno una lezione selezionata), ciascuno con una conferma che dice quante lezioni.
- [F-2026-11-06/LEZIONI.1] "Non effettuate": un solo motivo facoltativo per tutte; le lezioni aggiunte a mano vengono saltate e contate nella conferma.
- [F-2026-11-06/LEZIONI.1] "Effettuate" consentito anche per le lezioni con data futura (come per la singola lezione).
- [F-2026-11-06/LEZIONI.1] Niente "Ripristina" multiplo.

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | `LezioneService.completaTutte(ids, username)` e `segnaNonEffettuate(ids, motivo, username)` in una transazione (stessi controlli della singola, aggiunte saltate); test del service | `LezioneService`, test | `./mvnw test` | [x] |
| 2 | `ElencoLezioni`: selezione multipla nella scheda Da fare con i pulsanti e le conferme (solo con `tuttiICorsi`); guida staff; CLAUDE.md; test browserless | `ElencoLezioni`, `guida/staff.md`, `ViewAccessTest`, `CLAUDE.md` | `./mvnw test` | [x] |

## Fuori ambito

- Selezione multipla in "Le mie lezioni" degli insegnanti.
- Ripristino multiplo delle lezioni non effettuate.

## Registro

- Passo 1: `LezioneServiceTest` 10 test, 0 errori (nuovo `selezioneMultipla_completaENonEffettuate_aggiunteSaltate_tutteONessuna`).
- Passo 2: `./mvnw test` 382 test, 0 errori (nuovi `ViewAccessTest.segreteria_selezioneMultiplaSegnaLezioniNonEffettuateOEffettuate` e `insegnante_nienteSelezioneMultiplaDelleLezioni`).
- Problema trovato: `Grid.addSelectionListener` si registra sul modello di selezione corrente, che `setSelectionMode` sostituisce; il listener viene riaggiunto a ogni cambio di modello.
- Da controllare a mano nel browser: le caselle di selezione accanto alle card su smartphone (390px).
