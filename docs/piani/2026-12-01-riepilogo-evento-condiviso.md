# Piano: riepilogo dell'evento in sola lettura, condivisibile senza accesso

## Richiesta

Nella scheda dell'evento un link per vedere l'evento come il maestro ma in sola lettura (tutto, presenze comprese), da
condividere su WhatsApp senza chiedere l'accesso. Voce `[F-2026-12-01/EVENTI.2]` in `docs/FUNZIONALITA.md`.

## Analisi

- Il link pubblico `evento/<codice>` porta solo a rispondere; i link personali (`LinkAdesione`) salvano solo l'hash
  SHA-256 del token (`RecuperoPasswordService.hash`): stesso schema per il riepilogo.
- `AdesioneService.prospetto(eventoId, username)` controlla i permessi dell'utente: serve una variante con tutte le
  sezioni per un link già verificato.
- La tabella a gruppi è costruita dentro `EventoView` (`TreeGrid<Voce>`), l'elenco compatto è già un componente
  (`RisposteCompatte`): la tabella va estratta in un componente riusabile in sola lettura.
- `PaginaPubblica` ha un riquadro stretto (`max-w-sm`): il riepilogo usa una pagina pubblica sua, larga.
- Anteprima su WhatsApp: meta Open Graph da `AnteprimaEvento` in `Application.configurePage`.
- Produzione: tabella nuova `link_riepiloghi` creata da `ddl-auto=update`.

### Decisioni

- [F-2026-12-01/EVENTI.2] Codice segreto casuale per evento, diverso dal link per rispondere; "Nuovo link" annulla il
  precedente; in database solo l'hash; il link scade 7 giorni dopo l'ultima data dell'evento.
- [F-2026-12-01/EVENTI.2] Contenuto come il maestro: date, luogo, descrizione, stato delle adesioni, tutte le sezioni con
  presenti/incerti/assenti e minimo, i musicisti con numero di registro, nome, risposta e nota; nessun telefono, link o
  pulsante. Su computer la tabella a gruppi, su smartphone l'elenco compatto.
- [F-2026-12-01/EVENTI.2] Lo creano e condividono admin, segreteria e maestro (non lo staff).
- Tecnica: `LinkRiepilogo` (tabella `link_riepiloghi`, uno per evento), `LinkRiepilogoService`; pagina
  `banda/RiepilogoEventoView` su `riepilogo-evento/<token>` (`@AnonymousAllowed`), componente `banda/RisposteTabella`.

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | `LinkRiepilogo` + `LinkRiepilogoService` (crea, stato, prospetto dal token con scadenza; eliminato con l'evento); `AdesioneService.prospettoCompleto` | entity, repository, service | `LinkRiepilogoServiceTest` | [x] |
| 2 | `RisposteTabella` estratta da `EventoView` (anche in sola lettura) | `banda/RisposteTabella`, `EventoView` | `BandaViewTest` | [x] |
| 3 | Pagina pubblica del riepilogo, anteprima WhatsApp; nella scheda evento "Riepilogo da condividere" con link e WhatsApp | `banda/RiepilogoEventoView`, `AnteprimaEvento`, `EventoView` | `BandaViewTest`, `./mvnw test` | [x] |
| 4 | Guide, CLAUDE.md, Registro; voce completata | `guida/*.md`, `CLAUDE.md`, `FUNZIONALITA.md` | `./mvnw test`, curl og:title | [x] |

## Fuori ambito

- Riepilogo filtrato per sezione (per lo staff).

## Registro

- Tutti i passi completati. `./mvnw test`: 443 test, tutti verdi (nuovi: `LinkRiepilogoServiceTest`,
  `BandaViewTest.maestro_creaIlLinkAlRiepilogo…`, `staff_nonCondivide…`, `anonimo_riepilogoInSolaLettura…`).
- Produzione: solo la tabella nuova `link_riepiloghi`, creata da `ddl-auto=update`. `APP_URL` deve essere l'indirizzo
  pubblico (usato nel link).
- Anteprima WhatsApp verificata nel test (`AnteprimaEvento.meta` con "Presenze – <nome>" e `noindex`); non con curl
  sull'app avviata: il collegamento in `Application.configurePage` è lo stesso del link dell'evento, già verificato.
- Non verificato nel browser: resa della pagina pubblica su computer e smartphone.
- Chi riceve il link vede nomi, risposte e note di tutti: va mandato solo a chi deve vederlo (scritto nel dialog).
