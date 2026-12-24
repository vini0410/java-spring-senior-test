package com.senior.infrastructure.events.consumer;

import com.senior.domain.employee.EmployeeEvent;
import com.senior.domain.employee.EmployeeStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "employee_history")
public class EmployeeHistory {
    @Id
    @Column(length = 36)
    private String eventId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EmployeeEvent.Type eventType;
    @Column(nullable = false)
    private Long employeeId;
    @Column(nullable = false)
    private Instant occurredAt;
    @Enumerated(EnumType.STRING)
    private EmployeeStatus previousStatus;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EmployeeStatus newStatus;

    protected EmployeeHistory() {}

    EmployeeHistory(EmployeeEvent event) {
        eventId = event.eventId().toString();
        eventType = event.type();
        employeeId = event.employeeId();
        occurredAt = event.occurredAt();
        previousStatus = event.previousStatus();
        newStatus = event.newStatus();
    }

    public String getEventId() { return eventId; }
    public EmployeeEvent.Type getEventType() { return eventType; }
    public Long getEmployeeId() { return employeeId; }
    public EmployeeStatus getPreviousStatus() { return previousStatus; }
    public EmployeeStatus getNewStatus() { return newStatus; }
}
