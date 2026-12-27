package inboxia.processor;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.HostAccess;
import org.graalvm.polyglot.Source;
import org.graalvm.polyglot.Value;
import org.jboss.logging.Logger;

import com.fasterxml.jackson.databind.ObjectMapper;
import inboxia.common.ExceptionUtils;
import inboxia.inbox.InboxEvent;
import inboxia.inbox.InboxEventService;
import inboxia.processor.apis.javascript.JavascriptDatabaseFacade;
import inboxia.processor.apis.javascript.JavascriptOutboxFacade;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class ProcessorRunner {

    private static final Logger log = Logger.getLogger(ProcessorRunner.class);

    // Cache compiled JavaScript sources by processor ID
    private final Map<Long, Source> processorScriptCache = new ConcurrentHashMap<>();

    @Inject
    ObjectMapper objectMapper;

    @Inject
    InboxEventService inboxEventService;

    /**
     * Cache or update the script for a processor.
     */
    public void updateScript(Processor processor) {
        Long id = processor.id;
        String script = processor.getDefinition();

        if (script == null || script.isBlank()) {
            processorScriptCache.remove(id);
            log.infof("🗑️ Removed script for processor %d (%s)", id, processor.getName());
            return;
        }

        try {
            Source compiledSource = Source.newBuilder("js", script, "processor-" + id).buildLiteral();
            processorScriptCache.put(id, compiledSource);
            log.infof("✅ Cached script for processor %d (%s)", id, processor.getName());
        } catch (Exception e) {
            log.errorf(e, "❌ Failed to compile script for processor %d (%s)", id, processor.getName());
            processorScriptCache.remove(id);
        }
    }

    /**
     * Run the cached script for the given processor, injecting `inboxEvent` and APIs.
     */
    public String run(Processor processor, InboxEvent inboxEvent) {
        Source source = processorScriptCache.get(processor.id);
        if (source == null) {
            log.warnf("⚠️ No cached script for processor %d (%s)", processor.id, processor.getName());
            return null;
        }

        try (Context context = Context.newBuilder("js")
                .allowHostAccess(HostAccess.ALL)
                .allowHostClassLookup(s -> true)
                .build()) {

            // Expose InboxEvent as JS object
            context.getBindings("js").putMember(
                    "inboxEvent",
                    objectMapper.convertValue(inboxEvent, Map.class)
            );

            context.eval("js", """
                function javaMapToObject(map) {
                    const obj = {};
                    for (const entry of map.entrySet()) {
                        obj[entry.getKey()] = entry.getValue();
                    }
                    return obj;
                }
                inboxEvent = javaMapToObject(inboxEvent);
            """);

            // Expose APIs
            context.getBindings("js").putMember("db", new JavascriptDatabaseFacade());
            context.getBindings("js").putMember("outbox", new JavascriptOutboxFacade(processor));

            // Execute
            Value result = context.eval(source);

            markProcessed(inboxEvent);
            return result == null ? null : result.toString();

        } catch (Exception e) {
            log.errorf(e, "❌ Error running script for processor %d (%s)", processor.id, processor.getName());
            markFailed(inboxEvent, e);
            return null;
        }
    }

    private void markProcessed(InboxEvent inboxEvent) {
        inboxEvent.setFailure(null);
        inboxEvent.setProcessed(true);
        inboxEventService.update(inboxEvent.id, inboxEvent);
    }

    private void markFailed(InboxEvent inboxEvent, Exception e) {
        inboxEvent.setFailure(ExceptionUtils.toString(e));
        inboxEvent.setProcessed(false);
        inboxEventService.update(inboxEvent.id, inboxEvent);
    }
}
