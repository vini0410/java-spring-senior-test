package com.senior.domain.employee;

import java.time.Instant;
import java.util.UUID;

public sealed interface EmployeeEvent permits EmployeeCreatedEvent, EmployeeStatusChangedEvent {
    enum Type { EMPLOYEE_CREATED, EMPLOYEE_STATUS_CHANGED }

    UUID eventId();
    Type type();
    Long employeeId();
    Instant occurredAt();
    EmployeeStatus previousStatus();
    EmployeeStatus newStatus();
}
