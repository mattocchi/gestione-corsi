package it.attocchi.entity;

import org.hibernate.annotations.BatchSize;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;

/**
 * Sezione della banda (Clarinetti, Trombe, Percussioni…): ogni musicista ha una sezione principale e, se serve, altre
 * secondarie. {@code minimo} è il numero di musicisti sotto il quale un evento è a rischio (predefinito, modificabile
 * nel singolo evento). Gli utenti con il ruolo STAFF associati alla sezione ne vedono e correggono le adesioni: lo
 * {@code staffPrincipale} (facoltativo, il responsabile) e l'altro {@code staff}, con gli stessi permessi.
 * {@code ordine} è la posizione scelta in Impostazioni › Sezioni, usata in tutti gli elenchi ({@link #PER_ORDINE}).
 */
@Entity
@Table(name = "sezioni")
public class Sezione {

    public static final int LUNGHEZZA_NOME = 100;

    /** Ordine configurato (senza ordine in fondo), poi nome. */
    public static final Comparator<Sezione> PER_ORDINE = Comparator
        .comparing(Sezione::getOrdine, Comparator.nullsLast(Comparator.naturalOrder()))
        .thenComparing(Sezione::getNome, String.CASE_INSENSITIVE_ORDER);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, unique = true, length = LUNGHEZZA_NOME)
    private String nome;

    @Column(nullable = false)
    private int minimo;

    @Column(nullable = false)
    private boolean attiva = true;

    /** Posizione negli elenchi (1 = prima); {@code null} solo prima dell'ordine iniziale assegnato all'avvio. */
    private Integer ordine;

    @ManyToMany(fetch = FetchType.EAGER)
    @BatchSize(size = 100)
    @JoinTable(name = "sezione_staff", joinColumns = @JoinColumn(name = "sezione_id"),
        inverseJoinColumns = @JoinColumn(name = "user_id"))
    private Set<User> staff = new HashSet<>();

    /** Responsabile della sezione (facoltativo), mai anche nell'altro {@link #staff}. */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "staff_principale_id")
    private User staffPrincipale;

    public Sezione() {
    }

    public Sezione(String nome, int minimo) {
        this.nome = nome;
        this.minimo = minimo;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public int getMinimo() {
        return minimo;
    }

    public void setMinimo(int minimo) {
        this.minimo = minimo;
    }

    public Integer getOrdine() {
        return ordine;
    }

    public void setOrdine(Integer ordine) {
        this.ordine = ordine;
    }

    public boolean isAttiva() {
        return attiva;
    }

    public void setAttiva(boolean attiva) {
        this.attiva = attiva;
    }

    public Set<User> getStaff() {
        return staff;
    }

    public void setStaff(Set<User> staff) {
        this.staff = staff;
    }

    public User getStaffPrincipale() {
        return staffPrincipale;
    }

    public void setStaffPrincipale(User staffPrincipale) {
        this.staffPrincipale = staffPrincipale;
    }

    /** Tutto lo staff: prima il principale, poi gli altri per nome. */
    public java.util.List<User> getStaffInOrdine() {
        java.util.List<User> tutti = new java.util.ArrayList<>();
        if (staffPrincipale != null) {
            tutti.add(staffPrincipale);
        }
        staff.stream().filter(u -> staffPrincipale == null || !u.getId().equals(staffPrincipale.getId()))
            .sorted(Comparator.comparing(User::getNomeCompleto, String.CASE_INSENSITIVE_ORDER)).forEach(tutti::add);
        return tutti;
    }

    /** Se l'utente è staff di questa sezione (principale o altro). */
    public boolean haStaff(String username) {
        return (staffPrincipale != null && staffPrincipale.getUsername().equals(username))
            || staff.stream().anyMatch(u -> u.getUsername().equals(username));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Sezione other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Sezione.class.hashCode();
    }

    @Override
    public String toString() {
        return nome;
    }
}
