# Prestazioni del backend — gruppo 3 della revisione

## Richiesta

Dalla revisione generale del backend del 2026-12-22, gruppo 3: ridurre le query delle pagine principali (letture una
per una, dati di sempre caricati per mostrarne una parte, calcoli ripetuti), senza cambiare cosa mostrano.

## Analisi

Misura di partenza (`prestazioni/QueryPerPaginaTest`: query SQL preparate dai servizi che caricano la pagina, dati
demo di dev; con i dati di produzione crescono con iscrizioni, lezioni e presenze):

| Pagina | Query |
|---|---|
| Pagamenti (staff) | 47 |
| Home staff | 187 |
| Iscritti | 85 |
| Riepilogo corsi (PDF) | 115 |
| Allievi | 98 |
| Corsi | 52 |
| Genitori | 49 |
| Rimborsi | 46 |
| Documenti conferme | 50 |
| Documenti attestazioni | 19 |
| Home genitore | 3 |
| Calendario genitore | 32 |
| Calendario staff | 37 |
| Pagamenti genitore | 2 |

Cause trovate dalla revisione:
- nessun `hibernate.default_batch_fetch_size`: le associazioni e le raccolte caricate subito (EAGER) senza
  `@BatchSize` partono con una query per elemento (`Iscrizione.opzioni`, `Lezione.corso`, `Corso.insegnante`,
  `Allievo.genitore`, `Iscrizione.gruppo`, `Presenza.lezione`…);
- `BilancioService.costiPrevistiPerCorso`/`oreDonateTotali`/`prospetto`: per ogni insegnante tutte le lezioni e le
  presenze di sempre;
- `CorsoService.findAll` (iscritti con `JOIN FETCH`) usato anche solo per riempire i filtri corso e per contare;
- `CalendarioService.vociDi`: tutte le presenze di sempre dell'allievo, poi il filtro del mese in memoria;
- Home e riepilogo dei corsi rileggono le stesse iscrizioni più volte; `iscrittiPerCorso` legge tutti i corsi;
- `InvitoUI`: una query per riga di griglia.

### Decisioni

- Nessun cambiamento visibile: stessi dati e stesso ordine; le misure guidano i passi (un passo che dopo il
  precedente non porta più nulla si segna come non necessario).

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | Test di misura delle query per pagina | `QueryPerPaginaTest` | conteggi stampati | [x] |
| 2 | `hibernate.default_batch_fetch_size=100` | `application.properties` | misura; `./mvnw test` | [x] Pagamenti 47→10, Home staff 187→77, Allievi 98→17, Corsi 52→8. |
| 3 | `BilancioService`: costi e ore donate con query aggregate, solo corsi attivi o anno scelto | `BilancioService`, repository | misura; test del bilancio; `./mvnw test` | [x] Lezioni, presenze e corsi di tutti gli insegnanti letti una volta (`Archivio`); stessi conti, verificati da `BilancioServiceTest`. Home staff 77→55, Iscritti 45→25, Rimborsi 44→14. |
| 4 | Filtri corso e Corsi senza caricare gli iscritti | `CorsoService`, `AllieviView`, `LezioniView`, `CorsiView` | misura; `./mvnw test` | [x] `CorsoService.elenco()`/`numeroIscritti()`; le query restano poche (Allievi 17→15, Corsi 8), il guadagno è nelle righe: non si caricano più tutte le iscrizioni di sempre con i loro allievi. |
| 5 | Calendario e Home delle famiglie: solo le presenze del periodo | `CalendarioService`, `PresenzaRepository` | misura; test del calendario | [x] Query invariate dopo il passo 2 (Calendario genitore 18, Home genitore 27, misurate con laura.ferri: prima la misura usava giulia.conti, che è un'insegnante); il guadagno è nelle righe: solo le presenze del mese o da oggi, dei corsi attivi. |
| 6 | Home staff, Iscritti e riepilogo dei corsi: niente letture ripetute | `PagamentoService`, `DashboardService`, `RiepilogoCorsiService` | misura; `./mvnw test` | [~] Non necessario dopo i passi 2-3: le chiamate della Home staff fanno 5-14 query ciascuna, quasi tutte caricamenti a blocchi delle associazioni (crescono con i tipi di entità, non con le righe); unirle complicherebbe il codice per pochi millisecondi. Aggiunto il dettaglio per chiamata alla misura. |
| 7 | `InvitoUI`: permessi letti una volta per pagina | `InvitoUI`, viste | `./mvnw test` | [x] Ruoli della sessione (affidabili dopo la chiusura delle sessioni del gruppo 2); `invita` li ricontrolla dal database. |
| 8 | Registro con le misure finali | questo file | — | [x] |

## Fuori ambito

Rimozione delle conversioni eseguite a ogni avvio (`*Iniziali`): richiede un controllo sul database di produzione,
gruppo 4. Indici su `lezioni.data`/`corsi.attivo`: irrilevanti con i volumi attuali.

## Registro

Eseguito il 2026-12-22, un commit per passo, `./mvnw test` verde dopo ogni passo (JDK 21): 454 test, nessun errore.

Query per pagina sui dati demo, prima → dopo (`QueryPerPaginaTest`):

| Pagina | Prima | Dopo |
|---|---|---|
| Pagamenti (staff) | 47 | 10 |
| Home staff | 187 | 55 |
| Iscritti | 85 | 25 |
| Riepilogo corsi (PDF) | 115 | 41 |
| Allievi | 98 | 15 |
| Corsi | 52 | 8 |
| Genitori | 49 | 12 |
| Rimborsi | 46 | 14 |
| Documenti conferme | 50 | 13 |
| Documenti attestazioni | 19 | 7 |
| Calendario staff | 37 | 22 |

Le pagine del genitore (Home 27, Calendario 18, Pagamenti 10, con laura.ferri) sono state misurate solo dopo il
passo 2: la prima misura usava per errore un'insegnante.

- Il guadagno maggiore è il passo 2 (una riga di configurazione); i passi 4 e 5 non riducono le query ma le righe
  lette (iscrizioni e presenze di sempre), che con i dati di produzione crescono ogni anno.
- Con i dati demo i numeri "prima" sono già piccoli: in produzione, con più iscrizioni, presenze e lezioni, la
  differenza è maggiore, perché prima le query crescevano con le righe e ora con i tipi di entità.
- Non misurati i tempi: nessun profilo su MySQL; consigliato provare Home staff e Pagamenti sul server di staging dopo
  il deploy.
- Passo 6 non necessario (vedi tabella dei passi). Restano fuori: conversioni all'avvio e indici (gruppo 4 / volumi).
