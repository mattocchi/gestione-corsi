# Scadenze di pagamento configurabili nella conferma

## Richiesta

[F-2026-11-25/CONFERMA.1] Poter configurare le date di scadenza del pagamento (saldo o prima rata, seconda rata) scritte nella conferma di iscrizione: con le date fisse 30 novembre / 31 gennaio chi riceve la conferma ora ha pochi giorni per pagare.

## Analisi

- Oggi il testo è `DocumentiService.modalitaPagamento(annoScolastico)`: "unica soluzione entro il 30 novembre AAAA oppure in due rate: la prima entro il 30 novembre AAAA e la seconda entro il 31 gennaio AAAA+1", usato da `templates/documenti/conferma.ftlh` e `templates/email/conferma.ftlh` (modello condiviso con la ricevuta, che non lo mostra).
- `AnnoScolastico` (tabella `anni_scolastici`) ha solo nome e attivo; `Corso.annoScolastico` è il nome come stringa. Nuove colonne date facoltative: `ddl-auto=update` le aggiunge da sé su MySQL (nullable), nessuno script di migrazione.
- `AnniScolasticiScheda` ha solo "Nuovo" e Attiva/Disattiva; la pagina del corso è `DatiCorsoForm`.
- Avvisi non bloccanti nel dialog di invio: `InvioEmailDialog.avvisoNonPubblico` (stile arancione).

### Decisioni

- [F-2026-11-25/CONFERMA.1] Scadenze impostabili sia sull'anno scolastico (Impostazioni › Anni scolastici) sia sul singolo corso; vale quella del corso, altrimenti quella dell'anno, altrimenti le standard 30/11 e 31/01.
- [F-2026-11-25/CONFERMA.1] Due date: "saldo o prima rata entro" e "seconda rata entro"; stessa frase di oggi con le date scelte.
- [F-2026-11-25/CONFERMA.1] Le due date si impostano in coppia (entrambe o nessuna), la seconda dopo la prima; vuote = si eredita.
- [F-2026-11-25/CONFERMA.1] "Duplica" copia le scadenze del corso spostate di un anno.
- [F-2026-11-25/CONFERMA.1] Anni scolastici: pulsante Modifica (matita) con dialog delle due date (anche in "Nuovo"), colonna "Scadenze pagamento" ("30/11/2026 · 31/01/2027" o "Standard").
- [F-2026-11-25/CONFERMA.1] Nel dialog di invio della conferma (singolo e "a tutti") avviso, non blocco, se una scadenza è già passata.
- [F-2026-11-25/CONFERMA.1] Le modificano admin e segreteria (come gli altri dati del corso e gli anni scolastici).

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | Campi `scadenzaPrimaRata`/`scadenzaSecondaRata` su `Corso` e `AnnoScolastico`; `ScadenzePagamento` effettive (corso › anno › standard) in `AnnoScolasticoService`, `impostaScadenze` dell'anno; controllo coppia/ordine in `CorsoService.save`; `duplica` +1 anno; `DocumentiService.modalitaPagamento` con le date effettive; test | entity, service, test | `./mvnw test` | [x] |
| 2 | Pagina del corso: due date "Saldo o prima rata entro" / "Seconda rata entro" con aiuto che mostra le date ereditate | `DatiCorsoForm` | `./mvnw test` | [x] |
| 3 | Impostazioni › Anni scolastici: colonna scadenze e pulsante Modifica (dialog con le due date, anche in Nuovo) | `AnniScolasticiScheda` | `./mvnw test` | [x] |
| 4 | Avviso scadenza già passata nell'invio della conferma (singolo e a tutti) | `InvioEmailDialog` | `./mvnw test` | [x] |
| 5 | Guida staff, CLAUDE.md, Registro | `guida/staff.md`, `CLAUDE.md`, piano | `./mvnw test` | [x] |

## Fuori ambito

- Scadenze nella ricevuta o nel riepilogo famiglia (oggi non le mostrano).
- Una terza data separata per il saldo in unica soluzione.

## Registro

- Passi 1-5 completati il 2026-11-25. `./mvnw test` completo dopo il passo 4: 404 test, 0 errori; dopo il passo 5 il test della Guida.
- Produzione: le quattro colonne nuove (`corsi.scadenza_prima_rata`, `corsi.scadenza_seconda_rata`, `anni_scolastici.scadenza_prima_rata`, `anni_scolastici.scadenza_seconda_rata`) sono date nullable, aggiunte da `ddl-auto=update`: nessuno script di migrazione. Senza date impostate la conferma resta identica a prima.
- Non verificato nel browser (solo test browserless).
