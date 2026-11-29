# Piano: eventi della banda con adesioni dei musicisti

## Richiesta

Raccogliere le adesioni dei musicisti agli eventi (servizi musicali) con un link condiviso su WhatsApp la cui anteprima
mostra il nome dell'evento; riepilogo per sezione con i numeri minimi; nuovi ruoli MUSICISTA, STAFF (sue sezioni) e
MAESTRO (tutte le sezioni). Sviluppo sul branch `feature/eventi`. Voci `[F-2026-11-29/EVENTI.1-7]`,
`[F-2026-11-29/RUOLI.1-3]` in `docs/FUNZIONALITA.md`.

## Analisi

- I ruoli sono stringhe in `user_roles` (`User.roles`): MUSICISTA, STAFF, MAESTRO si aggiungono senza migrazioni, ma
  vanno elencati dove i ruoli sono enumerati (`MainLayout`, `ProfiloView`, Utenti) e in `MenuApp` (nuovo gruppo
  "Banda" e area per i ruoli della banda).
- Schede per ruolo: `SchedeRuoliService` crea la scheda mancante per INSEGNANTE/GENITORE/ALLIEVO; si aggiunge
  MUSICISTA → `Musicista` (senza `Anagrafica`: nome, cognome, email, telefono sono già su `User`).
- Anteprima del link su WhatsApp: il crawler legge i meta Open Graph dell'HTML iniziale, senza eseguire JavaScript.
  `Application.configurePage(AppShellSettings)` è chiamato per ogni pagina di bootstrap: per il percorso
  `/evento/<token>` si aggiungono `og:title` (nome evento) e `og:description` (date) leggendo l'evento dal token.
  La pagina `evento/<token>` è `@AnonymousAllowed` (estende `PaginaPubblica`).
- Link personali senza login: come `RecuperoPassword`, si salva solo lo SHA-256 del token (per evento×musicista).
- Tabelle nuove create da `ddl-auto=update` in produzione: nessuno script di migrazione.

### Decisioni

- [F-2026-11-29/EVENTI.1] Fase 1 senza invii automatici; "Condividi su WhatsApp" (wa.me con testo e link) nella pagina
  dell'evento; anteprima con nome e date.
- [F-2026-11-29/EVENTI.2] Date multiple (`EventoData`), ognuna con orari facoltativi; risposta per data
  PRESENTE/ASSENTE/INCERTO + una nota per evento.
- [F-2026-11-29/EVENTI.3] `Musicista.attivo` sì/no, anni di associazione come elenco di anni; eventi per tutti i
  musicisti attivi; rispondono solo gli attivi.
- [F-2026-11-29/EVENTI.4] Link di gruppo → pagina pubblica → accesso con utente e password (poi risposta); link
  personali di riserva (token per evento e musicista) mandati dallo staff via wa.me, risposta senza login.
- [F-2026-11-29/EVENTI.5] Nessun invio automatico: elenchi "Da sollecitare" (senza risposta, termine adesioni) e "Da
  ricordare" (presenti/incerti, vigilia) con wa.me precompilato. Chiusura: termine adesioni facoltativo, altrimenti
  giorno prima dell'ultima data; dopo correggono solo staff (sue sezioni), maestro, admin, segreteria.
- [F-2026-11-29/EVENTI.6] `Sezione` (Impostazioni › Sezioni) con `minimo` predefinito, sovrascrivibile per evento;
  nell'evento conta la sezione principale, staff/maestro possono assegnare una secondaria.
- [F-2026-11-29/EVENTI.7] Branch `feature/eventi`.
- [F-2026-11-29/RUOLI.1] MUSICISTA: "Eventi" e "Le mie presenze", vede solo le proprie risposte. Eventi gestiti da
  admin, segreteria, maestro. Musicisti gestiti da admin e segreteria (eliminazione solo admin).
- [F-2026-11-29/RUOLI.2] STAFF: sezioni associate (scelte in Impostazioni › Sezioni, campo "Staff"); vede eventi e
  risposte delle sue sezioni, corregge risposte e sezione nell'evento, musicisti delle sue sezioni in sola lettura.
- [F-2026-11-29/RUOLI.3] MAESTRO: vede tutte le sezioni, gestisce gli eventi, corregge le risposte, musicisti in sola
  lettura. Ruoli cumulabili con MUSICISTA.
- Tecnica: nomi di menu "Banda" › "Eventi", "Musicisti"; per il musicista "Eventi", "Le mie presenze".

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 0 | Branch `feature/eventi` (registrazione richiesta) | — | `git branch` | [x] |
| 1 | `Sezione` (nome, minimo, attiva, staff = utenti STAFF) + `SezioneService` + scheda Impostazioni › Sezioni | entity, repository, service, `admin/SezioniScheda`, `ImpostazioniView` | test service, `./mvnw test` | [x] |
| 2 | Ruoli MUSICISTA/STAFF/MAESTRO: elenco ruoli, `MenuApp` gruppo Banda, `ProfiloView`, Home senza errori per i nuovi ruoli | `MainLayout`, `MenuApp`, `ProfiloView`, Utenti | `./mvnw test` |[x] |
| 3 | `Musicista` (user, attivo, anni associato, principale, secondarie) + `MusicistaService` + `PermessiBanda` (chi vede/gestisce cosa) + scheda creata da `SchedeRuoliService` | entity, repository, service | test service | [x] |
| 4 | Pagine "Musicisti" e scheda musicista (admin/segreteria modifica; maestro e staff in lettura) | `admin/MusicistiView`, `admin/MusicistaView` (in `admin` per riusare `PaginaScheda`) | test browserless | [x] |
| 5 | `Evento` + `EventoData` (date, orari), termine adesioni, minimi per sezione, token pubblico + `EventoService` | entity, repository, service | test service |[x] |
| 6 | `Adesione` (evento, musicista; risposta per data, nota e sezione per evento) + `AdesioneService` (chiusura, correzioni per ruolo, riepilogo per sezione); eliminando un utente lo si toglie dallo staff delle sezioni | entity, repository, service | test service | [x] |
| 7 | Pagine "Eventi" (elenco per ruolo, Prossimi/Passati) e pagina evento (risposta del musicista, riepilogo per sezione, risposte, correzioni, sezione) + modifica `eventi/nuovo`, `eventi/<id>/modifica` | `banda/EventiView`, `banda/EventoView`, `banda/EventoFormView`, `banda/BandaUI` | test browserless | [x] |
| 8 | Pagina pubblica `evento/<codice>` con meta Open Graph (`AnteprimaEvento`); chi è collegato va alla pagina dell'evento, gli altri "Accedi per rispondere" | `banda/EventoPubblicoView`, `banda/AnteprimaEvento`, `Application` | test; curl og:title a fine piano | [x] |
| 9 | Link personali di riserva (hash del token per evento×musicista, un nuovo link annulla il vecchio) creati da chi può correggere il musicista, mandati con wa.me; risposta senza login in `evento/<codice>?p=…` (`RispostaForm` condiviso) | `LinkAdesione`, `LinkAdesioneService`, `EventoView`, `EventoPubblicoView`, `WhatsApp` | test service e browserless | [x] |
| 10 | "Condividi su WhatsApp", elenchi Da sollecitare / Da ricordare con wa.me | `EventoView` | test browserless |[x] |
| 11 | "Le mie presenze" del musicista e sezione Home con i prossimi eventi | `banda/MiePresenzeView`, `HomeView` | test browserless |[x] |
| 12 | Dati demo: sezioni, musicisti, staff, maestro, eventi (anticipato prima del 7: servono utenti della banda nei test delle pagine) | `DatiDemoBanda`, `DataInitializer` | `./mvnw test` | [x] |
| 13 | Guida (`banda.md`, sezione Banda della guida staff), CLAUDE.md, Registro; voci di FUNZIONALITA completate | `guida/*.md`, `GuidaView`, `CLAUDE.md` | `./mvnw test`, curl og:title | [x] |

## Fuori ambito

- Invio automatico di messaggi WhatsApp (conferma risposta, promemoria): fase 2 con WhatsApp Business Cloud API
  (account Meta, numero dedicato, modelli approvati, costi). [F-2026-11-29/EVENTI.5] resta aperta per questa parte.
- Validazione col numero di telefono (sostituita da login + link personali).

## Registro

- Tutti i passi completati (il 12, dati demo, anticipato prima del 7 per avere utenti della banda nei test).
- `./mvnw test`: 424 test, tutti verdi (nuovi: `SezioneServiceTest`, `MusicistaServiceTest`, `EventoServiceTest`,
  `AdesioneServiceTest`, `LinkAdesioneServiceTest`, `WhatsAppTest`, `BandaViewTest`; aggiornati in `ViewAccessTest`
  il conteggio degli utenti, i gruppi del menu dello staff e i collegamenti delle guide).
- App avviata in dev: `curl /evento/<codice>` senza login risponde 200 con `og:title` "Festa patronale",
  `og:description` con data, orari e luogo, `og:image` col logo: l'anteprima di WhatsApp mostrerà il nome.
  In produzione `APP_URL` deve essere l'indirizzo pubblico (usato per og:url, og:image e i link condivisi).
- Non verificato nel browser: il ritorno all'evento dopo il login da "Accedi per rispondere" (link a caricamento
  completo verso `eventi/<id>`, pagina protetta) e la resa su smartphone delle nuove pagine; da provare a mano.
- Con un utente eliminato si tolgono anche i suoi incarichi di staff nelle sezioni (emerso dai test: prima falliva sul
  vincolo di `sezione_staff`).
- Produzione: solo tabelle nuove (sezioni, sezione_staff, musicisti, musicista_sezioni, musicista_anni_associato,
  eventi, evento_date, evento_data_orari, evento_minimi, adesioni, adesione_risposte, link_adesioni), create da
  `ddl-auto=update`; nessuno script di migrazione.
- Resta aperta [F-2026-11-29/EVENTI.5] per l'invio automatico via WhatsApp Business API (fase 2).
- Le voci completate sono segnate tutte nel commit di chiusura (sono state completate da più passi insieme).

