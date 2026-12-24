package com.senior.infrastructure.events.outbox;

import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "outbox.polling.enabled", havingValue = "true", matchIfMissing = true)
class OutboxPolling {
    private static final Logger LOG = LoggerFactory.getLogger(OutboxPolling.class);
    private final OutboxEventRepository events;
    private final OutboxProcessor processor;

    OutboxPolling(OutboxEventRepository events, OutboxProcessor processor) {
        this.events = events;
        this.processor = processor;
    }

    @Scheduled(fixedDelay = 1000)
    void poll() {
        try {
            Instant now = Instant.now();
            List<String> ids = events.findEligible(
                    List.of(OutboxEvent.State.PENDING, OutboxEvent.State.PROCESSING), now, PageRequest.of(0, 20));
            for (String id : ids) {
                processor.process(id, Instant.now());
            }
        } catch (RuntimeException failure) {
            LOG.error("Employee outbox polling failed");
        }
    }
}
