package it.attocchi.entity;

/** Tipo di socio dell'associazione (scheda dell'associato, {@link Musicista#getTipoSocio()}). */
public enum TipoSocio {
    ORDINARIO("Ordinario"),
    ONORARIO("Onorario"),
    SOSTENITORE("Sostenitore");

    private final String descrizione;

    TipoSocio(String descrizione) {
        this.descrizione = descrizione;
    }

    public String getDescrizione() {
        return descrizione;
    }

    /** Il socio onorario non deve versare la quota associativa. */
    public boolean versaQuota() {
        return this != ONORARIO;
    }
}
