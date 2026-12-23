package com.example.organization;

import java.time.Instant;

public record EmployeeCreatedEvent(Long id, String name, String email, Long departmentId,
                                   Long positionId, Instant createdAt) {}
