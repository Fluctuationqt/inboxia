package inboxia.processor;

import java.util.List;

import inboxia.inbox.InboxEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class ProcessorService {

    @Inject
    ProcessorRunner processorRunner;

    @Transactional
    public Processor save(Processor processor) {
        processor.persist();
        return processor;
    }

    public Processor getById(Long id) {
        return Processor.findById(id);
    }

    public List<Processor> list() {
        return Processor.listAll();
    }

    public List<Processor> listPaged(int page, int size) {
        return Processor.findAll()
                .page(page, size) // 0-based page index
                .list();
    }

    public long countAll() {
        return Processor.count();
    }

    @Transactional
    public Processor update(Long id, Processor updated) {
        Processor existing = Processor.findById(id);
        if (existing == null) {
            return null;
        }

        existing.setName(updated.getName());
        existing.setConsumes(updated.getConsumes());
        existing.setDefinition(updated.getDefinition());
        return existing;
    }

    @Transactional
    public boolean delete(Long id) {
        return Processor.deleteById(id);
    }

    public List<Processor> findWithConsumer(Long consumerId) {
        return Processor.findByConsumer(consumerId);
    }

    @Transactional
    public void runConsumingProcessors(Long consumerId, InboxEvent inboxEvent) {
        List<Processor> processors = Processor.findByConsumer(consumerId);
        processors.forEach(processor -> processorRunner.run(processor, inboxEvent));
    }
}
