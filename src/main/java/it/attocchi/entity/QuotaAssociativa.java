package it.attocchi.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;

/** Importo della quota associativa della banda in un anno solare, uguale per tutti i musicisti. */
@Entity
@Table(name = "quote_associative")
public class QuotaAssociativa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Integer anno;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal importo;

    public QuotaAssociativa() {
    }

    public QuotaAssociativa(Integer anno, BigDecimal importo) {
        this.anno = anno;
        this.importo = importo;
    }

    public Long getId() {
        return id;
    }

    public Integer getAnno() {
        return anno;
    }

    public void setAnno(Integer anno) {
        this.anno = anno;
    }

    public BigDecimal getImporto() {
        return importo;
    }

    public void setImporto(BigDecimal importo) {
        this.importo = importo;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof QuotaAssociativa other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return QuotaAssociativa.class.hashCode();
    }
}
