# Ore donate senza minuti

## Richiesta

Nelle ore donate indicare il totale in ore, senza i minuti ([F-2026-11-06/LEZIONI.3]).

## Analisi

- Le ore donate sono mostrate con `Formati.durata` ("12 h 30 min") in `HomeView` (card dell'insegnante senza tariffa e card dello staff con il totale) e nel PDF "Riepilogo corsi" (`DocumentiService`, riquadro "Ore donate"), sia il totale previsto sia "di cui X già svolte".
- `Formati.durata` serve anche alle ore delle lezioni del mese (`RiepilogoLezioniMese`, rimborsi), dove i minuti contano: si aggiunge un formato nuovo invece di cambiarlo.

### Decisioni

- [F-2026-11-06/LEZIONI.3] Arrotondamento all'ora più vicina (mezz'ora in su): "13 ore", "1 ora", "0 ore"; sotto la mezz'ora ma più di zero "meno di 1 ora".
- [F-2026-11-06/LEZIONI.3] Nelle card Ore donate della Home (insegnante e staff) e nel PDF Riepilogo corsi, totale e "di cui … già svolte"; le ore delle lezioni del mese restano con i minuti.

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | `Formati.oreIntere(minuti)` e uso nelle card e nel PDF; test; CLAUDE.md | `Formati`, `HomeView`, `DocumentiService`, test, `CLAUDE.md` | `./mvnw test` | [x] |

## Fuori ambito

- Ore delle lezioni del mese e dei rimborsi (restano con i minuti).

## Registro

- Passo 1: `./mvnw test` 386 test, 0 errori (nuovo `FormatiTest.oreIntere_arrotondateAllOraPiuVicina`, aggiornati i test delle card Ore donate).
