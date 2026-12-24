package com.senior.domain.employee;

import java.time.Instant;
import java.util.UUID;

public record EmployeeStatusChangedEvent(UUID eventId, Long employeeId, Instant occurredAt,
                                         EmployeeStatus previousStatus, EmployeeStatus newStatus)
        implements EmployeeEvent {
    public EmployeeStatusChangedEvent(Long employeeId, Instant occurredAt,
                                      EmployeeStatus previousStatus, EmployeeStatus newStatus) {
        this(UUID.randomUUID(), employeeId, occurredAt, previousStatus, newStatus);
    }

    @Override public Type type() { return Type.EMPLOYEE_STATUS_CHANGED; }
}
