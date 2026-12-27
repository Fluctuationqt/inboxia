package inboxia.processor.apis.javascript;

import inboxia.processor.Processor;
import io.quarkus.arc.Arc;
import org.graalvm.polyglot.HostAccess;

import java.util.Map;

/**
 * The lightweight JS-facing proxy exposed as `outbox` inside JavaScript.
 * It delegates to the real Quarkus-managed service (JavascriptOutboxApi).
 */
public class JavascriptOutboxFacade {

    private final Processor processor;

    public JavascriptOutboxFacade(Processor processor) {
        this.processor = processor;
    }

    /**
     * Publishes an event to the outbox.
     * If the JS script did not specify a `processor`, we attach the current one automatically.
     */
    @HostAccess.Export
    public void publish(Map<String, Object> eventData) {
        if (processor == null) {
            throw new IllegalStateException("Processor context is missing in JavascriptOutboxFacade");
        }

        // Automatically attach processor details if not provided
        if (!eventData.containsKey("processor")) {
            eventData.put("processor", Map.of(
                    "id", processor.id,
                    "name", processor.getName(),
                    "consumer", processor.getConsumes() != null ? processor.getConsumes().id : null
            ));
        }

        Arc.container().instance(JavascriptOutboxApi.class).get().publish(eventData);
    }
}
