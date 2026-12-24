package com.senior.infrastructure.events.outbox;

import com.senior.domain.employee.EmployeeEvent;
import com.senior.domain.employee.EmployeeCreatedEvent;
import com.senior.domain.employee.EmployeeStatus;
import com.senior.domain.employee.EmployeeStatusChangedEvent;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "outbox_events")
public class OutboxEvent {
    public enum State { PENDING, PROCESSING, PROCESSED, FAILED }

    @Id
    @Column(length = 36)
    private String eventId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EmployeeEvent.Type eventType;
    @Column(nullable = false)
    private int payloadVersion;
    @Column(nullable = false)
    private Long employeeId;
    @Column(nullable = false)
    private Instant occurredAt;
    @Enumerated(EnumType.STRING)
    private EmployeeStatus previousStatus;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EmployeeStatus newStatus;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private State state;
    @Column(nullable = false)
    private int attempts;
    @Column(nullable = false)
    private Instant nextAttemptAt;
    @Column(length = 36)
    private String leaseToken;
    private Instant processedAt;

    protected OutboxEvent() {}

    public OutboxEvent(EmployeeEvent event) {
        eventId = event.eventId().toString();
        eventType = event.type();
        payloadVersion = 1;
        employeeId = event.employeeId();
        occurredAt = event.occurredAt();
        previousStatus = event.previousStatus();
        newStatus = event.newStatus();
        state = State.PENDING;
        nextAttemptAt = event.occurredAt();
    }

    public boolean eligible(Instant now) {
        return (state == State.PENDING || state == State.PROCESSING) && !nextAttemptAt.isAfter(now);
    }

    public String claim(Instant now) {
        if (!eligible(now)) return null;
        if (attempts >= 3) {
            state = State.FAILED;
            leaseToken = null;
            return null;
        }
        attempts++;
        state = State.PROCESSING;
        leaseToken = UUID.randomUUID().toString();
        nextAttemptAt = now.plusSeconds(30);
        return leaseToken;
    }

    public boolean ownsLease(String token) {
        return state == State.PROCESSING && token.equals(leaseToken);
    }

    public void complete(Instant now) {
        state = State.PROCESSED;
        processedAt = now;
        leaseToken = null;
    }

    public void fail(Instant now) {
        state = attempts >= 3 ? State.FAILED : State.PENDING;
        nextAttemptAt = now.plusSeconds(30);
        leaseToken = null;
    }

    public EmployeeEvent event() {
        if (payloadVersion != 1) throw new IllegalStateException("Unsupported payload version");
        return switch (eventType) {
            case EMPLOYEE_CREATED -> new EmployeeCreatedEvent(UUID.fromString(eventId), employeeId, occurredAt);
            case EMPLOYEE_STATUS_CHANGED -> new EmployeeStatusChangedEvent(UUID.fromString(eventId), employeeId,
                    occurredAt, previousStatus, newStatus);
        };
    }

    public String getEventId() { return eventId; }
    public State getState() { return state; }
    public int getAttempts() { return attempts; }
    public Instant getNextAttemptAt() { return nextAttemptAt; }
}
