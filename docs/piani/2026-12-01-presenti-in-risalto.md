# Numero dei presenti in risalto nei titoli delle sezioni

## Richiesta

[F-2026-12-01/EVENTI.4] Nel riepilogo presenze dell'evento il numero dei presenti, subito dopo il nome della sezione, va scritto grande come il nome della sezione, per metterlo in risalto ("**2**/3 presenti").

## Analisi

- Il titolo "CLARINETTI 2/3 presenti · 1 incerto" con il badge del minimo è in `views/banda/RisposteCompatte`, usato sia nella pagina dell'evento su smartphone sia nel riepilogo condiviso (`RiepilogoEventoView`) su smartphone.
- Il nome della sezione è maiuscolo, `text-s` e semibold; il conteggio è un unico `Span` secondario `text-s`, riscritto con `setText` dopo ogni tocco (`scriviConteggio`).
- La tabella a gruppi su computer (`RisposteTabella`) mostra i conteggi per data in colonne: non ha "N/M presenti".

### Decisioni

- [F-2026-12-01/EVENTI.4] La richiesta è chiara, nessuna domanda: il numero dei presenti prende lo stesso corpo, peso e colore del nome della sezione; "/3 presenti · 1 incerto" resta secondario. Due `Span` (numero e resto) al posto di uno, aggiornati in place dopo il tocco come oggi.

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | Numero dei presenti in risalto nel titolo della sezione | `RisposteCompatte`, `BandaViewTest` | `./mvnw test` | [x] |
| 2 | Registro | piano | — | [x] |

## Fuori ambito

- La tabella su computer: ha già una colonna per data con i conteggi.

## Registro

- Passo 1: `RisposteCompatte` divide il conteggio in due `Span` (numero dei presenti semibold `text-s` come il nome della sezione, resto secondario), riscritti in place dopo il tocco; `BandaViewTest` verifica il numero a sé.
- `./mvnw test`: 443 test, 0 errori.
- Non provato su un telefono vero: le cifre hanno l'altezza delle maiuscole del nome, quindi con lo stesso corpo risultano alte come "CLARINETTI".
