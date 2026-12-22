package it.attocchi.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Tesseramento di un associato in un anno solare (la chiave è l'anno, in {@link Musicista#getTesseramenti()}): se ha
 * versato la quota associativa, quando e con quale mezzo (l'importo è quello dell'anno, uguale per tutti,
 * {@link QuotaAssociativa}), e l'eventuale donazione (importo libero, anche senza la quota o insieme a essa).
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

    /** Donazione dell'anno, facoltativa; maggiore di zero. */
    @Column(name = "importo_donazione", precision = 10, scale = 2)
    private BigDecimal importoDonazione;

    /** Facoltativa, solo con la donazione. */
    @Column(name = "data_donazione")
    private LocalDate dataDonazione;

    /** Facoltativo, solo con la donazione. */
    @Enumerated(EnumType.STRING)
    @Column(name = "mezzo_donazione", length = 20)
    private MezzoPagamentoQuota mezzoDonazione;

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

    public BigDecimal getImportoDonazione() {
        return importoDonazione;
    }

    public void setImportoDonazione(BigDecimal importoDonazione) {
        this.importoDonazione = importoDonazione;
    }

    public LocalDate getDataDonazione() {
        return dataDonazione;
    }

    public void setDataDonazione(LocalDate dataDonazione) {
        this.dataDonazione = dataDonazione;
    }

    public MezzoPagamentoQuota getMezzoDonazione() {
        return mezzoDonazione;
    }

    public void setMezzoDonazione(MezzoPagamentoQuota mezzoDonazione) {
        this.mezzoDonazione = mezzoDonazione;
    }

    public boolean haDonazione() {
        return importoDonazione != null && importoDonazione.signum() > 0;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Tesseramento other && quotaVersata == other.quotaVersata
            && Objects.equals(dataVersamento, other.dataVersamento) && mezzo == other.mezzo
            && (importoDonazione == null ? other.importoDonazione == null
                : other.importoDonazione != null && importoDonazione.compareTo(other.importoDonazione) == 0)
            && Objects.equals(dataDonazione, other.dataDonazione) && mezzoDonazione == other.mezzoDonazione;
    }

    @Override
    public int hashCode() {
        return Objects.hash(quotaVersata, dataVersamento, mezzo, dataDonazione, mezzoDonazione);
    }
}
