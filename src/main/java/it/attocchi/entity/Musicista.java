package it.attocchi.entity;

import jakarta.persistence.*;

import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

/**
 * Scheda di un musicista della banda (ruolo MUSICISTA): nome, cognome e contatti sono quelli del suo utente. Solo i
 * musicisti attivi rispondono agli eventi; l'associazione si registra per anno ({@code anniAssociato}), così resta lo
 * storico. Nell'evento conta la sezione principale, salvo che staff o maestro lo spostino in una secondaria.
 */
@Entity
@Table(name = "musicisti")
public class Musicista {

    public static final int LUNGHEZZA_NOTE = 255;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(nullable = false)
    private boolean attivo = true;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "sezione_principale_id")
    private Sezione sezionePrincipale;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "musicista_sezioni", joinColumns = @JoinColumn(name = "musicista_id"),
        inverseJoinColumns = @JoinColumn(name = "sezione_id"))
    private Set<Sezione> sezioniSecondarie = new HashSet<>();

    /** Anni (solari) in cui è associato. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "musicista_anni_associato", joinColumns = @JoinColumn(name = "musicista_id"))
    @Column(name = "anno")
    private Set<Integer> anniAssociato = new TreeSet<>();

    @Column(length = LUNGHEZZA_NOTE)
    private String note;

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public boolean isAttivo() {
        return attivo;
    }

    public void setAttivo(boolean attivo) {
        this.attivo = attivo;
    }

    public Sezione getSezionePrincipale() {
        return sezionePrincipale;
    }

    public void setSezionePrincipale(Sezione sezionePrincipale) {
        this.sezionePrincipale = sezionePrincipale;
    }

    public Set<Sezione> getSezioniSecondarie() {
        return sezioniSecondarie;
    }

    public void setSezioniSecondarie(Set<Sezione> sezioniSecondarie) {
        this.sezioniSecondarie = sezioniSecondarie;
    }

    public Set<Integer> getAnniAssociato() {
        return anniAssociato;
    }

    public void setAnniAssociato(Set<Integer> anniAssociato) {
        this.anniAssociato = anniAssociato;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public boolean isAssociato(int anno) {
        return anniAssociato.contains(anno);
    }

    /** Sezione principale e secondarie. */
    public Set<Sezione> getSezioni() {
        Set<Sezione> tutte = new HashSet<>(sezioniSecondarie);
        if (sezionePrincipale != null) {
            tutte.add(sezionePrincipale);
        }
        return tutte;
    }

    public String getNomeCompleto() {
        return user == null ? "" : user.getNomeCompleto();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Musicista other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Musicista.class.hashCode();
    }
}
