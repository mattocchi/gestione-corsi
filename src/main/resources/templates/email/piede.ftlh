<#-- Nota in fondo alle email dei documenti a genitori e allievi: link all'Area Corsi per documenti e pagamenti.
     Con "accesso" (conferma di iscrizione): a chi non è mai entrato con cosa entrare e il link per impostare la
     password ed entrare subito (come l'invito); a chi è già entrato solo il link all'Area Corsi. -->
<#macro areaCorsi>
<#if accesso?? && accesso.primo>
<div style="font-size: 13px; color: #222; border-top: 1px solid #ddd; padding-top: 8px; margin-top: 16px;">
<p style="margin: 0 0 8px 0;">Puoi consultare in ogni momento documenti, corsi e stato dei pagamenti nell'Area Corsi.
  Per entrare puoi usare <#if accesso.email?has_content>indistintamente il nome utente <strong>${accesso.username}</strong>
  oppure la tua email <strong>${accesso.email}</strong><#else>il nome utente <strong>${accesso.username}</strong></#if>.</p>
<p style="margin: 0 0 8px 0;">Non hai ancora una password? Sceglila da questo link, entro ${accesso.giorni} giorni:
  <a href="${accesso.link}" style="color: #1a5fd0;">Imposta la password ed entra</a></p>
<p style="font-size: 12px; color: #555; margin: 0;">Se il link non funziona copia questo indirizzo nel browser:<br/>${accesso.link}<br/>
  Il link si può usare una sola volta. Scaduto, nella pagina di accesso
  <a href="${appUrl}" style="color: #1a5fd0;">${appUrl}</a> usa «Password dimenticata?» con la tua email.</p>
</div>
<#else>
<p style="font-size: 12px; color: #555; border-top: 1px solid #ddd; padding-top: 8px; margin-top: 16px;">
  Puoi consultare in ogni momento documenti e stato dei pagamenti nell'Area Corsi:
  <a href="${appUrl}" style="color: #1a5fd0;">${appUrl}</a>.
  <#if !accesso??>Primo accesso? Nella pagina di accesso usa «Password dimenticata?» con la tua email per scegliere la password.</#if>
</p>
</#if>
</#macro>
