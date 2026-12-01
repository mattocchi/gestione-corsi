# Piano: tocco sulla risposta senza salto in cima alla pagina

## Richiesta

Su smartphone, nella pagina dell'evento, il tocco su una risposta sembra ricaricare la pagina e la riporta in cima:
deve aggiornare solo ciò che cambia, senza ricaricare né scorrere.

## Analisi

- Non è un ricaricamento: dopo il tocco `EventoView.aggiornaProspetto` ricostruisce tutto l'elenco compatto
  (`RisposteCompatte.mostra` → `removeAll` e nuove righe, compresa quella toccata) e sostituisce il blocco "Condividi e
  promemoria" (`replace`). Su smartphone togliere e rimettere tutte le righe (e la riga sotto il dito, ancora dello
  scorrimento del browser) fa saltare la posizione della pagina.
- Dopo un tocco cambiano solo: il badge toccato (si aggiorna già da sé, `RispostaTocco`), i conteggi e il badge del
  minimo nel titolo della sezione, la tabella su computer (nascosta su smartphone) e gli elenchi dei promemoria.

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | Dopo un tocco `RisposteCompatte.aggiorna` cambia solo i titoli delle sezioni (stesse righe e stesso badge); i promemoria si riscrivono dentro un contenitore fisso | `RisposteCompatte`, `EventoView` | `BandaViewTest` (la riga toccata resta lo stesso componente), `./mvnw test` | [ ] |
| 2 | Registro | piano | — | [ ] |

## Fuori ambito

- Il cambio di data dalle schede ridisegna ancora l'elenco (si tocca in cima alla lista).

## Registro
