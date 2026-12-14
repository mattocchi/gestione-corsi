# Tocco più veloce su presenze ed eventi

## Richiesta

Il tocco sui badge di presenza (registro lezioni, vista Tocco) e di risposta agli eventi risponde con un certo ritardo.
Punti 1-3 della proposta ([F-2026-12-10/TOCCO.1-3]) su un branch dedicato (`feature/tocco-veloce`); punto 4: una
configurazione nginx ottimale su file, da applicare a mano sul server.

## Analisi

Misura con le statistiche di Hibernate (test temporaneo, dati demo):

- registro lezione: < 1 ms e 4 query per tocco; il ritardo è il giro di rete (badge cambiato solo alla risposta, tocchi
  successivi in coda);
- evento (`EventoView`): 45 query con 11 musicisti, crescono con i musicisti (collezioni EAGER di `Musicista` caricate
  una per volta), più `setItems` della `TreeGrid` anche su telefono e "Condividi" ridisegnato a ogni tocco.

Un'API stateless con JWT non toglie il giro di rete e aggiunge un secondo canale di autenticazione: scartata.

Soluzione tecnica del punto 1: componente `views/Tocco` (un `Div` `role=button`) con `data-stato` e `data-ordine`;
uno script installato all'attach cambia `data-stato` al tocco (click, Invio, Spazio), ferma la propagazione e manda
l'evento `tocco` con il nuovo stato; i badge di tutti gli stati sono già nella pagina e si mostrano con le classi
Tailwind `hidden group-data-[stato=…]:inline-flex`. Il server salva lo stato ricevuto (non "il successivo": tocchi
rapidi restano coerenti) e non rimanda l'attributo (niente rimbalzi); quando lo cambia il server usa `executeJs`.

### Decisioni

- [F-2026-12-10/TOCCO.1] Solo i badge da toccare: registro vista Tocco, risposte nella pagina evento (tabella e
  telefono), card degli eventi in Home. I pulsanti a scelta (`SegmentedControl`) restano come sono.
- [F-2026-12-10/TOCCO.1] Riepilogo "N presenti · N assenti" e conteggi delle sezioni aggiornati alla risposta del server.
- [F-2026-12-10/TOCCO.1] Se il salvataggio fallisce la pagina si ricarica.
- [F-2026-12-10/TOCCO.2] Dopo un tocco si rilegge il prospetto (economico dopo il passo 3) e si aggiornano solo righe e
  conteggi cambiati; "Condividi e promemoria" solo se cambiano i musicisti da sollecitare/ricordare.
- nginx: commit dei file attuali così come sono, poi modificati direttamente, con un README dei passi sul server.

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | Componente `Tocco` e registro vista Tocco che lo usa | `views/Tocco`, `views/RegistroCompatto`, test, CLAUDE.md | `./mvnw test` | [x] |
| 2 | `RispostaTocco` su `Tocco`, servizio che imposta la risposta scelta (pagina evento, Home) | `views/banda/RispostaTocco`, `AdesioneService`, `EventoView`, `HomeView`, test | `./mvnw test`, browser | [x] |
| 3 | Prospetto dell'evento senza query ripetute per musicista | entità `Musicista`, `Sezione`, `User` (`@BatchSize`) | misura query, `./mvnw test` | [x] |
| 4 | Pagina evento: dopo un tocco solo righe e conteggi cambiati | `EventoView`, `RisposteTabella`, `RisposteCompatte`, test | `./mvnw test`, browser | [x] |
| 5 | File nginx attuali nel repository (così come sono) | `deploy/nginx/*` | - | [x] |
| 6 | nginx ottimizzato (keepalive verso l'app, gzip, WebSocket pronto) + README | `deploy/nginx/*`, `deploy/README.md` | revisione (`nginx -t` da fare sul server: nessun nginx locale) | [x] |
| 7 | Registro | piano | - | [x] |

## Fuori ambito

- API REST/JWT per i tocchi.
- Pulsanti a scelta (registro vista Attuale, "La tua risposta" dell'evento).
- Merge su `develop` e push: su richiesta.

## Registro

- Test: `./mvnw test` 444 test, 0 errori dopo ogni passo (uno in meno: il test del ciclo lato server è diventato
  quello della risposta scelta). Nuove verifiche in `BandaViewTest`: la riga toccata non si ridisegna, tabella ed
  elenco compatto si allineano.
- Query (statistiche Hibernate, dati demo, 9 musicisti attivi): prospetto da 33 a 17 query, costante al crescere dei
  musicisti; tocco sul registro invariato (3-4 query).
- Browser (dev, Chrome): registro vista Tocco e pagina evento (tabella ed elenco compatto) cambiano il badge al
  tocco; due-tre tocchi rapidi salvati tutti; conteggi, gemello nell'altra vista ed etichette aggiornati alla risposta
  del server; generate le classi `group-data-[stato=…]`.
- Problema trovato e risolto: nelle classi Tailwind `_` diventa uno spazio, quindi gli stati del registro sono
  `PRESENTE`/`GIUSTIFICATA`/`INGIUSTIFICATA` invece dei nomi dell'enum.
- Problema trovato (risolto dal passo 4): prima, il ridisegno della tabella dopo un tocco staccava il badge e i tocchi
  rapidi successivi andavano persi.
- Non verificato: il ricaricamento della pagina dopo un errore di salvataggio (non riproducibile nei test
  browserless). nginx: sintassi da controllare con `nginx -t` sul server (nessun nginx locale, immagine Docker non
  scaricata).
- Branch `feature/tocco-veloce` unito a `develop` (fast-forward) il 2026-12-14, non pubblicato.

