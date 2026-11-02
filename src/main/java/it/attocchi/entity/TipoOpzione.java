package it.attocchi.entity;

/**
 * Tipo di un'{@link OpzioneCorso}: aggiuntiva (es. il kit, un iscritto ne può attivare più d'una) o variante di prezzo
 * (es. lo strumento scelto: al massimo una per iscritto, nessuna = prezzo base del corso).
 */
public enum TipoOpzione {
    AGGIUNTIVA("Opzione", "Opzioni aggiuntive"),
    VARIANTE("Variante di prezzo", "Varianti di prezzo");

    private final String descrizione;
    private final String plurale;

    TipoOpzione(String descrizione, String plurale) {
        this.descrizione = descrizione;
        this.plurale = plurale;
    }

    /** Etichetta di una singola opzione di questo tipo, es. "Variante di prezzo" ("Variante di prezzo: Chitarra"). */
    public String getDescrizione() {
        return descrizione;
    }

    /** Titolo della sezione del corso. */
    public String getPlurale() {
        return plurale;
    }
}
