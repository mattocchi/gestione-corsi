# nginx per Area Corsi Mosson

nginx fa da proxy HTTPS verso l'app: produzione `corsi.bandamosson.org` → porta 8080, test
`test-corsi.bandamosson.org` → porta 8081. I file di questa cartella vanno copiati **a mano** sul server.

| File | Sul server |
|---|---|
| `corsi.bandamosson.org` | `/etc/nginx/sites-available/corsi.bandamosson.org` (link in `sites-enabled`) |
| `proxy-8080.conf` | `/etc/nginx/snippets/proxy-8080.conf` |
| `proxy-8081.conf` | `/etc/nginx/snippets/proxy-8081.conf` |
| `corsi-gzip.conf` | `/etc/nginx/snippets/corsi-gzip.conf` (nuovo) |

## Cosa cambia rispetto alla configurazione del 2026-12-10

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
5. **HSTS** (`Strict-Transport-Security`, un anno, senza sottodomini): il browser va direttamente in https, senza
   passare dal redirect della porta 80.
6. Aggiunto `proxy-8081.conf` per il sito di test, uguale a quello di produzione sulla porta 8081.

Gli upstream e la `map` hanno nomi propri (`corsi_mosson_…`) per non scontrarsi con altri siti dello stesso nginx.

Insieme a nginx cambia anche l'app (dalla versione con `server.forward-headers-strategy=native` in
`application.properties`): Tomcat legge gli header `X-Forwarded-*` che nginx già manda, quindi sa che la richiesta
era in https. I cookie di sessione (`JSESSIONID`) e "Ricordami" (`ricordami-accesso`) escono con il flag `Secure` e i
redirect restano in https. Tomcat si fida di quegli header solo se arrivano da indirizzi interni (127.0.0.1, …): chi
chiamasse direttamente la porta 8080 da fuori non può falsificarli.

## Procedura in produzione

Ordine: controlli, poi l'app (prima il test, poi la produzione), poi nginx. Ogni fase si può fermare e
riprendere più tardi: l'app nuova funziona anche con il nginx vecchio, e viceversa.

### 1. Controlli prima di cambiare qualcosa (sul server, sola lettura)

```bash
# Versione di nginx: serve al punto 3.5 (http2)
nginx -v

# Ripresa della sessione TLS: deve comparire ssl_session_cache (file di certbot, incluso dai server HTTPS)
grep -n -e ssl_session -e ssl_protocols /etc/letsencrypt/options-ssl-nginx.conf

# Il certificato deve valere anche per test-corsi (con HSTS un errore di certificato non si può più scavalcare)
sudo openssl x509 -in /etc/letsencrypt/live/corsi.bandamosson.org/fullchain.pem -noout -ext subjectAltName

# gzip già attivo in nginx.conf? Se "gzip on" è già lì, vedi "Se nginx -t segnala"
grep -n gzip /etc/nginx/nginx.conf

# Esiste già un proxy-8081.conf? Se sì, annotare le differenze con quello di questa cartella prima di sovrascriverlo
cat /etc/nginx/snippets/proxy-8081.conf 2>/dev/null

# Cookie attuali (per confronto dopo): oggi JSESSIONID esce SENZA "Secure"
curl -sI https://corsi.bandamosson.org/login | grep -i -e set-cookie -e strict-transport
```

Se `ssl_session_cache` non compare, aggiungere nei due server HTTPS, accanto all'`include` di certbot:
`ssl_session_cache shared:corsi_mosson_ssl:10m;` e `ssl_session_timeout 1d;`.

Se il certificato non elenca `test-corsi.bandamosson.org`, **non** applicare l'HSTS al server di test: togliere la riga
`add_header Strict-Transport-Security …` dal secondo server HTTPS (e sistemare il certificato con certbot).

### 2. App: prima il test, poi la produzione

Dal computer di sviluppo:

```bash
bash build.sh          # o /build
bash deploy-test.sh    # o /deploy-test: pm2 riavvia il sito di test quando cambia il JAR
```

Verifica sul test (un minuto dopo, quando l'app è ripartita):

```bash
# JSESSIONID deve avere "Secure" (e HttpOnly)
curl -sI https://test-corsi.bandamosson.org/login | grep -i set-cookie
# Il redirect al login non deve puntare a http://
curl -sI https://test-corsi.bandamosson.org/ | grep -i location
```

Poi nel browser: accesso con "Ricordami su questo dispositivo", chiudere e riaprire il browser, l'accesso deve
restare. Se tutto va bene, stessa cosa in produzione (`bash deploy.sh` o `/deploy`, poi gli stessi `curl` su
`corsi.bandamosson.org`). Se qualcosa non va: rimettere il JAR precedente (l'app non ha cambiato dati).

### 3. nginx

```bash
# 3.1 Copia di sicurezza dei file attuali
sudo cp /etc/nginx/sites-available/corsi.bandamosson.org ~/corsi.bandamosson.org.bak
sudo cp /etc/nginx/snippets/proxy-8080.conf ~/proxy-8080.conf.bak
sudo cp /etc/nginx/snippets/proxy-8081.conf ~/proxy-8081.conf.bak 2>/dev/null

# 3.2 Nuovi file (dalla cartella deploy/nginx copiata sul server, es. con scp)
sudo cp corsi.bandamosson.org /etc/nginx/sites-available/corsi.bandamosson.org
sudo cp proxy-8080.conf proxy-8081.conf corsi-gzip.conf /etc/nginx/snippets/

# 3.3 Verifica della sintassi: NON ricaricare se non dice "syntax is ok" e "test is successful"
sudo nginx -t

# 3.4 Ricarica senza interrompere le connessioni aperte
sudo systemctl reload nginx
```

3.5 **http2** (facoltativo): se `nginx -v` del punto 1 dice 1.25.1 o successivo, `nginx -t` avvisa che
`listen ... http2` è deprecato (solo un avviso, funziona lo stesso). Per toglierlo, nei due server HTTPS di
`/etc/nginx/sites-available/corsi.bandamosson.org`:

```nginx
    listen 443 ssl;
    listen [::]:443 ssl;
    http2 on;
```

poi di nuovo `sudo nginx -t && sudo systemctl reload nginx`. Con una versione precedente lasciare il file com'è:
`http2 on;` lì non esiste e farebbe fallire `nginx -t`.

#### Se `nginx -t` segnala

- `"gzip" directive is duplicate` o simili: `gzip on` è già in `/etc/nginx/nginx.conf` dentro un blocco in cui non si
  può ripetere; togli la riga `gzip on;` da `corsi-gzip.conf` (le altre restano).
- `duplicate upstream` o `duplicate "map"`: un altro file usa già quei nomi; rinominarli qui e negli snippet.
- qualsiasi altro errore: non ricaricare, rimettere le copie del punto 3.1 (vedi "Tornare indietro").

### 4. Verifiche dopo il reload

```bash
# Compressione: deve comparire "content-encoding: gzip"
curl -sI -H 'Accept-Encoding: gzip' https://corsi.bandamosson.org/login | grep -i -e content-encoding -e vary

# HSTS
curl -sI https://corsi.bandamosson.org/login | grep -i strict-transport

# Connessioni riusate: dopo aver usato l'app per qualche secondo restano connessioni ESTABLISHED verso :8080
# (prima ne comparivano molte in TIME-WAIT, una per richiesta)
ss -tn state established '( dport = :8080 )' | head
ss -tn state time-wait '( dport = :8080 )' | wc -l

# Stato dell'app attraverso nginx
curl -s https://corsi.bandamosson.org/actuator/health

# Cache dei file statici di Vaadin (nomi con hash): annotare il Cache-Control che arriva
f=$(curl -s https://corsi.bandamosson.org/login | grep -o 'VAADIN/build/[^"]*\.js' | head -1)
curl -sI "https://corsi.bandamosson.org/$f" | grep -i -e cache-control -e content-encoding
```

Poi una prova nell'app dal telefono: login, un tocco sulle presenze di una lezione e su una risposta a un evento.

Sulla cache dei file statici: se il `Cache-Control` ha un `max-age` lungo (giorni o più) non c'è niente da fare;
se manca o è `no-cache`, si può aggiungere in nginx una `location /VAADIN/build/` con `expires 1y` (da fare in un
passo a parte, dopo questo controllo).

### Tornare indietro

nginx:

```bash
sudo cp ~/corsi.bandamosson.org.bak /etc/nginx/sites-available/corsi.bandamosson.org
sudo cp ~/proxy-8080.conf.bak /etc/nginx/snippets/proxy-8080.conf
sudo cp ~/proxy-8081.conf.bak /etc/nginx/snippets/proxy-8081.conf 2>/dev/null
sudo rm /etc/nginx/snippets/corsi-gzip.conf
sudo nginx -t && sudo systemctl reload nginx
```

L'HSTS resta nei browser che hanno già visitato il sito (un anno): non è un problema finché il sito resta in https.
Per annullarlo davvero bisognerebbe mandare per un po' `max-age=0`.

App: rimettere il JAR precedente.
