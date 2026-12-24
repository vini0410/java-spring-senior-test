package com.senior.domain.position;

public record Position(Long id, String title, String level) {
    public Position {
        validate(title, "title");
        validate(level, "level");
    }

    private static void validate(String value, String field) {
        if (value == null || value.trim().isEmpty() || value.length() > 255) {
            throw new IllegalArgumentException(field + " must not be blank or exceed 255 characters");
        }
    }
}
