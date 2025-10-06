package inboxia.processor.apis.javascript;

import inboxia.outbox.OutboxEvent;
import inboxia.outbox.OutboxEventRepository;
import inboxia.outbox.OutboxEventType;
import io.quarkus.arc.Unremovable;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.graalvm.polyglot.HostAccess;

import java.util.Map;

/**
 * The CDI-managed backend implementation of the outbox publish API.
 */
@ApplicationScoped
@Unremovable
public class JavascriptOutboxApi {

    @Inject
    OutboxEventRepository outboxEventRepository;

    @HostAccess.Export
    @Transactional
    public void publish(Map<String, Object> eventData) {
        if (eventData == null) {
            throw new IllegalArgumentException("outbox.publish() requires an event object");
        }

        Long processor = eventData.containsKey("processor")
                ? Long.valueOf(eventData.get("processor").toString())
                : null;
        String address = (String) eventData.get("address");
        String payload = (String) eventData.get("payload");
        String typeStr = eventData.containsKey("type")
                ? eventData.get("type").toString()
                : "REST";

        if (processor == null || address == null || payload == null) {
            throw new IllegalArgumentException("Missing required fields: processor, address, payload");
        }

        OutboxEventType type;
        try {
            type = OutboxEventType.valueOf(typeStr.toUpperCase());
        } catch (Exception e) {
            type = OutboxEventType.REST;
        }

        OutboxEvent event = OutboxEvent.builder()
                .processor(processor)
                .address(address)
                .payload(payload)
                .type(type)
                .processed(false)
                .build();

        outboxEventRepository.save(event);
    }
}
