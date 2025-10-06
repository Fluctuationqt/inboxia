package inboxia.inbox;

import java.util.List;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class InboxEventRepository {

    @PersistenceContext
    EntityManager em;

    @Transactional
    public InboxEvent save(InboxEvent event) {
        em.persist(event);
        return event;
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public Optional<InboxEvent> findById(Long id) {
        return Optional.ofNullable(em.find(InboxEvent.class, id));
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public List<InboxEvent> listAll() {
        return em.createQuery("SELECT e FROM InboxEvent e", InboxEvent.class)
                .getResultList();
    }

    @Transactional(Transactional.TxType.REQUIRES_NEW)
    public List<InboxEvent> listFailedOrUnprocessed() {
        return em.createQuery(
                "SELECT e FROM InboxEvent e WHERE e.failure IS NOT NULL OR e.processed = false",
                InboxEvent.class
        ).getResultList();
    }

    @Transactional
    public InboxEvent update(Long id, InboxEvent updatedData) {
        InboxEvent existing = em.find(InboxEvent.class, id);
        if (existing == null) {
            return null;
        }

        existing.setConsumer(updatedData.getConsumer());
        existing.setAddress(updatedData.getAddress());
        existing.setPayload(updatedData.getPayload());
        existing.setLinkedEntities(updatedData.getLinkedEntities());
        existing.setProcessed(updatedData.isProcessed());
        existing.setFailure(updatedData.getFailure());

        return existing;
    }

    @Transactional
    public boolean deleteById(Long id) {
        InboxEvent existing = em.find(InboxEvent.class, id);
        if (existing == null) {
            return false;
        }
        em.remove(existing);
        return true;
    }
}
