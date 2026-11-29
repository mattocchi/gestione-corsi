package it.attocchi.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Risposte di un musicista a un evento: una per data ({@code risposte}, per id della {@link EventoData}), una nota per
 * l'evento (es. "ci sono solo se suoniamo alle 15:30") e la sezione in cui suona in questo evento (null = la
 * principale). Senza adesione il musicista non ha ancora risposto.
 */
@Entity
@Table(name = "adesioni", uniqueConstraints = @UniqueConstraint(columnNames = {"evento_id", "musicista_id"}))
public class Adesione {

    public static final int LUNGHEZZA_NOTA = 255;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "evento_id", nullable = false)
    private Evento evento;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "musicista_id", nullable = false)
    private Musicista musicista;

    @ElementCollection(fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @CollectionTable(name = "adesione_risposte", joinColumns = @JoinColumn(name = "adesione_id"))
    @MapKeyColumn(name = "evento_data_id")
    @Enumerated(EnumType.STRING)
    @Column(name = "risposta", length = 20)
    private Map<Long, Risposta> risposte = new HashMap<>();

    @Column(length = LUNGHEZZA_NOTA)
    private String nota;

    /** Sezione in cui suona in questo evento, scelta da staff o maestro; null = la principale. */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "sezione_id")
    private Sezione sezione;

    @Column(name = "aggiornata_il")
    private LocalDateTime aggiornataIl;

    /** Username di chi ha scritto l'ultima volta (il musicista, o chi ha corretto; "link personale" senza login). */
    @Column(name = "aggiornata_da", length = 100)
    private String aggiornataDa;

    public Adesione() {
    }

    public Adesione(Evento evento, Musicista musicista) {
        this.evento = evento;
        this.musicista = musicista;
    }

    public Long getId() {
        return id;
    }

    public Evento getEvento() {
        return evento;
    }

    public Musicista getMusicista() {
        return musicista;
    }

    public Map<Long, Risposta> getRisposte() {
        return risposte;
    }

    public Risposta risposta(EventoData data) {
        return risposte.get(data.getId());
    }

    public String getNota() {
        return nota;
    }

    public void setNota(String nota) {
        this.nota = nota;
    }

    public Sezione getSezione() {
        return sezione;
    }

    public void setSezione(Sezione sezione) {
        this.sezione = sezione;
    }

    /** Sezione in cui conta: quella scelta per l'evento o la principale del musicista. */
    public Sezione getSezioneEffettiva() {
        return sezione != null ? sezione : musicista.getSezionePrincipale();
    }

    public LocalDateTime getAggiornataIl() {
        return aggiornataIl;
    }

    public String getAggiornataDa() {
        return aggiornataDa;
    }

    public void aggiornata(String da, LocalDateTime il) {
        this.aggiornataDa = da;
        this.aggiornataIl = il;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Adesione other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Adesione.class.hashCode();
    }
}
