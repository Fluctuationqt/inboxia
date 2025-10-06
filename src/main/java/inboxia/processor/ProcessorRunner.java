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
import inboxia.processor.apis.javascript.JavascriptDatabaseApi;
import inboxia.processor.apis.javascript.JavascriptDatabaseFacade;
import inboxia.processor.apis.javascript.JavascriptOutboxFacade;
import io.agroal.api.AgroalDataSource;
import io.quarkus.arc.Arc;
import io.quarkus.arc.ClientProxy;
import io.quarkus.arc.InstanceHandle;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class ProcessorRunner {

    private static final Logger log = Logger.getLogger(ProcessorRunner.class);

    private final Map<Long, Source> processorIdScriptCache = new ConcurrentHashMap<>();

    @Inject
    ObjectMapper objectMapper;

    @Inject
    InboxEventService inboxEventService;

    /**
     * Cache or update the script for a processor.
     */
    public void updateScript(Long processorId, String script) {
        if (script == null || script.isBlank()) {
            processorIdScriptCache.remove(processorId);
            log.infof("Removed script for processor %d from cache", processorId);
            return;
        }

        try {
            Source compiledSource = Source.newBuilder("js", script, "processor-" + processorId).buildLiteral();
            processorIdScriptCache.put(processorId, compiledSource);
            log.infof("Cached script for processor %d", processorId);
        } catch (Exception e) {
            log.errorf(e, "Failed to compile script for processor %d", processorId);
            processorIdScriptCache.remove(processorId);
        }
    }

    /**
     * Run the cached script for the given processor ID, injecting 'payload' variable.
     * @param processorId processor to run
     * @param payload a string input available in JS as variable `payload`
     * @return result of script execution as String, or null if no script found or error
     */
    public String run(Long processorId, InboxEvent inboxEvent) {
        Source source = processorIdScriptCache.get(processorId);
        if (source == null) {
            log.warnf("No script cached for processor %d", processorId);
            return null;
        }

        try (Context context = Context.newBuilder("js")
                .allowHostAccess(HostAccess.ALL)
                .allowHostClassLookup(s -> true)
                .build()
        ) {

            // Expose InboxEvent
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

            // Expose DB API
            context.getBindings("js").putMember("db", new JavascriptDatabaseFacade());

            // Expose Outbox API
            context.getBindings("js").putMember("outbox", new JavascriptOutboxFacade(processorId));

            Value result = context.eval(source);
            markProcessed(inboxEvent);
            return result == null ? null : result.toString();

        } catch (Exception e) {
            log.errorf(e, "Error running script for processor %d", processorId);
            markFailed(inboxEvent, e);
            return null;
        }
    }

    private void markProcessed(InboxEvent inboxEvent) {
        inboxEvent.setFailure(null);
        inboxEvent.setProcessed(true);
        inboxEventService.update(inboxEvent.getId(), inboxEvent);
    }

    private void markFailed(InboxEvent inboxEvent, Exception e) {
        inboxEvent.setFailure(ExceptionUtils.toString(e));
        inboxEvent.setProcessed(false);
        inboxEventService.update(inboxEvent.getId(), inboxEvent);
    }
}
