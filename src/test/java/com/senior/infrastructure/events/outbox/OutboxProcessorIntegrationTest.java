package com.senior.infrastructure.events.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.senior.application.employee.interfaces.EmployeeEventPublisher;
import com.senior.domain.employee.EmployeeCreatedEvent;
import com.senior.domain.employee.EmployeeEvent;
import com.senior.domain.employee.EmployeeStatus;
import com.senior.domain.employee.EmployeeStatusChangedEvent;
import com.senior.infrastructure.events.consumer.EmployeeHistoryRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(properties = {"outbox.polling.enabled=false", "spring.kafka.listener.auto-startup=false"})
class OutboxProcessorIntegrationTest {
    @Autowired OutboxEventRepository outbox;
    @Autowired EmployeeHistoryRepository history;
    @Autowired OutboxProcessor processor;
    @Autowired TransactionTemplate transactions;
    @Autowired JdbcTemplate jdbc;
    @MockBean EmployeeEventPublisher publisher;

    @BeforeEach
    void clean() {
        history.deleteAll();
        outbox.deleteAll();
    }

    @Test
    void publishesBothEventTypesAndMarksThemProcessed() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        EmployeeEvent created = new EmployeeCreatedEvent(1L, now);
        EmployeeEvent changed = new EmployeeStatusChangedEvent(1L, now, EmployeeStatus.ACTIVE, EmployeeStatus.INACTIVE);
        outbox.saveAndFlush(new OutboxEvent(created));
        outbox.saveAndFlush(new OutboxEvent(changed));

        processor.process(created.eventId().toString(), now.plusSeconds(1));
        processor.process(changed.eventId().toString(), now.plusSeconds(1));
        assertThat(outbox.findById(changed.eventId().toString()).orElseThrow().getState())
                .isEqualTo(OutboxEvent.State.PROCESSED);
        verify(publisher).publish(created);
        verify(publisher).publish(changed);
        assertThat(history.count()).isZero();
        assertThat(outbox.findById(created.eventId().toString()).orElseThrow().getState())
                .isEqualTo(OutboxEvent.State.PROCESSED);
    }

    @Test
    void limitsAttemptsAndDoesNotRetryBeforeDelay() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        EmployeeEvent event = new EmployeeCreatedEvent(1L, now);
        String id = event.eventId().toString();
        outbox.saveAndFlush(new OutboxEvent(event));
        doThrow(new IllegalStateException("synthetic-secret")).when(publisher).publish(any());

        processor.process(id, now.plusSeconds(1));
        assertThat(outbox.findById(id).orElseThrow().getState()).isEqualTo(OutboxEvent.State.PENDING);
        assertThat(outbox.findById(id).orElseThrow().getNextAttemptAt()).isAfter(now.plusSeconds(29));
        processor.process(id, now.plusSeconds(2));
        assertThat(outbox.findById(id).orElseThrow().getAttempts()).isEqualTo(1);
        processor.process(id, now.plusSeconds(31));
        processor.process(id, now.plusSeconds(62));
        processor.process(id, now.plusSeconds(120));

        OutboxEvent failed = outbox.findById(id).orElseThrow();
        assertThat(failed.getState()).isEqualTo(OutboxEvent.State.FAILED);
        assertThat(failed.getAttempts()).isEqualTo(3);
        assertThat(history.count()).isZero();

        assertThat(jdbc.update("update outbox_events set state = 'PENDING', attempts = 0, "
                + "next_attempt_at = current_timestamp, lease_token = null where event_id = ? and state = 'FAILED'", id))
                .isEqualTo(1);
        doNothing().when(publisher).publish(any());
        processor.process(id, now.plusSeconds(121));
        assertThat(history.count()).isZero();
        assertThat(outbox.findById(id).orElseThrow().getState()).isEqualTo(OutboxEvent.State.PROCESSED);
    }

    @Test
    void stalePublisherCannotCompleteAReclaimedLease() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        EmployeeEvent event = new EmployeeCreatedEvent(1L, now);
        String id = event.eventId().toString();
        outbox.saveAndFlush(new OutboxEvent(event));
        doAnswer(invocation -> {
            transactions.executeWithoutResult(status ->
                    outbox.findByIdForUpdate(id).orElseThrow().claim(now.plusSeconds(32)));
            return null;
        }).when(publisher).publish(any());

        processor.process(id, now.plusSeconds(1));
        assertThat(history.count()).isZero();
        assertThat(outbox.findById(id).orElseThrow().getState()).isEqualTo(OutboxEvent.State.PROCESSING);
        assertThat(outbox.findById(id).orElseThrow().getAttempts()).isEqualTo(2);
    }

    @Test
    void recoversExpiredLeaseAfterInterruptedProcessing() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        EmployeeEvent event = new EmployeeCreatedEvent(1L, now);
        String id = event.eventId().toString();
        outbox.saveAndFlush(new OutboxEvent(event));
        transactions.executeWithoutResult(status -> outbox.findByIdForUpdate(id).orElseThrow().claim(now.plusSeconds(1)));

        processor.process(id, now.plusSeconds(30));
        assertThat(history.count()).isZero();
        processor.process(id, now.plusSeconds(32));
        verify(publisher).publish(event);
        assertThat(outbox.findById(id).orElseThrow().getAttempts()).isEqualTo(2);
    }

    @Test
    void pollingProcessesAnEligibleEvent() {
        EmployeeEvent event = new EmployeeCreatedEvent(1L, Instant.now().truncatedTo(ChronoUnit.MICROS).minusSeconds(1));
        outbox.saveAndFlush(new OutboxEvent(event));

        new OutboxPolling(outbox, processor).poll();

        verify(publisher).publish(event);
        assertThat(outbox.findById(event.eventId().toString()).orElseThrow().getState())
                .isEqualTo(OutboxEvent.State.PROCESSED);
    }

    @Test
    void expiredThirdLeaseIsMarkedFailedWithoutFourthAttempt() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        EmployeeEvent event = new EmployeeCreatedEvent(1L, now);
        String id = event.eventId().toString();
        outbox.saveAndFlush(new OutboxEvent(event));
        for (int seconds : new int[]{1, 32, 63}) {
            transactions.executeWithoutResult(status ->
                    outbox.findByIdForUpdate(id).orElseThrow().claim(now.plusSeconds(seconds)));
        }

        processor.process(id, now.plusSeconds(94));

        OutboxEvent failed = outbox.findById(id).orElseThrow();
        assertThat(failed.getState()).isEqualTo(OutboxEvent.State.FAILED);
        assertThat(failed.getAttempts()).isEqualTo(3);
        assertThat(history.count()).isZero();
    }

    @Test
    void concurrentProcessorsClaimAndPublishOnlyOnce() throws Exception {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        EmployeeEvent event = new EmployeeCreatedEvent(1L, now);
        String id = event.eventId().toString();
        outbox.saveAndFlush(new OutboxEvent(event));
        CountDownLatch start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        try {
            Future<?> first = executor.submit(() -> { start.await(); processor.process(id, now.plusSeconds(1)); return null; });
            Future<?> second = executor.submit(() -> { start.await(); processor.process(id, now.plusSeconds(1)); return null; });
            start.countDown();
            first.get();
            second.get();
        } finally {
            executor.shutdownNow();
        }
        verify(publisher, times(1)).publish(event);
        assertThat(outbox.findById(id).orElseThrow().getAttempts()).isEqualTo(1);
        assertThat(outbox.findById(id).orElseThrow().getState()).isEqualTo(OutboxEvent.State.PROCESSED);
    }
}
