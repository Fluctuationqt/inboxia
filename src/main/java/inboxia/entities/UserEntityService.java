package inboxia.entities;

import java.util.List;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class UserEntityService {

    @Inject
    UserEntityRepository repository;

    public UserEntity save(UserEntity entity) {
        return repository.save(entity);
    }

    public List<UserEntity> list() {
        return repository.listAll();
    }

    public Optional<UserEntity> findById(Long id) {
        return repository.findById(id);
    }

    public UserEntity get(Long id) {
        return repository.findById(id).orElse(null);
    }

    public UserEntity update(Long id, UserEntity entity) {
        return repository.update(id, entity)
                .map(updated -> {
                    updated.setSynced(false); // mark for resync
                    return updated;
                })
                .orElse(null);
    }

    public boolean delete(Long id) {
        return repository.deleteById(id);
    }

    public void updateNoResync(Long id, UserEntity ue) {
        ue.setSynced(true);
        repository.update(id, ue);
    }
}
