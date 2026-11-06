package it.attocchi.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Persona che fa una lezione di prova senza essere iscritta al corso: solo nome e cognome, nessuna scheda allievo.
 * Conta nel costo dell'insegnante come un allievo presente; le famiglie non la vedono.
 */
@Entity
@Table(name = "lezione_prove")
public class ProvaLezione {

    public static final int LUNGHEZZA_NOME = 100;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lezione_id")
    @NotNull
    private Lezione lezione;

    @NotBlank
    @Size(max = LUNGHEZZA_NOME)
    @Column(length = LUNGHEZZA_NOME)
    private String nome;

    @NotBlank
    @Size(max = LUNGHEZZA_NOME)
    @Column(length = LUNGHEZZA_NOME)
    private String cognome;

    public ProvaLezione() {
    }

    public ProvaLezione(Lezione lezione, String nome, String cognome) {
        this.lezione = lezione;
        this.nome = nome;
        this.cognome = cognome;
    }

    public Long getId() {
        return id;
    }

    public Lezione getLezione() {
        return lezione;
    }

    public String getNome() {
        return nome;
    }

    public String getCognome() {
        return cognome;
    }

    public String getNomeCompleto() {
        return nome + " " + cognome;
    }

    /** Uguaglianza basata sull'id, hashCode costante per classe (come le altre entity). */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        return o instanceof ProvaLezione altra && id != null && id.equals(altra.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
