# Diritto alla pre-iscrizione anche con quota personalizzata

## Richiesta

[F-2026-11-01/QUOTE.1] Indicare per ogni iscritto se aveva diritto al prezzo di pre-iscrizione anche quando gli si
applica una quota personalizzata, per sapere chi ha fatto davvero la pre-iscrizione.

## Analisi

- La quota applicata è `Iscrizione.tipoQuota` (`TipoQuota` PIENA / PREISCRIZIONE / PERSONALIZZATA), impostata con
  `PagamentoService.impostaTipoQuota` (piena, pre-iscrizione) e `impostaQuota` (personalizzata, chiamata a ogni
  modifica di importo o motivo nel dialog) da `admin/QuotaPagamentiDialog`. Con la personalizzata non resta traccia
  della pre-iscrizione.
- Nuovo campo `Iscrizione.dirittoPreiscrizione` (`Boolean`, colonna `diritto_preiscrizione`, null = no): aggiunto da
  `ddl-auto=update` in produzione, nessuno script. `isPreiscritto()` = tipo PREISCRIZIONE, oppure PERSONALIZZATA con
  il diritto.
- Dove si vede: `admin/PartecipantiCorso.createQuota` (colonna Quota della scheda Iscritti), `views/ElencoPagamenti`
  (righe `RigaPagamento`, filtri a tendina, solo `gestione`), `admin/RiepilogoIscrittiView` (riga del corso, colonna
  "Iscritti" e card), importi di conferma e ricevuta (`DocumentiService.importi` + `templates/importi.ftlh`, email e
  PDF; la conferma deve restare su una pagina, `DocumentiServiceTest.conferma_suUnaSolaPagina…`).

### Decisioni

- [F-2026-11-01/QUOTE.1] La casella "Aveva diritto alla pre-iscrizione" c'è solo con la quota Personalizzata (sotto
  importo e motivo); con Pre-iscrizione il diritto è implicito, con Quota piena è no (il valore salvato si azzera).
- [F-2026-11-01/QUOTE.1] Passando da Pre-iscrizione a Personalizzata la casella parte già spuntata (si può togliere).
- [F-2026-11-01/QUOTE.1] Nei corsi senza prezzo di pre-iscrizione la casella è disattivata con il motivo (modificabile
  se già spuntata); togliere il prezzo di pre-iscrizione al corso resta permesso.
- [F-2026-11-01/QUOTE.1] Staff: badge "Pre-iscritto" nella colonna Quota della scheda Iscritti del corso (con la
  personalizzata); in Pagamenti un badge "Pre-iscritto" e la tendina "Solo pre-iscritti"; nel riepilogo Iscritti il
  numero dei pre-iscritti sulla riga del corso. Pre-iscritto = quota Pre-iscrizione o personalizzata con il diritto.
- [F-2026-11-01/QUOTE.1] Conferma e ricevuta (email e PDF): con quota personalizzata e diritto una riga
  "Pre-iscrizione effettuata entro i termini" sotto lo sconto (anche da sola se la quota è uguale al listino).
- [F-2026-11-01/QUOTE.1] Dati esistenti: nessuno spuntato. Dati demo: un iscritto con quota personalizzata e diritto.

## Passi

| Passo | Cosa | File | Verifica | Stato | Richiesta |
|---|---|---|---|---|---|
| 1 | Campo `dirittoPreiscrizione` + `isPreiscritto()`; `PagamentoService`: `impostaDirittoPreiscrizione` (solo personalizzata, corso con prezzo di pre-iscrizione se si spunta), `impostaQuota` spunta passando da Pre-iscrizione e azzera tornando alla piena, `impostaTipoQuota` azzera; test | `entity/Iscrizione`, `service/PagamentoService`, `TipoQuotaTest` | `./mvnw test` | [x] | |
| 2 | Casella nel dialog Quota e pagamenti; badge nella colonna Quota degli Iscritti; dati demo | `admin/QuotaPagamentiDialog`, `admin/PartecipantiCorso`, `DatiDemo`, `ViewAccessTest` | `./mvnw test` | [x] | |
| 3 | Pagamenti: badge e filtro "Solo pre-iscritti"; riepilogo Iscritti: pre-iscritti per corso | `views/ElencoPagamenti`, `service/PagamentoService` (`IscrittiCorso`), `admin/RiepilogoIscrittiView`, test | `./mvnw test` | [x] | |
| 4 | Conferma e ricevuta: riga "Pre-iscrizione effettuata entro i termini" | `service/DocumentiService`, `templates/importi.ftlh`, `DocumentiServiceTest` | `./mvnw test` | [x] | F-2026-11-01/QUOTE.1 |
| 5 | Guida dello staff, CLAUDE.md, Registro | `guida/staff.md`, `CLAUDE.md`, questo piano | `./mvnw test` | [x] | |

## Fuori ambito

- Nessuna deduzione automatica del diritto dai motivi delle quote esistenti.
- Le famiglie non vedono il dato nelle proprie pagine (solo nella conferma e nella ricevuta).

## Registro

- 1: campo, servizio e `TipoQuotaTest.dirittoPreiscrizione_conLaQuotaPersonalizzata`.
- 2: casella nel dialog e badge nella scheda Iscritti; caso demo Nicolò Fontana (Pianoforte, 520 € "Merito", con
  diritto): il totale "Da incassare" del test della dashboard passa da 10.365 a 10.235 €.
- 3: in Iscritti la nuova colonna "Pre-iscritti" sposta di uno gli indici delle colonne successive nei test.
- 4: la conferma più lunga (sconto con motivo, pre-iscrizione effettuata, due opzioni) resta su una pagina.
- Verifica finale: `./mvnw test` 374 test, 0 errori. Nessuna prova nel browser. In produzione la colonna
  `diritto_preiscrizione` è aggiunta da `ddl-auto=update`, nessuno script.
