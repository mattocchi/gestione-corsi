# Piano: nginx e sessione in produzione

## Richiesta

Preparare i passi giusti per la produzione dopo la revisione di nginx e della sessione: l'app deve sapere di
essere dietro HTTPS (cookie di sessione `Secure`, redirect in https), HSTS su nginx, e una sequenza ordinata di
controlli e passi da eseguire a mano sul server, per test e produzione.

## Analisi

- I file di `deploy/nginx/` hanno già keepalive verso l'app, gzip, WebSocket pronte e timeout di 300 s (passo 6 di
  `2026-12-10-tocco-veloce.md`), ma non sono ancora sul server.
- L'app non legge `X-Forwarded-Proto`: Tomcat crede che le richieste siano in http, quindi `JSESSIONID` e
  `ricordami-accesso` (`TokenBasedRememberMeServices` usa `request.isSecure()`) escono senza `Secure` e i redirect
  di Spring Security possono puntare a `http://` (oggi li corregge il redirect 80→443 di nginx, con un giro in più).
  Rimedio: `server.forward-headers-strategy=native` (RemoteIpValve di Tomcat, che si fida degli header solo da
  indirizzi interni come 127.0.0.1: chi chiama direttamente la porta da fuori non può falsificarli).
- La proprietà era già nel `application-prod.properties` dell'utente (non committata). Il sito di test
  (`deploy/start-test.sh`, porta 8081) però parte senza `--spring.profiles.active=prod`, cioè con il profilo dev:
  lì la proprietà non arriverebbe e non si potrebbe provare prima della produzione.
- Ripresa della sessione TLS: già impostata da `/etc/letsencrypt/options-ssl-nginx.conf` (certbot), incluso nei due
  server HTTPS; da controllare soltanto.
- `listen 443 ssl http2` è deprecato da nginx 1.25.1 (solo un avviso); `http2 on;` non esiste nelle versioni
  precedenti e farebbe fallire `nginx -t`: il file resta com'è e il README spiega il cambio in base a `nginx -v`.
- Nessun caricamento di file nell'app: `client_max_body_size` non serve. Una sola istanza: niente sticky session.
  Risposte Vaadin a stato: niente proxy cache. Cache dei file statici `/VAADIN/build/` da decidere solo dopo un
  `curl` sul server (Vaadin potrebbe già mandare un `Cache-Control` lungo).

### Decisioni

- Proprietà spostata in `application.properties` (tutti i profili), così il sito di test la prova prima della
  produzione; senza proxy davanti (sviluppo locale) non cambia nulla.
- HSTS `max-age=31536000` senza `includeSubDomains` né `preload`: `bandamosson.org` ha altri siti che non devono
  essere toccati.
- Ordine in produzione: prima l'app (test, poi produzione) e la verifica dei cookie, poi nginx.

## Passi

| Passo | Cosa | File | Verifica | Stato |
|---|---|---|---|---|
| 1 | `server.forward-headers-strategy=native` in `application.properties` (tolta da `application-prod.properties`) | `application.properties`, `application-prod.properties` | `./mvnw -q compile`, test di `security/` | [x] |
| 2 | HSTS nei due server HTTPS di nginx | `deploy/nginx/corsi.bandamosson.org` | revisione (`nginx -t` sul server) | [x] |
| 3 | README nginx: sequenza dei passi in produzione (controlli prima, app, nginx, verifiche, ritorno indietro) | `deploy/nginx/README.md` | revisione | [x] |
| 4 | Registro | piano | - | [x] |

## Fuori ambito

- `http2 on;` nel file: dipende dalla versione di nginx sul server (istruzioni nel README).
- Cache dei file statici in nginx: solo se il controllo con `curl` del README mostra che manca.
- Profilo prod per il sito di test: oggi usa dev (H2 e dati demo), scelta voluta.
- Merge, push e deploy: a mano dall'utente.

## Registro

- Passo 1: `./mvnw -q compile` ok; `LoginTest`, `RicordamiTest`, `HealthCheckTest` 12 test, 0 errori (MockMvc non
  passa dal valve di Tomcat: l'effetto reale si verifica solo sul server con i `curl` del README, punto 2).
- Passi 2-3: solo revisione, nessun nginx locale; `nginx -t` da eseguire sul server.
- Da fare a mano: build e deploy su test e produzione, poi nginx secondo `deploy/nginx/README.md`.
- Aperti: `http2 on;` secondo la versione di nginx; cache dei file statici secondo il `Cache-Control` osservato.
