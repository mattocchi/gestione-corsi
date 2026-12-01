package it.attocchi.repository;

import it.attocchi.entity.LinkRiepilogo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LinkRiepilogoRepository extends JpaRepository<LinkRiepilogo, Long> {
    Optional<LinkRiepilogo> findByTokenHash(String tokenHash);
    Optional<LinkRiepilogo> findByEventoId(Long eventoId);
    void deleteByEventoId(Long eventoId);
}
