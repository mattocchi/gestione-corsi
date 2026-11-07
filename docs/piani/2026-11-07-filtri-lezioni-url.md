# Filtri delle lezioni nell'indirizzo e registro senza sbordo

## Richiesta

1. Bug: nella vista "Tocco sul nome" del registro presenze, da smartphone, la pagina esce un po' a destra.
2. [F-2026-11-07/LEZIONI.1] Dopo "Torna alle lezioni" l'elenco deve riaprirsi con i filtri applicati prima; i filtri
   nell'indirizzo, così il refresh li mantiene.

## Analisi

- `RegistroLezioneView`: intestazione, contenuto e barra in fondo sono `Div` con `w-full px-4`. Tailwind è senza
  preflight, quindi i `Div` hanno `box-sizing: content-box`: larghezza 100% + 32px di padding, la pagina sborda di
  32px (icone della nota tagliate, schede che continuano oltre il bordo). Riguarda tutte le viste del registro, si
  nota di più in "Tocco sul nome". Correzione: `box-border` (già usato in `ScorciatoiaHome`, `SchedaAllievo`).
- `ElencoLezioni`: filtri = schede di stato (`Schede<FiltroLezioni>`, già lette da `?stato=` con `mostraStato`) e,
  solo per lo staff (`tuttiICorsi`), il `ComboBox` del corso. Nessun filtro viene scritto nell'indirizzo.
- `RegistroLezioneView.tornaAlleLezioni()` naviga a `LezioniView` / `LezioniInsegnanteView` senza parametri; lo usa
  anche il ritorno dopo Segna completata / Non effettuata / Cambia data / Elimina / recupero.
- Vaadin 25.3: `Page.getHistory().replaceState(null, Location)` cambia l'indirizzo senza nuove voci di cronologia;
  `Grid.scrollToItem(T)` porta una riga in vista.
- Il parametro `lezione` è già usato dai vecchi indirizzi inoltrati al registro (`RegistroLezioneView.inoltra`): per
  la lezione da ritrovare serve un nome diverso (`ultima`).

### Decisioni

- [F-2026-11-07/LEZIONI.1] Filtri nell'indirizzo (`?stato=completate&corso=12`, `replaceState`, nessuna voce di
  cronologia in più): il refresh e i link li mantengono; la sessione ricorda gli ultimi filtri di ciascun elenco, così
  "Torna alle lezioni" torna filtrato anche se il registro è stato aperto da Calendario o Home. Dal menu l'elenco si
  apre con i filtri di default.
- [F-2026-11-07/LEZIONI.1] Solo Lezioni (admin/segreteria) e Le mie lezioni (insegnanti); le altre liste non cambiano.
- [F-2026-11-07/LEZIONI.1] Tornando all'elenco si ritrova la lezione appena gestita: l'elenco scorre fino a lei e la
  seleziona (nella selezione multipla di "Da fare" da computer solo lo scorrimento); se non è più nel filtro, nulla.

## Passi

| Passo | Cosa | File | Verifica | Richiesta | Stato |
|---|---|---|---|---|---|
| 1 | Registro: `box-border` su intestazione, contenuto e barra, la pagina non sborda più a destra | `RegistroLezioneView` | compile, test, browser 393px | bug | [x] |
| 2 | `ElencoLezioni`: filtri stato e corso letti dall'indirizzo e scritti con `replaceState` a ogni cambio; ultimi filtri ricordati nella sessione | `ElencoLezioni`, `LezioniView`, `LezioniInsegnanteView`, test | test | F-2026-11-07/LEZIONI.1 | [x] insieme al passo 3 (stesso codice di `ElencoLezioni`) |
| 3 | "Torna alle lezioni" (e i ritorni dopo le azioni) con i filtri ricordati e `?ultima=ID`: l'elenco scorre alla lezione e la seleziona | `RegistroLezioneView`, `ElencoLezioni`, test | test, browser | F-2026-11-07/LEZIONI.1 | [x] |
| 4 | CLAUDE.md, guida se serve, Registro | `CLAUDE.md`, piano | — | — | [x] (guide aggiornate nel passo 2-3) |

## Fuori ambito

- Filtri nell'indirizzo per le altre liste (Pagamenti, Corsi, Allievi, …).

## Registro

- Passo 1: causa dello sbordo = `Div` `w-full px-4` in content-box (Tailwind senza preflight); aggiunto `box-border`.
- Passi 2-3 in un solo commit (stesso codice di `ElencoLezioni`). Dopo Ripristina o un recupero l'elenco resta sulla
  scheda di prima (es. "Non effettuate"), coerente con la decisione; adeguati due test che si aspettavano "Da fare".
- `./mvnw test`: 392 test, nessun errore.
- Verifica nel browser a 393px non eseguita: l'estensione Chrome non ha potuto accedere alla scheda; da controllare a
  mano (pagina del registro in "Tocco sul nome", nessuno scorrimento orizzontale).
