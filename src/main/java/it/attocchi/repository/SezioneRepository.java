package it.attocchi.repository;

import it.attocchi.entity.Sezione;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SezioneRepository extends JpaRepository<Sezione, Long> {
    List<Sezione> findAllByOrderByNomeAsc();
    List<Sezione> findByAttivaTrueOrderByNomeAsc();
    boolean existsByNomeIgnoreCase(String nome);
    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);
}
