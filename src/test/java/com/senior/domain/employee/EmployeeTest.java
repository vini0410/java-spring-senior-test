package com.senior.domain.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class EmployeeTest {
    private static final Instant CREATED = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void inactivationIsImmutableAndIdempotent() {
        Employee active = new Employee(1L, " Ana ", "ana@example.com", 2L, 3L, CREATED, EmployeeStatus.ACTIVE);

        Employee inactive = active.inactivate();

        assertThat(active.status()).isEqualTo(EmployeeStatus.ACTIVE);
        assertThat(inactive.status()).isEqualTo(EmployeeStatus.INACTIVE);
        assertThat(inactive.name()).isEqualTo(" Ana ");
        assertThat(inactive.inactivate()).isSameAs(inactive);
    }

    @Test
    void validatesExistingTextAndReferenceInvariants() {
        assertThatIllegalArgumentException().isThrownBy(
                () -> new Employee(null, " ", "ana@example.com", 1L, 2L, CREATED, EmployeeStatus.ACTIVE));
        assertThatIllegalArgumentException().isThrownBy(
                () -> new Employee(null, "Ana", "", 1L, 2L, CREATED, EmployeeStatus.ACTIVE));
        assertThatIllegalArgumentException().isThrownBy(
                () -> new Employee(null, "x".repeat(256), "ana@example.com", 1L, 2L, CREATED, EmployeeStatus.ACTIVE));
        assertThatIllegalArgumentException().isThrownBy(
                () -> new Employee(null, "Ana", "ana@example.com", 0L, 2L, CREATED, EmployeeStatus.ACTIVE));
    }
}
