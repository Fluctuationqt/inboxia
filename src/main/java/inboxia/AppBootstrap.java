package inboxia;

import inboxia.processor.apis.DatabaseService;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;
import io.quarkus.runtime.Startup;

import inboxia.consumer.synchronizers.amqp.AmqpConsumerSynchronizer;

@Startup
@ApplicationScoped
public class AppBootstrap {

    private static final Logger log = Logger.getLogger(AppBootstrap.class);

    @Inject
    AmqpConsumerSynchronizer synchronizer;

    @Inject
    DatabaseService databaseService;

    @PostConstruct
    void init() {
        log.info("🚀 AppBootstrap initialized.");
        // Optionally call something if needed:
        // synchronizer.syncConsumers();
    }
}
