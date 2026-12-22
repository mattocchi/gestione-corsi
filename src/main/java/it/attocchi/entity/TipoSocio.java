package it.attocchi.entity;

/** Tipo di socio dell'associazione (scheda dell'associato, {@link Musicista#getTipoSocio()}). */
public enum TipoSocio {
    ORDINARIO("Ordinario", "ordinari"),
    ONORARIO("Onorario", "onorari"),
    SOSTENITORE("Sostenitore", "sostenitori");

    private final String descrizione;
    private final String plurale;

    TipoSocio(String descrizione, String plurale) {
        this.descrizione = descrizione;
        this.plurale = plurale;
    }

    public String getDescrizione() {
        return descrizione;
    }

    /** "ordinari", per "Soci ordinari". */
    public String getPlurale() {
        return plurale;
    }

    /** Il socio onorario non deve versare la quota associativa. */
    public boolean versaQuota() {
        return this != ONORARIO;
    }
}
