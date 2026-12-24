package com.senior.domain.position;

public record PositionId(Long value) {
    public PositionId {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException("Invalid employee references or state");
        }
    }
}
