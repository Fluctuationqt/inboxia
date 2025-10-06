package inboxia.outbox;

import java.util.List;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class OutboxEventService {

    @Inject
    OutboxEventRepository repository;

    public OutboxEvent save(OutboxEvent event) {
        return repository.save(event);
    }

    public Optional<OutboxEvent> findById(Long id) {
        return repository.findById(id);
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public List<OutboxEvent> findUnprocessedRestEvents(OutboxEventType type) {
        return repository.findUnprocessedRestEventsOfType(type);
    }

    public List<OutboxEvent> list() {
        return repository.listAll();
    }

    public OutboxEvent get(Long id) {
        return repository.findById(id).orElse(null);
    }

    public OutboxEvent update(Long id, OutboxEvent event) {
        return repository.update(id, event);
    }

    public boolean delete(Long id) {
        return repository.deleteById(id);
    }
}
