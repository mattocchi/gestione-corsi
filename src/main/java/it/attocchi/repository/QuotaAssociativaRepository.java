package it.attocchi.repository;

import it.attocchi.entity.QuotaAssociativa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface QuotaAssociativaRepository extends JpaRepository<QuotaAssociativa, Long> {

    Optional<QuotaAssociativa> findByAnno(Integer anno);

    List<QuotaAssociativa> findAllByOrderByAnnoDesc();

    /** L'anno più recente non successivo a quello dato. */
    Optional<QuotaAssociativa> findFirstByAnnoLessThanEqualOrderByAnnoDesc(Integer anno);
}
