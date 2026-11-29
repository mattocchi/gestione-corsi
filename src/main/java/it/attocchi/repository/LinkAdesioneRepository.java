package it.attocchi.repository;

import it.attocchi.entity.LinkAdesione;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LinkAdesioneRepository extends JpaRepository<LinkAdesione, Long> {
    Optional<LinkAdesione> findByTokenHash(String tokenHash);
    Optional<LinkAdesione> findByEventoIdAndMusicistaId(Long eventoId, Long musicistaId);
    void deleteByEventoId(Long eventoId);
    void deleteByMusicistaId(Long musicistaId);
}
