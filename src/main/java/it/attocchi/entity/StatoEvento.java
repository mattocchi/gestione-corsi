package it.attocchi.entity;

/**
 * Stato di un evento della banda: nasce da confermare mentre si raccolgono le adesioni, poi si conferma o si annulla.
 * Da confermare e confermato raccolgono le risposte; annullato le chiude.
 */
public enum StatoEvento {
    DA_CONFERMARE("Da confermare"),
    CONFERMATO("Confermato"),
    ANNULLATO("Annullato");

    private final String descrizione;

    StatoEvento(String descrizione) {
        this.descrizione = descrizione;
    }

    public String getDescrizione() {
        return descrizione;
    }
}
