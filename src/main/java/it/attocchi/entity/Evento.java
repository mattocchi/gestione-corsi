package it.attocchi.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Evento della banda (servizio musicale): una o più date con orari facoltativi, rivolto a tutti i musicisti attivi.
 * Le risposte si danno fino al termine adesioni o, senza termine, fino al giorno prima dell'ultima data. Il minimo per
 * sezione è quello della sezione salvo diverso valore nell'evento ({@code minimi}, per id della sezione). Il
 * {@code codice} compone il link pubblico da condividere su WhatsApp ({@code evento/<codice>}).
 */
@Entity
@Table(name = "eventi")
public class Evento {

    public static final int LUNGHEZZA_NOME = 150;
    public static final int LUNGHEZZA_LUOGO = 200;
    public static final int LUNGHEZZA_DESCRIZIONE = 1000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = LUNGHEZZA_NOME)
    private String nome;

    @Column(length = LUNGHEZZA_LUOGO)
    private String luogo;

    @Column(length = LUNGHEZZA_DESCRIZIONE)
    private String descrizione;

    @Column(name = "termine_adesioni")
    private LocalDate termineAdesioni;

    @Column(nullable = false, unique = true, length = 40)
    private String codice;

    /** {@code null} (eventi creati prima degli stati) = confermato; un evento nuovo nasce da confermare. */
    @Enumerated(EnumType.STRING)
    @Column(name = "stato", length = 20)
    private StatoEvento stato = StatoEvento.DA_CONFERMARE;

    @OneToMany(mappedBy = "evento", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @OrderBy("data")
    private List<EventoData> date = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @CollectionTable(name = "evento_minimi", joinColumns = @JoinColumn(name = "evento_id"))
    @MapKeyColumn(name = "sezione_id")
    @Column(name = "minimo")
    private Map<Long, Integer> minimi = new HashMap<>();

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getLuogo() {
        return luogo;
    }

    public void setLuogo(String luogo) {
        this.luogo = luogo;
    }

    public String getDescrizione() {
        return descrizione;
    }

    public void setDescrizione(String descrizione) {
        this.descrizione = descrizione;
    }

    public LocalDate getTermineAdesioni() {
        return termineAdesioni;
    }

    public void setTermineAdesioni(LocalDate termineAdesioni) {
        this.termineAdesioni = termineAdesioni;
    }

    public String getCodice() {
        return codice;
    }

    public void setCodice(String codice) {
        this.codice = codice;
    }

    /** Date in ordine. */
    public List<EventoData> getDate() {
        return date.stream().sorted(Comparator.comparing(EventoData::getData)).toList();
    }

    public void aggiungiData(EventoData data) {
        data.setEvento(this);
        date.add(data);
    }

    public void rimuoviData(EventoData data) {
        date.remove(data);
    }

    public Map<Long, Integer> getMinimi() {
        return minimi;
    }

    public LocalDate getPrimaData() {
        return date.stream().map(EventoData::getData).min(Comparator.naturalOrder()).orElse(null);
    }

    public LocalDate getUltimaData() {
        return date.stream().map(EventoData::getData).max(Comparator.naturalOrder()).orElse(null);
    }

    /** Minimo della sezione per questo evento: quello dell'evento se impostato, altrimenti quello della sezione. */
    public int minimo(Sezione sezione) {
        return minimi.getOrDefault(sezione.getId(), sezione.getMinimo());
    }

    /** Ultimo giorno in cui si risponde: il termine adesioni o il giorno prima dell'ultima data. */
    public LocalDate getChiusura() {
        if (termineAdesioni != null) {
            return termineAdesioni;
        }
        LocalDate ultima = getUltimaData();
        return ultima == null ? null : ultima.minusDays(1);
    }

    public StatoEvento getStato() {
        return stato != null ? stato : StatoEvento.CONFERMATO;
    }

    public void setStato(StatoEvento stato) {
        this.stato = stato;
    }

    public boolean isAnnullato() {
        return getStato() == StatoEvento.ANNULLATO;
    }

    /** Se i musicisti non possono più rispondere: evento annullato, o dopo la chiusura. */
    public boolean isChiuso(LocalDate oggi) {
        if (isAnnullato()) {
            return true;
        }
        LocalDate chiusura = getChiusura();
        return chiusura != null && oggi.isAfter(chiusura);
    }

    /** Se tutte le date sono passate. */
    public boolean isConcluso(LocalDate oggi) {
        LocalDate ultima = getUltimaData();
        return ultima != null && oggi.isAfter(ultima);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Evento other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Evento.class.hashCode();
    }
}
