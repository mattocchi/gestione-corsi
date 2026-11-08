# Pagine dedicate al posto dei popup e filtri delle liste nell'indirizzo

## Richiesta

[F-2026-11-08/PAGINE.1] I popup principali (rimborsi e gli altri) diventano pagine con il loro indirizzo; gli elenchi
da cui si aprono tengono i filtri nell'indirizzo, così "Torna" e il refresh ritrovano gli stessi filtri.

## Analisi

- Il meccanismo esiste già per Lezioni (`ElencoLezioni.mostraFiltri`/`ritorno`, 2026-11-07): filtri letti in
  `beforeEnter`, riscritti con `History.replaceState` (default omessi), ricordati nella `VaadinSession` per vista,
  `?ultima=ID` per ritrovare la riga. Va reso generico per non ripeterlo in dodici viste.
- Filtri presenti: Rimborsi (anno), Pagamenti staff e genitore (`ElencoPagamenti`: schede stato, select corsi,
  pre-iscritti, Cerca, più quelli di anno/corso/gruppo), Allievi (corso, Cerca), Genitori/Insegnanti (Cerca), Utenti
  (Cerca, Solo incongruenze, Solo sospesi), Documenti (tipo, anno, corso, Cerca), Corsi (stato, tipo, anno, solo non
  pubblicati, Cerca), Iscritti (stato, anno, Cerca), Cronologia (scheda, tipo, Cerca), I miei allievi (corso, Cerca),
  I miei rimborsi (anno).
- Il filtro dell'anno ha un default calcolato (anno corrente se ha dati) e si può svuotare (= tutti): l'indirizzo
  deve distinguere "assente" (default) da "vuoto" (`anno=tutti`).
- Popup da trasformare: `RimborsiDialog` + `BilancioDialog` (da Rimborsi), `QuotaPagamentiDialog` (da Pagamenti e da
  `PartecipantiCorso`), i dialog di modifica/nuovo di `AllieviView`, `GenitoriView`, `InsegnantiView`, `UtentiView`
  (con `SchedaCollegata` e gli indirizzi `allievi?id=…`/`genitori?id=…`). Modello: `CorsoView` (pagina con
  `BeforeLeaveObserver`) e `RegistroLezioneView` (ritorno filtrato).

### Decisioni

- [F-2026-11-08/PAGINE.1] Diventano pagine: Rimborsi e Bilancio dell'insegnante (una pagina con due schede), Quota e
  pagamenti dell'iscritto, le schede di Allievo, Genitore, Insegnante e Utente (modifica e nuovo). Restano popup:
  conferme, inserimento rapido di allievo/genitore, note, invio email, gruppo, moduli di Impostazioni, Aggiorna
  lezioni, Nuova lezione, Lettera di incarico, e i popup in sola lettura di famiglie e insegnanti (presenze e
  pagamenti in I miei corsi, I miei figli, I miei allievi; Lezioni del mese).
- [F-2026-11-08/PAGINE.1] Filtri nell'indirizzo in tutti gli elenchi con filtri (elenco sopra), compreso il testo di
  Cerca (`?cerca=…`, aggiornato mentre si scrive), con ritorno filtrato e riga appena gestita evidenziata.
- [F-2026-11-08/PAGINE.1] Nelle pagine il singolo rimborso o la singola rata restano un piccolo popup sopra la pagina;
  il "+" veloce di Pagamenti resta un popup sull'elenco.
- [F-2026-11-08/PAGINE.1] Schede persone: dopo "Salva" si torna all'elenco (filtri di prima, persona evidenziata) con
  la notifica.
- [F-2026-11-08/PAGINE.1] Uscendo con modifiche non salvate (Torna, menu, Indietro) si chiede conferma.
- [F-2026-11-08/PAGINE.1] Quota e pagamenti: "Torna" porta da dove si è venuti (Pagamenti filtrato o scheda Iscritti
  del corso, `?da=corso`).

## Passi

| Passo | Cosa | File | Verifica | Richiesta | Stato |
|---|---|---|---|---|---|
| 1 | `FiltriIndirizzo`: filtri di una vista ↔ indirizzo (lettura in `beforeEnter`, `replaceState`, sessione, default omessi, `ritorno(vista, id)`, `ultima`) + helper per evidenziare la riga; `ElencoLezioni` passa a questo | `views/FiltriIndirizzo`, `ElencoLezioni`, test | test | — | [x] |
| 2.1 | Filtri nell'indirizzo: Rimborsi, I miei rimborsi | viste, test | test | F-2026-11-08/PAGINE.1 (parte) | [x] |
| 2.2 | Filtri nell'indirizzo: Pagamenti (staff e genitore) | `ElencoPagamenti`, viste, test | test | parte | [x] anche Pagamenti dell'allievo adulto |
| 2.3 | Filtri nell'indirizzo: Allievi, Genitori, Insegnanti, Utenti | viste, test | test | parte | [x] |
| 2.4 | Filtri nell'indirizzo: Corsi, Iscritti, Documenti, Cronologia, I miei allievi | viste, test | test | parte | [x] anche "Torna ai corsi" della pagina del corso |
| 3.1 | Pagina Rimborsi e Bilancio dell'insegnante (`rimborsi/<id>?anno=…&scheda=bilancio`), al posto dei due popup | `admin/RimborsiInsegnanteView`, `RimborsiView`, test | test | parte | [x] dialog diventati `RimborsiInsegnante` e `BilancioInsegnante` |
| 3.2 | Pagina Quota e pagamenti (`pagamenti/<corso>/<allievo>`, `?da=corso`) da Pagamenti e Iscritti del corso | `admin/QuotaPagamentiView`, `ElencoPagamenti`, `PartecipantiCorso`, test | test | parte | [x] dialog diventato `QuotaPagamenti`; ritorno agli Iscritti con `CorsoView.apriIscritti` |
| 3.3 | Pagina della scheda Allievo (`allievi/<id>`, `allievi/nuovo`), vecchio `allievi?id=` inoltrato | `admin/AllievoView`, `AllieviView`, `SchedaCollegata`, test | test | parte | [x] con 3.4 (link incrociati); base comune `admin/PaginaScheda` |
| 3.4 | Pagina della scheda Genitore (`genitori/<id>`, `genitori/nuovo`) | `admin/GenitoreView`, `GenitoriView`, test | test | parte | [x] con 3.3 |
| 3.5 | Pagina della scheda Insegnante (`insegnanti/<id>`, `insegnanti/nuovo`) | `admin/InsegnanteView`, `InsegnantiView`, test | test | parte | [x] |
| 3.6 | Pagina della scheda Utente (`utenti/<id>`, `utenti/nuovo`) | `admin/UtenteView`, `UtentiView`, test | test | F-2026-11-08/PAGINE.1 | [x] |
| 4 | Guide, CLAUDE.md, Registro | guida, `CLAUDE.md`, piano | test completi | — | [x] |

## Fuori ambito

- Lettera di incarico, popup delle famiglie e degli insegnanti, moduli piccoli (vedi Decisioni).

## Registro

- `views/FiltriIndirizzo` estratto da Lezioni (passo 1) e poi esteso durante l'esecuzione: default calcolato
  (`predefinito`, per l'anno di Documenti che dipende dal tipo), schede di un `TabSheet` (Cronologia), un valore vero
  vince su `tutti` (la scheda "Tutti" dei corsi), valore vuoto `null` gestito.
- Passi 3.3 e 3.4 in un solo commit: le schede di Allievo e Genitore si collegano a vicenda. Base comune
  `admin/PaginaScheda` per le quattro schede persone.
- Correzione emersa: con un id inesistente Allievo e Utente aprivano una scheda nuova vuota; ora tornano all'elenco.
- Test adeguati: i dialog diventati pagine si cercano con `find(XxxView.class)`, dopo Salva/Torna l'elenco è una vista
  nuova; nuovi test per i filtri di ogni elenco e per i ritorni con la riga evidenziata.
- `./mvnw test`: 399 test, nessun errore.
- Verifica nel browser non eseguita (l'estensione Chrome non accedeva alla scheda nella sessione precedente): da
  provare a mano, soprattutto da smartphone, le pagine Rimborsi, Quota e pagamenti e le schede persone.

