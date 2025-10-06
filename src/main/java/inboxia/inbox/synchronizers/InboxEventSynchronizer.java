package inboxia.consumer.synchronizers.rest;

import java.util.List;
import org.jboss.logging.Logger;

import inboxia.inbox.InboxEvent;
import inboxia.inbox.InboxEventService;
import inboxia.processor.ProcessorService;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class InboxEventSynchronizer {

    private static final Logger log = Logger.getLogger(InboxEventSynchronizer.class);

    @Inject
    InboxEventService inboxEventService;

    @Inject
    ProcessorService processorService;

    /**
     * Run every 5s to retry failed InboxEvents or run unprocessed inbox events.
     */
    @Scheduled(every = "5s")
    public void synchronize() {
        List<InboxEvent> failedEvents = inboxEventService.listFailedOrUnprocessed();

        if (failedEvents.isEmpty()) {
            log.debug("✅ No failed InboxEvents to retry");
            return;
        }

        log.infof("🔁 Retrying %d failed InboxEvents...", failedEvents.size());

        for (InboxEvent event : failedEvents) {
            log.infof("⚙️ Retrying InboxEvent ID %d (Consumer %d)", event.getId(), event.getConsumer());
            // Re-run all processors that consume this consumer ID
            processorService.runConsumingProcessors(event.getConsumer(), event);
        }
    }
}
