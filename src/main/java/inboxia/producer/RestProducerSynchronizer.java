package inboxia.producer;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

import org.jboss.logging.Logger;

import inboxia.common.ExceptionUtils;
import inboxia.outbox.OutboxEvent;
import inboxia.outbox.OutboxEventRepository;
import inboxia.outbox.OutboxEventType;
import io.quarkus.scheduler.Scheduled;
import io.quarkus.scheduler.ScheduledExecution;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

/**
 * Periodically checks for unprocessed REST-type OutboxEvents and sends them.
 */
@ApplicationScoped
public class RestProducerSynchronizer {

    private static final Logger log = Logger.getLogger(RestProducerSynchronizer.class);

    @Inject
    OutboxEventRepository repository;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    /**
     * Runs every 5 seconds to process unprocessed REST events.
     */
    @Scheduled(every = "5s")
    void syncOutbox() {
        List<OutboxEvent> pending = repository.findUnprocessedRestEventsOfType(OutboxEventType.REST);
        if (pending.isEmpty()) {
            return;
        }

        log.infof("🚀 Found %d unprocessed REST outbox events", pending.size());
        for (OutboxEvent event : pending) {
            try {
                processEvent(event);
            } catch (Exception e) {
                log.errorf(e, "❌ Failed to process outbox event ID %d", event.getId());
            }
        }
    }

    @Transactional
    void processEvent(OutboxEvent event) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(event.getAddress()))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(event.getPayload()))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                markProcessed(event);
                log.infof("✅ Successfully sent outbox event ID %d to %s", event.getId(), event.getAddress());
            } else {
                String message = "⚠️ Failed sending outbox event ID %d %s %s"
                        .formatted(event.getId(),
                        System.lineSeparator(),
                        "HTTP " + response.statusCode() + ": " + response.body());
                markFailed(event, new OutboxDeliveryException(message));
                log.info(message);
            }

        } catch (Exception e) {
            String message = "💥 Exception sending outbox event ID %s".formatted(event.getId());
            markFailed(event, new OutboxDeliveryException(message, e));
            log.errorf(e, "💥 Exception sending outbox event ID %d", event.getId());
        }
    }

    @Transactional
    void markProcessed(OutboxEvent event) {
        event.setProcessed(true);
        event.setFailure(null);
        repository.update(event.getId(), event);
    }

    @Transactional
    void markFailed(OutboxEvent event, Exception e) {
        event.setProcessed(false);
        event.setFailure(ExceptionUtils.toString(e));
        repository.update(event.getId(), event);
    }
}
