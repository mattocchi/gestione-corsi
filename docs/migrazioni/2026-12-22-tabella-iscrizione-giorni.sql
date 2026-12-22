-- Facoltativo, su MySQL di produzione.
-- La tabella iscrizione_giorni (giorni per allievo della versione precedente ai gruppi) è vuota: GruppiIniziali l'ha
-- convertita in gruppi e svuotata, ed è stata tolta dal codice il 2026-12-22. ddl-auto=update non elimina le tabelle:
-- si può eliminare a mano dopo aver ricontrollato che sia vuota.
SELECT COUNT(*) FROM iscrizione_giorni;  -- deve essere 0
DROP TABLE iscrizione_giorni;
