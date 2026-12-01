# Piano: pulsante Copia accanto ai link degli eventi

## Richiesta

Vicino ai link generati degli eventi, oltre al pulsante "WhatsApp", un piccolo pulsante "Copia" che copia l'indirizzo
negli appunti. Voce `[F-2026-12-01/EVENTI.3]` in `docs/FUNZIONALITA.md`.

## Analisi

- Link generati nella pagina dell'evento (`EventoView`): link per il gruppo ("Condividi e promemoria"), link personale
  (dialog) e link al riepilogo (dialog), ognuno con un campo "Link" in sola lettura e il pulsante WhatsApp. I
  promemoria "Da sollecitare"/"Da ricordare" sono messaggi, non link da copiare.
- Gli appunti si scrivono solo dal browser e durante il gesto dell'utente (Safari su iPhone lo pretende): una chiamata
  al server prima della copia può far rifiutare la scrittura. Quindi la copia avviene nel browser, con un ascoltatore
  aggiunto all'elemento; `navigator.clipboard` esiste solo su https (e localhost): altrimenti si usa la vecchia copia
  da un campo di testo nascosto.

### Decisioni

- [F-2026-12-01/EVENTI.3] Richiesta chiara, nessuna domanda: pulsante "Copia" (icona copia) accanto a "WhatsApp" per i
  tre link (gruppo, personale, riepilogo); copia l'indirizzo, non il messaggio; per due secondi mostra "Copiato".
- Tecnica: `views/CopiaTesto.pulsante(testo)` riusabile.

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | `CopiaTesto` e pulsante Copia accanto ai tre link | `views/CopiaTesto`, `EventoView` | `BandaViewTest`, `./mvnw test` | [x] |
| 2 | Guide, Registro; voce completata | `guida/*.md`, `FUNZIONALITA.md` | `./mvnw test` | [x] |

## Fuori ambito

- Copia dei messaggi dei promemoria.

## Registro

- `./mvnw test`: 443 test, tutti verdi (`BandaViewTest.maestro_creaIlLinkAlRiepilogo…` controlla i pulsanti Copia
  del link al riepilogo e del link per il gruppo).
- La copia vera negli appunti avviene nel browser: i test browserless non la eseguono. Da provare a mano su
  smartphone (Safari e Chrome) e computer; in produzione c'è https, quindi si usa `navigator.clipboard`.
