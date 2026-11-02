<#-- Importi di conferma e ricevuta, uguali nell'email e nel PDF: con uno sconto (o maggiorazione) il prezzo di
     listino barrato e la variazione con il motivo (e, con una quota personalizzata a chi aveva diritto alla
     pre-iscrizione, la riga che lo dice; con la quota personalizzata e una variante di prezzo, invece, il listino
     dell'iscritto con la variante, il prezzo con la pre-iscrizione se aveva diritto e la quota personalizzata), poi la variante di prezzo e le opzioni aggiuntive attive (es. il kit) e la quota dovuta in evidenza.
     XHTML ben formato (lo usa anche OpenHTMLtoPDF); con email=true gli stili sono in linea per i client di posta. -->
<#macro blocco email=false>
<#if email>
<#assign cella = "padding: 2px 16px 2px 0;">
<table style="border-collapse: collapse;">
  <#if importi.conVariazione>
  <tr><td style="${cella} color: #555;">Prezzo di listino del corso</td><td style="text-align: right; color: #555;"><s>${importi.listino}</s></td></tr>
  <tr><td style="${cella} color: #555;">${importi.etichettaVariazione}</td><td style="text-align: right; color: #555;">${importi.variazione}</td></tr>
  </#if>
  <#if importi.conListinoVariante>
  <tr><td style="${cella} color: #555;">${importi.listinoVariante.etichetta}</td><td style="text-align: right; color: #555;"><s>${importi.listinoVariante.importo}</s></td></tr>
  <#if importi.conPreiscrizioneVariante>
  <tr><td style="${cella} color: #555;">${importi.preiscrizioneVariante.etichetta}</td><td style="text-align: right; color: #555;"><s>${importi.preiscrizioneVariante.importo}</s></td></tr>
  </#if>
  </#if>
  <#if importi.preiscrizioneEffettuata>
  <tr><td colspan="2" style="${cella} color: #555;">Pre-iscrizione effettuata entro i termini</td></tr>
  </#if>
  <#if importi.conListinoVariante>
  <tr><td style="${cella} color: #555;">${importi.quotaPersonalizzata.etichetta}</td><td style="text-align: right; color: #555;">${importi.quotaPersonalizzata.importo}</td></tr>
  </#if>
  <#if importi.conOpzioni>
  <#if !importi.conVariazione && !importi.conListinoVariante>
  <tr><td style="${cella} color: #555;">Quota del corso</td><td style="text-align: right; color: #555;">${importi.quotaCorso}</td></tr>
  </#if>
  <#list importi.opzioni as opzione>
  <tr><td style="${cella} color: #555;">${opzione.etichetta}</td><td style="text-align: right; color: #555;">${opzione.importo}</td></tr>
  </#list>
  </#if>
  <tr><td style="${cella} border-top: 1px solid #999;"><strong>QUOTA DOVUTA</strong></td><td style="text-align: right; border-top: 1px solid #999;"><strong>${importi.quota}</strong></td></tr>
  <tr><td style="${cella}">Già pagato</td><td style="text-align: right;">${importi.pagato}</td></tr>
  <tr><td style="${cella}"><strong>DA PAGARE</strong></td><td style="text-align: right;"><strong>${importi.residuo}</strong></td></tr>
</table>
<#else>
<table class="totali importi">
  <#if importi.conVariazione>
  <tr class="listino"><td>Prezzo di listino del corso</td><td class="valore"><s>${importi.listino}</s></td></tr>
  <tr class="listino"><td>${importi.etichettaVariazione}</td><td class="valore">${importi.variazione}</td></tr>
  </#if>
  <#if importi.conListinoVariante>
  <tr class="listino"><td>${importi.listinoVariante.etichetta}</td><td class="valore"><s>${importi.listinoVariante.importo}</s></td></tr>
  <#if importi.conPreiscrizioneVariante>
  <tr class="listino"><td>${importi.preiscrizioneVariante.etichetta}</td><td class="valore"><s>${importi.preiscrizioneVariante.importo}</s></td></tr>
  </#if>
  </#if>
  <#if importi.preiscrizioneEffettuata>
  <tr class="listino"><td colspan="2">Pre-iscrizione effettuata entro i termini</td></tr>
  </#if>
  <#if importi.conListinoVariante>
  <tr class="listino"><td>${importi.quotaPersonalizzata.etichetta}</td><td class="valore">${importi.quotaPersonalizzata.importo}</td></tr>
  </#if>
  <#if importi.conOpzioni>
  <#if !importi.conVariazione && !importi.conListinoVariante>
  <tr class="listino"><td>Quota del corso</td><td class="valore">${importi.quotaCorso}</td></tr>
  </#if>
  <#list importi.opzioni as opzione>
  <tr class="listino"><td>${opzione.etichetta}</td><td class="valore">${opzione.importo}</td></tr>
  </#list>
  </#if>
  <tr class="evidenza<#if importi.conVariazione || importi.conOpzioni || importi.preiscrizioneEffettuata || importi.conListinoVariante> separa</#if>"><td>QUOTA DOVUTA</td><td class="valore">${importi.quota}</td></tr>
  <tr><td class="normale">Già pagato</td><td class="valore normale">${importi.pagato}</td></tr>
  <tr class="evidenza"><td>DA PAGARE</td><td class="valore">${importi.residuo}</td></tr>
</table>
</#if>
</#macro>
