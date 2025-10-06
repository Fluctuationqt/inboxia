package inboxia.outbox;

import java.util.List;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class OutboxEventRepository {

    @PersistenceContext
    EntityManager em;

    @Transactional
    public OutboxEvent save(OutboxEvent event) {
        if (event.getId() == null) {
            em.persist(event);
            return event;
        } else {
            return em.merge(event);
        }
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public Optional<OutboxEvent> findById(Long id) {
        return Optional.ofNullable(em.find(OutboxEvent.class, id));
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public List<OutboxEvent> findUnprocessedRestEventsOfType(OutboxEventType type) {
        return em.createQuery(
                        "SELECT e FROM OutboxEvent e WHERE e.processed = false AND e.type = :type ORDER BY e.id ASC",
                        OutboxEvent.class)
                .setParameter("type", type)
                .setMaxResults(50) // limit batch size
                .getResultList();
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public List<OutboxEvent> listAll() {
        return em.createQuery("SELECT e FROM OutboxEvent e", OutboxEvent.class)
                .getResultList();
    }

    @Transactional
    public OutboxEvent update(Long id, OutboxEvent updatedData) {
        OutboxEvent existing = em.find(OutboxEvent.class, id);
        if (existing == null) return null;

        existing.setProcessor(updatedData.getProcessor());
        existing.setAddress(updatedData.getAddress());
        existing.setPayload(updatedData.getPayload());
        existing.setType(updatedData.getType());
        existing.setProcessed(updatedData.isProcessed());
        existing.setFailure(updatedData.getFailure());

        return existing;
    }

    @Transactional
    public boolean deleteById(Long id) {
        OutboxEvent existing = em.find(OutboxEvent.class, id);
        if (existing == null) return false;
        em.remove(existing);
        return true;
    }
}
