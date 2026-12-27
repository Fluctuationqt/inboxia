package inboxia.consumer.synchronizers.rest;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.jboss.logging.Logger;

import inboxia.consumer.Consumer;
import inboxia.consumer.ConsumerService;
import inboxia.consumer.ConsumerType;
import inboxia.inbox.InboxEvent;
import inboxia.inbox.InboxEventService;
import inboxia.processor.ProcessorService;
import io.vertx.core.Vertx;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.handler.BodyHandler;
import io.quarkus.scheduler.Scheduled;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class RestConsumerSynchronizer {

    private static final Logger log = Logger.getLogger(RestConsumerSynchronizer.class);

    @Inject
    Vertx vertx;

    @Inject
    Router router;

    @Inject
    ConsumerService consumerService;

    @Inject
    InboxEventService inboxEventService;

    @Inject
    ProcessorService processorService;

    // Consumer ID -> registered path
    private final Map<Long, String> activePaths = new ConcurrentHashMap<>();

    @PostConstruct
    void onStartup() {
        router.route().handler(BodyHandler.create());
        log.info("🚀 RestConsumerSynchronizer initialized and ready");
    }

    @Scheduled(every = "10s")
    void scheduledSync() {
        log.info("⏰ Scheduled sync for REST consumers");

        List<Consumer> dbConsumers = consumerService.listByType(ConsumerType.REST);
        syncConsumers(dbConsumers);
    }

    private void syncConsumers(List<Consumer> dbConsumers) {
        Set<Long> seenIds = new HashSet<>();

        for (Consumer consumer : dbConsumers) {
            seenIds.add(consumer.id);

            if (!activePaths.containsKey(consumer.id)) {
                String path = (String) consumer.getSettings().get("address");

                if (path == null || path.isBlank()) {
                    log.warnf("Consumer %s missing 'address' in settings", consumer.getName());
                    continue;
                }

                path = normalizePath(path);
                registerRoute(consumer.id, path, consumer);
            }
        }

        // Clean up stale consumers
        for (Long id : new HashSet<>(activePaths.keySet())) {
            if (!seenIds.contains(id)) {
                unregisterRoute(id);
            }
        }
    }

    private void registerRoute(Long consumerId, String path, Consumer consumer) {
        log.infof("🔌 Registering POST route '%s' for consumer %s", path, consumer.getName());
        router.post(path).handler(ctx -> handlePost(ctx, consumer));
        activePaths.put(consumerId, path);
    }

    private void unregisterRoute(Long consumerId) {
        String path = activePaths.remove(consumerId);
        if (path != null) {
            log.infof("❌ Unregistered route '%s' for consumer ID %d", path, consumerId);
        }
    }

    private void handlePost(RoutingContext ctx, Consumer consumer) {
        var rawBody = ctx.getBody();
        if (rawBody == null || rawBody.length() == 0) {
            ctx.response().setStatusCode(400).end("Empty body");
            return;
        }

        String path = ctx.normalisedPath();
        String bodyStr = rawBody.toString();

        log.infof("📥 Received REST message for consumer %s at %s", consumer.getName(), path);

        // Run persistence logic in a Vert.x worker thread
        vertx.<Void>executeBlocking(promise -> {
            try {
                InboxEvent event = InboxEvent.builder()
                        .consumer(consumer.id)
                        .address(path)
                        .payload(bodyStr)
                        .linkedEntities(Collections.emptyList())
                        .processed(false)
                        .failure(null)
                        .build();

                // ✅ Transaction happens inside this service method
                inboxEventService.save(event);

                // ✅ Ensure runSynchronizer runs inside a request context
                inboxEventService.runSynchronizer();

                promise.complete();
            } catch (Exception e) {
                log.error("❌ Failed to persist InboxEvent", e);
                promise.fail(e);
            }
        }, res -> {
            if (res.succeeded()) {
                ctx.response().setStatusCode(200).end("Message received");
            } else {
                ctx.response().setStatusCode(500).end("Failed to persist event");
            }
        });
    }

    private String normalizePath(String path) {
        path = path.trim();
        if (!path.startsWith("/")) path = "/" + path;
        if (path.endsWith("/") && path.length() > 1) path = path.substring(0, path.length() - 1);
        return path;
    }
}
