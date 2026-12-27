package inboxia.outbox;

import inboxia.common.PaginatedResponse;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.util.List;

@ApplicationScoped
public class OutboxEventService {

    @Transactional
    public OutboxEvent save(OutboxEvent event) {
        event.persist();
        return event;
    }

    public OutboxEvent get(Long id) {
        return OutboxEvent.findById(id);
    }

    public PaginatedResponse<OutboxEvent> listPaged(int page, int size) {
        List<OutboxEvent> items = OutboxEvent.listPaged(page - 1, size);
        long total = OutboxEvent.countAll();
        return new PaginatedResponse<>(items, total, page, size);
    }

    public List<OutboxEvent> findUnprocessedOfType(OutboxEventType type) {
        return OutboxEvent.findUnprocessedOfType(type);
    }

    @Transactional
    public OutboxEvent update(Long id, OutboxEvent updated) {
        OutboxEvent existing = OutboxEvent.findById(id);
        if (existing == null) return null;

        existing.setProcessor(updated.getProcessor());
        existing.setAddress(updated.getAddress());
        existing.setPayload(updated.getPayload());
        existing.setType(updated.getType());
        existing.setProcessed(updated.isProcessed());
        existing.setFailure(updated.getFailure());
        return existing;
    }

    @Transactional
    public boolean delete(Long id) {
        return OutboxEvent.deleteById(id);
    }
}
