package it.attocchi.entity;

/**
 * Mezzo con cui il musicista ha versato la quota associativa. Diverso da {@link MetodoPagamento} dei corsi, che conta
 * per le attestazioni fiscali.
 */
public enum MezzoPagamentoQuota {
    BONIFICO("Bonifico"),
    CONTANTI("Contanti"),
    PAYPAL("PayPal");

    private final String descrizione;

    MezzoPagamentoQuota(String descrizione) {
        this.descrizione = descrizione;
    }

    public String getDescrizione() {
        return descrizione;
    }
}
