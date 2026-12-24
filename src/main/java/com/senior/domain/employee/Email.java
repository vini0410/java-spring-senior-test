package com.senior.domain.employee;

public record Email(String value) {
    public Email {
        if (value == null || value.trim().isEmpty() || value.length() > 255) {
            throw new IllegalArgumentException("email must not be blank or exceed 255 characters");
        }
    }
}
