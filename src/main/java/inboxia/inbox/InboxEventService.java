package inboxia.inbox;

import java.util.List;
import java.util.Optional;

import inboxia.consumer.synchronizers.rest.InboxEventSynchronizer;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class InboxEventService {

    @Inject
    InboxEventRepository repository;

    @Inject
    InboxEventSynchronizer inboxEventSynchronizer;

    public InboxEvent save(InboxEvent event) {
        return repository.save(event);
    }

    public Optional<InboxEvent> findById(Long id) {
        return repository.findById(id);
    }

    public List<InboxEvent> list() {
        return repository.listAll();
    }

    public List<InboxEvent> listFailedOrUnprocessed() {
        return repository.listFailedOrUnprocessed();
    }

    public InboxEvent get(Long id) {
        return repository.findById(id).orElse(null);
    }

    public InboxEvent update(Long id, InboxEvent event) {
        return repository.update(id, event);
    }

    public boolean delete(Long id) {
        return repository.deleteById(id);
    }

    public void runSynchronizer() {
        inboxEventSynchronizer.synchronize();
    }
}
