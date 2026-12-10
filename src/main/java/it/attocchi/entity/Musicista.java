package it.attocchi.entity;

import org.hibernate.annotations.BatchSize;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Scheda di un musicista della banda (ruolo MUSICISTA): nome, cognome e contatti sono quelli del suo utente. Solo i
 * musicisti attivi rispondono agli eventi. I dati anagrafici (facoltativi) sono come quelli degli allievi. Il
 * tesseramento si registra per anno ({@link #getTesseramenti()}, con la quota associativa versata), così resta lo
 * storico. Nell'evento conta la sezione principale, salvo che staff o maestro lo spostino in una secondaria.
 */
@Entity
@BatchSize(size = 100)
@Table(name = "musicisti")
public class Musicista implements Anagrafica {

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
    @BatchSize(size = 100)
    @JoinTable(name = "musicista_sezioni", joinColumns = @JoinColumn(name = "musicista_id"),
        inverseJoinColumns = @JoinColumn(name = "sezione_id"))
    private Set<Sezione> sezioniSecondarie = new HashSet<>();

    /** Anni (solari) in cui è tesserato, con la quota associativa versata o no. */
    @ElementCollection(fetch = FetchType.EAGER)
    @BatchSize(size = 100)
    @CollectionTable(name = "musicista_tesseramenti", joinColumns = @JoinColumn(name = "musicista_id"))
    @MapKeyColumn(name = "anno")
    private Map<Integer, Tesseramento> tesseramenti = new HashMap<>();

    @Column(length = LUNGHEZZA_NOTE)
    private String note;

    /** Numero di registro della banda: facoltativo, unico, gestito da admin e segreteria. */
    @Column(name = "numero_registro", unique = true)
    private Integer numeroRegistro;

    private String codiceFiscale;

    private LocalDate dataNascita;

    private String luogoNascita;

    @Embedded
    private Indirizzo indirizzo = new Indirizzo();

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

    public Map<Integer, Tesseramento> getTesseramenti() {
        return tesseramenti;
    }

    public void setTesseramenti(Map<Integer, Tesseramento> tesseramenti) {
        this.tesseramenti = tesseramenti;
    }

    public String getNote() {
        return note;
    }

    public Integer getNumeroRegistro() {
        return numeroRegistro;
    }

    public void setNumeroRegistro(Integer numeroRegistro) {
        this.numeroRegistro = numeroRegistro;
    }

    public void setNote(String note) {
        this.note = note;
    }

    @Override
    public String getCodiceFiscale() {
        return codiceFiscale;
    }

    @Override
    public void setCodiceFiscale(String codiceFiscale) {
        this.codiceFiscale = codiceFiscale;
    }

    @Override
    public LocalDate getDataNascita() {
        return dataNascita;
    }

    @Override
    public void setDataNascita(LocalDate dataNascita) {
        this.dataNascita = dataNascita;
    }

    @Override
    public String getLuogoNascita() {
        return luogoNascita;
    }

    @Override
    public void setLuogoNascita(String luogoNascita) {
        this.luogoNascita = luogoNascita;
    }

    @Override
    public Indirizzo getIndirizzo() {
        if (indirizzo == null) {
            indirizzo = new Indirizzo();
        }
        return indirizzo;
    }

    public void setIndirizzo(Indirizzo indirizzo) {
        this.indirizzo = indirizzo;
    }

    public Optional<Tesseramento> tesseramento(int anno) {
        return Optional.ofNullable(tesseramenti.get(anno));
    }

    public boolean isTesserato(int anno) {
        return tesseramenti.containsKey(anno);
    }

    /** Tesserato nell'anno con la quota associativa versata. */
    public boolean isQuotaVersata(int anno) {
        return tesseramento(anno).map(Tesseramento::isQuotaVersata).orElse(false);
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
