package it.attocchi.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Link al riepilogo dell'evento in sola lettura (sezioni, presenze, note), da condividere senza login: uno per evento,
 * creato da admin, segreteria o maestro; un nuovo link annulla il precedente. In database c'è solo l'hash SHA-256 del
 * token.
 */
@Entity
@Table(name = "link_riepiloghi")
public class LinkRiepilogo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "evento_id", nullable = false, unique = true)
    private Evento evento;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "creato_il", nullable = false)
    private LocalDateTime creatoIl;

    @Column(name = "creato_da", length = 100)
    private String creatoDa;

    public LinkRiepilogo() {
    }

    public LinkRiepilogo(Evento evento) {
        this.evento = evento;
    }

    public Long getId() {
        return id;
    }

    public Evento getEvento() {
        return evento;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public void rinnova(String tokenHash, String da, LocalDateTime il) {
        this.tokenHash = tokenHash;
        this.creatoDa = da;
        this.creatoIl = il;
    }

    public LocalDateTime getCreatoIl() {
        return creatoIl;
    }

    public String getCreatoDa() {
        return creatoDa;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof LinkRiepilogo other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return LinkRiepilogo.class.hashCode();
    }
}
