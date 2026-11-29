package it.attocchi.service;

import it.attocchi.entity.QuotaAssociativa;
import it.attocchi.repository.QuotaAssociativaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Quota associativa della banda per anno solare, uguale per tutti (Impostazioni › Quote associative, admin e
 * segreteria; elimina solo l'admin). Un anno senza importo usa quello dell'anno precedente più vicino.
 */
@Service
@Transactional(readOnly = true)
public class QuotaAssociativaService {

    /** Importo iniziale, in vigore da diversi anni. */
    public static final BigDecimal IMPORTO_INIZIALE = new BigDecimal("15.00");

    private final QuotaAssociativaRepository repository;

    public QuotaAssociativaService(QuotaAssociativaRepository repository) {
        this.repository = repository;
    }

    /** Dal più recente. */
    public List<QuotaAssociativa> elenco() {
        return repository.findAllByOrderByAnnoDesc();
    }

    /** Importo dell'anno: il suo o quello dell'anno precedente più vicino; vuoto se non ce n'è nessuno. */
    public Optional<BigDecimal> importo(int anno) {
        return repository.findFirstByAnnoLessThanEqualOrderByAnnoDesc(anno).map(QuotaAssociativa::getImporto);
    }

    /** Se l'importo dell'anno è impostato apposta (non ripreso dall'anno precedente). */
    public boolean impostata(int anno) {
        return repository.findByAnno(anno).isPresent();
    }

    @Transactional
    public QuotaAssociativa salva(QuotaAssociativa quota) {
        if (quota.getAnno() == null || quota.getAnno() < 1900 || quota.getAnno() > 2200) {
            throw new IllegalArgumentException("Anno non valido");
        }
        if (quota.getImporto() == null || quota.getImporto().signum() < 0) {
            throw new IllegalArgumentException("Inserisci un importo non negativo");
        }
        repository.findByAnno(quota.getAnno()).filter(q -> !q.equals(quota)).ifPresent(q -> {
            throw new IllegalArgumentException("La quota del " + quota.getAnno() + " c'è già");
        });
        return repository.save(quota);
    }

    @Transactional
    public void elimina(Long id) {
        repository.deleteById(id);
    }

    /** All'avvio, a tabella vuota: {@link #IMPORTO_INIZIALE} per l'anno corrente. */
    @Transactional
    public void inizializzaSeVuoto(int annoCorrente) {
        if (repository.count() == 0) {
            repository.save(new QuotaAssociativa(annoCorrente, IMPORTO_INIZIALE));
        }
    }
}
