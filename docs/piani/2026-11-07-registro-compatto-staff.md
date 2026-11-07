# Piano: stessa grafica da smartphone per admin e segreteria

## Richiesta

[F-2026-11-07/MOBILE.2] Admin e segreteria devono vedere da smartphone la nuova grafica come gli insegnanti, senza differenze tra utenti.

## Analisi

- `ElencoLezioni` è condiviso da Le mie lezioni e Lezioni: card corte, selettore Vista e registro compatto valgono già per lo staff.
- Differenza: in Lezioni (`tuttiICorsi`) la scheda "Da fare", quella di default, passa a `SelectionMode.MULTI`. La card ha la casella e il pulsante, e il tocco non apre il registro.

### Decisioni

- [F-2026-11-07/MOBILE.2] Su smartphone niente selezione multipla: card come quelle degli insegnanti, senza "Segna effettuate / non effettuate"; la selezione resta da computer.
- [F-2026-11-07/MOBILE.2] Lo staff tiene la riga "Insegnanti" nella card e il filtro per corso.

## Passi

| Passo | Cosa | File | Verifica | Stato | Richiesta |
|---|---|---|---|---|---|
| 1 | Selezione multipla solo da computer, aggiornata quando cambia la larghezza; guida e CLAUDE.md | `views/ElencoLezioni`, `guida/staff.md`, `CLAUDE.md` | `./mvnw test` | [x] | [F-2026-11-07/MOBILE.2] |

## Fuori ambito

- Nessuno.

## Registro

- `./mvnw test`: 388 test, 0 errori (la selezione multipla da computer resta coperta dai test esistenti).
- Non coperto dai test: il comportamento a larghezza smartphone (nei test browserless la larghezza è quella del desktop); da provare a mano entrando come admin o segreteria da telefono.
