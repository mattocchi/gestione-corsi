package it.attocchi.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Tesseramento di un musicista in un anno solare (la chiave è l'anno, in {@link Musicista#getTesseramenti()}): se ha
 * versato la quota associativa, quando e con quale mezzo. L'importo è quello dell'anno, uguale per tutti ({@link QuotaAssociativa}).
 */
@Embeddable
public class Tesseramento {

    @Column(name = "quota_versata", nullable = false)
    private boolean quotaVersata;

    /** Facoltativa, solo con la quota versata. */
    @Column(name = "data_versamento")
    private LocalDate dataVersamento;

    /** Facoltativo, solo con la quota versata. */
    @Enumerated(EnumType.STRING)
    @Column(name = "mezzo", length = 20)
    private MezzoPagamentoQuota mezzo;

    public Tesseramento() {
    }

    public Tesseramento(boolean quotaVersata, LocalDate dataVersamento) {
        this(quotaVersata, dataVersamento, null);
    }

    public Tesseramento(boolean quotaVersata, LocalDate dataVersamento, MezzoPagamentoQuota mezzo) {
        this.quotaVersata = quotaVersata;
        this.dataVersamento = dataVersamento;
        this.mezzo = mezzo;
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

    public MezzoPagamentoQuota getMezzo() {
        return mezzo;
    }

    public void setMezzo(MezzoPagamentoQuota mezzo) {
        this.mezzo = mezzo;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Tesseramento other && quotaVersata == other.quotaVersata
            && Objects.equals(dataVersamento, other.dataVersamento) && mezzo == other.mezzo;
    }

    @Override
    public int hashCode() {
        return Objects.hash(quotaVersata, dataVersamento, mezzo);
    }
}
