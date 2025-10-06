package inboxia.consumer;

import java.util.List;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class ConsumerService {

    @Inject
    ConsumerRepository repository;

    @Transactional
    public Consumer save(Consumer consumer) {
        repository.persist(consumer);
        return consumer;
    }

    public Optional<Consumer> findById(Long id) {
        return repository.findByIdOptional(id);
    }

    public List<Consumer> list() {
        return repository.listAll();
    }

    public List<Consumer> listByType(ConsumerType type) {
        return repository.find("type", type).list();
    }

    public Consumer get(Long id) {
        return repository.findByIdOptional(id).orElse(null);
    }

    @Transactional
    public Consumer update(Long id, Consumer consumerData) {
        Consumer existing = repository.findById(id);
        if (existing == null) return null;

        existing.setName(consumerData.getName());
        existing.setType(consumerData.getType());
        existing.setSettings(consumerData.getSettings());
        return existing;
    }

    @Transactional
    public boolean delete(Long id) {
        return repository.deleteById(id);
    }

    public List<Consumer> listPaged(int page, int size) {
        return repository.findAll()
                .page(page, size)
                .list();
    }

    public long countAll() {
        return repository.count();
    }
}