package inboxia.processor;

import java.util.List;
import java.util.Optional;

import inboxia.inbox.InboxEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class ProcessorService {

    @Inject
    ProcessorRepository repository;

    @Inject
    ProcessorRunner processorRunner;

    public Processor save(Processor processor) {
        return repository.save(processor);
    }

    public Optional<Processor> findById(Long id) {
        return repository.findById(id);
    }

    public Processor getById(Long id) {
        return repository.findById(id).orElse(null);
    }

    public List<Processor> list() {
        return repository.listAll();
    }

    public Processor update(Long id, Processor updated) {
        return repository.update(id, updated).orElse(null);
    }

    public boolean delete(Long id) {
        return repository.deleteById(id);
    }

    public List<Processor> findWithConsumer(Long consumerId) {
        return repository.findWithConsumer(consumerId);
    }

    @Transactional
    public void runConsumingProcessors(Long consumerId, InboxEvent inboxEvent) {
        var processors = findWithConsumer(consumerId);
        processors.forEach(processor -> processorRunner.run(processor.getId(), inboxEvent));
    }
}
