package inboxia.producer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

import org.jboss.logging.Logger;

import inboxia.common.ExceptionUtils;
import inboxia.outbox.OutboxEvent;
import inboxia.outbox.OutboxEventType;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class RestProducerSynchronizer {

    private static final Logger log = Logger.getLogger(RestProducerSynchronizer.class);
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @Scheduled(every = "5s")
    @Transactional
    void syncOutbox() {
        // get a small batch of pending events
        List<OutboxEvent> pending = OutboxEvent.find(
                        "processed = false and type = ?1 order by id asc",
                        OutboxEventType.REST)
                .page(0, 50)
                .list();

        if (pending.isEmpty()) {
            log.debug("No unprocessed outbox events");
            return;
        }

        log.infof("🚀 Processing %d REST outbox events", pending.size());
        for (OutboxEvent event : pending) {
            try {
                processEvent(event);
                event.setProcessed(true);
                event.setFailure(null);
            } catch (Exception e) {
                event.setProcessed(false);
                event.setFailure(ExceptionUtils.toString(e));
                log.errorf(e, "💥 Error sending outbox event ID %d", event.id);
            }
        }
        // ✅ No persist() needed; Quarkus will flush automatically on commit
    }

    private void processEvent(OutboxEvent event) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(event.getAddress()))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(event.getPayload()))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new OutboxDeliveryException(
                    "HTTP %d from %s: %s"
                            .formatted(response.statusCode(), event.getAddress(), response.body()));
        }

        log.infof("✅ Sent outbox event ID %d to %s", event.id, event.getAddress());
    }
}
