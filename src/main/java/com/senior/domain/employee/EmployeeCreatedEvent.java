package com.senior.domain.employee;

import java.time.Instant;

public record EmployeeCreatedEvent(Long id, String name, String email, Long departmentId,
                                   Long positionId, Instant createdAt) {}
