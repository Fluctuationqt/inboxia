package inboxia.consumer;

import java.util.List;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class ConsumerService {

    @Transactional
    public Consumer save(Consumer consumer) {
        consumer.persist();
        return consumer;
    }

    public Consumer get(Long id) {
        return Consumer.findById(id);
    }

    public List<Consumer> listAll() {
        return Consumer.listAll();
    }

    public List<Consumer> listByType(ConsumerType type) {
        return Consumer.list("type", type);
    }

    @Transactional
    public Consumer update(Long id, Consumer updated) {
        Consumer existing = Consumer.findById(id);
        if (existing == null) return null;

        existing.setName(updated.getName());
        existing.setType(updated.getType());
        existing.setSettings(updated.getSettings());
        return existing;
    }

    @Transactional
    public boolean delete(Long id) {
        return Consumer.deleteById(id);
    }

    public List<Consumer> listPaged(int page, int size) {
        return Consumer.findAll().page(page, size).list();
    }

    public long countAll() {
        return Consumer.count();
    }
}
