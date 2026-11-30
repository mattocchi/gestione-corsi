# Piano: risposta agli eventi con un tocco

## Richiesta

Per admin e segreteria, e anche per il musicista, inserire la risposta a un evento senza aprire la modifica della riga:
un tocco sullo stato cicla tra gli stati, come nel registro delle lezioni (vista "Tocco sul nome"). Voce
`[F-2026-11-30/EVENTI.1]` in `docs/FUNZIONALITA.md`.

## Analisi

- Pagina evento (`banda/EventoView`): "Risposte dei musicisti" mostra un badge per data; si cambia solo con *Correggi*
  (dialog con `SegmentedControl` per data, nota, sezione) → `AdesioneService.correggi` (riscrive tutte le risposte).
- "La tua risposta" (`banda/RispostaForm`, anche nel link personale `EventoPubblicoView`): `SegmentedControl` per data +
  nota + "Salva la risposta".
- Home: card dei prossimi eventi con "La tua risposta: …", tutta cliccabile verso l'evento (`HomeView.cliccabile`).
- Registro delle lezioni (`RegistroCompatto`): area `role=button` con il badge, clic o Invio/Spazio → stato successivo,
  salvato subito.
- `DomListenerRegistration.stopPropagation()` (Vaadin 25.3) evita che il tocco sul badge nella card della Home apra
  l'evento.

### Decisioni

- [F-2026-11-30/EVENTI.1] Ciclo Presente → Incerto → Assente → Presente; senza risposta il primo tocco dà Presente; per
  tornare a "nessuna risposta" resta *Correggi*.
- [F-2026-11-30/EVENTI.1] Nell'elenco "Risposte dei musicisti" cicla chi oggi può correggere: admin, segreteria e
  maestro tutti, lo staff le sue sezioni, anche dopo la chiusura; per gli altri il badge resta in lettura. Salvato
  subito; riepilogo per sezione e promemoria si aggiornano.
- [F-2026-11-30/EVENTI.1] Il musicista: in "La tua risposta" (anche dal link personale) i pulsanti salvano subito, senza
  "Salva la risposta"; la nota si salva uscendo dal campo. In Home, sulle card dei prossimi eventi a cui può ancora
  rispondere, un badge per data che cicla con un tocco (il resto della card apre l'evento).
- Tecnica: `Risposta.successiva`, `AdesioneService.cambiaRisposta` (correzione) e `cambiaMiaRisposta` (musicista, con
  le stesse regole di `rispondi`), il ciclo parte dal valore salvato; componente `banda/RispostaTocco`.

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | `Risposta.successiva`, `AdesioneService.cambiaRisposta` / `cambiaMiaRisposta` | `Risposta`, `AdesioneService` | `AdesioneServiceTest` | [x] |
| 2 | `RispostaTocco` e badge a tocco nelle "Risposte dei musicisti" (riepilogo e promemoria aggiornati) | `banda/RispostaTocco`, `EventoView` | `BandaViewTest` | [x] |
| 3 | "La tua risposta" salvata subito (pagina evento e link personale) e badge a tocco nella Home | `RispostaForm`, `EventoView`, `EventoPubblicoView`, `HomeView` | `BandaViewTest`, `./mvnw test` | [x] |
| 4 | Guide, CLAUDE.md, Registro; voce completata | `guida/*.md`, `CLAUDE.md`, `FUNZIONALITA.md` | `./mvnw test` | [x] |

## Fuori ambito

- Togliere una risposta con il tocco (resta *Correggi*).
- Nessuna modifica al database.

## Registro

- Tutti i passi completati. `./mvnw test`: 434 test, tutti verdi (nuovi: `AdesioneServiceTest.cambiaRisposta_…`,
  `BandaViewTest.segreteria_cambiaLeRisposteConUnTocco`; aggiornati i test che usavano "Salva la risposta" e quello del
  musicista con la risposta dalla Home).
- Nessuna modifica al database.
- Il link personale non sostituisce più il modulo con "Risposta salvata": resta aperto per cambiarla (notifica a ogni
  salvataggio).
- Non verificato nel browser: il tocco sul badge nella card della Home non deve aprire l'evento (`stopPropagation`
  lato client, non verificabile nei test browserless) e la resa su smartphone; da provare a mano.
