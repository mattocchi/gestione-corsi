# Varianti di prezzo e opzioni con importo di pre-iscrizione

## Richiesta

[F-2026-11-02/STRUMENTO.1] In alcuni corsi serve un prezzo pieno e di pre-iscrizione diverso per alcuni allievi, in
base allo strumento scelto: usare le opzioni anche per un decremento, con importo diverso per quota piena e
pre-iscrizione (o un'altra soluzione).

## Analisi

- Le opzioni aggiuntive (`OpzioneCorso`, tabella `corso_opzioni`: descrizione, importo > 0) si attivano per iscritto
  (`Iscrizione.opzioni`, tabella `iscrizione_opzioni`) e si sommano alla quota del corso in
  `Iscrizione.getQuotaDovuta()`. Si usano in `CorsoService.salva/impostaOpzione/duplica/delete`,
  `PagamentoService.Situazione` (opzioni + `quotaCorso()` per differenza), `DocumentiService.importi` +
  `templates/importi.ftlh` (righe "Opzione: …"), `views/PrezziCorso`, `views/PagamentiAllievoDialog`,
  `admin/OpzioniCorsoFields` (sezione del corso), `admin/PartecipantiCorso` (colonna "Opzioni", colonna "Quota"),
  `DatiDemo`.
- Proposta alternativa (più listini per corso) valutata con l'utente: scelte le opzioni con due importi.
- Nuove colonne facoltative `corso_opzioni.importo_preiscrizione` e `corso_opzioni.tipo`: le aggiunge `ddl-auto=update`,
  nessuno script per MySQL; le opzioni esistenti restano aggiuntive con lo stesso importo per tutti.

### Decisioni

- [F-2026-11-02/STRUMENTO.1] Si estendono le opzioni (non listini separati): ogni opzione ha l'importo per la quota
  piena e, facoltativo, quello per la pre-iscrizione (vuoto = uguale all'importo pieno); gli importi possono essere
  negativi (sconto), non zero.
- [F-2026-11-02/STRUMENTO.1] Importo applicato: quota piena → pieno; pre-iscrizione → pre-iscrizione; personalizzata →
  pre-iscrizione se è spuntato "Aveva diritto alla pre-iscrizione", altrimenti pieno (`Iscrizione.isPreiscritto()`).
- [F-2026-11-02/STRUMENTO.1] Due tipi nel corso: "Opzioni aggiuntive" (caselle, anche più d'una per iscritto) e
  "Varianti di prezzo" (es. lo strumento: al massimo una per iscritto, nessuna = prezzo base del corso).
- [F-2026-11-02/STRUMENTO.1] La variante si sceglie sia nella scheda Iscritti del corso (colonna "Variante di prezzo",
  solo se il corso ne ha) sia nel dialog "Quota e pagamenti".
- [F-2026-11-02/STRUMENTO.1] Conferma, ricevuta (email e PDF) e i prezzi visti dalle famiglie mostrano "Variante di
  prezzo: Chitarra" con l'importo solo se l'iscritto ne ha una; senza variante nulla cambia.
- [F-2026-11-02/STRUMENTO.1] Una modifica che porterebbe sotto zero la quota dovuta di un iscritto (attivare
  variante/opzione, cambiare importi o prezzi del corso, cambiare quota applicata) è rifiutata con un messaggio.
- Tecnica: varianti e opzioni nella stessa tabella (`OpzioneCorso.tipo`, `TipoOpzione` AGGIUNTIVA / VARIANTE, null =
  AGGIUNTIVA); stesse regole di eliminazione delle opzioni (solo admin, solo se nessun iscritto la ha); "Duplica" le
  copia; nei dati demo una variante sul corso Propedeutica.

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | Entità: `TipoOpzione`, `OpzioneCorso.tipo` e `importoPreiscrizione`, `importoPer(preiscritto)`; `Iscrizione.getQuotaDovuta()` con l'importo applicato, `getVariante()` | `entity/OpzioneCorso`, `entity/TipoOpzione`, `entity/Iscrizione`, `IscrizioneTest` | `./mvnw test` | [x] |
| 2 | `CorsoService`: salva con tipo e due importi (anche negativi), `impostaVariante` (una sola), controllo quota non negativa (opzioni, varianti, prezzi del corso, quota applicata in `PagamentoService`), duplica | `service/CorsoService`, `service/PagamentoService`, `OpzioniCorsoTest` | `./mvnw test` | [x] (commit unico con il 3: toccano gli stessi file) |
| 3 | Importi applicati in `Situazione`, conferma e ricevuta ("Variante di prezzo: …"), prezzi delle famiglie | `PagamentoService`, `DocumentiService`, `templates/importi.ftlh`, `views/PrezziCorso`, `views/PagamentiAllievoDialog`, `DocumentiServiceTest` | `./mvnw test` (conferma su una pagina) | [x] |
| 4 | Dati del corso: sezioni "Opzioni aggiuntive" e "Varianti di prezzo" con importo e importo di pre-iscrizione | `admin/OpzioniCorsoFields`, `admin/DatiCorsoForm`, `ViewAccessTest` | `./mvnw test` | [x] |
| 5 | Iscritti: colonna "Variante di prezzo" e dettaglio nella Quota; scelta nel dialog "Quota e pagamenti" | `admin/PartecipantiCorso`, `admin/QuotaPagamentiDialog`, `views/Formati`, `ViewAccessTest` | `./mvnw test` | [x] |
| 6 | Dati demo, Guida dello staff, CLAUDE.md | `DatiDemo`, `guida/staff.md`, `CLAUDE.md`, `ViewAccessTest` | `./mvnw test` | [x] |
| 7 | Registro | questo file | build e test | [x] |

## Fuori ambito

- Filtri o colonne per variante in Pagamenti e nel riepilogo Iscritti.
- Listini separati per corso (alternativa scartata).

## Registro

- 2026-11-02: passi 1–6 completati; i passi 2 e 3 in un unico commit perché toccano gli stessi file
  (`PagamentoService`). `./mvnw test` completo verde (ViewAccessTest 201 test). Nuovi test: `IscrizioneTest`
  (importi secondo la pre-iscrizione), `OpzioniCorsoTest` (una variante per iscritto, quota mai negativa, duplica),
  `DocumentiServiceTest` (conferma con variante ancora su una pagina), `ViewAccessTest` (sezione nel corso, colonna in
  Iscritti, scelta nel dialog).
- I dati demo cambiano il totale "Da incassare" della dashboard (-40 €): test aggiornato.
- Produzione: le colonne `corso_opzioni.importo_preiscrizione` e `corso_opzioni.tipo` le aggiunge `ddl-auto=update`;
  nessuno script. Non verificato nel browser (solo test browserless).
