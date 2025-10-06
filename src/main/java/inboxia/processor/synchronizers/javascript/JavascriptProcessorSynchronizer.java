package inboxia.processor.synchronizers.javascript;

import java.util.List;
import org.jboss.logging.Logger;

import inboxia.processor.Processor;
import inboxia.processor.ProcessorRunner;
import inboxia.processor.ProcessorService;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class JavascriptProcessorSynchronizer {

    private static final Logger log = Logger.getLogger(JavascriptProcessorSynchronizer.class);

    @Inject
    ProcessorService processorService;

    @Inject
    ProcessorRunner processorRunner;

    @Scheduled(every = "5s")
    void runDefinitions() {
        log.info("⏰ ProcessorSynchronizer running all processor definitions");

        List<Processor> processors = processorService.list();

        for (Processor processor : processors) {
            String definition = processor.getDefinition();
            Long id = processor.getId();

            processorRunner.updateScript(id, definition);

            if (definition == null || definition.isBlank()) {
                log.warnf("Processor %s (%d) has empty definition, skipping run", processor.getName(), id);
                continue;
            }
            log.infof("Processor %s (%d) definition cached/updated", processor.getName(), id);
        }
    }
}
