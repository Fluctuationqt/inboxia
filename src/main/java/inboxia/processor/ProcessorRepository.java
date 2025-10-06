package inboxia.processor;

import java.util.List;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class ProcessorRepository {

    @PersistenceContext
    EntityManager em;

    @Transactional
    public Processor save(Processor processor) {
        em.persist(processor);
        return processor;
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public Optional<Processor> findById(Long id) {
        return Optional.ofNullable(em.find(Processor.class, id));
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public List<Processor> listAll() {
        return em.createQuery("SELECT p FROM Processor p", Processor.class)
                .getResultList();
    }

    @Transactional
    public Optional<Processor> update(Long id, Processor updated) {
        Processor existing = em.find(Processor.class, id);
        if (existing == null) {
            return Optional.empty();
        }

        existing.setName(updated.getName());
        existing.setConsumes(updated.getConsumes());
        existing.setDefinition(updated.getDefinition());
        return Optional.of(existing);
    }

    @Transactional
    public boolean deleteById(Long id) {
        Processor existing = em.find(Processor.class, id);
        if (existing == null) return false;
        em.remove(existing);
        return true;
    }

    public List<Processor> findWithConsumer(Long consumerId) {
        return em.createQuery(
                        "SELECT p FROM Processor p WHERE p.consumes.id = :consumerId", Processor.class)
                .setParameter("consumerId", consumerId)
                .getResultList();
    }
}
