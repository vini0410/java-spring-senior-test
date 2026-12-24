package com.senior.domain.employee;

public record EmployeeName(String value) {
    public EmployeeName {
        if (value == null || value.trim().isEmpty() || value.length() > 255) {
            throw new IllegalArgumentException("name must not be blank or exceed 255 characters");
        }
    }
}
