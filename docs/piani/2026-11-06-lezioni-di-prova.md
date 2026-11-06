# Allievi in prova su una lezione

## Richiesta

Admin, segreteria e insegnante possono aggiungere a una lezione una o più persone che fanno una lezione di prova, senza modificare gli iscritti del corso ([F-2026-11-06/LEZIONI.2]).

## Analisi

- Le presenze (`Presenza`: lezione, allievo obbligatorio, stato, note) esistono solo per gli iscritti; "Aggiorna lezioni" (`CorsoService.sincronizzaPartecipanti`) e i cambi di gruppo/orario (`sincronizzaPresenze`) cancellano le presenze di chi non è iscritto: una prova non può essere una `Presenza`.
- Con "solo un nome" la prova è una nuova entità `ProvaLezione` (tabella `lezione_prove`: lezione, nome, cognome), creata da `ddl-auto=update` anche su MySQL (nuova tabella, nessuno script di migrazione). `Lezione.prove` con `cascade = ALL, orphanRemoval`: si cancella con la lezione.
- Costo insegnanti: `BilancioService.presenzePerLezione` (minuti = presenze × durata) somma anche le prove (`ProvaLezioneRepository.contaPerLezione`, stessa forma di quella delle presenze); i servizi restano con la durata una volta sola.
- Permessi: `LezioneService.verificaPermesso` (insegnante del corso, admin, segreteria; corso non attivo solo admin).
- Famiglie: le prove non sono presenze né iscrizioni, quindi calendario, dashboard, documenti e pagamenti non le vedono senza modifiche.

### Decisioni

- [F-2026-11-06/LEZIONI.2] Solo nome e cognome (obbligatori), nessuna scheda allievo, contatto o nota; si registra chi c'era, chi non viene si toglie.
- [F-2026-11-06/LEZIONI.2] Le aggiungono e le tolgono admin, segreteria e l'insegnante del corso (stessi permessi del registro), su lezioni da fare e completate, non su quelle non effettuate.
- [F-2026-11-06/LEZIONI.2] Contano nel costo insegnanti (Bilancio, rimborsi, ore donate) come un allievo presente.
- [F-2026-11-06/LEZIONI.2] Le famiglie non vedono nulla.
- [F-2026-11-06/LEZIONI.2] In Gestisci presenze una sezione "Lezione di prova" sotto gli allievi (non filtrata dalle schede dei gruppi) con "Aggiungi in prova" e il cestino; in Lezioni / Le mie lezioni un badge "N in prova" accanto alla data.
- Tecnica: una lezione da fare cancellata da "Aggiorna lezioni" (festività, fine corso) perde anche le sue prove.

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | Entità `ProvaLezione` + repository; `LezioneService.aggiungiProva` / `eliminaProva` / `prove(lezioneId)` / `provePerLezione()`; prove nel costo di `BilancioService`; test | `entity/ProvaLezione`, `Lezione`, `ProvaLezioneRepository`, `LezioneService`, `BilancioService`, test | `./mvnw test` | [x] |
| 2 | Gestisci presenze: sezione "Lezione di prova" con aggiunta (dialog nome/cognome) e rimozione; badge "N in prova" nell'elenco; guide staff e insegnante; CLAUDE.md; test browserless | `ElencoLezioni`, `guida/*.md`, `ViewAccessTest`, `CLAUDE.md` | `./mvnw test` | [x] |

## Fuori ambito

- Contatti e note della persona in prova; elenco di tutte le prove per ricontattarle.
- Trasformare una prova in iscrizione (si iscrive dagli Iscritti del corso come oggi).

## Registro

- Passo 1: `./mvnw test` 384 test, 0 errori (nuovi `LezioneServiceTest.prova_aggiuntaETolta_contaNelCostoEnonTraGliIscritti` e `prova_siCancellaConLaLezioneAggiunta`).
- Passo 2: `./mvnw test` 385 test, 0 errori (nuovo `ViewAccessTest.insegnante_aggiungeETogliePersoneInProva`).
- Produzione: la tabella `lezione_prove` è nuova e la crea `ddl-auto=update`, nessuno script di migrazione.
- Da controllare a mano nel browser: la sezione "Lezione di prova" nel registro a 390px.
