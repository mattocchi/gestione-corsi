# Piano: registro presenze compatto da smartphone (prototipo)

## Richiesta

[F-2026-11-07/MOBILE.1] Da smartphone Gestisci presenze di un corso con due gruppi (7 e 10 allievi) non è compatto né semplice: prototipo nell'app di viste alternative.

## Analisi

- `ElencoLezioni.openPresenzeDialog`: su mobile ogni allievo è una `Card` (titolo, sottotitolo del gruppo, "Stato" con `StatoPresenzaToggle` a tre pulsanti con testo, campo "Note" sempre visibile); sopra insegnanti presenti, sotto lezione di prova, luogo e note; footer con 2-3 pulsanti. Con 17 allievi lo scroll è lungo.
- La lista lezioni su mobile usa `CardMobile` con 6-7 campi etichettati e il pulsante `CLIPBOARD_CHECK` nel footer.
- `ViewSupport.isMobile()` legge `Page.windowSizeSignal()`; nei test browserless la larghezza è 0 (desktop): il registro va estratto in una classe che riceve la vista, così i test possono costruire le varianti.
- Preferenza "ricordata sul dispositivo": `localStorage` (chiave `vista-registro`, letta all'apertura della vista con `executeJs`, try/catch) e copia nella `VaadinSession`.

### Decisioni

- [F-2026-11-07/MOBILE.1] Varianti: "Compatta" (riga con nome + 3 pulsanti-icona, nota da icona → dialog) e "Tocco sul nome" (tocco = ciclo dello stato, riepilogo presenti/assenti, icona nota a destra).
- [F-2026-11-07/MOBILE.1] Selettore "Vista" in Gestisci presenze solo su smartphone, per tutti i ruoli, ricordato sul dispositivo; default "Attuale". Da computer nulla cambia.
- [F-2026-11-07/MOBILE.1] Nelle due varianti: "Segna completata" grande in fondo, menu "Altro" con Insegnanti presenti, Lezione di prova, Luogo e note (dialog) e Non effettuata / Cambia data / Elimina. Schede dei gruppi mantenute.
- [F-2026-11-07/MOBILE.1] Sempre su smartphone: card della lista lezioni più corte, tocco sulla card = apre le presenze (pulsante tenuto solo nella selezione multipla di admin/segreteria, dove il tocco serve a selezionare).

## Passi

| Passo | Cosa | File | Verifica | Stato | Richiesta |
|---|---|---|---|---|---|
| 1 | Schede dei gruppi con filtro generico (griglia o elenco compatto) e scheda aperta ricordata; vista attuale invariata | `views/ElencoLezioni` | `./mvnw test` | [x] fatto con il passo 2: l'estrazione del registro in una classe non serve, l'elenco compatto è `RegistroCompatto` e footer/menu restano in `ElencoLezioni` (che ha già i dialog delle azioni) | |
| 2 | Varianti Compatta e Tocco sul nome, footer con "Segna completata" e menu "Altro", selettore Vista su smartphone ricordato sul dispositivo | `views/ElencoLezioni`, `views/RegistroCompatto`, `views/VistaRegistro`, `views/StatoPresenzaToggle`, test | `./mvnw test` | [x] | |
| 3 | Card corte della lista lezioni su smartphone, tocco sulla card apre le presenze | `views/ElencoLezioni`, `views/CardMobile` | `./mvnw test` | [x] | |
| 4 | Guida e CLAUDE.md aggiornati, Registro | `guida/*.md`, `CLAUDE.md`, piano | `./mvnw test` | [x] | [F-2026-11-07/MOBILE.1] |

## Fuori ambito

- La scelta definitiva della vista (e la rimozione delle altre) dopo la prova con gli insegnanti.
- Varianti "un allievo alla volta" e "solo riordino sezioni" (non scelte).

## Registro

- Passi 1-2 in un solo commit (`cb2dfd7`): l'estrazione del registro in una classe a parte non serviva; l'elenco compatto è `RegistroCompatto`, footer e menu "Altro" restano in `ElencoLezioni`.
- Test: `./mvnw test` 388 test, 0 errori (nuovi `insegnante_registroCompatto_statoNotaEMenuAltro` e `insegnante_registroConTocco_cambiaStatoToccandoIlNome`, con la vista forzata perché nei test browserless la larghezza è quella del desktop).
- Non coperti dai test: il selettore che compare solo su smartphone, la lettura da `localStorage` e il tocco sulla card della lista (dipendono dalla larghezza reale della finestra).
- Verifica nel browser a 390px non riuscita: un'altra estensione di Chrome blocca screenshot e clic dell'automazione. Da provare a mano da smartphone (ad esempio elena.marchi, Propedeutica con due gruppi).
- Aperto: dopo la prova con gli insegnanti si sceglie la vista definitiva e si tolgono le altre (vedi *Fuori ambito*).
