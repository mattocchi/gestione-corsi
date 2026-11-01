# Accesso rapido nel piede della conferma di iscrizione

## Richiesta

[F-2026-11-01/CONFERMA.1] Aggiungere al piede dell'email di conferma di iscrizione la parte dell'invito ad accedere
con il link «Imposta la password ed entra», come nell'invito agli utenti.

## Analisi

- Il piede delle email alle famiglie è la macro `areaCorsi` di `templates/email/piede.ftlh` (link all'app e il
  suggerimento «Password dimenticata?» per il primo accesso).
- L'invito (`RecuperoPasswordService.invita`, `email/invito.ftlh`) crea un `RecuperoPassword` con `invito=true`
  (annullando i link precedenti dell'account), aggiorna `User.invitatoIl` e manda il link `nuova-password?token=…`;
  impostata la password l'account si attiva e l'utente entra subito (`AccessoDiretto`). Mostra anche con cosa si entra:
  username, oppure username o email se l'email è di un solo account.
- `RecuperoPasswordService` dipende da `EmailService`: la creazione del link d'invito va estratta in un servizio a parte
  (`LinkInvitoService`), usato sia dall'invito sia dall'invio della conferma, per evitare la dipendenza circolare.
- Destinatario della conferma: `EmailService.destinatarioDi(allievo)` (genitore con email, altrimenti l'allievo); serve
  anche il suo `User` per sapere se è mai entrato.

### Decisioni

- [F-2026-11-01/CONFERMA.1] Solo l'email di conferma di iscrizione (anche nell'invio a tutti gli iscritti); ricevuta,
  riepilogo e attestazione mantengono il piede attuale.
- Il link personale va solo a chi non è mai entrato (stessa regola di «Invita ad accedere», `invitabile`); chi è già
  entrato riceve il piede con il link all'Area Corsi, senza il suggerimento per il primo accesso.
- Il link della conferma vale 30 giorni; come ogni invito annulla i link precedenti dell'account (uno valido per volta).
- L'invio aggiorna `User.invitatoIl` (colonna «Invito» di Utenti).
- Scelte tecniche: l'anteprima mostra un link d'esempio senza creare il token; il token si crea solo al momento
  dell'invio reale (anche simulato, con il link nel log in dev); nessun link sugli invii di documenti a se stessi.

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | `LinkInvitoService`: crea il link d'invito (token, scadenza, `invitatoIl`), usato da `RecuperoPasswordService.invita` | `LinkInvitoService`, `RecuperoPasswordService` | `./mvnw test` | [x] |
| 2 | Conferma: piede con nome utente/email e «Imposta la password ed entra» per chi non è mai entrato, link valido 30 giorni; anteprima con link d'esempio; test | `EmailService`, `DocumentiService`, `email/piede.ftlh`, test | `./mvnw test` (unico errore preesistente, passo 2.1) | [x] |
| 2.1 | Test festività: il "ponte" a oggi + 3 anni cade su una festività nazionale quando oggi è festa (1° novembre), usare una data fissa non festiva | `ViewAccessTest` | `./mvnw test` | [x] |
| 3 | Guida e CLAUDE.md, Registro | `guida/staff.md`, `CLAUDE.md`, piano | `./mvnw -q compile` | [x] |

## Fuori ambito

- Link d'accesso nelle altre email alle famiglie (ricevuta, riepilogo, attestazione).

## Registro

- `./mvnw test`: 372 test, tutti verdi (dopo il passo 2.1).
- `segreteria_aggiungeEDisattivaFestivitaSenzaElimina` falliva già prima della modifica, solo il 1° novembre: corretto
  nel passo 2.1.
- Nota: se l'invio della conferma fallisce (errore SMTP) il nuovo link è già stato creato e quelli precedenti annullati;
  un nuovo invio o un invito ne creano un altro.
- Non verificato nel browser: il testo dell'email è coperto dai test sull'anteprima e sull'invio simulato.
