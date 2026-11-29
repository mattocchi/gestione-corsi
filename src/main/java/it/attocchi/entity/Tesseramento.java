package it.attocchi.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Tesseramento di un musicista in un anno solare (la chiave è l'anno, in {@link Musicista#getTesseramenti()}): se ha
 * versato la quota associativa e quando. L'importo è quello dell'anno, uguale per tutti ({@link QuotaAssociativa}).
 */
@Embeddable
public class Tesseramento {

    @Column(name = "quota_versata", nullable = false)
    private boolean quotaVersata;

    /** Facoltativa, solo con la quota versata. */
    @Column(name = "data_versamento")
    private LocalDate dataVersamento;

    public Tesseramento() {
    }

    public Tesseramento(boolean quotaVersata, LocalDate dataVersamento) {
        this.quotaVersata = quotaVersata;
        this.dataVersamento = dataVersamento;
    }

    public boolean isQuotaVersata() {
        return quotaVersata;
    }

    public void setQuotaVersata(boolean quotaVersata) {
        this.quotaVersata = quotaVersata;
    }

    public LocalDate getDataVersamento() {
        return dataVersamento;
    }

    public void setDataVersamento(LocalDate dataVersamento) {
        this.dataVersamento = dataVersamento;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Tesseramento other && quotaVersata == other.quotaVersata
            && Objects.equals(dataVersamento, other.dataVersamento);
    }

    @Override
    public int hashCode() {
        return Objects.hash(quotaVersata, dataVersamento);
    }
}
