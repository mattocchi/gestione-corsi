# Piano: registro presenze a pagina intera con le viste a schede

## Richiesta

[F-2026-11-07/MOBILE.3] Il selettore "Vista" diventa una fila di schede. [F-2026-11-07/MOBILE.4] Il popup di Gestisci presenze diventa una pagina che occupa tutto lo spazio.

## Analisi

- Il registro è il dialog `ElencoLezioni.openPresenzeDialog`, con tutti i suoi metodi (prove, luogo, note, insegnanti presenti, cambia data, non effettuata, elimina, schede dei gruppi, registro compatto). Lo aprono il pulsante della lista, il tocco sulla card e i parametri `?lezione=ID&gruppo=…` di Lezioni / Le mie lezioni (usati da `DettaglioLezioneDialog.apriPresenze`, cioè Calendario e Home).
- Una pagina unica `presenze/<id>` per insegnanti, admin e segreteria. Per l'accesso, il service controlla che l'utente possa gestire quella lezione: l'insegnante del corso, oppure admin e segreteria; in un corso non attivo solo l'admin. La regola è la stessa di `verificaPermesso` e del contenuto delle due liste.
- "Recupera" (lezione non effettuata) usa il dialog della nuova lezione della lista: va estratto per usarlo anche dalla pagina.
- La barra in fondo resta sempre visibile perché la pagina è una colonna a tutta altezza: contenuto che scorre (`grow overflow-auto`) e barra `flex-none`, senza `position: fixed`.
- Molti test browserless aprono il registro come dialog: vanno adattati alla pagina.

### Decisioni

- [F-2026-11-07/MOBILE.4] Pagina vera con indirizzo, ovunque (smartphone e computer), "Torna alle lezioni" in alto; dopo Segna completata / Non effettuata / Elimina si torna all'elenco con la notifica.
- [F-2026-11-07/MOBILE.3] Schede della vista in fondo, nella barra fissa con "Altro" (o i pulsanti della vista Attuale) e "Segna completata", anche da computer; default Attuale, scelta ricordata sul dispositivo.
- Tecnica: i vecchi indirizzi `lezioni?lezione=ID` e `lezioni-insegnante?lezione=ID` portano alla nuova pagina; "Torna alle lezioni" va a Lezioni per admin/segreteria e a Le mie lezioni per gli insegnanti.

## Passi

| Passo | Cosa | File | Verifica | Stato | Richiesta |
|---|---|---|---|---|---|
| 1 | `LezioneService.perRegistro(id, username)` (lezione se l'utente la può gestire) e `recuperoDi(id)` | `service/LezioneService`, `repository/LezioneRepository`, test | `./mvnw test` | [x] | |
| 2 | Dialog della nuova lezione / recupero estratto in `NuovaLezioneDialog` | `views/ElencoLezioni`, `views/NuovaLezioneDialog` | `./mvnw test` | [x] | |
| 3 | Pagina `RegistroLezioneView` (route `presenze/:id`) con il registro spostato da `ElencoLezioni`, barra fissa con le schede della vista; lista, card, calendario e Home aprono la pagina; test adattati | `views/RegistroLezioneView`, `views/ElencoLezioni`, `views/DettaglioLezioneDialog`, viste delle lezioni, test | `./mvnw test` | [x] | [F-2026-11-07/MOBILE.3][F-2026-11-07/MOBILE.4] |
| 4 | Guida, CLAUDE.md, Registro | `guida/*.md`, `CLAUDE.md`, piano | `./mvnw test` | [x] | |

## Fuori ambito

- La scelta definitiva della vista dopo la prova con gli insegnanti.

## Registro

- `./mvnw test`: 389 test, 0 errori. Nuovo `LezioneServiceTest.perRegistro_soloChiPuoGestireLaLezione`. I test del registro ora aprono la pagina: si rilegge la griglia della lista dopo il ritorno, e le schede della vista si scelgono con `schedeVista().setValue(...)`.
- Il pulsante "Segna Completata" della vista Attuale ora si chiama "Segna completata", come nelle altre viste.
- Da verificare a mano nel browser, a 390px e da computer: la barra fissa in fondo, le schede della vista che scorrono su smartphone, il tasto Indietro. L'automazione di Chrome era bloccata da un'altra estensione.
- Il parametro `gestione` di `DettaglioLezioneDialog.apriPresenze` non decide più la pagina di destinazione. È rimasto per non cambiare i chiamanti.
