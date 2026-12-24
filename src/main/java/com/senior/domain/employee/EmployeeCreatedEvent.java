package com.senior.domain.employee;

import java.time.Instant;
import java.util.UUID;

public record EmployeeCreatedEvent(UUID eventId, Long employeeId, Instant occurredAt) implements EmployeeEvent {
    public EmployeeCreatedEvent(Long employeeId, Instant occurredAt) {
        this(UUID.randomUUID(), employeeId, occurredAt);
    }

    @Override public Type type() { return Type.EMPLOYEE_CREATED; }
    @Override public EmployeeStatus previousStatus() { return null; }
    @Override public EmployeeStatus newStatus() { return EmployeeStatus.ACTIVE; }
}
