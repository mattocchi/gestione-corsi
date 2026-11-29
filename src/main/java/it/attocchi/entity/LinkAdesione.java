package it.attocchi.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Link personale di riserva per rispondere a un evento senza login (per chi non riesce ad accedere): uno per evento e
 * musicista, creato dallo staff e mandato su WhatsApp. In database c'è solo l'hash SHA-256 del token.
 */
@Entity
@Table(name = "link_adesioni", uniqueConstraints = @UniqueConstraint(columnNames = {"evento_id", "musicista_id"}))
public class LinkAdesione {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "evento_id", nullable = false)
    private Evento evento;

    @ManyToOne(optional = false)
    @JoinColumn(name = "musicista_id", nullable = false)
    private Musicista musicista;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "creato_il", nullable = false)
    private LocalDateTime creatoIl;

    @Column(name = "creato_da", length = 100)
    private String creatoDa;

    public LinkAdesione() {
    }

    public LinkAdesione(Evento evento, Musicista musicista) {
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
        if (!(o instanceof LinkAdesione other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return LinkAdesione.class.hashCode();
    }
}
