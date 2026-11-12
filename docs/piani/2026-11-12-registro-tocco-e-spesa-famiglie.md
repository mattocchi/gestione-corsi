# Registro "Tocco sul nome" predefinito e spesa prevista per famiglia

## Richiesta

[F-2026-11-12/REGISTRO.1] Nel registro delle presenze "Tocco sul nome" diventa la vista predefinita, "Compatta" si nasconde, "Attuale" resta come alternativa.
[F-2026-11-12/GENITORI.1] Per ogni famiglia (genitore) un riepilogo di quanti corsi hanno i figli e della spesa totale prevista.

## Analisi

- `views/VistaRegistro` (enum ATTUALE, COMPATTA, TOCCO; `corrente()` con ATTUALE di default; scelta in `localStorage`, chiave `vista-registro`). `RegistroLezioneView` crea le schede da `VistaRegistro.values()`; `RegistroCompatto` serve sia COMPATTA sia TOCCO.
- `admin/GenitoriView` (elenco, `findAllWithFigli`, `CardMobile`) e `admin/GenitoreView` (pagina della scheda, `PaginaScheda`).
- `PagamentoService.righePagamenti()` dà quota dovuta (`Iscrizione.getQuotaDovuta()`, con opzioni e varianti) e pagato per ogni iscrizione, con il genitore dell'allievo; `situazioneDeiFigli` fa lo stesso conto per la dashboard del genitore ma solo sui corsi pubblicati.

### Decisioni

- [F-2026-11-12/REGISTRO.1] Vale per tutti i ruoli (insegnanti, admin, segreteria): schede "Tocco sul nome" (predefinita) | "Attuale"; "Compatta" non si offre più (il codice di `RegistroCompatto` resta per Tocco).
- [F-2026-11-12/REGISTRO.1] Le scelte già ricordate sui dispositivi si ignorano una volta (nuova chiave di `localStorage`): tutti ripartono da "Tocco sul nome".
- [F-2026-11-12/GENITORI.1] Nell'elenco Genitori colonne "Corsi", "Spesa prevista", "Pagato", "Residuo" (ordinabili, anche nella card da smartphone, totali in fondo) e nella pagina del genitore un riquadro con il riepilogo e il dettaglio per figlio.
- [F-2026-11-12/GENITORI.1] Contano le iscrizioni dei figli ai corsi attivi, anche non pubblicati; "Corsi" = numero di iscrizioni (due figli nello stesso corso = 2); Spesa prevista = somma delle quote dovute (con opzioni e varianti).

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | Registro: schede Tocco sul nome (predefinita) e Attuale, Compatta tolta (con `StatoPresenzaToggle.compatto`), nuova chiave di `localStorage` | `VistaRegistro`, `RegistroCompatto`, `RegistroLezioneView`, `StatoPresenzaToggle`, `ViewAccessTest` | `./mvnw test` | [x] |
| 2 | `PagamentoService.spesaFamiglie()` / `spesaPerFiglio(genitoreId)` (record `SpesaFamiglia`): corsi, quota, pagato, residuo dei corsi attivi dei figli, con test | `PagamentoService`, `PagamentoServiceTest` | `./mvnw test` | [x] |
| 3 | Genitori: colonne Corsi, Spesa prevista, Pagato, Residuo e card, totali in fondo (delle famiglie trovate con Cerca); pagina del genitore: sezione "Corsi attivi dei figli" con totali e una riga per figlio | `GenitoriView`, `GenitoreView`, `ViewAccessTest` | `./mvnw test` | [x] |
| 4 | Guida, CLAUDE.md, Registro | `guida/staff.md`, `guida/insegnante.md`, `CLAUDE.md`, piano | `./mvnw test` | [x] |

## Fuori ambito

- Nessun filtro per anno scolastico nell'elenco Genitori (solo corsi attivi).
- La dashboard del genitore resta com'è (Pagato / Da pagare).

## Registro

- Passo 1: tolta la vista Compatta (costante dell'enum, riga compatta di `RegistroCompatto`, `StatoPresenzaToggle.compatto()`); schede Tocco sul nome | Attuale, predefinita Tocco; nuova chiave `vista-registro-2`. I test del registro scritti sulla vista Attuale la scelgono per la sessione in un `@BeforeEach` di `ViewAccessTest`.
- Passo 2: `PagamentoService.spesaFamiglie()` e `spesaPerFiglio(genitoreId)` (record `SpesaFamiglia`), test in `PagamentoServiceTest`: il residuo è la somma dei residui delle iscrizioni.
- Passo 3: colonne e card in Genitori con i totali in fondo che seguono Cerca; sezione "Corsi attivi dei figli" nella pagina del genitore. Nei test la colonna Azioni dei Genitori è `AZIONI_GENITORE` (era l'indice 5).
- Verifica finale: `./mvnw test` 400 test, 0 errori. Non provato nel browser (nessun avvio dell'app): da controllare a vista la larghezza delle colonne di Genitori da computer e la card a 390px.

