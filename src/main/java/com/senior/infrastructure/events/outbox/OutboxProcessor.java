package com.senior.infrastructure.events.outbox;

import com.senior.infrastructure.events.consumer.EmployeeEventListener;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class OutboxProcessor {
    private static final Logger LOG = LoggerFactory.getLogger(OutboxProcessor.class);
    private final OutboxEventRepository events;
    private final EmployeeEventListener consumer;
    private final TransactionTemplate transactions;

    public OutboxProcessor(OutboxEventRepository events, EmployeeEventListener consumer,
                           PlatformTransactionManager transactionManager) {
        this.events = events;
        this.consumer = consumer;
        this.transactions = new TransactionTemplate(transactionManager);
        this.transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public void process(String id, Instant now) {
        String token = transactions.execute(status -> events.findByIdForUpdate(id)
                .map(event -> event.claim(now)).orElse(null));
        if (token == null) return;

        try {
            Boolean processed = transactions.execute(status -> {
                OutboxEvent event = events.findByIdForUpdate(id).orElseThrow();
                if (!event.ownsLease(token)) return false;
                consumer.consume(event.event());
                event.complete(Instant.now());
                return true;
            });
            if (Boolean.TRUE.equals(processed)) LOG.info("Employee event processed: eventId={}", id);
        } catch (RuntimeException failure) {
            transactions.executeWithoutResult(status -> events.findByIdForUpdate(id)
                    .filter(event -> event.ownsLease(token))
                    .ifPresent(event -> event.fail(Instant.now())));
            LOG.warn("Employee event processing failed: eventId={}", id);
        }
    }
}
