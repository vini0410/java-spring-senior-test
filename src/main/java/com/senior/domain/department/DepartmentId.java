package com.senior.domain.department;

public record DepartmentId(Long value) {
    public DepartmentId {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException("Invalid employee references or state");
        }
    }
}
