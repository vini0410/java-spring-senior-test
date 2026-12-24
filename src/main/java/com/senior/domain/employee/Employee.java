package com.senior.domain.employee;

import java.time.Instant;

public record Employee(Long id, String name, String email, Long departmentId, Long positionId,
                       Instant createdAt, EmployeeStatus status) {
    public Employee {
        validateText(name, "name");
        validateText(email, "email");
        if (departmentId == null || departmentId <= 0 || positionId == null || positionId <= 0
                || createdAt == null || status == null) {
            throw new IllegalArgumentException("Invalid employee references or state");
        }
    }

    public Employee inactivate() {
        if (status == EmployeeStatus.INACTIVE) return this;
        return new Employee(id, name, email, departmentId, positionId, createdAt, EmployeeStatus.INACTIVE);
    }

    private static void validateText(String value, String field) {
        if (value == null || value.trim().isEmpty() || value.length() > 255) {
            throw new IllegalArgumentException(field + " must not be blank or exceed 255 characters");
        }
    }
}
