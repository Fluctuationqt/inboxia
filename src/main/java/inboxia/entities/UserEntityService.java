package inboxia.entities;

import inboxia.common.PaginatedResponse;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.util.List;

@ApplicationScoped
public class UserEntityService {

    @Transactional
    public UserEntity save(UserEntity entity) {
        entity.persist();
        return entity;
    }

    public List<UserEntity> listAll() {
        return UserEntity.listAll();
    }

    public UserEntity get(Long id) {
        return UserEntity.findById(id);
    }

    @Transactional
    public UserEntity update(Long id, UserEntity updated) {
        UserEntity existing = UserEntity.findById(id);
        if (existing == null) return null;

        existing.setName(updated.getName());
        existing.setDefinition(updated.getDefinition());
        existing.setSynced(false);
        return existing;
    }

    @Transactional
    public boolean delete(Long id) {
        return UserEntity.deleteById(id);
    }

    public PaginatedResponse<UserEntity> listPaged(int page, int size) {
        List<UserEntity> items = UserEntity.listPaged(page - 1, size);
        long total = UserEntity.countAll();
        return new PaginatedResponse<>(items, total, page, size);
    }

    @Transactional
    public void markSynced(UserEntity ue) {
        ue.setSynced(true);
        ue.persist();
    }

    @Transactional
    public void updateNoResync(Long id, UserEntity ue) {
        UserEntity existing = UserEntity.findById(id);
        if (existing != null) {
            existing.setSynced(true);
        }
    }
}
