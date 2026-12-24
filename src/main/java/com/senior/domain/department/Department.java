package com.senior.domain.department;

public record Department(Long id, String name, String costCenterCode) {
    public Department {
        validate(name, "name");
        validate(costCenterCode, "costCenterCode");
    }

    private static void validate(String value, String field) {
        // Preserve the existing HTTP validator's whitespace semantics.
        if (value == null || value.trim().isEmpty() || value.length() > 255) {
            throw new IllegalArgumentException(field + " must not be blank or exceed 255 characters");
        }
    }
}
