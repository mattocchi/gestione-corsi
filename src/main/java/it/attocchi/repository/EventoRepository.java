package it.attocchi.repository;

import it.attocchi.entity.Evento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EventoRepository extends JpaRepository<Evento, Long> {
    Optional<Evento> findByCodice(String codice);
    boolean existsByCodice(String codice);
}
