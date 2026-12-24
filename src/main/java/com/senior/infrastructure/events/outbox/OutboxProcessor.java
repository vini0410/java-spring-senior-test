package com.senior.infrastructure.events.outbox;

import com.senior.application.employee.interfaces.EmployeeEventPublisher;
import com.senior.domain.employee.EmployeeEvent;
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
    private final EmployeeEventPublisher publisher;
    private final TransactionTemplate transactions;

    public OutboxProcessor(OutboxEventRepository events, EmployeeEventPublisher publisher,
                           PlatformTransactionManager transactionManager) {
        this.events = events;
        this.publisher = publisher;
        this.transactions = new TransactionTemplate(transactionManager);
        this.transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public void process(String id, Instant now) {
        String token = transactions.execute(status -> events.findByIdForUpdate(id)
                .map(event -> event.claim(now)).orElse(null));
        if (token == null) return;

        try {
            EmployeeEvent event = transactions.execute(status -> events.findByIdForUpdate(id)
                    .filter(candidate -> candidate.ownsLease(token))
                    .map(OutboxEvent::event).orElse(null));
            if (event == null) return;
            publisher.publish(event);
            Boolean processed = transactions.execute(status -> {
                OutboxEvent current = events.findByIdForUpdate(id).orElseThrow();
                if (!current.ownsLease(token)) return false;
                current.complete(Instant.now());
                return true;
            });
            if (Boolean.TRUE.equals(processed)) LOG.info("Employee event published: eventId={}", id);
        } catch (RuntimeException failure) {
            transactions.executeWithoutResult(status -> events.findByIdForUpdate(id)
                    .filter(event -> event.ownsLease(token))
                    .ifPresent(event -> event.fail(Instant.now())));
            LOG.warn("Employee event processing failed: eventId={}", id);
        }
    }
}
