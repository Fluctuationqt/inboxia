package inboxia.entities;

import java.util.List;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class UserEntityRepository {

    @PersistenceContext
    EntityManager em;

    /**
     * Save or update an entity.
     * If the entity is new (id == null) → persist.
     * Otherwise → merge.
     */
    @Transactional
    public UserEntity save(UserEntity entity) {
        if (entity.getId() == null) {
            em.persist(entity);
            return entity;
        } else {
            return em.merge(entity);
        }
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public Optional<UserEntity> findById(Long id) {
        return Optional.ofNullable(em.find(UserEntity.class, id));
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public List<UserEntity> listAll() {
        return em.createQuery("SELECT u FROM UserEntity u", UserEntity.class)
                .getResultList();
    }

    @Transactional
    public Optional<UserEntity> update(Long id, UserEntity updatedData) {
        UserEntity existing = em.find(UserEntity.class, id);
        if (existing == null) return Optional.empty();

        existing.setName(updatedData.getName());
        existing.setDefinition(updatedData.getDefinition());
        existing.setSynced(updatedData.isSynced());

        return Optional.of(existing);
    }


    @Transactional
    public boolean deleteById(Long id) {
        UserEntity existing = em.find(UserEntity.class, id);
        if (existing == null) return false;
        em.remove(existing);
        return true;
    }
}
