package it.attocchi.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.Objects;

/**
 * Opzione di un corso attivata per iscritto ({@link Iscrizione#getOpzioni()}): aggiuntiva (es. "Kit strumentario"
 * +30 €) o variante di prezzo (es. "Chitarra" -20 €, al massimo una per iscritto), vedi {@link TipoOpzione}. L'importo,
 * anche negativo, si somma alla quota del corso; quello di pre-iscrizione (facoltativo, vuoto = uguale) vale per chi è
 * pre-iscritto ({@link Iscrizione#isPreiscritto()}). Gli importi valgono per tutti: cambiandoli cambia la quota di chi
 * ha l'opzione.
 */
@Entity
@Table(name = "corso_opzioni")
public class OpzioneCorso {

    /** Lunghezza massima della descrizione. */
    public static final int LUNGHEZZA_DESCRIZIONE = 100;

    /** Ordine di inserimento. */
    public static final Comparator<OpzioneCorso> ORDINE = Comparator.comparing(OpzioneCorso::getId,
        Comparator.nullsLast(Comparator.naturalOrder()));

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "corso_id")
    private Corso corso;

    @Column(nullable = false, length = LUNGHEZZA_DESCRIZIONE)
    private String descrizione;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal importo;

    /** Importo per chi è pre-iscritto; {@code null} = uguale a {@link #importo}. */
    @Column(name = "importo_preiscrizione", precision = 10, scale = 2)
    private BigDecimal importoPreiscrizione;

    /** {@code null} (opzioni precedenti) = {@link TipoOpzione#AGGIUNTIVA}. */
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private TipoOpzione tipo;

    public OpzioneCorso() {
    }

    public OpzioneCorso(Corso corso, String descrizione, BigDecimal importo) {
        this.corso = corso;
        this.descrizione = descrizione;
        this.importo = importo;
    }

    public OpzioneCorso(Corso corso, TipoOpzione tipo, String descrizione, BigDecimal importo,
                        BigDecimal importoPreiscrizione) {
        this(corso, descrizione, importo);
        setTipo(tipo);
        this.importoPreiscrizione = importoPreiscrizione;
    }

    /** Copia per un altro corso (es. {@code CorsoService.duplica}). */
    public OpzioneCorso copiaPer(Corso altro) {
        return new OpzioneCorso(altro, getTipo(), descrizione, importo, importoPreiscrizione);
    }

    public Long getId() {
        return id;
    }

    public Corso getCorso() {
        return corso;
    }

    public void setCorso(Corso corso) {
        this.corso = corso;
    }

    public String getDescrizione() {
        return descrizione;
    }

    public void setDescrizione(String descrizione) {
        this.descrizione = descrizione;
    }

    public BigDecimal getImporto() {
        return importo;
    }

    public void setImporto(BigDecimal importo) {
        this.importo = importo;
    }

    public BigDecimal getImportoPreiscrizione() {
        return importoPreiscrizione;
    }

    public void setImportoPreiscrizione(BigDecimal importoPreiscrizione) {
        this.importoPreiscrizione = importoPreiscrizione;
    }

    /** Importo applicato: quello di pre-iscrizione, se c'è, a chi è pre-iscritto; altrimenti l'importo pieno. */
    public BigDecimal importoPer(boolean preiscritto) {
        return preiscritto && importoPreiscrizione != null ? importoPreiscrizione : importo;
    }

    /** Ha un importo di pre-iscrizione diverso da quello pieno. */
    public boolean haImportoPreiscrizione() {
        return importoPreiscrizione != null && importo != null && importoPreiscrizione.compareTo(importo) != 0;
    }

    public TipoOpzione getTipo() {
        return tipo != null ? tipo : TipoOpzione.AGGIUNTIVA;
    }

    public void setTipo(TipoOpzione tipo) {
        this.tipo = tipo == TipoOpzione.AGGIUNTIVA ? null : tipo;
    }

    public boolean isVariante() {
        return getTipo() == TipoOpzione.VARIANTE;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        return o instanceof OpzioneCorso other && id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
