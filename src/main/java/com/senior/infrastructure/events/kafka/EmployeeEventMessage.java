package com.senior.infrastructure.events.kafka;

import com.senior.domain.employee.EmployeeCreatedEvent;
import com.senior.domain.employee.EmployeeEvent;
import com.senior.domain.employee.EmployeeStatus;
import com.senior.domain.employee.EmployeeStatusChangedEvent;
import java.time.Instant;
import java.util.UUID;

public record EmployeeEventMessage(int version, UUID eventId, EmployeeEvent.Type type, Long employeeId,
                                   Instant occurredAt, EmployeeStatus previousStatus, EmployeeStatus newStatus) {
    public static EmployeeEventMessage from(EmployeeEvent event) {
        return new EmployeeEventMessage(1, event.eventId(), event.type(), event.employeeId(),
                event.occurredAt(), event.previousStatus(), event.newStatus());
    }

    public EmployeeEvent toEvent() {
        if (version != 1 || eventId == null || type == null || employeeId == null || employeeId <= 0
                || occurredAt == null || newStatus == null) {
            throw new IllegalArgumentException("Invalid employee event");
        }
        return switch (type) {
            case EMPLOYEE_CREATED -> {
                if (previousStatus != null || newStatus != EmployeeStatus.ACTIVE) {
                    throw new IllegalArgumentException("Invalid employee event");
                }
                yield new EmployeeCreatedEvent(eventId, employeeId, occurredAt);
            }
            case EMPLOYEE_STATUS_CHANGED -> {
                if (previousStatus == null) throw new IllegalArgumentException("Invalid employee event");
                yield new EmployeeStatusChangedEvent(eventId, employeeId, occurredAt, previousStatus, newStatus);
            }
        };
    }
}
