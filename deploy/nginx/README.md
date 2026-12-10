# nginx per Area Corsi Mosson

nginx fa da proxy HTTPS verso l'app: produzione `corsi.bandamosson.org` → porta 8080, test
`test-corsi.bandamosson.org` → porta 8081. I file di questa cartella vanno copiati **a mano** sul server.

| File | Sul server |
|---|---|
| `corsi.bandamosson.org` | `/etc/nginx/sites-available/corsi.bandamosson.org` (link in `sites-enabled`) |
| `proxy-8080.conf` | `/etc/nginx/snippets/proxy-8080.conf` |
| `proxy-8081.conf` | `/etc/nginx/snippets/proxy-8081.conf` |
| `corsi-gzip.conf` | `/etc/nginx/snippets/corsi-gzip.conf` (nuovo) |

## Cosa cambia rispetto alla versione precedente (2026-12-10)

La versione precedente è nel commit "5 Configurazione nginx attuale del server"; il confronto si vede con
`git diff df894e7 -- deploy/nginx`.

1. **Connessioni verso l'app riusate (keepalive).** Prima `proxy_pass http://127.0.0.1:8080/` senza
   `proxy_http_version 1.1`: nginx parlava HTTP/1.0 con l'app e apriva e chiudeva una connessione per **ogni**
   richiesta (ogni tocco su una presenza, ogni clic). Ora gli `upstream corsi_mosson_8080/8081` tengono aperte fino a
   16/8 connessioni e gli snippet usano HTTP/1.1 con l'header `Connection` vuoto.
2. **Compressione gzip** (`corsi-gzip.conf`) delle risposte JSON di Vaadin, di JS, CSS e SVG: meno dati sulla rete del
   telefono. Le risposte già compresse dall'app non vengono ricompresse.
3. **WebSocket pronte**: `Upgrade`/`Connection` passano se un giorno l'app userà `@Push`; oggi non cambia nulla.
4. **Timeout di 300 s** invece di 60 s per le operazioni lunghe (es. "Invia conferme di iscrizione a tutti"), che
   altrimenti finirebbero con un 504 di nginx mentre l'app sta ancora lavorando.
5. Aggiunto `proxy-8081.conf` per il sito di test, uguale a quello di produzione sulla porta 8081: **se sul server ne
   esiste già uno diverso, confrontali prima di sovrascriverlo** (questa cartella non aveva la sua copia).

Gli upstream e la `map` hanno nomi propri (`corsi_mosson_…`) per non scontrarsi con altri siti dello stesso nginx.

## Passi sul server

```bash
# 1. Copia di sicurezza dei file attuali
sudo cp /etc/nginx/sites-available/corsi.bandamosson.org ~/corsi.bandamosson.org.bak
sudo cp /etc/nginx/snippets/proxy-8080.conf ~/proxy-8080.conf.bak
sudo cp /etc/nginx/snippets/proxy-8081.conf ~/proxy-8081.conf.bak 2>/dev/null

# 2. Nuovi file (dalla cartella deploy/nginx copiata sul server, es. con scp)
sudo cp corsi.bandamosson.org /etc/nginx/sites-available/corsi.bandamosson.org
sudo cp proxy-8080.conf proxy-8081.conf corsi-gzip.conf /etc/nginx/snippets/

# 3. Verifica della sintassi: NON ricaricare se non dice "syntax is ok" e "test is successful"
sudo nginx -t

# 4. Ricarica senza interrompere le connessioni aperte
sudo systemctl reload nginx
```

Se `nginx -t` segnala:

- `"gzip" directive is duplicate` o simili: `gzip on` è già in `/etc/nginx/nginx.conf` dentro un blocco in cui non si
  può ripetere; togli la riga `gzip on;` da `corsi-gzip.conf` (le altre restano).
- `the "listen ... http2" directive is deprecated` (solo avviso, nginx 1.25.1 o successivo): si può lasciare, oppure
  scrivere `listen 443 ssl;` e aggiungere `http2 on;` nei due server HTTPS.

## Verifiche dopo il reload

```bash
# Compressione: deve comparire "content-encoding: gzip"
curl -sI -H 'Accept-Encoding: gzip' https://corsi.bandamosson.org/login | grep -i -e content-encoding -e vary

# Connessioni riusate: dopo aver usato l'app per qualche secondo restano connessioni ESTABLISHED verso :8080
# (prima ne comparivano molte in TIME-WAIT, una per richiesta)
ss -tn state established '( dport = :8080 )' | head
ss -tn state time-wait '( dport = :8080 )' | wc -l

# Stato dell'app attraverso nginx
curl -s https://corsi.bandamosson.org/actuator/health
```

Poi una prova nell'app: login, un tocco sulle presenze di una lezione e su una risposta a un evento.

## Tornare indietro

```bash
sudo cp ~/corsi.bandamosson.org.bak /etc/nginx/sites-available/corsi.bandamosson.org
sudo cp ~/proxy-8080.conf.bak /etc/nginx/snippets/proxy-8080.conf
sudo cp ~/proxy-8081.conf.bak /etc/nginx/snippets/proxy-8081.conf 2>/dev/null
sudo rm /etc/nginx/snippets/corsi-gzip.conf
sudo nginx -t && sudo systemctl reload nginx
```
