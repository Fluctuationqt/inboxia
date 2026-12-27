package inboxia.consumer.synchronizers.amqp;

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
import io.quarkus.runtime.Startup;
import io.quarkus.scheduler.Scheduled;
import io.vertx.amqp.AmqpClient;
import io.vertx.amqp.AmqpClientOptions;
import io.vertx.amqp.AmqpConnection;
import io.vertx.amqp.AmqpReceiver;
import io.vertx.core.Vertx;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import static io.quarkus.scheduler.Scheduled.ConcurrentExecution.SKIP;

@Startup
@Singleton
public class AmqpConsumerSynchronizer {

    private static final Logger log = Logger.getLogger(AmqpConsumerSynchronizer.class);

    private final Map<Long, AmqpReceiver> activeConsumers = new ConcurrentHashMap<>();

    @Inject
    Vertx vertx;

    @Inject
    ConsumerService consumerService;

    @Inject
    InboxEventService inboxEventService;

    @Inject
    ProcessorService processorService;

    @PostConstruct
    void onStartup() {
        log.info("🚀 AmqpConsumerSynchronizer initialized");
    }

    @Scheduled(every = "10s", delayed = "10s", concurrentExecution = SKIP)
    void scheduledSync() {
        log.info("⏰ Scheduled sync for AMQP consumers");
        List<Consumer> dbConsumers = consumerService.listByType(ConsumerType.AMQP);
        syncConsumers(dbConsumers);
    }

    private void syncConsumers(List<Consumer> dbConsumers) {
        Set<Long> currentConsumerIds = new HashSet<>();

        for (Consumer consumer : dbConsumers) {
            currentConsumerIds.add(consumer.id);
            if (!activeConsumers.containsKey(consumer.id)) {
                startConsumer(consumer);
            }
        }

        stopRemovedConsumers(currentConsumerIds);
    }

    private void startConsumer(Consumer consumer) {
        try {
            AmqpClient client = createAmqpClient(consumer);
            connectAndCreateReceiver(client, consumer);
        } catch (Exception e) {
            log.errorf(e, "❌ Failed to start consumer %s", consumer.getName());
        }
    }

    private AmqpClient createAmqpClient(Consumer consumer) {
        String host = (String) consumer.getSettings().get("host");
        String user = (String) consumer.getSettings().get("user");
        String pass = (String) consumer.getSettings().get("pass");

        AmqpClientOptions options = new AmqpClientOptions()
                .setHost(host)
                .setUsername(user)
                .setPassword(pass)
                .setPort(5672)
                .setReconnectAttempts(5)
                .setReconnectInterval(2000)
                .setContainerId("dynamic-consumer-" + consumer.id);

        return AmqpClient.create(vertx, options);
    }

    private void connectAndCreateReceiver(AmqpClient client, Consumer consumer) {
        String queueName = (String) consumer.getSettings().get("queue");

        client.connect(connectResult -> {
            if (connectResult.succeeded()) {
                AmqpConnection connection = connectResult.result();

                connection.createReceiver(queueName, receiverResult -> {
                    if (receiverResult.succeeded()) {
                        AmqpReceiver receiver = receiverResult.result();
                        setupReceiverHandler(receiver, consumer);
                        activeConsumers.put(consumer.id, receiver);
                        log.infof("✅ AMQP receiver started for queue %s (consumer: %s)", queueName, consumer.getName());
                    } else {
                        log.error("❌ Failed to create receiver: " + receiverResult.cause().getMessage());
                    }
                });
            } else {
                log.error("❌ Failed to connect AMQP client: " + connectResult.cause().getMessage());
            }
        });
    }

    private void setupReceiverHandler(AmqpReceiver receiver, Consumer consumer) {
        receiver.handler(msg -> {
            String body = msg.bodyAsString();
            log.infof("📥 Message received for consumer %s: %s", consumer.getName(), body);

            // Process inside a worker thread (to avoid blocking event loop)
            vertx.<Void>executeBlocking(promise -> {
                try {
                    InboxEvent event = InboxEvent.builder()
                            .consumer(consumer.id)
                            .address(consumer.getSettings().get("host") + "/" + consumer.getSettings().get("queue"))
                            .payload(body)
                            .linkedEntities(Collections.emptyList())
                            .processed(false)
                            .failure(null)
                            .build();

                    // ✅ Ensure new insert
                    event.id = null;

                    // ✅ Use @Transactional service method for JPA context
                    inboxEventService.save(event);

                    // Optionally trigger processors
                    processorService.runConsumingProcessors(consumer.id, event);

                    promise.complete();
                } catch (Exception e) {
                    log.errorf(e, "❌ Failed to persist InboxEvent for consumer %s", consumer.getName());
                    promise.fail(e);
                }
            });
        });
    }

    private void stopRemovedConsumers(Set<Long> currentConsumerIds) {
        activeConsumers.keySet().removeIf(id -> {
            if (!currentConsumerIds.contains(id)) {
                AmqpReceiver receiver = activeConsumers.remove(id);
                if (receiver != null) {
                    receiver.close();
                    log.infof("🛑 Stopped AMQP receiver for consumer ID %d", id);
                }
                return true;
            }
            return false;
        });
    }
}
