package it.attocchi.repository;

import it.attocchi.entity.Musicista;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MusicistaRepository extends JpaRepository<Musicista, Long> {
    Optional<Musicista> findByUserId(Long userId);
    Optional<Musicista> findByUserUsername(String username);
    List<Musicista> findByAttivoTrue();
    boolean existsByNumeroRegistro(Integer numeroRegistro);
    boolean existsByNumeroRegistroAndIdNot(Integer numeroRegistro, Long id);

    @org.springframework.data.jpa.repository.Query("select max(m.numeroRegistro) from Musicista m")
    Integer massimoNumeroRegistro();

    /** Se la sezione è principale o secondaria di qualche musicista. */
    @Query("select count(m) > 0 from Musicista m left join m.sezioniSecondarie s "
        + "where m.sezionePrincipale.id = :sezioneId or s.id = :sezioneId")
    boolean usaSezione(@Param("sezioneId") Long sezioneId);
}
