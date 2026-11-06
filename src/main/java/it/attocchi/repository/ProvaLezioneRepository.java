package it.attocchi.repository;

import it.attocchi.entity.ProvaLezione;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProvaLezioneRepository extends JpaRepository<ProvaLezione, Long> {

    List<ProvaLezione> findByLezioneIdOrderByIdAsc(Long lezioneId);

    /** Numero di persone in prova per lezione. */
    @Query("SELECT p.lezione.id, COUNT(p) FROM ProvaLezione p GROUP BY p.lezione.id")
    List<Object[]> contaPerLezione();

    /** Numero di persone in prova per lezione, per le lezioni a cui l'insegnante era presente. */
    @Query("SELECT p.lezione.id, COUNT(p) FROM ProvaLezione p JOIN p.lezione.insegnantiPresenti i"
        + " WHERE i.id = :insegnanteId GROUP BY p.lezione.id")
    List<Object[]> contaPerLezione(@Param("insegnanteId") Long insegnanteId);
}
