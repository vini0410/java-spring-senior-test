package com.senior.infrastructure.events.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.senior.domain.employee.EmployeeCreatedEvent;
import com.senior.domain.employee.EmployeeEvent;
import com.senior.domain.employee.EmployeeStatus;
import com.senior.domain.employee.EmployeeStatusChangedEvent;
import com.senior.infrastructure.events.consumer.EmployeeEventListener;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

class KafkaEmployeeEventTest {
    private final ObjectMapper json = new ObjectMapper().findAndRegisterModules();

    @Test
    @SuppressWarnings("unchecked")
    void publishesVersionedPayloadWithEmployeeKeyAndNoPersonalFields() throws Exception {
        KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
        when(kafka.send(anyString(), anyString(), anyString())).thenReturn(CompletableFuture.completedFuture(null));
        EmployeeEvent event = new EmployeeStatusChangedEvent(42L, Instant.parse("2026-01-01T00:00:00Z"),
                EmployeeStatus.ACTIVE, EmployeeStatus.INACTIVE);

        new KafkaEmployeeEventPublisher(kafka, json, "events").publish(event);

        ArgumentCaptor<String> payload = ArgumentCaptor.forClass(String.class);
        verify(kafka).send(eq("events"), eq("42"), payload.capture());
        var tree = json.readTree(payload.getValue());
        assertThat(tree.path("version").asInt()).isEqualTo(1);
        assertThat(tree.has("name")).isFalse();
        assertThat(tree.has("email")).isFalse();
        assertThat(json.readValue(payload.getValue(), EmployeeEventMessage.class).toEvent()).isEqualTo(event);
    }

    @Test
    void consumesValidEventAndRejectsUnsupportedVersion() throws Exception {
        EmployeeEventListener history = mock(EmployeeEventListener.class);
        KafkaEmployeeEventConsumer consumer = new KafkaEmployeeEventConsumer(json, history);
        EmployeeEvent event = new EmployeeCreatedEvent(42L, Instant.parse("2026-01-01T00:00:00Z"));
        String payload = json.writeValueAsString(EmployeeEventMessage.from(event));

        consumer.receive(payload);
        verify(history).consume(event);

        EmployeeEventMessage unsupported = new EmployeeEventMessage(2, event.eventId(), event.type(),
                event.employeeId(), event.occurredAt(), event.previousStatus(), event.newStatus());
        assertThatThrownBy(() -> consumer.receive(json.writeValueAsString(unsupported)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void reportsBrokerFailureInsteadOfConfirmingPublication() {
        KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
        when(kafka.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("synthetic broker failure")));
        EmployeeEvent event = new EmployeeCreatedEvent(42L, Instant.parse("2026-01-01T00:00:00Z"));

        assertThatThrownBy(() -> new KafkaEmployeeEventPublisher(kafka, json, "events").publish(event))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Employee event publication failed");
    }

    @Test
    void doesNotConsumeMalformedPayload() {
        EmployeeEventListener history = mock(EmployeeEventListener.class);
        KafkaEmployeeEventConsumer consumer = new KafkaEmployeeEventConsumer(json, history);

        assertThatThrownBy(() -> consumer.receive("not-json"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid employee event");
        verify(history, never()).consume(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsMissingFieldsAndInvalidStatusTransitionsWithoutWritingHistory() throws Exception {
        EmployeeEventListener history = mock(EmployeeEventListener.class);
        KafkaEmployeeEventConsumer consumer = new KafkaEmployeeEventConsumer(json, history);
        UUID id = UUID.fromString("00000000-0000-0000-0000-000000000001");
        Instant time = Instant.parse("2026-01-01T00:00:00Z");
        EmployeeEvent.Type created = EmployeeEvent.Type.EMPLOYEE_CREATED;
        EmployeeEvent.Type changed = EmployeeEvent.Type.EMPLOYEE_STATUS_CHANGED;
        EmployeeStatus active = EmployeeStatus.ACTIVE;
        EmployeeStatus inactive = EmployeeStatus.INACTIVE;
        List<EmployeeEventMessage> invalid = List.of(
                new EmployeeEventMessage(1, null, created, 1L, time, null, active),
                new EmployeeEventMessage(1, id, null, 1L, time, null, active),
                new EmployeeEventMessage(1, id, created, null, time, null, active),
                new EmployeeEventMessage(1, id, created, 0L, time, null, active),
                new EmployeeEventMessage(1, id, created, 1L, null, null, active),
                new EmployeeEventMessage(1, id, created, 1L, time, null, null),
                new EmployeeEventMessage(1, id, created, 1L, time, active, active),
                new EmployeeEventMessage(1, id, created, 1L, time, null, inactive),
                new EmployeeEventMessage(1, id, changed, 1L, time, null, inactive));

        assertThatThrownBy(() -> consumer.receive("null"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("Invalid employee event");
        for (EmployeeEventMessage message : invalid) {
            String payload = json.writeValueAsString(message);
            assertThatThrownBy(() -> consumer.receive(payload))
                    .isInstanceOf(IllegalArgumentException.class).hasMessage("Invalid employee event");
        }
        verify(history, never()).consume(org.mockito.ArgumentMatchers.any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void restoresInterruptWhenPublicationIsInterrupted() throws Exception {
        KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
        CompletableFuture<SendResult<String, String>> result = mock(CompletableFuture.class);
        when(kafka.send(anyString(), anyString(), anyString())).thenReturn(result);
        when(result.get(20, TimeUnit.SECONDS)).thenThrow(new InterruptedException());
        EmployeeEvent event = new EmployeeCreatedEvent(42L, Instant.parse("2026-01-01T00:00:00Z"));

        try {
            assertThatThrownBy(() -> new KafkaEmployeeEventPublisher(kafka, json, "events").publish(event))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Employee event publication interrupted");
            assertThat(Thread.currentThread().isInterrupted()).isTrue();
        } finally {
            Thread.interrupted();
        }
    }
}
