package it.attocchi.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Una data di un evento, con gli orari di riferimento facoltativi (indicativi: le preferenze vanno nella nota). */
@Entity
@Table(name = "evento_date")
public class EventoData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "evento_id", nullable = false)
    private Evento evento;

    @Column(nullable = false)
    private LocalDate data;

    @ElementCollection(fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @CollectionTable(name = "evento_data_orari", joinColumns = @JoinColumn(name = "evento_data_id"))
    @Column(name = "orario")
    private Set<LocalTime> orari = new TreeSet<>();

    public EventoData() {
    }

    public EventoData(LocalDate data, LocalTime... orari) {
        this.data = data;
        this.orari.addAll(List.of(orari));
    }

    public Long getId() {
        return id;
    }

    public Evento getEvento() {
        return evento;
    }

    void setEvento(Evento evento) {
        this.evento = evento;
    }

    public LocalDate getData() {
        return data;
    }

    public void setData(LocalDate data) {
        this.data = data;
    }

    /** Orari in ordine. */
    public List<LocalTime> getOrari() {
        return orari.stream().sorted().toList();
    }

    public void setOrari(Set<LocalTime> orari) {
        this.orari.clear();
        this.orari.addAll(orari);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof EventoData other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return EventoData.class.hashCode();
    }
}
