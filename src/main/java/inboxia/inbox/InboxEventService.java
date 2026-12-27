package inboxia.inbox;

import java.util.List;

import inboxia.consumer.synchronizers.rest.InboxEventSynchronizer;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class InboxEventService {

    @Inject
    InboxEventSynchronizer synchronizer;

    public List<InboxEvent> listPaged(int page, int size) {
        return InboxEvent.findAll().page(page - 1, size).list();
    }

    public long countAll() {
        return InboxEvent.count();
    }

    @Transactional
    public InboxEvent save(InboxEvent event) {
        event.persist();
        return event;
    }

    @Transactional
    public InboxEvent update(Long id, InboxEvent data) {
        InboxEvent existing = InboxEvent.findById(id);
        if (existing == null) return null;

        existing.setConsumer(data.getConsumer());
        existing.setAddress(data.getAddress());
        existing.setPayload(data.getPayload());
        existing.setLinkedEntities(data.getLinkedEntities());
        existing.setProcessed(data.isProcessed());
        existing.setFailure(data.getFailure());
        return existing;
    }

    @Transactional
    public boolean delete(Long id) {
        return InboxEvent.deleteById(id);
    }

    public List<InboxEvent> listFailedOrUnprocessed() {
        return InboxEvent.failedOrUnprocessed();
    }

    @Transactional
    public void runSynchronizer() {
        synchronizer.synchronize();
    }
}
