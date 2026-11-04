# Ricerca testuale in Pagamenti

## Richiesta

Aggiungere ai filtri della pagina Pagamenti una ricerca testuale per cercare tra i nomi, con il focus sul campo all'apertura ([F-2026-11-04/PAGAMENTI.1], [F-2026-11-04/PAGAMENTI.2]).

## Analisi

- `views/ElencoPagamenti` è condiviso da `admin/GestionePagamentiView` (gestione) e dalle pagine delle famiglie; i filtri sono combinati in `applicaFiltri()` sul `GridListDataView`.
- `views/RicercaRapida` si combina con altri filtri tramite `addRicercaListener` + `corrisponde` + `mostraConteggio` (come in `RiepilogoIscrittiView`).
- Focus solo da computer: `executeJs` sul campo con `matchMedia('(min-width: 640px)')` (eseguito all'attach), senza dipendere dal segnale della dimensione della finestra che all'apertura può essere ancora sconosciuta.

### Decisioni

- [F-2026-11-04/PAGAMENTI.1] Ricerca in allievo, genitore, corso, anno scolastico e gruppo.
- [F-2026-11-04/PAGAMENTI.1] Solo staff (Pagamenti di admin e segreteria), non nelle pagine delle famiglie.
- [F-2026-11-04/PAGAMENTI.1] Campo Cerca primo nella riga dei filtri, con "N di M"; i filtri esistenti restano e si combinano.
- [F-2026-11-04/PAGAMENTI.2] Focus automatico solo da computer (≥ 640px), non su smartphone.

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | `RicercaRapida.focusDaComputer()`; in `ElencoPagamenti` (gestione) campo Cerca primo tra i filtri, combinato in `applicaFiltri`, conteggio, focus; guida staff; test | `RicercaRapida`, `ElencoPagamenti`, `guida/staff.md`, `ViewAccessTest`, `CLAUDE.md` | `./mvnw test` | [x] |

## Fuori ambito

- Ricerca nelle pagine Pagamenti di genitori e allievi adulti.

## Registro

- Passo 1: `./mvnw test` 379 test, 0 errori (nuovo `ViewAccessTest.segreteria_gestionePagamenti_ricercaTestuale`).
- Il focus da computer è eseguito nel browser (`executeJs` + `matchMedia`): non verificabile nei test browserless; da controllare a mano aprendo Pagamenti.
