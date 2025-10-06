package inboxia.consumer;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class ConsumerRepository implements PanacheRepository<Consumer> {
}
