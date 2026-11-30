package it.attocchi.entity;

/** Risposta di un musicista per una data di un evento. */
public enum Risposta {
    PRESENTE("Presente"),
    INCERTO("Incerto"),
    ASSENTE("Assente");

    private final String etichetta;

    Risposta(String etichetta) {
        this.etichetta = etichetta;
    }

    public String getEtichetta() {
        return etichetta;
    }

    /** Stato dopo un tocco: Presente → Incerto → Assente → Presente; senza risposta Presente. */
    public static Risposta successiva(Risposta risposta) {
        return risposta == null ? PRESENTE : values()[(risposta.ordinal() + 1) % values().length];
    }
}
