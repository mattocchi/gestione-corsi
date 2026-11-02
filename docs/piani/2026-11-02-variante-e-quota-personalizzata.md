# Variante di prezzo non applicata con la quota personalizzata

## Richiesta

[F-2026-11-02/STRUMENTO.2] La variante di prezzo ("listino") non deve applicarsi se l'iscritto ha una quota
personalizzata.

## Analisi

- Oggi `Iscrizione.getQuotaDovuta()` somma tutte le opzioni attive, variante compresa, a qualunque quota; anche
  `Situazione.di` (conferma, ricevuta, prezzi delle famiglie) le riporta tutte.
- Variante scelta in `admin/PartecipantiCorso` (colonna) e `admin/QuotaPagamentiDialog`.

### Decisioni

- [F-2026-11-02/STRUMENTO.2] Solo la variante di prezzo non si applica con la quota personalizzata; le opzioni
  aggiuntive (es. il kit) si sommano come prima.
- [F-2026-11-02/STRUMENTO.2] La variante resta salvata e torna a valere con la quota piena o la pre-iscrizione; con
  la personalizzata la sua scelta in Iscritti e nel dialog è disattivata con la spiegazione, e conferma, ricevuta e
  prezzi delle famiglie non la mostrano.

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | `Iscrizione.getOpzioniApplicate()` / `getVarianteApplicata()` (senza variante con la personalizzata), usate da quota dovuta e `Situazione` | `entity/Iscrizione`, `service/PagamentoService`, test | `./mvnw test` | [x] |
| 2 | UI: scelta della variante disattivata con la personalizzata (Iscritti e dialog), dettaglio della colonna Quota | `admin/PartecipantiCorso`, `admin/QuotaPagamentiDialog`, `ViewAccessTest` | `./mvnw test` | [x] |
| 3 | Guida, CLAUDE.md, Registro | `guida/staff.md`, `CLAUDE.md`, questo file | `./mvnw test` | [x] |

## Fuori ambito

- Nessun cambiamento ai dati: le varianti già assegnate a chi ha la personalizzata restano salvate.

## Registro
- 2026-11-02: passi 1–3 completati, `./mvnw test` completo verde. Test aggiornati: `IscrizioneTest`, `OpzioniCorsoTest`
  (la quota personalizzata ignora la variante, che torna con la pre-iscrizione), `DocumentiServiceTest` (conferma
  personalizzata senza variante, con pre-iscrizione e variante ancora su una pagina), `ViewAccessTest` (scelta
  disattivata nel dialog con la personalizzata). Nessun cambiamento ai dati. Non verificato nel browser.
