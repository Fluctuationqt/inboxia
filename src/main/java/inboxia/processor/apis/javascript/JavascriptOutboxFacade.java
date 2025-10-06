package inboxia.processor.apis.javascript;

import io.quarkus.arc.Arc;
import org.graalvm.polyglot.HostAccess;

import java.util.Map;

/**
 * The lightweight JS-facing proxy exposed as `outbox` inside JavaScript.
 * It delegates to the real Quarkus-managed service (JavascriptOutboxApi).
 */
public class JavascriptOutboxFacade {
    private final Long currentProcessorId;

    public JavascriptOutboxFacade(Long currentProcessorId) {
        this.currentProcessorId = currentProcessorId;
    }

    @HostAccess.Export
    public void publish(Map<String, Object> eventData) {
        if (!eventData.containsKey("processor") && currentProcessorId != null) {
            eventData.put("processor", currentProcessorId);
        }
        Arc.container().instance(JavascriptOutboxApi.class).get().publish(eventData);
    }
}
