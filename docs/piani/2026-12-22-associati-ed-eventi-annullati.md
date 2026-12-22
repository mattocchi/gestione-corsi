# Associati (soci onorari, donazioni, filtri) ed eventi annullati

## Richiesta

[F-2026-12-22/ASSOCIATI.1-4], [F-2026-12-22/EVENTI.1]: la sezione Musicisti diventa l'elenco degli Associati
(musicisti e non), con soci onorari che invece della quota possono versare una donazione, filtri adatti
all'assemblea associativa; gli eventi possono essere da confermare, confermati o annullati.

## Analisi

- `Musicista` è la scheda del ruolo MUSICISTA (`SchedeRuoliService`: un ruolo ↔ una scheda), con `attivo`, sezioni,
  numero di registro, anagrafica e `tesseramenti` per anno (`Tesseramento`: quota versata, data, mezzo). Solo i
  musicisti attivi rispondono agli eventi (`AdesioneService.motivoPerNonRispondere`, prospetto per sezione).
- `MusicistiView` (`musicisti`, admin/segreteria/maestro/staff) ha già anno, colonne Tesserato/Quota, filtri quota e
  mezzo, totali per mezzo (solo admin/segreteria), stato Attivo/Non attivo.
- `Evento` non ha uno stato: è "chiuso" dopo il termine adesioni (`isChiuso`), "concluso" dopo l'ultima data.
- Produzione MySQL con `ddl-auto=update`: le colonne nuove arrivano vuote sulle righe esistenti, quindi i campi nuovi
  sono nullable con un significato per il valore nullo (come `tipo_quota`).

### Decisioni

- [F-2026-12-22/ASSOCIATI.1] La pagina Musicisti diventa **Associati** (stessa pagina e schede; indirizzo `musicisti`
  e alias `associati`) con la casella **"Suona nella banda"** (colonna `suona`, null = sì: i musicisti di oggi restano
  tali). Chi non suona: niente sezioni né ruolo MUSICISTA, non risponde agli eventi; togliere la casella toglie il
  ruolo (sessioni chiuse come per gli altri ruoli), metterla lo dà. Filtri Attivi / Non attivi / Tutti (casella
  "Attivo" esistente, vale per tutti gli associati) e Musicisti / Non musicisti / Tutti.
- [F-2026-12-22/ASSOCIATI.1] Gli associati che non suonano li vedono solo admin e segreteria; maestro e staff
  continuano a vedere solo chi suona.
- [F-2026-12-22/ASSOCIATI.2] **Tipo di socio** sulla scheda: Ordinario / Onorario / Sostenitore (colonna `tipo_socio`,
  null = Ordinario), valido per tutti gli anni; colonna e filtro in elenco. Il socio onorario non deve versare la quota.
- [F-2026-12-22/ASSOCIATI.2] **Donazione** nel tesseramento di ogni anno, per qualsiasi socio e anche insieme alla
  quota: importo (> 0), data e mezzo facoltativi; colonna, filtro "Con donazione" e totali delle donazioni separati da
  quelli delle quote.
- [F-2026-12-22/ASSOCIATI.3] Filtro **"In regola"** nell'anno: ordinari e sostenitori con la quota versata, onorari
  attivi sempre; con il conteggio "N soci in regola". Il resto della gestione dell'assemblea si farà dopo.
- [F-2026-12-22/ASSOCIATI.4] Agli eventi rispondono gli associati attivi che suonano nella banda (come oggi i musicisti
  attivi).
- [F-2026-12-22/EVENTI.1] **Stato dell'evento**: Da confermare → Confermato o Annullato (colonna `stato`, null =
  Confermato: gli eventi di oggi diventano confermati); un evento nuovo nasce Da confermare. Da confermare e
  Confermato raccolgono le risposte come oggi, con badge diversi; Annullato chiude le risposte, esce da promemoria e
  solleciti, ha in "Condividi" un messaggio WhatsApp pronto ("L'evento … è annullato"); le adesioni raccolte restano
  visibili, anche ai musicisti. Lo cambia chi gestisce gli eventi (admin, segreteria, maestro).

Scelte tecniche: la classe resta `Musicista` (tabella `musicisti`), cambiano le etichette; un associato che non suona
ha comunque un utente (generato e disattivato se nuovo, come gli altri); `SchedeRuoliService` considera scheda del
ruolo MUSICISTA solo quella di chi suona (niente "incongruenza" per i non musicisti).

## Passi

| Passo | Cosa | Richiesta | File | Verifica | Stato |
|---|---|---|---|---|---|
| 1 | Dati: `Musicista.suona` e `tipoSocio` (`TipoSocio`), donazione in `Tesseramento`, `isInRegola(anno)`; `Evento.stato` (`StatoEvento`) | — | entity, test | `./mvnw test` | [x] |
| 2 | Servizi associati: salvataggio con "suona" (sezione solo se suona, ruolo MUSICISTA allineato, sessioni chiuse), donazione validata, schede dei ruoli, risposta agli eventi solo di chi suona | ASSOCIATI.4 | `MusicistaService`, `SchedeRuoliService`, `AdesioneService`, test | `./mvnw test` | [x] Da Utenti: dare il ruolo MUSICISTA a un associato lo fa suonare, toglierlo lo lascia associato che non suona. |
| 3 | Scheda e nuovo associato: "Suona nella banda", "Tipo di socio", donazione nei tesseramenti | ASSOCIATI.2 | `MusicistaView`, `NuovoMusicistaDialog`, `TesseramentiFields`, `ProfiloView`, test viste | `./mvnw test` | [x] |
| 4 | Elenco Associati: menu e titolo, colonne Tipo e Donazione, filtri musicisti/attivi/tipo/"In regola"/"Con donazione", totali donazioni, non musicisti solo per admin e segreteria | ASSOCIATI.1, ASSOCIATI.3 | `MusicistiView`, `MenuApp`, test viste | `./mvnw test` | [x] |
| 5 | Stato degli eventi: servizio, scelta nel form, badge in elenco/pagina/Home/presenze/riepilogo/pagina pubblica, annullato chiuso e fuori dai promemoria, messaggio WhatsApp | EVENTI.1 | `Evento`, `EventoService`, `AdesioneService`, viste `banda/`, `HomeView`, test | `./mvnw test` | [x] Dati demo: stati degli eventi, "Concerto all'aperto" annullato con adesioni, socio onorario Giovanni Onorati con donazione. |
| 6 | Guida, CLAUDE.md, Registro | — | `guida/banda.md`, `guida/staff.md`, CLAUDE.md, questo piano | — | [x] |

## Fuori ambito

- Gestione dell'assemblea (convocazione, presenze, deleghe, verbale): prossima richiesta.
- Nessuna ridenominazione di classi e tabelle (`Musicista`, `musicisti`).

## Registro

- Passi 1-6 completati il 2026-12-22 con un commit ciascuno; completate [F-2026-12-22/ASSOCIATI.1-4] e [F-2026-12-22/EVENTI.1].
- Test: `./mvnw test` 460 eseguiti, 0 falliti (prima della funzionalità 453): AssociatoTest (2), MusicistaServiceTest
  (associato che non suona: ruolo, sezioni, donazione, allineamento da Utenti), AdesioneServiceTest (evento annullato),
  BandaViewTest (socio onorario dalla scheda, filtri dell'elenco, maestro vede solo chi suona, stato dal modulo evento).
- Produzione: le colonne nuove (`musicisti.suona`, `musicisti.tipo_socio`, `musicista_tesseramenti.importo_donazione`,
  `data_donazione`, `mezzo_donazione`, `eventi.stato`) le aggiunge `ddl-auto=update` come NULL: null = suona, ordinario,
  confermato. Nessuno script di migrazione.
- Dati demo: stati degli eventi, "Concerto all'aperto" annullato con adesioni, socio onorario Giovanni Onorati (non
  suona) con donazione; `admin_utenti_griglia` conta un utente in più (56).
- Non verificato nel browser: solo test browserless.
- Resta aperta la gestione dell'assemblea (fuori ambito).
