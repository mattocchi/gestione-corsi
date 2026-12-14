#!/bin/bash
# Avvio manuale dello staging (test-corsi.bandamosson.org), senza pm2: per l'avvio normale usare
#   pm2 start ecosystem-staging.config.js
# Profilo "staging": dati di prova di dev in H2 in memoria, email sempre simulate.
# chmod +x start-test.sh
#
# pm2 start /home/cloud/gestionecorsi/start-test.sh --name test-gestionecorsi --watch gestione-corsi-test.jar
#
set -euo pipefail
cd "$(dirname "$0")"

export PORT=8081
export APP_URL=https://test-corsi.bandamosson.org

JAVA_HOME="/home/cloud/.sdkman/candidates/java/25.0.4-tem/"
"$JAVA_HOME/bin/java" -jar gestione-corsi-test.jar --spring.profiles.active=staging
