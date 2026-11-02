# Variante di prezzo come listino con la quota personalizzata

## Richiesta

[F-2026-11-02/STRUMENTO.3] Con la quota personalizzata si può comunque scegliere la variante di prezzo, che rappresenta
il listino dell'iscritto: la stampa riporta il listino con la variante e, se c'era il diritto, il prezzo con la
pre-iscrizione, poi si applica la quota personalizzata (senza sommarle o togliere la variante).

## Analisi

- Dopo [F-2026-11-02/STRUMENTO.2] la variante con la personalizzata resta salvata ma non si applica
  (`Iscrizione.getOpzioniApplicate()`), e la sua scelta è disattivata in `PartecipantiCorso` e `QuotaPagamentiDialog`.
- Importi di conferma e ricevuta: `DocumentiService.importi` + `templates/importi.ftlh`; prezzi delle famiglie:
  `views/PrezziCorso` (badge sconto rispetto a `Corso.costoTotale`); colonna Quota: `PartecipantiCorso.createQuota`.

### Decisioni

- [F-2026-11-02/STRUMENTO.3] Con la quota personalizzata la scelta della variante resta attiva (Iscritti e dialog), con
  la spiegazione che è il listino dell'iscritto e non si somma; la quota dovuta resta la personalizzata più le opzioni
  aggiuntive.
- [F-2026-11-02/STRUMENTO.3] Stampa (conferma e ricevuta, email e PDF), solo con personalizzata e variante: righe
  barrate "Prezzo di listino (Chitarra)" = listino del corso + variante e, con il diritto alla pre-iscrizione e un
  prezzo di pre-iscrizione nel corso, "Prezzo con pre-iscrizione (Chitarra)" = pre-iscrizione + importo di
  pre-iscrizione della variante con la riga "Pre-iscrizione effettuata entro i termini"; poi "Quota personalizzata
  (motivo)", le opzioni aggiuntive e QUOTA DOVUTA; nessuna riga di sconto.
- [F-2026-11-02/STRUMENTO.3] Colonna Quota di Iscritti e prezzi delle famiglie: con personalizzata e variante il badge
  della differenza si calcola sul listino della variante, con sotto la variante e il suo listino.
- [F-2026-11-02/STRUMENTO.3] Con quota piena o pre-iscrizione la stampa resta com'è (riga "Variante di prezzo: …").

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | `Iscrizione.getListino()` / `getListinoPreiscrizione()` (con la variante salvata); `Situazione` porta la variante non sommata | `entity/Iscrizione`, `service/PagamentoService`, `IscrizioneTest` | `./mvnw test` | [x] |
| 2 | Conferma e ricevuta: listino della variante e quota personalizzata | `service/DocumentiService`, `templates/importi.ftlh`, `DocumentiServiceTest` | `./mvnw test` (una pagina) | [x] |
| 3 | UI: scelta della variante attiva con la personalizzata, badge sul listino della variante (Iscritti, famiglie) | `admin/PartecipantiCorso`, `admin/QuotaPagamentiDialog`, `views/PrezziCorso`, `ViewAccessTest` | `./mvnw test` | [x] |
| 4 | Guida, CLAUDE.md, Registro | `guida/staff.md`, `CLAUDE.md`, questo file | `./mvnw test` | [x] |

## Fuori ambito

- Stampa con quota piena o pre-iscrizione e variante: invariata.

## Registro
- 2026-11-02: passi 1–4 completati, `./mvnw test` completo verde. Test: `IscrizioneTest` (listino e pre-iscrizione
  della variante), `DocumentiServiceTest` (righe della conferma, ancora su una pagina), `ViewAccessTest` (variante
  scelta con la personalizzata senza cambiare la quota, badge e riga del listino in Iscritti). Il badge dei prezzi
  delle famiglie (`PrezziCorso`) non ha un test dedicato. Nessun cambiamento ai dati. Non verificato nel browser.
