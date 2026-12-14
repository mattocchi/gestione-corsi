// Staging (test-corsi.bandamosson.org, porta 8081) con pm2: profilo "staging" = dati di prova di dev in H2 in memoria,
// ricreati a ogni avvio, email sempre simulate. Vedi README.md in questa cartella.
//
//   pm2 start ecosystem-staging.config.js                  primo avvio
//   pm2 reload ecosystem-staging.config.js --update-env    dopo aver cambiato gestione-corsi-staging.env
//
// Il JAR (gestione-corsi-test.jar, caricato da deploy-test.sh) è l'unico file osservato: quando cambia pm2 riavvia
// lo staging. Variabili facoltative in gestione-corsi-staging.env (vedi gestione-corsi-staging.env.example).

const fs = require('fs');
const path = require('path');

const ENV_FILE = path.join(__dirname, 'gestione-corsi-staging.env');

/** Legge un file KEY=VALUE (facoltativo qui): righe vuote e commenti (#) ignorati, virgolette esterne tolte. */
function leggiEnv(file) {
  const env = {};
  if (!fs.existsSync(file)) {
    return env;
  }
  for (const riga of fs.readFileSync(file, 'utf8').split(/\r?\n/)) {
    const m = riga.match(/^\s*(?:export\s+)?([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*?)\s*$/);
    if (m) {
      env[m[1]] = m[2].replace(/^(['"])(.*)\1$/, '$2');
    }
  }
  return env;
}

const { APP_JAR, JAVA_BIN, JAVA_OPTS, ...appEnv } = leggiEnv(ENV_FILE);
const jar = APP_JAR || 'gestione-corsi-test.jar';

const javaOpts = (JAVA_OPTS || '-Xms128m -Xmx384m -XX:+ExitOnOutOfMemoryError -Dfile.encoding=UTF-8 -Duser.timezone=Europe/Rome')
  .split(/\s+/)
  .filter(Boolean);

module.exports = {
  apps: [
    {
      name: 'staging-gestione-corsi',
      cwd: __dirname,
      script: JAVA_BIN || 'java',
      interpreter: 'none',
      args: [...javaOpts, '-jar', jar, '--spring.profiles.active=staging'],
      exec_mode: 'fork',
      instances: 1,
      env: {
        PORT: '8081',
        APP_URL: 'https://test-corsi.bandamosson.org',
        ...appEnv,
      },

      autorestart: true,
      min_uptime: '60s',
      max_restarts: 10,
      restart_delay: 10000,
      // Solo il JAR dello staging: la cartella è condivisa con la produzione
      watch: [jar],

      kill_timeout: 35000,

      out_file: path.join(__dirname, 'logs', 'staging-out.log'),
      error_file: path.join(__dirname, 'logs', 'staging-error.log'),
      merge_logs: true,
      time: true,
    },
  ],
};
