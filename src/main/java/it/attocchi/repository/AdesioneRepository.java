package it.attocchi.repository;

import it.attocchi.entity.Adesione;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AdesioneRepository extends JpaRepository<Adesione, Long> {
    List<Adesione> findByEventoId(Long eventoId);
    List<Adesione> findByMusicistaId(Long musicistaId);
    Optional<Adesione> findByEventoIdAndMusicistaId(Long eventoId, Long musicistaId);
    void deleteByMusicistaId(Long musicistaId);
}
