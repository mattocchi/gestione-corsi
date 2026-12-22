# RICHIESTE DI FUNZIONALITÀ (DAI PROMPT)

Richieste di funzionalità fatte direttamente nei prompt a Claude Code, registrate prima di essere implementate.
Stesso formato di `RICHIESTE.md`: sezioni per data e per ambito, una voce `* [ ]` per richiesta, testo dell'utente riportato fedelmente.
Riferimento di ogni voce: `[F-AAAA-MM-GG/AMBITO.n]` (vedi `CLAUDE.md`, *Feature requests from prompts*).

## FUNZIONALITA del 11-10-2026

### ANNO SCOLASTICO

* [x] rendi la lista di valori di Anno Scolastico amministrabile da Admin _(completata 2026-10-11)_
  _Chiarimento 2026-10-11: nuova vista di menu "Anni scolastici" per ADMIN e SEGRETERIA (eliminazione solo ADMIN e solo se nessun corso usa l'anno); aggiungi e attiva/disattiva (un anno disattivato non si può più scegliere nei corsi ma resta su quelli che lo hanno), niente rinomina; formato AAAA/AAAA con anni consecutivi, unico; elenco popolato all'avvio, se vuoto, con anno precedente, corrente e successivo più gli anni dei corsi esistenti; nel corso l'anno della data di inizio è proposto solo se attivo._

### CORSI

* [x] aggiungi ai corsi la possibilita di inserire oltre al prezzo pieno, attuale, anche un prezzo con pre-iscrizione che in genere è il 15% rispetto al prezzo pieno ma lo assegnamo a mano _(completata 2026-10-11)_
  _Chiarimento 2026-10-11: 15% = sconto (valore tipico 85% del costo totale), indicato solo come aiuto, nessuna proposta automatica; prezzo solo informativo (non cambia la quota dovuta, per applicarlo si usa la quota personalizzata); facoltativo, tra 0 e il costo totale; l'etichetta "Costo Totale" resta; mostrato nel dialog del corso, in "Quota e pagamenti" e a genitori e allievi nelle liste dei corsi, con costo totale e prezzo effettivamente applicato._

### REGISTRO INSEGNANTE

* [x] Per l'insegnante semplifichiamo l'accesso al registro. Se quando si logga ha un solo corso lo portiamo all'elenco delle lezioni direttamente. _(completata 2026-10-11)_
  _Chiarimento 2026-10-11: solo al login (la Home resta raggiungibile dal menu), solo per chi ha unicamente il ruolo INSEGNANTE e un solo corso attivo._
* [x] Se la prima lezione in lista è oggi vale la pena enfatizzare con un badge che è oggi. _(completata 2026-10-11)_
  _Chiarimento 2026-10-11: badge "Oggi" (blu pieno) su tutte le lezioni di oggi, accanto alla data (su mobile nel riepilogo)._
* [x] Fare lo stesso con colori diversi per evidenziare settimana scorsa, se ne ha ancora una da compilare o settimana prossima per quelle programmate settimana prossima. _(completata 2026-10-11)_
  _Chiarimento 2026-10-11: settimane di calendario lun–dom; "Settimana scorsa" arancione solo per le lezioni non completate, "Settimana prossima" grigio; in più "In ritardo" rosso per le non completate più vecchie e "Questa settimana" blu chiaro per gli altri giorni della settimana corrente._

### LEZIONI NON EFFETTUATE

* [x] Dobbiamo dare all'insegnante la possibilità di indicare che una lezione non è stata fatta, perché ad esempio era assente. _(completata 2026-10-11)_
  _Chiarimento 2026-10-11: solo l'insegnante del corso; pulsante "Non effettuata" con motivo facoltativo, ripristinabile; presenze conservate ma escluse (allievi e genitori vedono "Lezione non effettuata"); filtro "Non effettuate" in Le Mie Lezioni; in Home riquadro dedicato, escluse da fatte/da fare; "Genera Lezioni" le conserva._
* [x] E quindi la possibilità di inserire una nuova lezione qualora quella programmata non fosse stata effettuata. In questo modo può inserire delle nuove e gestione le presenze e indicare quelle programmate  che non ha potuto fare _(completata 2026-10-11)_
  _Chiarimento 2026-10-11: "Recupera" sulla lezione non effettuata (collegata, stesso numero) e "Nuova lezione" libera; data obbligatoria, orario proposto dal corso, presenze dei partecipanti attuali; le lezioni aggiunte non completate si possono eliminare; "Genera Lezioni" le conserva._
* [x] Fai in modo che anche admin e segreteria possano usare la funzionalità appena realizzata per gli insegnanti _(completata 2026-10-11)_
  _Chiarimento 2026-10-11: si riferisce a lezioni non effettuate e nuove lezioni (LEZIONI.1–2, che quindi non sono più solo dell'insegnante); nuova vista di menu "Lezioni" per ADMIN e SEGRETERIA con le stesse funzioni di "Le Mie Lezioni" (presenze e Segna Completata compresi) su tutti i corsi attivi, filtro per corso; eliminare le lezioni aggiunte solo admin (e l'insegnante del corso)._

### RIMBORSI

* [x] Dobbiamo mettere a disposizione di segreteria e admin una nuova funzionalità per indicare i pagamenti che vengono effettuati agli insegnanti. Serve quindi un'area in cui indichiamo i pagamenti che facciamo verso gli insegnanti _(completata 2026-10-11)_
  _Chiarimento 2026-10-11: nuova vista di menu "Rimborsi" (admin e segreteria; solo admin elimina); rimborso con data, mese di riferimento, importo (proposto: maturato del mese), metodo Bonifico/Cassa e nota._
* [x] con una vista di un prospetto di quello che è il totale pagato fino a  quel momento per quell'insegnante. Questa sezione si chiama rimborsi perché effettivamente sono dei rimborsi spese che vengono dati mensilmente agli insegnanti collaboratori dell'associazione. _(completata 2026-10-11)_
  _Chiarimento 2026-10-11: una riga per insegnante con rimborsato, maturato e da rimborsare per anno scolastico (filtro, default l'anno corrente); l'insegnante vede i propri rimborsi in sola lettura in "I miei rimborsi"._
* [x] Alla luce di questa nuova informazione, che raccogliamo possiamo creare una visualizzazione di un mini bilancio per l'insegnante di quanto ha percepito e quanto abbiamo incassato dei corsi che gestisce è una proiezione anche non solo sull'effettivo, ma anche su quello che è teorico, ovvero previsto di incassare sulla base dei prezzi assegnati agli allievi e il costo stimato sul totale delle elezioni programmate. _(completata 2026-10-11)_
  _Chiarimento 2026-10-11: "elezioni" = lezioni; bilancio per anno scolastico con effettivo (incassato, rimborsato, saldo), maturato (lezioni completate, da rimborsare) e teorico (quote assegnate, costo di tutte le lezioni programmate escluse le non effettuate, margine), con dettaglio per corso; solo admin e segreteria._
* [x] Ti evidenzio un dettaglio che l'insegnante ha un rimborso con un costo orario, mentre le lezioni sono di 40 minuti o comunque configurabili per ogni corso. Di conseguenza il calcoli vanno fatti correttamente _(completata 2026-10-11)_
  _Chiarimento 2026-10-11: lezioni individuali: ore = allievi iscritti alla lezione (assenti compresi) × durata del corso / 60, × tariffa oraria attuale; le lezioni non effettuate non costano._

### EMAIL

* [x] Per completare alcune funzionalità ora occorre predisporre il programma perché possa inviare delle email. _(completata 2026-10-11)_
  _Chiarimento 2026-10-11: invio reale se è configurato l'SMTP (variabili MAIL_HOST, MAIL_PORT, MAIL_USERNAME, MAIL_PASSWORD, MAIL_FROM), altrimenti simulato e registrato, con qualunque profilo._
* [x] In particolare come segretaria o admin è necessario poter inviare sia conferma di iscrizione ad ogni corso in cui il figlio allievo risulta escritto riportante la conferma di iscrizione con importo da pagare, _(completata 2026-10-11)_
  _Chiarimento 2026-10-11: una conferma per iscrizione (corso), email HTML con PDF allegato: corso, allievo, anno, insegnante, quota, pagato, residuo e IBAN per il bonifico; al genitore, o all'allievo se non c'è un genitore con email; da Gestione Pagamenti, dal dialog Quota e pagamenti e, per tutti gli iscritti di un corso, dal dialog Partecipanti; dati dell'associazione da configurazione._
* [x] che le ricevute via email al genitore, per ogni corso in cui ha fatto dei pagamenti. Il genitore può scaricare via web ma segreteria o admin devono poter inviare via email. _(completata 2026-10-11)_
  _Chiarimento 2026-10-11: email con riepilogo e ricevuta in PDF allegato, solo per i corsi con pagamenti; lo scarico web della ricevuta diventa lo stesso PDF (sostituisce la pagina stampabile)._
* [x] Ogni invio deve essere registrato come data invio e almeno i metadati di invio. _(completata 2026-10-11)_
  _Chiarimento 2026-10-11: data e ora, tipo, corso, allievo, destinatario, oggetto, allegato, chi ha inviato, esito (inviata/simulata/errore); niente corpo; consultabile nel dialog Quota e pagamenti e nella nuova vista "Email inviate"._
* [x] Valuterei di usare freemarker per il template HTML della email mentre JasperReport per la produzione PDF delle ricevute in modo da avere consistenza. _(completata 2026-10-11: FreeMarker + OpenHTMLtoPDF)_
  _Chiarimento 2026-10-11: scelti FreeMarker + OpenHTMLtoPDF 1.1.85 (un solo template HTML per email, allegato e scarico web) al posto di JasperReports._

## FUNZIONALITA del 13-10-2026

### EMAIL

* [x] aggiungi in admin la possibilità di inviare una email di test ad un destinatario inseribile da ui per testare la configurazione in produzione _(completata 2026-10-13)_
  _Chiarimento 2026-10-13: solo ADMIN, pulsante "Email di test" nella vista "Email inviate"; destinatario libero obbligatorio; il dialog mostra la configurazione SMTP (senza password) e avvisa se l'invio è simulato; esito ed errore nel dialog e nel log, nessuna registrazione in "Email inviate"._
* [x] e che permetta di selezionare uno dei template disponibili tra le email esistenti per verificare anche la resa html in client di posta _(completata 2026-10-13)_
  _Chiarimento 2026-10-13: scelta tra "Solo testo", "Conferma di iscrizione" e "Ricevuta"; template compilati con dati fittizi, PDF allegato come negli invii reali, oggetto con prefisso "[TEST]"._

### ALLIEVI

* [x] rendi non obbligatorio lo username, codice fiscale, data di nascia nel momento di inserimento di un nuovo allievo o modifica _(completata 2026-10-13)_
  _Chiarimento 2026-10-13: username vuoto → username generato da nome e cognome, password casuale e accesso disattivato (riattivabile da Gestione Utenti con il nuovo campo "Attivo"); codice fiscale e data di nascita facoltativi anche per il genitore (I miei figli) e nel profilo, il codice fiscale se inserito deve essere valido; badge "Dati mancanti" in Gestione Allievi._
* [x] il dato codice fiscale e data di nascita sono obbligatori solo per stampa di eventuale ricevuta o conferma _(completata 2026-10-13)_
  _Chiarimento 2026-10-13: senza codice fiscale o data di nascita dell'allievo ricevuta e conferma non si generano: scarico e invio email disabilitati con avviso, l'invio multiplo delle conferme salta questi allievi e li conta nel riepilogo._

## FUNZIONALITA del 17-10-2026

### TABELLE RESPONSIVE

* [x] Su un branch a parte prepara una versione con tutte le tabelle in modalità responsive per fare in modo che in modalità desktop ci siano le tabelle con le righe nelle liste, mentre in modalità mobile ci sono delle card con i dati visibili in griglia in desktop riportati dentro _(completata 2026-10-17)_
  _Chiarimento 2026-10-17: tutte le Grid, anche nei dialog e nella Home; branch `feature/tabelle-responsive-card`; card con il dato principale come titolo, badge di stato, tutti gli altri dati come "Etichetta: valore" e le azioni in fondo; card sotto i 640px, tabella da tablet in su._
* [x] La card mi sembra di ricordare che vadim ha già questa funzionalità. Nativa USA la parte nativa se questo non fosse confermabile e devi realizzare viste personalizzate, ti chiedo di chiedermi conferma prima di procedere _(completata 2026-10-17)_
  _Chiarimento 2026-10-17: verificato che Vaadin 25.3 non ha una modalità card nativa per la Grid; confermato l'approccio con un unico helper che aggiunge alla stessa Grid una colonna con una Card Vaadin visibile solo su mobile._
* [x] Vorrei ottenere minore complessità possibile e pure un design che risponde desktop mobile _(completata 2026-10-17)_

### TAILWIND

* [x] Su questo stesso branch ora attiva la modalità sperimentale per supportare taiwind css _(completata 2026-10-17)_
  _Chiarimento 2026-10-17: flag `com.vaadin.experimental.tailwindCss` attivo in tutti i profili sul branch `feature/tabelle-responsive-card`._
* [x] Riscrivi quindi la parte di layout o css custom con taiwind css _(completata 2026-10-17)_
  _Chiarimento 2026-10-17: approccio ibrido (in `styles.css` restano solo le regole sugli interni dei componenti Vaadin, es. `::part` della Grid); combinazioni ripetute come costanti Java in `views/Stili`; colori e tipografia dai token del tema Aura, Tailwind per layout e spaziature; convertiti anche i `getStyle().set`, restano le API di `HorizontalLayout`/`VerticalLayout`._
* [x] Oltre al css custom ora concerti anche il layout fatto con le api Java in taiwind css _(completata 2026-10-17)_
  _Chiarimento 2026-10-17: `VerticalLayout`/`HorizontalLayout` restano ma padding, spacing, allineamenti, wrap, expand e dimensioni passano a classi Tailwind; convertite anche le dimensioni di campi, filtri e viste; restano via API le larghezze delle colonne della Grid e dei Dialog; `FormLayout` invariato._

### FESTIVITA

* [x] Aggiungi un admin una sezione per gestire le festività italiane sia quelle annuali che quelle con date variabili _(completata 2026-10-17)_
  _Chiarimento 2026-10-17: vista "Festività" per admin e segreteria (eliminazione solo admin); tipi: ogni anno (giorno o periodo, anche a cavallo d'anno), date precise (giorno o periodo), Pasqua e Pasquetta calcolate in automatico (niente periodi relativi alla Pasqua); festività nazionali precaricate se la tabella è vuota (4 ottobre compreso), ognuna disattivabile._
* [x] Questo per fare in modo che quando si generano le lezioni vengono escluse, ovviamente saltando, le festività note _(completata 2026-10-17)_
  _Chiarimento 2026-10-17: valgono per tutti i corsi; la generazione salta i giorni festivi mantenendo il numero di lezioni; le lezioni già generate si sistemano con "Genera Lezioni" e nelle Lezioni un badge "Festività" segnala quelle da fare in un giorno festivo; nuova lezione o recupero a mano in un giorno festivo consentiti con avviso._

## FUNZIONALITA del 18-10-2026

### LOGIN

* [x] localizzazione in italiano della login Page _(completata 2026-10-18)_
  _Chiarimento 2026-10-18: titolo, campi, pulsanti ed errori in italiano; "Password dimenticata?" apre la pagina di recupero._
* [x] implementazione della procedura di recupero password che invia un link temporaneo valido per 36ore (parametro configurabile da file di configurazione applicazione) su una pagina che permette all'utente che clicca sul link ricevuto via email di impostare una nuova password. Una volta impostata la nuova password viene visualizzata una pagina di conferma e l'utente può cliccare per andare alla login. _(completata 2026-10-18)_
  _Chiarimento 2026-10-18: richiesta con username o email (un link per ogni account con quell'email); indirizzo del link dal nuovo parametro `app.url` (APP_URL), validità `app.password-reset.validita-ore` (default 36); link monouso, una nuova richiesta annulla i precedenti, token salvato solo come hash; nuova password di almeno 8 caratteri con conferma (regola estesa al profilo); account inesistenti, senza email o disattivati: nessun invio e messaggio sempre uguale; email di avviso dopo il cambio; solo dal login, non registrate in "Email inviate"._

### NOME APPLICAZIONE

* [x] rinomina in login o altre sezioni il testo "Gestione Corsi Musica" in qualcosa di più efficace per insegnanti, segreteria, genitori e allievi _(completata 2026-10-18)_
  _Chiarimento 2026-10-18: nuovo nome "Area Corsi Mosson" in intestazione, accesso e pagine del recupero password; sottotitolo "Lezioni, presenze e pagamenti per insegnanti, segreteria, famiglie e allievi" su accesso e recupero password; titolo della scheda di ogni pagina "Pagina | Area Corsi Mosson"._

### INSEGNANTI DEL CORSO

* [x] aggiunti funzionalità per assegnare fino a due insegnanti ad un corso _(completata 2026-10-18)_
  _Chiarimento 2026-10-18: titolare obbligatorio + secondo facoltativo con gli stessi diritti (Le Mie Lezioni, lezioni, presenze); allievi, genitori e conferma PDF vedono entrambi i nomi._
* [x] e la possibilità di indicare nella lezione se sono presenti entrambi o uno dei due _(completata 2026-10-18)_
  _Chiarimento 2026-10-18: di default entrambi presenti; nel dialog "Gestisci Presenze" (solo corsi con due insegnanti) "Entrambi / Solo X / Solo Y"; rimborsi e bilancio: ogni insegnante matura le lezioni a cui era presente; le lezioni svolte restano a chi c'era se cambiano gli insegnanti del corso; nessun badge nell'elenco lezioni._
* [x] chi può indicare se erano presenti gli insegnanti è il ruolo insegnante, segreteria, o admin (non allievi o genitori). _(completata 2026-10-18)_
  _Chiarimento 2026-10-18: un insegnante del corso, segreteria e admin (stessi controlli del completamento della lezione)._

### RIEPILOGO FAMIGLIA

* [x] Puoi preparare una stampa di riepilogo per famiglia, quindi per genitore in cui riepilogo tutti i corsi a cui i figli sono iscritti e il totale della spesa. _(completata 2026-10-18)_
  _Chiarimento 2026-10-18: PDF per anno scolastico (scelto tra quelli dei corsi dei figli, attivi o no) con figlio, corso, quota, pagato e residuo, subtotale per figlio e totali della famiglia; lo scaricano admin e segreteria da "Genitori" e il genitore il proprio da "Pagamenti"; niente invio email._

## FUNZIONALITA del 19-10-2026

### RIEPILOGO ISCRITTI

* [x] Per la segreteria prepara una visualizzazione chiara e semplice di tutti gli iscritti corso per corso, con importo assegnato (da pagare) e importo pagato fino al momento in cui si visualizza la schermata. Una specie di riepilogo. _(completata 2026-10-19)_
  _Chiarimento 2026-10-19: nuova voce di menu "Riepilogo Iscritti" per admin e segreteria, in sola lettura (Gestione Pagamenti resta com'è); filtri stato del corso (default Attivi) e anno scolastico (default corrente); compaiono anche i corsi senza iscritti; su mobile card del corso con i totali e pulsante per mostrare gli iscritti come card._
* [x] Potrebbe essere utile utilizzare sempre una griglia con un livello di raggruppamento? _(completata 2026-10-19)_
  _Chiarimento 2026-10-19: sì, griglia ad albero (TreeGrid) con un livello: riga del corso con n. iscritti e totali di da pagare, pagato e residuo, sotto gli iscritti con allievo, genitore, da pagare, pagato, residuo e stato; corsi aperti all'avvio con "Espandi tutti / Comprimi tutti" e totale generale in fondo._
* [x] Nella visualizzazione di riepilogo dei corsi vorrei vedere anche il costo stimato totale per l'insegnante in modo da fare in mini bilancio preventivo tra quanto dobbiamo incassare e quanto dovremmo spendere. Per quelli in cui ho assegnato un pezzo orario all'insegnante _(completata 2026-10-19)_
  _Chiarimento 2026-10-19: nella riga del corso le colonne "Costo insegnante" (calcolato come il costo previsto del Bilancio dei Rimborsi, sommando entrambi gli insegnanti) e "Margine previsto" (Da pagare − costo), con totali in fondo e su mobile; senza tariffa compare "Senza tariffa" e il corso è escluso dai totali di costo e margine; visibile ad admin e segreteria._

### ALLIEVI

* [x] GENITORE NON OBBLIGAORIO, alcuni allievi sono adulti. _(completata 2026-10-19)_
  _Chiarimento 2026-10-19: il genitore diventa solo facoltativo (nessun flag "adulto"); senza genitore ricevute, conferme ed email vanno all'allievo._
* [x] INSERIMENTO RAPIDO ALLIEVO SE NON ESISTE (NOME E COGNOME), in modo da insere direttamente sul corso le persone e poi completare le informazioni _(completata 2026-10-19)_
  _Chiarimento 2026-10-19: in Partecipanti si scrive il nome nel campo "Aggiungi un allievo"; se non esiste si apre un mini-form con nome e cognome (obbligatori), email e telefono (facoltativi); Salva crea l'allievo (utente disattivato, senza genitore) e lo iscrive al corso; se esiste un omonimo lo segnala e permette di iscrivere quello esistente o crearne comunque uno nuovo; il resto si completa da Gestione Allievi._

### GIORNI DEGLI ALLIEVI

* [x] ho un caso di corso con due giorni a settimana e due allievi, ma un giorno fa un allievo e un giorno fa l'altro allievo. puoi implementare questa funzioanlità per gestirlo? _(completata 2026-10-19)_
  _Chiarimento 2026-10-19: per ogni partecipante si scelgono i giorni tra quelli del corso (default tutti) in Partecipanti; ogni lezione ha le presenze solo di chi frequenta quel giorno (rimborsi e bilancio seguono); "Numero lezioni" diventa il numero di lezioni per ogni allievo; cambiando i giorni si aggiornano solo le lezioni da fare; i giorni dell'allievo si vedono in I Miei Corsi, I Miei Figli, conferma di iscrizione e Riepilogo Iscritti._

### RICERCA RAPIDA

* [x] in admin e segreteria aggiungi una ricerca rapida per utenti, insegnanti, genitori, allievi, nelle liste in modo da cercare velocemente un nome, inserendo un testo cerca nei campi dell'oggetto dell'elenco _(completata 2026-10-19)_
  _Chiarimento 2026-10-19: campo "Cerca" sopra la tabella che filtra mentre si scrive ("N di M"), in tutti i dati della persona e nei collegamenti mostrati, senza distinguere maiuscole e accenti, con più parole tutte richieste; anche in Gestione Corsi e Riepilogo Iscritti._

### SCHEDE DAI RUOLI

* [x] ad un utente, che era inserito come allievo rapido, ho aasegnato il ruolo insegnante e genitore, ma non lo trovo negli elenco insegnante e genitori, sia che sia attivo che non _(completata 2026-10-19)_
  _Chiarimento 2026-10-19: salvando l'utente in Gestione Utenti con il ruolo INSEGNANTE o GENITORE, se manca la scheda viene creata in automatico (togliere il ruolo non la cancella); i dati anagrafici sono copiati da una scheda già esistente dello stesso utente (allievo, insegnante o genitore); all'avvio si creano le schede mancanti per chi ha già il ruolo._

## FUNZIONALITA del 20-10-2026

### GRUPPI

* [x] Il punto più critico é che ci sono corsi con gruppi per giorno della settimana di altri no. Quindi servirebbe modificare l'assegnazione di un giorno all'allievo con assegnazione ad un gruppo se c'è nel corso allora é assegnato ad un giorno. Non é obbligatorio quindi posso assegnare allevi ad un gruppo solo se ci sono gruppi nel corso. Secondo me vale la pena sostituire la funzionalità di assegnare un giorno ad un allievo con assegnare un gruppo ad un allievo se il corso lo prevede. _(completata 2026-10-20)_
  _Chiarimento 2026-10-20: ogni allievo appartiene al massimo a un gruppo del corso (facoltativo); senza gruppo frequenta tutti i giorni; assegnando il gruppo si propone il suo orario all'allievo (modificabile); i cambi aggiornano solo le lezioni da fare; i giorni già assegnati si convertono in gruppi all'avvio (un solo giorno → gruppo di quel giorno, più giorni → nessun gruppo); il gruppo si vede in Riepilogo Iscritti, I Miei Corsi / I Miei Figli e nella conferma di iscrizione._
* [x] Un gruppo ha quindi un possibile giorno tra quello del gruppo ed un orario di riferimento. _(completata 2026-10-20)_
  _Chiarimento 2026-10-20: un solo giorno tra quelli del corso, orario di riferimento e nome facoltativo (mostrato "Martedì 17:00" o "Principianti – mar 17:00")._
* [x] É possibile creare gruppi nel corso che vedono admin segreteria e anche insegnanti, anche se per gli insegnanti é irrilevante perché si trovano l'allievo nel giorno in cui deve fare il corso. _(completata 2026-10-20)_
  _Chiarimento 2026-10-20: i gruppi si gestiscono nel dialog Partecipanti da admin e segreteria (eliminazione solo admin, gli allievi restano senza gruppo); gli insegnanti vedono il gruppo dell'allievo in Gestisci Presenze, in sola lettura._
* [x] Aggiungi la visualizzazione del gruppo nel riepilogo iscritti in modo che siano chiari per ogni corso o gruppi. _(completata 2026-10-20)_
  _Chiarimento 2026-10-20: nei corsi con gruppi un livello in più corso → gruppi → iscritti (più "Senza gruppo (tutti i giorni)" se serve), i corsi senza gruppi restano come sono; la riga del gruppo mostra solo nome e numero di iscritti; all'avvio e con "Espandi tutti" sono aperti corsi e gruppi._

## FUNZIONALITA del 21-10-2026

### LOGIN

* [x] verifica che un utente possa effettivamente fare login con username o email _(completata 2026-10-21)_
  _Chiarimento 2026-10-21: oggi il login accetta solo lo username; si aggiunge l'email (senza distinguere maiuscole): se non è uno username si cerca tra gli account attivi con quell'email e si entra solo se è uno solo, altrimenti errore generico che suggerisce di usare il nome utente; campo "Nome utente o email"; lo username resta com'è._

### GRUPPI

* [x] Nei gruppi di di allievi di corso vorrei poter assegnare un nome oltre al giorno. Un caso d'uso potrebbe essere nel corso propedeutica che è i sabati ogni 15gg vorrei poter inserire due gruppi "piccoli" e "grandi" semplicemente i piccoli sono alle 10, i grandi alle 11 _(completata 2026-10-21)_
  _Chiarimento 2026-10-21: il nome del gruppo esiste già (campo "Nome" del gruppo, in Partecipanti; due gruppi possono avere lo stesso giorno): si aggiunge al corso la cadenza "Ogni settimana" (default) / "Ogni 2 settimane", con le settimane alterne contate dalla data di inizio; una lezione che cade in una festività si sposta alla settimana dopo e il ritmo riparte da lì; la cadenza si vede in Gestione Corsi._
* [x] Aggiungi la visualizzazione di quanti gruppi ha un corso dove necessario. _(completata 2026-10-21)_
  _Chiarimento 2026-10-21: numero di gruppi in Gestione Corsi (colonna "Gruppi", anche nella card) e in Riepilogo Iscritti sulla riga del corso._
* [x] Aggiungi anche un recap in dashboard _(completata 2026-10-21)_
  _Chiarimento 2026-10-21: riepilogo dei gruppi dei soli corsi attivi; admin e segreteria: sezione "Gruppi dei corsi attivi" con riquadri (corsi con gruppi, gruppi, allievi senza gruppo nei corsi con gruppi) e tabella con una riga per gruppo (corso, gruppo, iscritti); l'insegnante vede la stessa tabella per i suoi corsi._

## FUNZIONALITA del 22-10-2026

### PARTECIPANTI

* [x] nella vista dei partecipanti ai corsi metti come ordine predefinito il gruppo e poi l'orario se sono specificati in modo da vederli ordinati per gruppo prima e poi per orario, se non sono specificati usa l'ordine di inserimento anzichè l'ordine alfabetico che potrebbe presumbilmente rispettare la sequenza _(completata 2026-10-22)_
  _Chiarimento 2026-10-22: ordine = gruppo (per giorno, orario e nome; chi non ha gruppo in fondo), poi orario (chi non ce l'ha dopo), poi ordine di inserimento; si registra da ora la data di iscrizione, le iscrizioni già esistenti seguono l'ordine di creazione dell'allievo e vengono prima delle nuove; vale in Partecipanti, Gestisci Presenze e Riepilogo Iscritti._
* [x] sulla vista "gestione pagamenti" se filtro per corso vorrei che l'ordine dei partecipanti fosse coerente con quanto appena gestito, ovvero ordine per gruppo o orario se specificati in alternativa per inserimento _(completata 2026-10-22)_
  _Chiarimento 2026-10-22: in Gestione Pagamenti l'elenco resta per corso e dentro ogni corso segue l'ordine dei partecipanti (gruppo, orario, inserimento), con o senza filtro; le intestazioni di colonna riordinano ancora a mano; nuova colonna "Gruppo"; i Pagamenti del genitore restano per corso e nome._

### ALLIEVI

* [x] aggiungi un fitro per corso nell'elenco "gestione allievi" _(completata 2026-10-22)_
  _Chiarimento 2026-10-22: un corso alla volta tra tutti (prima gli attivi), indicato con l'anno scolastico, più la scelta "Senza corsi" per gli allievi non iscritti a nessun corso; si combina con la ricerca rapida._

### PAGAMENTI

* [x] nella finetra gestione pagamenti, in popup assegna in quota personalizzata dove inserisco il motivo aggiungi un suggeritore che propone altre motivazioni inserite in precedenza, lasciando possibilità di scrivere nuova motivazione, in modo semplice senza creare una tabella ma con i valori presenti in db _(completata 2026-10-22)_
  _Chiarimento 2026-10-22: il campo "Motivo" propone i motivi già usati nelle quote personalizzate di tutti i corsi, senza doppioni (maiuscole e spazi ignorati), prima i più usati; si può sempre scriverne uno nuovo; nessuna tabella nuova; la "Nota" dei pagamenti resta un campo libero._

### RIMBORSI

* [x] all'insegnante aggiungi un possibile rimborso una tantum che si aggiunge al costo orario se specificato, se sono specificati entrambi si sommano, se solo uno dei due si applica quello _(completata 2026-10-22)_
  _Chiarimento 2026-10-22: "una tantum" = rimborso forfettario annuo: un importo nella scheda dell'insegnante (impostato da admin e segreteria, in sola lettura nel Profilo dell'insegnante), valido per ogni anno scolastico in cui l'insegnante ha corsi; si somma al costo delle lezioni (tariffa oraria) ed è maturato per intero dall'inizio dell'anno (prospetto Rimborsi e Bilancio: maturato, da rimborsare, costo previsto); la proposta del rimborso mensile resta solo oraria (il forfait si registra a mano); non entra nel costo insegnante dei singoli corsi del Riepilogo Iscritti; se cambia vale anche per gli anni passati._

### DASHBOARD

* [x] in dashboard admin e segreteria aggiungi una card simile ad allievi per il conteggio non degli allievi ma degli iscritti, un allievo può fare piu corsi, qundi vorrei vedere sia il numero degli allievi sia il totale degli iscritti _(completata 2026-10-22)_
  _Chiarimento 2026-10-22: card "Iscritti" nel Riepilogo generale accanto ad "Allievi", con il numero di iscrizioni ai soli corsi attivi._
* [x] nella dashboard admin e segreteria, dove c'e' l'elenco dei corsi sotto le prime card, aggiungi due colonne con il costo stimato per l'insegnante o gli insegnanti del corso e quindi un mini prospetto tra quello che dovremmo incassare dagli iscritti e spendere per gli insegnanti per vedere semplicemente se il corso è in attivo o perdita _(completata 2026-10-22)_
  _Chiarimento 2026-10-22: nella tabella dei corsi attivi della dashboard due colonne: "Costo insegnanti" (costo previsto delle lezioni con la tariffa oraria, come nel Riepilogo Iscritti; "Senza tariffa" se nessun insegnante ha la tariffa; senza il forfait annuo) e "Margine" = quote dovute dagli iscritti − costo, con badge verde "Attivo" o rosso "Perdita"; due card con i totali "Costo insegnanti previsto" e "Margine previsto" (esclusi i corsi senza tariffa)._
* [x] nella dashboard GENITORE vorrei aggiungere anche una o due card di riepilogo dei pagamenti _(completata 2026-10-22)_
  _Chiarimento 2026-10-22: due card "Pagato" (con la percentuale della quota) e "Da pagare" (con la quota totale), per tutti i figli insieme e solo sui corsi attivi; non compaiono se i figli non hanno iscrizioni a corsi attivi._

### GENITORI

* [x] anche dalla scheda genitore vorrei poter associare una allievo, non solo dall'allievo. _(completata 2026-10-22)_
  _Chiarimento 2026-10-22: campo a scelta multipla "Figli" nel dialog Nuovo/Modifica Genitore, salvato con Salva (anche per un genitore nuovo); un allievo che ha già un altro genitore si può scegliere (compare "figlio di …") e passa a questo genitore, con un avviso al salvataggio; togliere un figlio lo lascia senza genitore._
* [x] Inoltre se sto creando un genitore genera automaticament username se lo lascio vuoto, come abbiamo già fatto in fase di inserimento veloce degli allievi _(completata 2026-10-22)_
  _Chiarimento 2026-10-22: come per gli allievi: username vuoto → generato da nome e cognome, utente disattivato con password casuale (accesso da attivare in Gestione Utenti), la password serve solo se si scrive lo username; vale anche per i nuovi insegnanti._
* [x] posso eliminare un profilo Genitore pur mantenendo l'utente se ha altri ruoli oltre a genitore? (alla proposta di un'azione "Elimina" nell'elenco Genitori che elimina solo la scheda: "si") _(completata 2026-10-22)_
  _Chiarimento 2026-10-22: azione "Elimina" nell'elenco Genitori, solo per l'admin, con conferma: elimina solo la scheda (mai l'utente, anche se GENITORE era il suo unico ruolo, con avviso), i figli restano senza genitore e all'utente si toglie il ruolo GENITORE; lo stesso per gli insegnanti, bloccato se l'insegnante ha corsi, lezioni o rimborsi (all'utente si toglie il ruolo INSEGNANTE)._

### ACCESSO

* [x] vorrei fare in modo che quando un utente viene creato che è disattivato non possa fare il login, ma se la persona richiede il reset password inserendo l'email e imposta una nuova password allora automaticamente si attiva, questo potrebbe sbloccare utenti nuovi creati con password casuali e inizialmente bloccati ma che poi ciascuno quando tenta di entrare, conoscendo la sua email riesce ad attivarsi autonomamente. _(completata 2026-10-22)_
  _Chiarimento 2026-10-22: un utente disattivato già oggi non può entrare; con il recupero password (username o email) può riattivarsi da solo solo chi non ha mai fatto un accesso (ultimo accesso vuoto): impostata la nuova password l'utente diventa attivo; chi è stato disattivato dopo aver usato l'app resta bloccato. Gli utenti già esistenti non hanno ancora l'ultimo accesso registrato e all'inizio contano come "mai entrati"._
* [x] inoltre sarebbe utile registrare ultimo login per ogni utente in modo da sapere quando è entrato l'ultima volta _(completata 2026-10-22)_
  _Chiarimento 2026-10-22: si registra data e ora dell'ultimo accesso riuscito (non i tentativi falliti), mostrato in Gestione Utenti (colonna "Ultimo accesso", "Mai" se vuoto, ordinabile, anche nella card)._

### RUOLI E SCHEDE

* [x] ad un utente ho aggiunto il ruolo Allievo ma apparentemente non mi ha creato la scheda allievo. Puoi controllare nella gestione utenti che se aggiungo o rimuovo ruoli venga creata la relativa scheda? _(completata 2026-10-22)_
  _Chiarimento 2026-10-22: oggi solo INSEGNANTE e GENITORE creano la scheda; anche il ruolo ALLIEVO crea la scheda allievo (dati anagrafici copiati da un'altra scheda dello stesso utente), e all'avvio si creano le schede mancanti (in produzione 1 utente); togliendo un ruolo la scheda resta (con iscrizioni, pagamenti, figli, lezioni) ed è segnalata come incongruenza._
* [x] c'e' modo di evidenziare incogruenze? _(completata 2026-10-22)_
  _Chiarimento 2026-10-22: in Gestione Utenti un badge di avviso sulla riga dell'utente per ogni incongruenza ("Allievo senza scheda", "Scheda genitore senza ruolo", …), un filtro "Solo incongruenze" e un pulsante che crea tutte le schede mancanti (non tocca le schede senza ruolo)._

### EMAIL

* [x] aggiunti un pulsante per vedere le anteprime di email di conferma o altre che partirebbero, rendi esplici i pulsanti di quali email andrebbero inviate _(completata 2026-10-22)_
  _Chiarimento 2026-10-22: anteprima (destinatario, oggetto, testo come nell'email e PDF allegato da aprire, senza inviare) accanto a ogni invio nel dialog del singolo iscritto (conferma di iscrizione, ricevuta) e nel dialog "invia conferme a tutti" (anteprima sul primo iscritto con email ed elenco di chi la riceve e di chi viene saltato); pulsanti rinominati: "Invia email" → "Email: conferma o ricevuta", "Invia conferme" → "Invia conferme di iscrizione a tutti"; niente anteprime delle email di sistema._
* [x] vorrei aggiugnere delle frasi per esplicitare alcuni concetti nellemail di conferma iscrizione, te le scrivo qui, rendiamole anche piu efficaci: "insegnante quando cancella deve recuperare o altro giorno o in coda al corso, per garantire il totale delle lezioni previste / se invece l'assenza è dello studente, può essere giustificata o non giustificata. se avvisa per tempo, quindi almeno una settimana prima si può valutare con insegnante se possibile fare un reciper se invece è a ridosso viene considerata non giustificata e quindi addebitata / in caso di rinucia al corso, non è possibile ottenere il rimborso per le lezioni non godude. Sono previde delle eccezioni che vanno valutate caso su caso a giudizio insindacabile della segreteria dei corsi." _(completata 2026-10-22)_
  _Chiarimento 2026-10-22: testo riscritto approvato, sezione "Lezioni, assenze e recuperi" con tre punti (lezione annullata dall'insegnante: sempre recuperata in un altro giorno o in coda al corso; assenza dell'allievo: giustificata se si avvisa la segreteria dei corsi almeno una settimana prima, con recupero da concordare con l'insegnante se possibile, altrimenti non giustificata, non recuperata e comunque dovuta; rinuncia: nessun rimborso delle lezioni non frequentate, eccezioni caso per caso a giudizio insindacabile della segreteria dei corsi), sia nell'email sia nel PDF di conferma._

## FUNZIONALITA del 23-10-2026

### QUOTA APPLICATA

* [x] vorrei rendere piu esplcito in fase di conferma iscrizione sia email che pdf ma eventualmente anche visualizzione in portale che il PREZZO PREDEFINTO del CORSO non è quello appplicato ma che è quello "da pagare" quello veritiero e realmente applicato. questo per enfatizzare che c'e' uno sconto applicato e non generare dubbi su quale sia l'importo effettivo dovuto. _(completata 2026-10-23)_
  _Chiarimento 2026-10-23: nella conferma e nella ricevuta (email e PDF), con uno sconto: prezzo di listino barrato, riga "Sconto applicato (motivo)" con l'importo, QUOTA DOVUTA in evidenza, già pagato, DA PAGARE, e la frase "L'importo dovuto è la quota indicata sopra, già scontata: il prezzo di listino è solo un riferimento."; senza sconto solo la quota dovuta; nel portale (I Miei Corsi, I Miei Figli) colonne "Prezzo di listino", "Pre-iscrizione", "Quota dovuta" in grassetto e badge "Sconto −X €"._

### NUMERO LEZIONE

* [x] vorrei sistemare il conteggio del numero di lezione, esempio nel caso in cui un corso ha due gruppi, uno il lun e uno il ven la lezione numero 1 è sia per il gruppo 1 che il gruppo 2 quella settimana, se un gruppo salta la lezione, in modo che entrambi i gruppo hanno 30 lezioni, il gruppo che ha saltato dovrà valutare di recuperarle per arrivare a 30. _(completata 2026-10-23)_
  _Chiarimento 2026-10-23: nei corsi con gruppi ogni giorno di gruppo ha la sua numerazione (lun 1..30, ven 1..30; due gruppi nello stesso giorno condividono la lezione); una lezione non effettuata tiene il suo numero e il recupero prende lo stesso numero; i corsi senza gruppi restano come oggi; si rinumerano tutte le lezioni dei corsi con gruppi, anche quelle svolte; accanto al numero si mostra il gruppo o il giorno (es. "5 · Piccoli", "5 · lun")._

### RICORDAMI

* [x] proponi un meccanismo di ricordami al login _(completata 2026-10-23)_
  _Chiarimento 2026-10-23: proposta approvata: casella "Ricordami su questo dispositivo" sotto il form di accesso, non spuntata di default; cookie firmato (meccanismo standard di Spring Security, nessuna tabella) valido 30 giorni, annullato al cambio password e all'uscita, non valido per gli utenti disattivati; chiave di firma dalla variabile d'ambiente `REMEMBER_ME_KEY`; il rientro automatico aggiorna l'ultimo accesso._
* [x] Nella login per favore metti prima il flag ricordami delle opzioni per recuperare la password _(completata 2026-10-24)_
  _Chiarimento 2026-10-23: la casella "Ricordami su questo dispositivo" va dentro il form, sotto la password e sopra il pulsante Accedi; "Password dimenticata?" resta sotto Accedi._

### CALENDARIO

* [x] per admin, segreteria, insegnanti, allievi aggiungi una vista "calendario" in cui si visualizzano i corsi secondo il livello corretto, ok una vista mensile, penso vaadin abbia un calendario mensile _(completata 2026-10-23)_
  _Chiarimento 2026-10-23: Vaadin 25.3 non ha un componente calendario: si realizza una griglia mensile (lun–dom) con mese precedente/successivo e "Oggi", su smartphone un elenco giorno per giorno; mostra le lezioni secondo il ruolo (admin e segreteria tutti i corsi attivi con filtro per corso, insegnante i suoi corsi, allievo le sue lezioni, anche i genitori le lezioni dei figli) con orario, corso, gruppo e stato, e le festività; cliccando una lezione i dettagli in sola lettura e, per insegnanti, admin e segreteria, "Gestisci presenze"._

### ALLIEVI ADULTI

* [x] mi servirebbe implementare qualcosa per cui un allievo che è adulto non deve passare per genitore, ma in qualche modo se è un adulto deve vedere se stesso e i pagamenti come fosse un genitore di se stesso _(completata 2026-10-23)_
  _Chiarimento 2026-10-23: "adulto" = allievo senza genitore (la regola già usata per email e documenti); vede la voce "Pagamenti" come il genitore (quota, pagato, residuo, rate, ricevute, solo per sé), le card "Pagato" e "Da pagare" in dashboard, lo stato del pagamento in I Miei Corsi e un riepilogo PDF per anno scolastico; chi ha un genitore non vede nulla di questo (i pagamenti restano al genitore)._

### PDF

* [x] vorrei che i generatori PDF fossero disponibili come anteprima INLINE su nuovo tab oltre che download, quindi i pulsanti di PDF potrebbero avere tipo il selettore ANTEPRIMA PDF o DOWNLOAD? _(completata 2026-10-23)_
  _Chiarimento 2026-10-23: un solo pulsante con un menu ("Anteprima in una nuova scheda" / "Scarica PDF") per tutti i PDF: ricevute (azione nelle righe e pulsante in Quota e pagamenti), riepilogo famiglia / allievo e allegato nell'anteprima delle email._

### PULSANTI

* [x] ha senso in mobile e desktop di modificare i pulsanti che sono solo icone con un button per enfatizzare che è un punto cliccabile, un button appunto? (alla proposta di applicarlo ovunque o solo su mobile: "everywhere") _(completata 2026-10-23)_
  _Chiarimento 2026-10-23: ovunque (desktop e mobile): i pulsanti con la sola icona (azioni nelle righe e nelle card, frecce del calendario, stampante delle ricevute) passano dallo stile "terziario" (solo icona) allo stile normale dei pulsanti Aura (fondo e bordo); i pulsanti con testo restano come sono; Elimina resta rosso._

### DATI PER RICEVUTE

* [ ] bisogna fare in modo che un GENITORE o un ALLIEVO ADULTO (un allievo senza genitore) possa COMPLETARE i propri dati obbligatori come ALLIEVO o COME GENITORE per poter stampare le ricevute

### DATA LEZIONE

* [x] permetti ad admin, segreteria, insegnante di modificare una data della lezione generata _(completata 2026-10-23)_
  _Chiarimento 2026-10-23: solo le lezioni da fare (generate o aggiunte); pulsante "Cambia data" nel dialog "Gestisci Presenze" con data e orario; restano gli stessi partecipanti e, nei corsi con gruppi, lo stesso numero; rifiutata se il corso ha già una lezione quel giorno, avviso se è festivo; "Genera Lezioni" conserva lo spostamento (data originale memorizzata, badge "Spostata dal …"); nessuna email._

### NOTE LEZIONE

* [x] aggiunti delle note che ADMIN, SEGRETERIA o INSEGNANTE possono aggiungere alla lezione oltre alle note che già si possono mettere su singolo allievo nella lezione _(completata 2026-10-23)_
  _Chiarimento 2026-10-23: due note per lezione, "Note per lo staff" (solo admin, segreteria e insegnanti del corso) e "Note per allievi e genitori"; si scrivono nel dialog "Gestisci Presenze" e si salvano subito, modificabili sempre (anche su lezioni completate o non effettuate) sui corsi attivi; allievi e genitori vedono le note pubbliche nel dettaglio della lezione del Calendario e nell'elenco delle presenze dell'allievo._
* [x] per favore sposta le note della lezione sia quelle per lo staff che per gli altri in fondo dopo l'elenco delle presenze prima dei pulsanti _(completata 2026-10-23)_
  _Chiarimento 2026-10-23: nel dialog "Gestisci Presenze" le due note vanno dopo l'elenco degli allievi, sotto un titolo "Note della lezione"; nella lezione non effettuata (che non ha l'elenco delle presenze) restano dove sono._

### SCORCIATOIA HOME

* [x] Vorrei aggiungere a vaadin il supporto per creare un link quando l'utente visualizza la web app per creare una scorciatoia in home mobile _(completata 2026-10-23)_
  _Chiarimento 2026-10-23: l'app diventa installabile (PWA) con icona quadrata ricavata dalla "M" del logo e nome "Corsi Mosson"; su smartphone un banner "Aggiungi alla schermata Home" (anche nella pagina di accesso), che una volta chiuso non ricompare su quel dispositivo, più la voce "Aggiungi alla Home" nel menu laterale, per tutti i ruoli; su Android apre l'installazione del browser, su iPhone mostra le istruzioni (Condividi → Aggiungi alla schermata Home); nulla se l'app è già aperta dalla scorciatoia o su computer; senza connessione una pagina "Sei offline" in italiano._

### I MIEI ALLIEVI

* [x] Per gli insegnanti vorrei fare una nuova sezione, i miei allievi, in cui si vedono gli allievi dei corsi e cliccando su vedono le informazioni sull'allievo che sono ad esempio le lezioni fatte, quante mancano e l'elenco delle lezioni _(completata 2026-10-23)_
  _Chiarimento 2026-10-23: voce di menu "I miei allievi" solo per gli insegnanti, in sola lettura; una riga per allievo e corso sui corsi attivi dell'insegnante (gruppo, orario, lezioni svolte/previste, mancanti, da fare), con filtro per corso e ricerca; nessun dato personale o contatto; cliccando, un dialog con svolte (lezioni completate, presente o assente), da fare (in calendario), mancanti (previste meno svolte), presenze e assenze, e l'elenco delle lezioni con le note (anche quelle per lo staff); lo stesso dialog, che allievi e genitori già vedono, mostra "Da fare" sulle lezioni non svolte e non le conta tra le presenze._


### DOCUMENTI

* [x] Vorrei togliere tutti i pulsanti in giro per la generazione dei PDF e fare una sezione dedicata "documenti" in cui é possibile generare ed inviare o consultare in anteprima. E nel caso di genitori e allievi é l'area preposta per tutta la documentazione. _(completata 2026-10-23)_
  _Chiarimento 2026-10-23: si tolgono dalle altre viste i pulsanti dei PDF (ricevuta, riepilogo famiglia/allievo) e gli invii email dei documenti (conferma o ricevuta, conferme a tutti); restano "Email inviate" e l'email di test. Per admin e segreteria "Documenti" è organizzata per tipo (conferme di iscrizione, ricevute, riepiloghi annuali) con filtri per anno scolastico e corso, ricerca, anteprima/scarica del PDF, invio email con anteprima, colonna "Ultimo invio" e, scelto un corso, l'invio delle conferme a tutti; il riepilogo annuale si può ora inviare per email (registrato in "Email inviate", serve uno script SQL su MySQL prima del deploy). Genitori e allievi senza genitore vedono conferme di iscrizione, ricevute (se ci sono pagamenti) e riepiloghi annuali di tutti i corsi, anche passati, solo in anteprima o da scaricare; l'allievo con genitore non ha la voce._

## FUNZIONALITA del 24-10-2026

### DASHBOARD

* [x] in dashboard aggiunti la prossima lezione prevista come informazione prima delle card di riepilogo, se cliccata si va alla lezione, che per l'insegnante è il registro delle presenze _(completata 2026-10-24)_
  _Chiarimento 2026-10-24: la vedono insegnanti, allievi e genitori (non admin e segreteria); una per corso (per il genitore una per figlio e corso): la prima lezione ancora da fare da oggi in poi, con "Oggi" o "Domani"; cliccando, l'insegnante apre il registro delle presenze di quella lezione, allievi e genitori il dettaglio in sola lettura del Calendario._
* [x] per gli insegnanti che sono senza tariffa, aggiungi in dashboard una card che mostra il totale delle ore che stanno donando, facendo un calcolo per tutti i suoi corsi attivi, per totale lezione, per durata lezione per tutti gli allievi _(completata 2026-10-24)_
  _Chiarimento 2026-10-24: riquadro "Ore donate" nella dashboard dell'insegnante senza tariffa oraria (anche se ha il rimborso forfettario), visibile solo a lui: in grande le ore delle lezioni già svolte dei corsi attivi, sotto le ore previste (tutte tranne le non effettuate); ogni allievo atteso conta, anche se assente, come nel bilancio, e solo le lezioni a cui l'insegnante era presente._
* [x] per il calcolo delle ore donate in dashboard insegnante modifica il calcolo e non basarti su quelle fatte mostriamo il contrario, come donazione tutte quelle calcolate, e come descrizione della card quelle gia fatte. mostra questa informazione anche in admin e segreteria come totale di tutti gli insegnanti _(completata 2026-10-24)_
  _Chiarimento 2026-10-24: l'insegnante vede in grande le ore previste (tutte tranne le lezioni non effettuate) e sotto "di cui X già svolte"; admin e segreteria vedono un riquadro "Ore donate" nella sezione "Pagamenti dei corsi attivi" della dashboard con il totale di tutti gli insegnanti senza tariffa (previste in grande, sotto le già svolte e il numero di insegnanti), senza elenco per insegnante e solo se c'è almeno un insegnante senza tariffa._

### CALENDARIO

* [x] nel calendario, se un corso ha piu gruppi con un orario di inizio specificato visualizza separatamente nel girno il gruppo con il relativo orario _(completata 2026-10-24)_
  _Chiarimento 2026-10-24: admin, segreteria e insegnanti vedono nel giorno una voce per ogni gruppo con orario (anche se è uno solo), con l'orario e il nome del gruppo; allievi e genitori solo quella del gruppo dell'allievo; se alla lezione ci sono anche allievi senza gruppo o di un gruppo senza orario, una voce in più all'orario del corso; il dettaglio della lezione mostra anche il gruppo._

### PRESENZE PER GRUPPO

* [x] quando l'insegnante consula il registro presenze della lezione deve vedere gli allievi per gruppo in modo da selezionare il gruppo, come fosse una tab e inseire le presenze o altro _(completata 2026-10-24)_
  _Chiarimento 2026-10-24: nel dialog "Gestisci Presenze" una scheda per ogni gruppo con allievi alla lezione, in ordine di orario, più "Senza gruppo" se serve e "Tutti"; si apre sul primo gruppo; le schede filtrano l'elenco degli allievi, mentre "Segna Completata" e "Non effettuata" restano per tutta la lezione; vale per insegnanti, admin e segreteria, solo nelle lezioni con più gruppi (o un gruppo e chi è senza)._

### ORARIO DEL GRUPPO

* [x] vorrei apportare una miglioria, nella prossima lezione ad esempio se è un corso propedeutica con due gruppi uno alle 10 e uno alle 11, e un genitore ha un allievo su un gruppo e uno su una altro gruppo, risulta che la lezione è alle 10 vorrei invece fare in modo che si vedesse correttamente che la prossima lezione, o la lezione a calendario, è si di propedeutica, ma del gruppo delle 10 o del gruppo delle 11, sopratutto dove non è specificato un orario specifico per l'allievo, questo aiuterebbe la visualizzazione, verifica anche altri punti dove è utile questa miglioria _(completata 2026-10-24)_
  _Chiarimento 2026-10-24: orario della lezione di un allievo = il suo se c'è, altrimenti quello del suo gruppo, altrimenti quello della lezione (dashboard, calendario e altri elenchi); il riquadro della prossima lezione mostra il nome del gruppo ("Lezione 5 · Grandi · Mario Rossi"); l'insegnante ha un riquadro per gruppo che apre il registro sulla scheda di quel gruppo; in più: orario del gruppo in "I miei allievi", orari dei gruppi del giorno in Le Mie Lezioni / Lezioni, riga "Gruppo" nel dettaglio dalla dashboard, colonna "Orario" nelle lezioni dell'allievo._

### GESTIONE ALLIEVI

* [x] nella gestione dell'allievo da admin o segreteria dove posso assegnare il genitore sarebbe utile poterlo creare al volo inserendo nome cognome email e cellulare _(completata 2026-10-24)_
  _Chiarimento 2026-10-24: nel campo "Genitore" del dialog dell'allievo si scrive un nome non presente e con Invio (o con il pulsante "+") si apre "Nuovo genitore": obbligatori nome e cognome, email e cellulare facoltativi; avviso sugli omonimi; utente creato disattivato, l'accesso si dà poi in Gestione Utenti._

### CONFERMA ISCRIZIONE

* [x] nella conferma iscrizione vorrei aggiungere l'informazione che si può pagare in unica soluzione oppure due rate entro il 30 novembre o 31 gennaio _(completata 2026-10-24)_
  _Chiarimento 2026-10-24: "Il pagamento può avvenire in un'unica soluzione entro il 30 novembre oppure in due rate: la prima entro il 30 novembre e la seconda entro il 31 gennaio", con gli anni dall'anno scolastico del corso, nel PDF e nell'email, senza importi delle rate._
* [x] Le frasi regolamento in sempre nella conferma nella sezione "Lezioni, assenze e recuperi" rendili piu "belle" seppure devono comunicare le disposizioni necessarie _(completata 2026-10-24)_
  _Chiarimento 2026-10-24: tono colloquiale con titoli "Se l'insegnante non può fare lezione", "Se l'allievo non può venire", "Se decidete di ritirarvi", stesse disposizioni, nel PDF e nell'email._
* [x] Ottimizza la conferma in PDF per stare su una pagina A4 _(completata 2026-10-24)_
  _Chiarimento 2026-10-24: impaginazione compatta (margini e spazi ridotti, Allievo e Genitore affiancati, tolta "Quota dovuta" dalla tabella Corso perché è già in Importo), senza togliere altre informazioni, testo almeno 9,5 pt._
* [x] nella conferma iscrizione rimuovi questa frase "L'importo dovuto è la quota indicata sopra, già scontata: il prezzo di listino è solo un riferimento." _(completata 2026-10-24)_
  _Chiarimento 2026-10-24: tolta ovunque: conferma e ricevuta, PDF ed email, sia con lo sconto sia con la maggiorazione; restano listino barrato, riga della variazione e QUOTA DOVUTA in evidenza._
* [x] esplicita in questo modo la condizione, in confema di iscrizione, per il caso "se l'allievo non può venire": _(completata 2026-10-24)_
  "Assenze dell’allievo (solo lezioni individuali)
  Le lezioni individuali sono organizzate su misura, riservando per ogni allievo il tempo dell’insegnante e gli spazi della scuola. Per questo, se l’allievo non può partecipare, è importante avvisare la segreteria il prima possibile e sempre tramite la community WhatsApp: più l’avviso è tempestivo, più è facile riorganizzare il calendario e trovare una data alternativa.
  Con un preavviso di almeno una settimana, il recupero della lezione è garantito e verrà concordato con l’insegnante.
  Con un preavviso inferiore, faremo il possibile per organizzare un recupero, ma solo se l’insegnante e gli spazi saranno disponibili. In caso di avviso a ridosso della lezione, il recupero sarà difficilmente realizzabile.
  Se il recupero non può essere organizzato, la lezione verrà comunque conteggiata e dovrà essere pagata."
  _Chiarimento 2026-10-24: titolo "Assenze dell'allievo (solo lezioni individuali)" al posto di "Se l'allievo non può venire"; testo dell'utente invariato, primo paragrafo intero e i tre casi (almeno una settimana, preavviso inferiore, recupero impossibile) in un sotto-elenco; nel PDF e nell'email; se la conferma non sta più su una pagina A4 si compatta ancora (fino a 9 pt)._
* [x] rimuovi "a suo insindacabile giudizio" che è troppo _(completata 2026-10-24)_
  _Chiarimento 2026-10-24: nella regola "Se decidete di ritirarvi" della conferma (PDF ed email) la frase diventa "Situazioni particolari saranno valutate caso per caso dalla segreteria dei corsi."; richiesta univoca, nessuna domanda._
* [x] per le conferme di iscrizioni rendi obbligatoria solo la data di nascita dell'allievo, mentre per le ricevute di pagamento serve anche il codice fiscale _(completata 2026-10-24)_
  _Chiarimento 2026-10-24: conferma (PDF, email, invio a tutti) con la sola data di nascita, ricevuta con data di nascita e codice fiscale; nella conferma senza codice fiscale la riga non compare; "Data di nascita" stampata nel riquadro Allievo di conferma e ricevuta; badge "Dati mancanti" in Gestione Allievi se manca uno dei due, con il tooltip che dice per quali documenti servono; in Documenti l'avviso tiene conto del tipo._
* [x] nella conferma, rimuovere la riga che riporta gli insegnanti _(completata 2026-10-24)_
  _Chiarimento 2026-10-24: tolti dalla conferma sia la riga "Insegnante/Insegnanti" del PDF sia il nome nella frase dell'email; la ricevuta resta com'è._

### COLLEGAMENTI ALLIEVO GENITORE

* [x] sarebbe utile in consultazione dell'allievo o del genitore un link per poter saltare al genitore o allievo se sono collegati _(completata 2026-10-24)_
  _Chiarimento 2026-10-24: nei dialog di modifica (Gestione Allievi: sotto il campo Genitore; Genitori: sotto il campo Figli, uno per figlio) un link "Apri la scheda di …" che porta alla pagina dell'altra persona con il suo dialog già aperto (indirizzo `?id=…`, il tasto Indietro torna alla pagina di prima); con modifiche non salvate chiede conferma prima di lasciarle._

### CAMBIO DATA LEZIONE

* [x] solo admin e segreteria vedono il cambio data, e possono cambiare data, su una lezione programmata _(completata 2026-10-24)_
  _Chiarimento 2026-10-24: richiesta univoca, nessuna domanda: il pulsante "Cambia data" di Gestisci Presenze compare solo ad admin e segreteria (anche in Le Mie Lezioni l'insegnante non lo vede) e il servizio rifiuta lo spostamento agli altri; resta solo per le lezioni ancora da fare, come oggi._

### I MIEI FIGLI

* [x] con profilo genitore, nei miei figli, evidenzia se mancano dati, attualmente non sta vedendo il badge che vede segreteria in caso di dati mancanti su un allievo _(completata 2026-10-24)_
  _Chiarimento 2026-10-24: in "I miei figli" il badge "Dati mancanti" accanto al nome (su mobile nella card) con il tooltip che dice cosa manca, a cosa serve e di completarlo con Modifica; nel dialog "Dati di …" un avviso in alto con i dati mancanti (i campi restano facoltativi); niente in dashboard._

### ETA DEGLI ALLIEVI

* [x] sull'elenco allievi la data di nascita è da mostrare nel formato gg/mm/aaaa (italiano) e calcola l'eta come anni compiuti alla data di visualizzazione _(completata 2026-10-24)_
  _Chiarimento 2026-10-24: in Gestione Allievi e in I miei figli "Data Nascita" 05/03/2012 e una colonna "Età" a parte (anni compiuti a oggi, ordinabile; campi della card su mobile)._
* [x] inoltre usa le date di nascita per mettere in dashboard admin e segreteria l'eta media degli allievi come card, il piu giovane e il pià anziano _(completata 2026-10-24)_
  _Chiarimento 2026-10-24: tre card ("Età media", "Più giovane", "Più anziano") con solo le età in anni (la media arrotondata), calcolate sugli allievi iscritti ad almeno un corso attivo con la data di nascita; nessuna card se nessuno ha la data._

### SETTIMANA TIPO

* [x] aggiungi una visualizzazione nel calendario in cui si visualizza una settimana "tipo" con tutti i corsi, non è un vero e proprio calendario ma una rappresentazione della settimana dei corsi attivi _(completata 2026-10-24)_
  _Chiarimento 2026-10-24: ogni ruolo vede i suoi corsi attivi come nel calendario del mese (admin e segreteria tutti, con il filtro per corso; insegnante i suoi; allievo i propri; genitore quelli dei figli); selettore "Mese | Settimana tipo" nella barra del Calendario; per ogni giorno lun–dom le voci ordinate per orario con orario inizio–fine, corso, gruppo (una voce per gruppo di quel giorno al suo orario), insegnanti e "ogni 2 sett." per i corsi quindicinali; voci in sola lettura, non cliccabili._

## FUNZIONALITA del 27-10-2026

### INSEGNANTI

* [x] aggiungi per favore fino a 3 insegnanti opzionali per corso _(completata 2026-10-27; in produzione eseguire prima docs/migrazioni/2026-10-27-insegnanti-facoltativi.sql)_
  _Chiarimento 2026-10-27: titolare più fino a 3 insegnanti facoltativi (massimo 4), con gli stessi diritti del titolare (il secondo insegnante di oggi diventa il primo facoltativo); nel dialog del corso un campo a scelta multipla "Altri insegnanti"; in Gestisci Presenze con due insegnanti resta "Entrambi / Solo X / Solo Y", con più di due una casella per insegnante; dati in una tabella dedicata, con script SQL da eseguire in produzione prima del deploy._

### USERNAME

* [x] gli utenti non possono cambiare username, puoi fare almeno una procedura che li allinea ai nomi per sistemare eventuali default che non sono piu attuali dopo il cambio di nome e cognome? _(completata 2026-10-27)_
  _Chiarimento 2026-10-27: solo gli username generati "nome.cognome" (anche con numero) non più attuali, non quelli scelti a mano; solo l'admin in Gestione Utenti ("Allinea username" con anteprima vecchio → nuovo e caselle, più un pulsante nel dialog dell'utente); nessuna email; vale anche per il proprio utente, che se cambia viene disconnesso; le sessioni aperte degli utenti allineati si chiudono._

### LEZIONI

* [x] nel caso di servizi o alcuni corsi non ha senso indicare il numero di lezioni, ma è piu utile indicare una data di fine, quindi rendi opzionale numero lezioni o data di fine. Le lezioni vengono generate per numero o fino alla data di fine. _(completata 2026-10-27; in produzione eseguire prima docs/migrazioni/2026-10-27-numero-lezioni-facoltativo.sql)_
  _Chiarimento 2026-10-27: obbligatorio almeno uno tra numero di lezioni e data di fine; con entrambi le lezioni si fermano al primo limite raggiunto._
* [x] Fai una funzione di aggiornamento delle lezioni mancanti per quelle programmate se nel frattempo modifica data fine o numero lezioni e sopratutto se per caso è entrata una festività che va quindi a modificare la programmazione iniziale _(completata 2026-10-27)_
  _Chiarimento 2026-10-27: "Genera Lezioni" diventa "Aggiorna lezioni" incrementale con anteprima: le lezioni da fare ancora valide restano (note, luogo, presenze), si tolgono quelle che cadono in una festività o oltre la fine (la programmazione slitta in avanti con il numero di lezioni), si aggiungono le mancanti. Aggiornamento a mano per corso, con un avviso dopo il salvataggio di un corso con fine cambiata e dopo il salvataggio di una festività (corsi attivi interessati)._

### ACCESSO

* [x] potrebbe essere interessante usare quell'invito anche per resettare l'utente da admin, se inviamo un invito in pratica disabilita e si parte con la procedura di attivazione su invito e cambio password _(completata 2026-10-27)_
  _Chiarimento 2026-10-27: solo l'admin in Gestione Utenti (non sul proprio utente); lo stesso pulsante diventa "Reimposta accesso" per chi è già entrato; l'account si blocca subito (disattivato, password vecchia non valida, sessioni e "Ricordami" chiusi) e il link di 7 giorni fa scegliere la password, riattiva ed entra; prima dell'invio, per inviti e reimpostazioni, un dialog con destinatario, anteprima del messaggio e Invia; "Invita selezionati" chiede conferma._

* [x] nella email di invito\reset esplicita fin da subito che può entrare con username o email indistintamente _(completata 2026-10-27)_
  _Chiarimento 2026-10-27: all'inizio dell'email "puoi usare indistintamente il nome utente oppure la tua email"; se l'email è di più account si indica il nome utente._

### PUBBLICAZIONE CORSI

* [x] vorrei introdurre un principio di corso pubblicato o non pubblicato per renderlo visibile o no a genitori e allievi fintanto che segreteria e insegnante ci stanno lavorando. non usare attivo e non attivo in quanto con non attivo faccio archivio di tutti gli storici ma pubblico o non pubblico direbbe che è uno in partenza quest'anno scolastico ma non ancora visibile a tutti. _(completata 2026-10-27)_
  _Chiarimento 2026-10-27: un corso non pubblicato è nascosto del tutto a genitori e allievi (corsi, calendario, dashboard, pagamenti, documenti) e non si inviano loro email di quel corso; lo vedono e ci lavorano admin, segreteria e insegnanti del corso, con il badge "Non pubblicato"; pubblicano admin e segreteria; i corsi esistenti restano pubblicati, i nuovi nascono non pubblicati._
* [x] inoltre sarebbe utile una funzione duplica corso per creare una copia per anni successivi che permette di avere tutto pronto per la creazione e lasciare admin segreteria alle modifiche di dettaglio _(completata 2026-10-27)_
  _Chiarimento 2026-10-27: "Duplica" in Gestione Corsi (admin e segreteria) copia le impostazioni (tipo, nome, descrizione, insegnanti, giorni, cadenza, orario, durata, numero/fine, costi, luoghi, gruppi) con anno scolastico successivo e date spostate di un anno sullo stesso giorno della settimana; nasce non pubblicato e attivo, senza partecipanti, lezioni né pagamenti; poi si apre il dialog per le modifiche._

### DETRAZIONE

* [x] in documentazione/ ti ho inserito dei pdf con vademecum e disposizioni in merito alla detrazione. rendi la dichairazione si spesa che abbiamo aggiunto su tutto l'anno scolastico, conforme alle direttive specificate in PDF. _(completata 2026-10-27; in produzione impostare ASSOCIAZIONE_LUOGO e ASSOCIAZIONE_CODICE_FISCALE)_
  _Chiarimento 2026-10-27: periodo = anno solare (periodo d'imposta, come chiede il vademecum); nel totale solo i pagamenti con bonifico e solo i corsi (non i servizi); si emette per tutti ma fuori dai 5-18 anni il testo si adatta e lo staff vede un badge; intestata al genitore registrato (o all'allievo adulto), senza ripartizione; bloccata finché mancano i dati del fac-simile; luogo da una nuova impostazione app.associazione.luogo._

### VERSIONE

* [x] mi piacerebbe aggiungere in basso, nel menu slider, sopra il logo o sotto, la data di release del software, presa se possibile dalla data del jar _(completata 2026-10-27)_
  _Chiarimento 2026-10-27: data della build scritta nel JAR (build-info di Spring Boot, non cambia con le copie del file); sotto il logo "Versione 1.1.0 · 27/10/2026"; visibile solo ad admin e segreteria._

### ANNI SCOLASTICI

* [x] nella finestra attestazione e filtri sarebbe opportuno verificare se ci sono anni scolastici "precedenti". anche se non attivi ma ci sono dei dati, è importante che nel filtro rimanga come opzione, quindi se disabilitato non posso usare l'anno scolastico per nuovi inserimenti ma per ricercare nello storico direi che è oppotuno poterlo usare. _(completata 2026-10-27)_
  _Chiarimento 2026-10-27: in tutti i filtri per anno scolastico (Documenti, Rimborsi e I miei rimborsi, Gestione Pagamenti, Gestione Corsi, Riepilogo Iscritti) compaiono gli anni dell'elenco Anni scolastici, attivi o no, più quelli presenti nei dati, dal più recente, con "(archivio)" per i non attivi; solo il dialog del corso propone i soli anni attivi per i nuovi inserimenti. Le attestazioni restano per anno solare con tutti gli anni passati con pagamenti._

### CORSI NON ATTIVI

* [x] rendi modificabile un corso anche se non attivo da admin _(completata 2026-10-27)_
  _Chiarimento 2026-10-27: la scheda del corso era già modificabile; per l'admin un corso non attivo si comporta come uno attivo (partecipanti, orari, gruppi, Aggiorna lezioni, lezioni e presenze); segreteria e insegnanti restano bloccati. In Lezioni il filtro corso dell'admin include i corsi non attivi ("(non attivo)") per gestirne lezioni e presenze; Calendario e dashboard restano sui corsi attivi._

### GENITORI E CORSI NON ATTIVI

* [ ] come genitore vorrei poter vedere i pagamenti passati dei corsi non attivi
* [ ] inoltre per i corsi non attivi non riesco, come genitore a vedere i documenti, potrebbe essere utile discriminare tra attivi e non attivi ma i documenti potrebbero essere necessari. Esclusi i NON pubblici, perchè i NON pubblici sono appunto in lavorazione.

### RICEVUTA

* [x] nella ricevuta di pagamento rimuovi l'informazione "Insegnanti" _(completata 2026-10-27)_
  _Chiarimento 2026-10-27: tolta la riga "Insegnante" dalla ricevuta in PDF (l'email della ricevuta non li nomina già), come nella conferma; il riepilogo della famiglia non cambia._

### RIEPILOGO FAMIGLIA

* [x] nel riepilogo per famiglia, sotto il nome del corso anziche indicare gli insegnanti indica l'anno scolastico _(completata 2026-10-27)_
  _Chiarimento 2026-10-27: sotto il nome del corso "Anno scolastico 2024/2025" (niente per i corsi senza anno), seguito come prima dalla nota sulla quota personalizzata; vale anche per il riepilogo dell'allievo adulto, che usa lo stesso modello._

### CRONOLOGIA DOCUMENTI

* [x] tutte le volte che un genitore o un allievo produce un documento sia in anteprima che in pdf scaricabile è possibile registrare l'operazione e darne visibiltià ad admin e segreteria come una "cronologia" o altra forma utile? _(completata 2026-10-27)_
  _Chiarimento 2026-10-27: si registra ogni anteprima e ogni scarico dei PDF fatti da genitori e allievi adulti in Documenti (conferme, ricevute, riepiloghi, attestazioni), solo metadati, conservati senza scadenza. Admin e segreteria li vedono nella vista "Email inviate", rinominata "Cronologia documenti", in una seconda scheda "Documenti aperti" con gli stessi filtri; l'admin può eliminare le righe._

### SCARICO

* [x] nella sezione documenti, lascia solo per admin e segreteria la possibiita di scaricare PDF, mentre lascia per allievi, genitori, insegnanti la possibilita di anteprima o invio via email, questo permette un invio piu formale del pdf che non sia un semplice download. _(completata 2026-10-27)_
  _Chiarimento 2026-10-27: genitori, allievi adulti e insegnanti hanno nel menu del documento "Anteprima in una nuova scheda" e "Invia alla mia email" (solo all'email del proprio profilo, non modificabile; senza email l'invio è bloccato con un avviso); "Scarica PDF" resta solo ad admin e segreteria. Il visualizzatore PDF del browser permette comunque di salvare l'anteprima: accettato. Ogni invio va in "Email inviate" (inviato da = l'utente) e in "Documenti aperti" come "Inviato per email"; anche anteprime e invii degli insegnanti (lettere di incarico) entrano nella cronologia._

## FUNZIONALITA del 28-10-2026

### INTESTATARIO DOCUMENTI

* [x] vorrei evolvere i dati necessari per la prepdisposizione dei documenti da quelli dell'utente. in particolare, l'utente è corretto che abbia nome, cognome email di riferimento, poi per l'intestazione del documento di rendiconto spese ad esempio vorrei che l'utente potesse inserire un nome e cognome e codice fiscale che non sono necessariamente i suoi per produrre il documento. ad esempio io sono registrato ma necessito del documento di attestazione spese nell'anno solare intestato a mia moglie (per le detrazioni). Nel profilo utente vorrei gestire queste informazioni in modo chiaro, se non è disponibile un nome e cognome diversi uso quelli dell'utente, il codice fiscale invece serve a quello scopo quindi deve essere esplicito che serve a quello. _(completata 2026-10-28)_
  _Chiarimento 2026-10-28: il codice fiscale del genitore esce da "Dati anagrafici" e va in una sezione "Intestazione dei documenti fiscali", insieme a nome e cognome dell'intestatario, facoltativi (se vuoti si usano quelli dell'utente); l'utente esiste anche senza codice fiscale. Indirizzo: quello del genitore. Vale solo per l'attestazione delle spese. La impostano il genitore e l'allievo adulto dal Profilo, admin e segreteria nella scheda del genitore o dell'allievo._
* [x] riorganizza i dati coerentemente anche nella scheda dell'allievo tra dati base e dati per intestazione dei documenti, utili in tutti i casi di allievi adulti _(completata 2026-10-28)_
  _Chiarimento 2026-10-28: scheda dell'allievo uguale per tutti (Gestione Allievi, I Miei Figli, Profilo): "Allievo" con nome, cognome, data e luogo di nascita; poi genitore e contatti; poi "Dati per i documenti" con il codice fiscale dell'allievo e, solo per l'adulto, i dati dell'intestatario chiusi in un riquadro "Intesta l'attestazione a un'altra persona" da aprire quando serve (aperto se già compilato)._

## FUNZIONALITA del 31-10-2026

### STAMPA RIEPILOGO CORSI

* [x] nella dashboard di admin e segreteria c'e' un'ottimo riepilogo dei corsi attivi con gli iscritti, puoi preparare una stampa che ricalca la stessa struttura e chiarezza? con stampa intendo sempre la stessa possibilità di vedere anteprima, scaricare pdf, o inviare email. disponibile solo ad admin e segreteria _(completata 2026-10-31)_
  _Chiarimento 2026-10-31: la stampa riporta le tre sezioni della dashboard (riepilogo generale, pagamenti dei corsi attivi con costo insegnanti, margine e ore donate, gruppi) e per ogni corso attivo l'elenco degli iscritti per gruppo con orario e stato del pagamento. Si apre da Documenti con il nuovo tipo "Riepilogo corsi" (anteprima, scarica PDF); l'email va solo all'indirizzo del proprio profilo ed è registrata in Cronologia documenti._
* [x] nella stampa appena creata, togli la parte iniziale delle card _(completata 2026-10-31)_
  _Chiarimento 2026-10-31: si toglie solo la prima sezione "Riepilogo generale" con i suoi riquadri; restano riquadri e tabelle di Pagamenti e Gruppi e gli iscritti._

### DOCUMENTI

* [x] nella sezione documenti puoi cambiare il tipo di selezione grafica del documento che un uternte vuole produrre, che selettore possiamo usare? _(completata 2026-10-31)_
  _Chiarimento 2026-10-31: al posto dei pulsanti affiancati (6 opzioni, etichette accorciate su smartphone) le schede di Vaadin (Tabs) con il nome intero, che su smartphone scorrono di lato; solo il selettore del tipo di Documenti per admin e segreteria._

### FILTRI

* [x] sistema in tab o dropdown anche i filtri di Lezioni, Gestione Pagamenti, Riepilogo Iscritti, Cronologia Documenti, Gestione Corsi, Calendario _(completata 2026-10-31)_
  _Chiarimento 2026-10-31: il filtro principale di ogni vista diventa a schede (Lezioni: stato; Gestione Corsi e Riepilogo Iscritti: stato dei corsi; Gestione Pagamenti e Pagamenti del genitore: stato del pagamento; Calendario: Mese/Settimana tipo), i filtri secondari a tendina (Gestione Corsi: tipo; Gestione Pagamenti: stato del corso; Cronologia documenti: tipo di documento, sotto le schede esistenti). Le scelte a pulsanti dentro i dialog (metodo di pagamento, cadenza, tipo di corso, festività, giorno del gruppo, insegnanti presenti) restano come sono._

### RIORGANIZZAZIONE

* [x] alla luce di tutte le funzionalità, sezioni e ruoli che abbiamo costruito pupo fare un branch dedicato una riorganizzazione generale strutturata e chiara per gli utilizzatori, per ruolo, della web application? _(completata 2026-10-31)_
  _Chiarimento 2026-10-31: branch `riorganizzazione-per-ruolo`. Menu di admin e segreteria in gruppi con titolo (Corsi e lezioni, Persone, Economia, Documenti, Impostazioni richiudibile e chiuso); nomi brevi e coerenti (senza "Gestione", maiuscola solo all'inizio, indirizzi invariati); chi ha più ruoli vede un gruppo per ruolo, chi ha un solo ruolo non da staff una lista semplice. In più: "Il mio profilo" anche per admin e segreteria (nome, cognome, email, telefono e password; username e ruoli in sola lettura); Anni scolastici, Luoghi e Festività in una pagina "Impostazioni" a schede, con i vecchi indirizzi che vi portano; una pagina "Guida" per ruolo, compatta (a cosa serve ogni voce e le operazioni principali, con collegamento); Home con le sezioni nell'ordine e coi nomi dei gruppi del menu e card cliccabili verso le pagine collegate._

### PUBBLICAZIONE DOCUMENTI

* [x] Serve che per ogni tipo di stampa definiamo se é pubblica o no. Tranne per admin e segreteria che le vedono sempre. Allievi adulto e genitori devono poter usare solo quando sono pubblicate. Ad esempio la stampa del riepilogo spese. Per detrazione deve essere disponibile l'anno successivo per o pagamenti dell'anno precedente. Mentre conferma iscrizione ad esempio già nell'anno in corso quando il corso è pubblicato _(completata 2026-10-31)_
  _Chiarimento 2026-10-31: in Impostazioni una scheda "Documenti" con, per ogni tipo per le famiglie (conferme, ricevute, riepiloghi annuali, attestazioni), l'interruttore "Visibile alle famiglie" e la regola automatica: conferma e riepilogo annuale quando il corso è pubblicato, ricevuta con almeno un pagamento, attestazione solo per gli anni pubblicati a mano dallo staff (nella stessa scheda), mai prima del 1° gennaio dell'anno dopo. Al primo avvio interruttori accesi e attestazioni pubblicate per gli anni già finiti, non per quello in corso. Un documento non pubblico non compare alle famiglie e anteprima e invio alla propria email sono bloccati; admin e segreteria lo vedono e lo inviano sempre, con un avviso nel dialog di invio. Le lettere di incarico degli insegnanti non cambiano._

### OPZIONI AGGIUNTIVE

* [x] su alcuni corsi ho necessità di aggiungere un una tantum extra. ad esempio corso propedeutica 130 euro in prescrizone o 150 prezzo pieno, ma su alcuni devo attivare "opzione kit +30€" quindi mi servierbbe un campo per inserire un importo aggiuntivo e motivazione nel corso, e poi su ogni iscritto attivare si no l'opzione aggiuntiva. da esplicitare anche in stampa conferma. fare già una soluzione con piu opzioni aggiungibili nel corso non solo un campo unico. _(completata 2026-10-31)_
  _Chiarimento 2026-10-31: nel dialog del corso una sezione "Opzioni aggiuntive" con più righe (descrizione e importo); admin e segreteria le creano e modificano, eliminare solo l'admin e solo se nessun iscritto l'ha attiva. Ogni iscritto le attiva in Partecipanti (una casella per opzione). La quota dovuta è la quota del corso (piena, pre-iscrizione o personalizzata) più le opzioni attive; cambiando l'importo nel corso cambia per tutti. Conferma e ricevuta (email e PDF) mostrano una riga per opzione attiva; genitori e allievi adulti vedono le opzioni attive nei prezzi del corso. "Duplica" copia le opzioni. Nei dati demo Propedeutica ha "Kit strumentario" +30 € per Sara Ferri e Tommaso Russo._

### PAGINE DEL CORSO

* [x] nella gestione dei corsi, è possibile rendere la modifica del corso e la gestione degli iscritti una pagine dedicata e non un popup? _(completata 2026-10-31)_
  _Chiarimento 2026-10-31: una sola pagina del corso con le schede "Dati del corso" e "Iscritti" (Modifica apre la prima, Partecipanti la seconda); anche Nuovo Corso e Duplica la usano. Dopo Salva si resta sulla pagina; uscendo con modifiche non salvate si chiede conferma. In testa "Torna ai corsi", "Aggiorna lezioni", "Duplica" ed "Elimina" (solo admin, con conferma)._
* [x] inoltre dalla stessa nuova pagina di gestione degli iscritti avere ilpulsante per inviare le conferme a tutti gli iscritti, come c'e' nella pagina dei documenti "Invia conferme di iscrizioni a tutti" _(completata 2026-10-31)_
  _Chiarimento 2026-10-31: stesso dialog di Documenti (che lo mantiene): chi riceve e chi è saltato, anteprima, invio; disattivato con il motivo per un corso non pubblicato o senza iscritti._
* [x] nell'elenco iscritti del corso, nella pagina di dettaglio del corso, indica per ogni allievo la quota personalizzata assegnata, ed eventuale nota, o se prende il prezzo di base _(completata 2026-10-31)_
  _Chiarimento 2026-10-31: nella scheda Iscritti una colonna "Quota" (campo della card su smartphone) con la quota dovuta, opzioni attive comprese; sotto "Prezzo di listino" oppure "Personalizzata" con la nota e un badge con la differenza dal listino, e con opzioni attive il dettaglio corso + opzioni. Si modifica come oggi dal pulsante "Quota e pagamenti"._
* [x] nel dialog Quota e pagamenti inserisci un toogle per applicare quota piena o pre-iscrizione, oppure in alternativa resta il campo per applicare una quota personalizzata e il motivo. _(completata 2026-10-31)_
  _Chiarimento 2026-10-31: in "Quota e pagamenti" una scelta a pulsanti Quota piena / Pre-iscrizione / Personalizzata (con importo e motivo solo per la personalizzata); Pre-iscrizione è disattivata con il motivo se il corso non ha il prezzo di pre-iscrizione. La scelta è salvata sull'iscrizione: con Pre-iscrizione la quota segue il prezzo del corso. All'avvio le quote personalizzate uguali al prezzo di pre-iscrizione, senza motivo o con motivo "pre-iscrizione", diventano Pre-iscrizione._
* [x] verifica che nella stampa e conferma iscrizione non sia riportato nessuna informazione aggiuntiva se quota piena, o indicato quota pre-iscrizione come nota sulla quota, oppure la motivazione indicata se è una quota personalizzata _(completata 2026-10-31)_
  _Chiarimento 2026-10-31: conferma e ricevuta (email e PDF): quota piena nessuna riga in più; pre-iscrizione il listino barrato e "Sconto applicato (pre-iscrizione)"; personalizzata la stessa riga con il motivo scritto. Lo stesso nel riepilogo annuale, nel dettaglio pagamenti delle famiglie e nella colonna Quota degli Iscritti._

## FUNZIONALITA del 01-11-2026

### CONFERMA ISCRIZIONE

* [x] puoi aggiungere al footer della conferma ordine la parte rilevante dell'invito ad accedere con il per accedere in modo "rapido" ovvero imposta password ed entra che abbiamo fatto per l'invito agli utenti? _(completata 2026-11-01)_
  _Chiarimento 2026-11-01: solo l'email di conferma di iscrizione (anche l'invio a tutti); il destinatario che non è mai entrato trova nel piede con cosa entrare (nome utente o email) e il link «Imposta la password ed entra», valido 30 giorni, che annulla i link precedenti e aggiorna la data dell'invito in Utenti; chi è già entrato riceve il piede con il solo link all'Area Corsi._

### QUOTE

* [x] vorrei impostare per ogni allievo se aveva diritto al prezzo pre-iscrizione anche se ho aggiunto un prezzo personalizzato. questo ci permette di capire chi ha effettivamente fatto la preiscrizion ed avrebbe diritto, al di la che poi impostiamo un prezzo personalizzato _(completata 2026-11-01)_
  _Chiarimento 2026-11-01: in "Quota e pagamenti", solo con la quota Personalizzata, la casella "Aveva diritto alla pre-iscrizione" (già spuntata passando da Pre-iscrizione, disattivata nei corsi senza prezzo di pre-iscrizione); con Pre-iscrizione il diritto è implicito, con Quota piena no. Lo staff vede un badge "Pre-iscritto" nella colonna Quota degli Iscritti del corso e in Pagamenti (con il filtro "Solo pre-iscritti"), e il numero dei pre-iscritti per corso nel riepilogo Iscritti. Conferma e ricevuta (email e PDF) aggiungono sotto lo sconto la riga "Pre-iscrizione effettuata entro i termini". Le iscrizioni esistenti partono senza diritto; nei dati demo un caso con quota personalizzata e diritto._

## FUNZIONALITA del 02-11-2026

### PREZZI PER STRUMENTO

* [x] per alcuni corsi ho bisogno di impostare un prezzo di base e di pre-iscrizione diverso per alcuni alunni per il tipo di strumento scelto. quindi valuterei se usare le opzioni anche per applicare un decremento, che quindi deve essere specificato sia per prezzo pieno che prezzo pre-iscrizione differentemente, oppure un'altra soluzione migliore che mi proponi _(completata 2026-11-02)_
  _Chiarimento 2026-11-02: si estendono le opzioni del corso: ognuna ha l'importo per la quota piena e, facoltativo, quello per la pre-iscrizione (vuoto = uguale), anche negativi; con la quota personalizzata vale quello di pre-iscrizione se è spuntato il diritto alla pre-iscrizione. Nel corso due sezioni: "Opzioni aggiuntive" (anche più d'una per iscritto) e "Varianti di prezzo" (es. lo strumento, al massimo una per iscritto), scelta sia nella scheda Iscritti sia in "Quota e pagamenti". Conferma, ricevuta e prezzi delle famiglie mostrano "Variante di prezzo: …" solo se presente. Rifiutata ogni modifica che porterebbe una quota dovuta sotto zero. Le opzioni esistenti non cambiano._
* [x] correggi che la nuova possibilita di inserire un listino non deve applicarsi se c'e' un prezzo personalizzato. _(completata 2026-11-02)_
  _Chiarimento 2026-11-02: con la quota personalizzata non si applica solo la variante di prezzo; le opzioni aggiuntive (es. il kit) si sommano come prima. La variante resta salvata e torna a valere con la quota piena o la pre-iscrizione; con la personalizzata la sua scelta è disattivata (con la spiegazione) e conferma, ricevuta e prezzi delle famiglie non la mostrano._
* [x] nel caso in cui abbia un prezzo personalizzato lascia comunque la scelta della variante di prezzo che rappresenterebbe il suo listino, anche se poi si applica la quota personalizzata, nella stampa si può riportare tutte le informazioni che da prezzo pieno avrebbe la variante di prezzo, avrebbe o meno diritto alla preiscrizione, poi alla fine si applica prezzo personalizzato (senza togliere o aggiungere la variante di prezzo dal prezzo personalizzato che è il prezzo a lui assegnato) _(completata 2026-11-02)_
  _Chiarimento 2026-11-02: con la quota personalizzata la variante si sceglie ancora (Iscritti e Quota e pagamenti) ed è il listino dell'iscritto, senza sommarsi. In conferma e ricevuta: «Prezzo di listino (Chitarra)» barrato = listino del corso con la variante e, se aveva diritto alla pre-iscrizione, «Prezzo con pre-iscrizione (Chitarra)» barrato e «Pre-iscrizione effettuata entro i termini»; poi «Quota personalizzata (motivo)», le opzioni aggiuntive e QUOTA DOVUTA, senza riga di sconto. Nella colonna Quota di Iscritti e nei prezzi delle famiglie la differenza si calcola sul listino della variante. Con quota piena o pre-iscrizione la stampa non cambia._

## FUNZIONALITA del 04-11-2026

### PAGAMENTI

* [x] nella pagina pagamenti puoi aggiungere la ricerca testuale ai filtri già esistenti in modo che posso cercare tra i nomi _(completata 2026-11-04)_
  _Chiarimento 2026-11-04: solo in Pagamenti dello staff (admin e segreteria; non nelle pagine Pagamenti di genitori e allievi adulti). Campo "Cerca" come primo filtro della riga, con "N di M"; cerca in allievo, genitore, corso, anno scolastico e gruppo e si combina con le schede e i filtri esistenti, che restano._
* [x] direi anche di mettere di default il focus su quel campo di ricerca per iniziare a digitare _(completata 2026-11-04)_
  _Chiarimento 2026-11-04: all'apertura di Pagamenti il cursore è nel campo Cerca solo da computer (da 640px); su smartphone no, per non aprire subito la tastiera._

## FUNZIONALITA del 06-11-2026

### LEZIONI

* [x] per admin e segreteria aggiungi opzione in lezione per selezione multipla e marcare la lezione come effettuata o non effetuata _(completata 2026-11-06)_
  _Chiarimento 2026-11-06: solo nella pagina Lezioni di admin e segreteria (non in "Le mie lezioni" degli insegnanti), solo nella scheda "Da fare": si selezionano più lezioni e si usano "Segna effettuate" (anche lezioni future) o "Segna non effettuate" (un motivo facoltativo comune; le lezioni aggiunte a mano sono saltate), con una conferma. Nessun ripristino multiplo._
* [x] permetti ad admin, segreteria, e insegnante di aggiungere uno o più allievi che fanno una lezione di prova su una lezione (non possono modificare gli iscritti, ma eventualmente aggiungerne per quelli che fanno una prova) _(completata 2026-11-06)_
  _Chiarimento 2026-11-06: per chi fa la prova si scrivono solo nome e cognome (nessuna scheda allievo); in Gestisci presenze una sezione "Lezione di prova" per aggiungerli e toglierli (admin, segreteria e insegnante del corso; lezioni da fare e completate, non quelle non effettuate) e un badge "N in prova" nell'elenco delle lezioni. Contano nel costo insegnanti come un allievo presente; le famiglie non vedono nulla._
* [x] nelle ore donate indica il totale ore senza specificare i minuti che è un dettaglio non importante _(completata 2026-11-06)_
  _Chiarimento 2026-11-06: ore arrotondate all'ora più vicina ("13 ore", "1 ora"; sotto la mezz'ora "meno di 1 ora") nelle card Ore donate della Home (insegnante e staff) e nel PDF Riepilogo corsi, sia il totale sia "di cui … già svolte"; le ore delle lezioni del mese (rimborsi) restano con i minuti._

## FUNZIONALITA del 07-11-2026

### MOBILE

* [x] nella versione mobile, che è quella piu usata, l'aggiunta di tante funzionalità ha reso la UI un po' articolata. in particolare ho visto oggi con un insegnante che ha un corso con due gruppi di 7 e 10 allievi che usare la ui da smartphone non risulta "compatto" e "semplice". Proviamo a fare delle opzioni alternative per supportare questo caso d'uso. facciamo il prototipo direttamente nell'app _(completata 2026-11-07)_
  _Chiarimento 2026-11-07: prototipo in Gestisci presenze, solo da smartphone (da computer nulla cambia), con un selettore "Vista" visibile a tutti i ruoli e ricordato sul dispositivo; di default la vista attuale. Due varianti: "Compatta" (una riga per allievo con nome e tre pulsanti-icona per lo stato, nota da un'icona che apre un piccolo dialog) e "Tocco sul nome" (tocco sulla riga = Presente → Giustificata → Ingiustificata, riepilogo "N presenti · N assenti" in alto, icona a destra per la nota). Nelle due varianti "Segna completata" grande in fondo e un menu "Altro" con insegnanti presenti, lezione di prova, luogo e note (ognuno in un dialog) e le azioni Non effettuata / Cambia data / Elimina; le schede dei gruppi restano. Sempre su smartphone (anche Lezioni di admin e segreteria): card della lista lezioni più corte, tocco sulla card = apre le presenze, senza pulsante a parte._
* [x] metti anche per admin e segreteria come vedono gli insegnanti questa nuova grafica per non fare differenze tra utenti _(completata 2026-11-07)_
  _Chiarimento 2026-11-07: da smartphone admin e segreteria vedono già card corte, selettore Vista e viste nuove; l'unica differenza è la selezione multipla della scheda "Da fare" in Lezioni. Su smartphone non c'è più: card come quelle degli insegnanti (il tocco apre il registro), senza caselle né "Segna effettuate / non effettuate", che restano da computer. Lo staff tiene nella card la riga "Insegnanti" e il filtro per corso._
* [x] ti propongo che la selezione "vista" la fai diventare come dei tab, per passare da una all'altra _(completata 2026-11-07)_
  _Chiarimento 2026-11-07: le schede della vista (Attuale | Compatta | Tocco sul nome) stanno nella barra in fondo alla pagina del registro, fissa in basso con "Altro" e "Segna completata"; anche da computer (di default Attuale, scelta ricordata sul dispositivo)._
* [x] inoltre modifichiamo in "pagina" questo "popup" così occupiamo tutto lo spazio _(completata 2026-11-07)_
  _Chiarimento 2026-11-07: Gestisci presenze diventa una pagina vera con il suo indirizzo, su smartphone e da computer, per insegnanti, admin e segreteria, con "Torna alle lezioni" in alto (il tasto Indietro torna all'elenco). Dopo "Segna completata", "Non effettuata" o "Elimina" si torna all'elenco con la notifica. I collegamenti dal calendario e dalla Home aprono la pagina._

### LEZIONI

* [x] se nella schermata prima ho applicato dei filtri, e poi "torna alle lezioni" dovrebbe tornare sulla finestra precedente filtrata. Per i filtri secondo me sarebbe ideale passarli su url, in modo che se ui si refresha mantiene gli stessi filtri e quindi il "torna alle lezioni" puoi usare gli stessi filtri un url _(completata 2026-11-07)_
  _Chiarimento 2026-11-07: solo in Lezioni (admin e segreteria) e Le mie lezioni (insegnanti). Il filtro di stato e, per lo staff, il corso vanno nell'indirizzo (es. lezioni?stato=completate&corso=12) senza nuove voci nella cronologia, quindi il refresh li mantiene; l'app ricorda anche gli ultimi filtri, così "Torna alle lezioni" riapre l'elenco filtrato anche se il registro era stato aperto da Calendario o Home (dal menu l'elenco si apre con i filtri di default). Tornando, l'elenco scorre fino alla lezione appena gestita e la evidenzia, se è ancora nel filtro._

## FUNZIONALITA del 08-11-2026

### PAGINE

* [x] anche quando inserisco i rimborsi o altri punti dove oggi c'e' un popup predisponimo una pagina dedicata con url, e se si apre da una elenco impostiamo i filtri su url in modo che "torna alla lista" supporti lo stesso filtro impostato precedentemente, questo approccio semplifica anche se uno aggiorna la pagina da browser perchè già già gli url con i filtri _(completata 2026-11-08)_
  _Chiarimento 2026-11-08: diventano pagine con il loro indirizzo Rimborsi e Bilancio dell'insegnante (una pagina con due schede), Quota e pagamenti dell'iscritto ("Torna" riporta a Pagamenti o alla scheda Iscritti del corso, da dove si è venuti) e le schede di Allievo, Genitore, Insegnante e Utente (modifica e nuovo; dopo Salva si torna all'elenco con la persona evidenziata). Uscendo con modifiche non salvate si chiede conferma. Il singolo rimborso o la singola rata restano un piccolo popup sopra la pagina; restano popup anche conferme, inserimenti rapidi, note, invio email, gruppo, Impostazioni, Aggiorna lezioni, Nuova lezione, Lettera di incarico e i popup in sola lettura di famiglie e insegnanti. In tutti gli elenchi con filtri (Rimborsi, Pagamenti, Allievi, Genitori, Insegnanti, Utenti, Documenti, Corsi, Iscritti, Cronologia, I miei allievi, I miei rimborsi) i filtri e il testo di Cerca vanno nell'indirizzo, con ritorno filtrato e riga appena gestita evidenziata, come in Lezioni._

## FUNZIONALITA del 10-11-2026

### BILANCIO

* [ ] il costo insegnanti può essere un costo orario o un una tantum forfettario. in entrambi i casi consideralo come un possibile rimborso e quindi impatta sia il bilancio del singolo corso sia il bilancio totale
  _(sospesa 2026-11-10: annullata per il momento su richiesta dell'utente, nessuna modifica fatta; da riprendere chiarendo come ripartire il forfait sui corsi)_

## FUNZIONALITA del 12-11-2026

### REGISTRO

* [x] per gli insegnanti metti come predefinita la visualizzazione "tocco sul nome", nascondi quella compatta (che non è chiara) e lascia come opzionale quella attuale _(completata 2026-11-12)_
  _Chiarimento 2026-11-12: vale per tutti i ruoli (insegnanti, admin, segreteria): nel registro le schede sono "Tocco sul nome" (predefinita) e "Attuale", "Compatta" non c'è più. Le scelte già ricordate sui dispositivi si azzerano una volta: tutti ripartono da "Tocco sul nome"._

### GENITORI

* [x] nella sezione Genitore aggiungi il riepilogo di quanti corsi, e totale spesa prevista, in modo da avere un prospetto li chiaro per ogni famglia (genitore) che importo totale e quanti corsi hanno iscritto gli allievi _(completata 2026-11-12)_
  _Chiarimento 2026-11-12: nell'elenco Genitori colonne "Corsi", "Spesa prevista", "Pagato" e "Residuo" (anche nella card da smartphone, con i totali in fondo) e nella pagina del genitore un riquadro con il riepilogo e il dettaglio per figlio. Contano le iscrizioni dei figli ai corsi attivi (anche non pubblicati): "Corsi" è il numero di iscrizioni (due figli nello stesso corso contano 2), la spesa prevista è la somma delle quote dovute, opzioni e varianti comprese._

## FUNZIONALITA del 25-11-2026

### CONFERMA

* [x] sto inviando delle conferme ora, quindi è necessario poter configurare nel documento di conferma le date di scadenza previste per il corso, altrimenti mantenendo quelle standard hanno pochi giorni per pagare a saldo o prima rata _(completata 2026-11-25)_
  _Chiarimento 2026-11-25: due date (saldo o prima rata, seconda rata) impostabili da admin e segreteria sull'anno scolastico (Impostazioni › Anni scolastici, pulsante Modifica) e sul singolo corso (pagina del corso); vale quella del corso, poi quella dell'anno, poi le standard 30 novembre / 31 gennaio. Si impostano in coppia, la seconda dopo la prima. "Duplica" le copia spostate di un anno. Nell'invio della conferma un avviso (non un blocco) se una scadenza è già passata._

## FUNZIONALITA del 29-11-2026

### EVENTI

* [x] Dobbiamo pensare a nuove funzionalità per raccogliere adesioni dei membri che suonano; queste adesioni attraverso WhatsApp: devono cliccare un link, l'anteprima del link deve riportare il nome dell'evento. _(completata 2026-11-29)_
  _Chiarimento 2026-11-29: Fase 1 senza invii automatici: il link dell'evento si condivide a mano nel gruppo WhatsApp (pulsante "Condividi su WhatsApp" nell'app); l'anteprima mostra il nome dell'evento (e le date). L'invio automatico via WhatsApp Business API resta per una fase successiva._
* [x] Ogni evento è caratterizzato da una data o eventualmente una o più date; opzionali un orario di riferimento o uno o più orari, preferenziali; e le adesioni sono per ogni membro. _(completata 2026-11-29)_
  _Chiarimento 2026-11-29: Una o più date per evento, ciascuna con uno o più orari facoltativi (indicativi). Il musicista dà una risposta per ogni data: Presente / Assente / Incerto, con una nota libera per l'evento (es. preferenze di orario)._
* [x] I membri non sono altro che i musicisti del gruppo, che devono avere anche una caratteristica oltre a essere associati (sì o no): devono essere attivi (sì o no), e non possono quindi aderire all'evento i musicisti non attivi, che però potrebbero essere associati nell'anno corrente. _(completata 2026-11-29)_
  _Chiarimento 2026-11-29: "Attivo" è un sì/no sulla scheda del musicista; "Associato" si registra per anno (storico). Rispondono solo i musicisti attivi. Ogni evento è rivolto a tutti i musicisti attivi._
* [x] Ogni musicista ha il suo utente per accedere, ma nel caso di eventi il link che condividiamo deve avere un token di accesso per cui può accedere anche senza essere loggato. Sarebbe ideale che desse almeno il numero di telefono, che usiamo come validazione. _(completata 2026-11-29)_
  _Chiarimento 2026-11-29: Niente validazione col telefono: il link del gruppo apre una pagina pubblica dell'evento e per rispondere si accede con utente e password (con "Ricordami" le volte dopo si va dritti alla risposta). Di riserva, per chi non riesce ad accedere, lo staff manda dalla pagina dell'evento (wa.me) un link personale che apre la sua risposta senza login, valido solo per quell'evento._
* [ ] Sarebbe ideale a quel punto mandare un messaggio WhatsApp nel momento in cui uno ha confermato la sua presenza, oppure se ha dato non disponibilità o disponibilità incerta. A quel punto sarebbe ideale inviare un messaggio di ricordo un giorno prima della scadenza dell'evento.
  _Chiarimento 2026-11-29: Fase 1: nessun invio automatico. Promemoria su due scadenze: termine adesioni (a chi non ha risposto) e vigilia dell'evento (a presenti e incerti); nella pagina dell'evento gli elenchi "Da sollecitare" e "Da ricordare" con un pulsante che apre WhatsApp col messaggio precompilato per quella persona. Si risponde/cambia fino al termine adesioni (facoltativo) o, senza termine, fino al giorno prima dell'ultima data; dopo correggono solo staff, maestro, admin e segreteria._
  _Nota 2026-11-29: fatta la fase 1 (elenchi Da sollecitare / Da ricordare con il messaggio WhatsApp già scritto, termine adesioni e chiusura); resta l'invio automatico con WhatsApp Business API._
* [x] Per ogni evento vorrei avere un riepilogo per sezione: infatti ogni musicista ha una sua sezione principale di musica e/o altre secondarie nell'evento. Vorrei il riepilogo per le principali per sapere se ci sono i numeri minimi per poter fare un evento. _(completata 2026-11-29)_
  _Chiarimento 2026-11-29: Sezioni gestite in Impostazioni › Sezioni con un numero minimo predefinito, modificabile nel singolo evento; il riepilogo per sezione segnala quelle sotto il minimo. Nell'evento il musicista conta nella sua sezione principale; staff e maestro possono assegnarlo a una sua sezione secondaria per quell'evento._
* [x] Sviluppo questa funzionalità su un branch a parte in modo che non intralciamo quello principale di sviluppo. _(completata 2026-11-29)_
  _Chiarimento 2026-11-29: Sviluppo sul branch feature/eventi._

### RUOLI

* [x] Nasce quindi un nuovo ruolo che è il ruolo musicista. Il musicista può vedere gli eventi del gruppo; la segreteria e l'admin possono gestire gli eventi del gruppo. Un musicista può semplicemente vedere il suo riepilogo di presenze/assenze nei vari eventi, che di fatto sono servizi musicali per l'associazione; non può modificare niente se non la sua presenza a un evento non ancora concluso. Oltre a indicare la presenza potrà anche indicare una nota (ad esempio, se uno è in dubbio potrebbe voler comunicare "non ce la faccio se suoniamo alle 14:00, ma ci sono se suoniamo alle 15:30" di quello stesso evento). _(completata 2026-11-29)_
  _Chiarimento 2026-11-29: Nuovo ruolo MUSICISTA: menu "Eventi" (prossimi e passati, propria risposta modificabile fino alla chiusura) e "Le mie presenze" (presenti/assenti/incerti per evento e totali per anno), non vede le risposte degli altri. Gestiscono gli eventi admin, segreteria e maestro. Le schede dei musicisti (nome, contatti, sezioni, attivo, anni di associazione) le gestiscono solo admin e segreteria (pagina "Musicisti", gruppo di menu "Banda"); eliminazione solo admin._
* [x] Si introduce quindi anche un nuovo ruolo oltre a quello del musicista: quello dello staff. Un membro dello staff può avere una o più sezioni associate e di conseguenza potrà vedere non solo le proprie presenze, ma tutte quelle delle sezioni di cui è staff. _(completata 2026-11-29)_
  _Chiarimento 2026-11-29: Ruolo STAFF: vede eventi e risposte delle sue sezioni, può correggere le risposte e spostare di sezione per l'evento i musicisti delle sue sezioni, vede in sola lettura i musicisti delle sue sezioni; non crea né modifica eventi. I ruoli si sommano: uno staff può essere anche musicista._
* [x] C'è un ruolo superiore a musicista e staff che è il maestro, ovvero il direttore artistico, che può vedere tutte le sezioni. _(completata 2026-11-29)_
  _Chiarimento 2026-11-29: Ruolo MAESTRO: vede tutte le sezioni, crea e modifica gli eventi, corregge le risposte; vede i musicisti in sola lettura. Può essere anche musicista._

### MUSICISTI

* [x] Controlla se quando inserisco un musicista si crea il suo utente e che sulla scheda musicista ci sia edit dei dati utente quindi luogo e data di nascita come abbiamo fatto per gli allievi. _(completata 2026-11-29)_
  _Chiarimento 2026-11-29: L'utente si crea già (username generato se vuoto, accesso disattivato). Anagrafica come gli allievi: codice fiscale, data e luogo di nascita, indirizzo, facoltativi. Il musicista modifica da sé contatti e anagrafica in "Il mio profilo"._
* [x] Inoltre per ogni musicista devo segnare ogni anno, oltre al fatto se è tesserato, se ha versato la quota associativa. _(completata 2026-11-29)_
  _Chiarimento 2026-11-29: Per anno: tesserato, quota versata e data del versamento facoltativa; quota versata segna anche tesserato. Elenco Musicisti con anno, colonne Tesserato e Quota, filtro "Solo quota da versare" e totali. Li vedono admin e segreteria (che li modificano) e il musicista i propri, in sola lettura nel profilo._
* [x] La quota associativa è impostabile anno per anno per tutti. Attualmente è di 15 euro da diversi anni. _(completata 2026-11-29)_
  _Chiarimento 2026-11-29: Impostazioni › Quote associative, una riga per anno con l'importo; si parte con 15 € per l'anno corrente; un anno senza importo usa quello dell'anno precedente._
* [x] Aggiungi che il musicista può pagare il tesseramento in diversi modi quindi bonifico, contanti o PayPal, anche il mezzo è da tracciare. _(completata 2026-11-29)_
  _Chiarimento 2026-11-29: Mezzo facoltativo (Bonifico / Contanti / PayPal), solo per la quota associativa (i pagamenti dei corsi restano Bonifico / Cassa); nell'elenco Musicisti nella colonna Quota, nel riepilogo e in un filtro per mezzo._

## FUNZIONALITA del 30-11-2026

### MUSICISTI

* [x] Quando creo un nuovo musicista, come avviene già per altre sezioni, è ideale aggiungere nome e cognome ma verificare che non esista già tra gli iscritti ai corsi o altro: avevamo già usato un suggeritore iniziale per aggiungere, o trova una soluzione efficace. _(completata 2026-11-30)_
  _Chiarimento 2026-11-30: "Nuovo musicista" apre un dialog con nome e cognome che elenca le persone già presenti (somiglianza parziale, anche invertiti, senza accenti; tutti gli utenti, anche allievi minorenni) con "Usa questa persona" (stesso utente, anagrafica copiata) o "Apri la scheda" per chi è già musicista; "Crea nuovo musicista" apre la scheda con nome e cognome già scritti._

### EVENTI

* [x] Per admin e segreteria ma anche musicista, rendi facile l'inserimento della Risposta anche senza entrare in modifica della riga di presenza: con un tocco sullo stato possiamo ciclare tra gli stati, come abbiamo fatto per la presenza alla lezione con l'inserimento rapido. _(completata 2026-11-30)_
  _Chiarimento 2026-11-30: Ciclo Presente → Incerto → Assente → Presente (senza risposta il primo tocco dà Presente; per toglierla resta Correggi). Nell'elenco "Risposte dei musicisti" cicla chi oggi può correggere (admin, segreteria, maestro; lo staff le sue sezioni), salvato subito. Il musicista salva subito in "La tua risposta" (anche dal link personale, senza "Salva la risposta") e risponde con un tocco anche dalla Home._

## FUNZIONALITA del 01-12-2026

### MUSICISTI

* [x] Mostra l'elenco dei musicisti all'evento in ordine di sezione; le sezioni possono avere l'ordinamento configurato in amministrazione. _(completata 2026-12-01)_
  _Chiarimento 2026-12-01: Frecce Su/Giù in Impostazioni › Sezioni, salvate subito; le sezioni esistenti partono in ordine alfabetico, una nuova va in fondo; l'ordine vale in tutta l'app._
* [x] Ogni musicista ha un numero di registro come informazione che deve essere gestita. _(completata 2026-12-01)_
  _Chiarimento 2026-12-01: Numero intero facoltativo e senza doppioni, gestito da admin e segreteria nella scheda; a un nuovo musicista si propone il primo numero libero dopo l'ultimo; gli esistenti restano senza finché non si scrive; il musicista lo vede in sola lettura nel profilo._
* [x] In elenco musicisti posso vedere l'elenco ordinato per vari criteri: cognome nome, nome cognome, numero registro, sezione. _(completata 2026-12-01)_
  _Chiarimento 2026-12-01: Select "Ordina per" (Sezione predefinito, Cognome e nome, Nome e cognome, Numero di registro, senza numero in fondo) che resta nell'indirizzo; colonna "N. registro"; il nome segue l'ordine scelto._
* [x] Nell'evento sarebbe ideale proprio avere dei gruppi, come fosse una tabella organizzata a gruppi di sezioni, o altra soluzione. _(completata 2026-12-01)_
  _Chiarimento 2026-12-01: Una sola tabella a gruppi al posto di riepilogo e risposte: riga di sezione (ordine configurato) con presenti/incerti/assenti per data, minimo e "Sotto il minimo", sotto i musicisti aperti per numero di registro e cognome; tocco sulla risposta, Correggi e Link personale restano; Espandi/Comprimi tutti; card rientrate su smartphone._

### EVENTI

* [x] La sezione dell'evento con il dettaglio dei musicisti è ottima così su desktop; su mobile dobbiamo trovare una soluzione più bella delle card raggruppate, se possibile anche diversa da desktop senza smontare quella desktop. _(completata 2026-12-01)_
  _Chiarimento 2026-12-01: Su smartphone un elenco unico con un titolo per sezione (nome, presenti, badge del minimo) e righe compatte dei musicisti (numero, nome, nota, risposta da toccare a destra); con più date una scheda per data; tocco sul nome = menu con Correggi e Link personale. La tabella su computer resta com'è._
* [x] Nella scheda evento aggiungi un link per vedere l'evento in modalità maestro in sola lettura, quindi un riepilogo in cui si vede tutto e le presenze, che si possa condividere via WhatsApp senza richiedere accesso. _(completata 2026-12-01)_
  _Chiarimento 2026-12-01: Link con codice segreto per evento (diverso da quello per rispondere), "Nuovo link" annulla il precedente, scade 7 giorni dopo l'ultima data. Mostra tutto come al maestro (sezioni con conteggi e minimo, musicisti con numero, nome, risposta e nota) senza telefoni né pulsanti. Lo creano admin, segreteria e maestro._
* [x] Vicino ai link generati degli eventi, oltre al pulsante "WhatsApp", anche un piccolo pulsante COPIA per copiare negli appunti l'url. _(completata 2026-12-01)_
  _Chiarimento 2026-12-01: Pulsante "Copia" accanto a WhatsApp per il link del gruppo, il link personale e il link al riepilogo; copia solo l'indirizzo e mostra "Copiato" per due secondi._
* [x] Nella vista di riepilogo presenze dell'evento sarebbe bello mettere il numero di presenti (numero subito dopo il nome della sezione) grande come il font della sezione, per mettere in risalto il numero di presenti per la sezione "mello 2"/3 presenti. _(completata 2026-12-01)_
  _Chiarimento 2026-12-01: Nel titolo di ogni sezione dell'elenco su smartphone (pagina dell'evento e riepilogo condiviso) il numero dei presenti ha lo stesso corpo, peso e colore del nome della sezione; "/3 presenti · 1 incerto" resta grigio. La tabella su computer non cambia._

### SEZIONI

* [x] Una sezione può avere uno staff principale ed altri secondari. _(completata 2026-12-01)_
  _Chiarimento 2026-12-01: Stessi permessi, il principale è il responsabile e compare per primo; facoltativo, scelto nel dialog della sezione ("Staff principale" e "Altro staff", mai la stessa persona in entrambi); lo staff attuale resta come altro staff. Si vede in Impostazioni › Sezioni e nel profilo del musicista (staff della sua sezione), non nella pagina dell'evento._

## FUNZIONALITA del 10-12-2026

### TOCCO

* [x] Nelle nuove operazioni di segnare la presenza su interfaccia ottimizzata con tap sulla presenza, sia delle lezioni che degli eventi, rilevo che c'è un certo ritardo nella risposta: aggiornare il badge subito nel browser (punto 1 della proposta). _(completata 2026-12-10)_
  _Chiarimento 2026-12-10: Solo i badge da toccare (registro vista Tocco, risposte nella pagina dell'evento su computer e telefono, card degli eventi in Home); i pulsanti a scelta restano come sono. Il riepilogo "N presenti · N assenti" e i conteggi delle sezioni si aggiornano alla risposta del server. Se il salvataggio fallisce la pagina si ricarica. Niente API stateless/JWT: resta la sessione._
* [x] Eventi: dopo un tocco aggiornare solo i conteggi, senza ricaricare tutto il prospetto e ridisegnare tabella e "Condividi" (punto 2 della proposta). _(completata 2026-12-10)_
  _Chiarimento 2026-12-10: Dopo un tocco si rilegge il prospetto (economico dopo il punto 3) e si aggiornano solo le righe e i conteggi cambiati, anche quelli cambiati da altri; "Condividi e promemoria" si ridisegna solo se cambiano i musicisti da sollecitare o da ricordare._
* [x] Eventi: eliminare le query ripetute per ogni musicista nel prospetto (punto 3 della proposta). _(completata 2026-12-10)_

## FUNZIONALITA del 22-12-2026

### ASSOCIATI

* [x] Gestione migliorata degli associati: sulla sezione Musicisti di fatto vorrei gestire elenco Associati in cui possiamo eventualmente filtrare per attivi e non attivi, quelli che sono musicisti e non. _(completata 2026-12-22)_
  _Chiarimento 2026-12-22: La pagina Musicisti diventa Associati (stesse schede) con "Suona nella banda": chi non suona non ha sezioni né ruolo Musicista e non risponde agli eventi. Filtri Attivi/Non attivi (la casella Attivo esistente, per tutti) e Musicisti/Non musicisti. Gli associati che non suonano li vedono solo admin e segreteria._
* [x] Alcuni associati sono ad esempio soci onorari, e non versano la quota iscrizione ma accade che talvolta fanno comunque una donazione quindi anziché segnare quota di iscrizione versata segnamo un importo che hanno versato come donazione simbolica (a volte anche di più della quota associativa). _(completata 2026-12-22)_
  _Chiarimento 2026-12-22: Tipo di socio sulla scheda: Ordinario / Onorario / Sostenitore, valido per tutti gli anni; l'onorario non deve versare la quota. Nel tesseramento di ogni anno una Donazione (importo, data e mezzo) per qualsiasi socio, anche insieme alla quota; colonna, filtro e totali separati da quelli delle quote._
* [x] Verifica che nella sezione Musicisti possiamo gestire questi aspetti in vista della prossima gestione di assemblea associativa, che ci siano adeguati filtri in elenco per filtrare. _(completata 2026-12-22)_
  _Chiarimento 2026-12-22: Filtro "In regola" nell'anno: ordinari e sostenitori con la quota versata, onorari attivi sempre, con il conteggio; il resto della gestione dell'assemblea si farà dopo._
* [x] La partecipazione agli eventi riguarda soci attivi. _(completata 2026-12-22)_
  _Chiarimento 2026-12-22: Rispondono agli eventi gli associati attivi che suonano nella banda._

### EVENTI

* [x] Alcuni eventi potrebbero essere annullati: vorrei indicare gli eventi per cui abbiamo raccolto adesioni che poi vengono annullati o non confermati. _(completata 2026-12-22)_
  _Chiarimento 2026-12-22: Stato dell'evento: Da confermare → Confermato o Annullato; gli eventi esistenti diventano Confermati, i nuovi nascono Da confermare. Da confermare e Confermato raccolgono le risposte con badge diversi; Annullato chiude le risposte, esce da promemoria e solleciti, ha un messaggio WhatsApp pronto; le adesioni restano visibili. Lo cambia chi gestisce gli eventi._
