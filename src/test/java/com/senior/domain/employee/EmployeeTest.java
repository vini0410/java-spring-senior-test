package com.senior.domain.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.senior.domain.department.DepartmentId;
import com.senior.domain.position.PositionId;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class EmployeeTest {
    private static final Instant CREATED = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void inactivationIsImmutableAndIdempotent() {
        Employee active = Employee.fromValues(1L, " Ana ", "ana@example.com", 2L, 3L, CREATED, EmployeeStatus.ACTIVE);

        Employee inactive = active.inactivate();

        assertThat(active.status()).isEqualTo(EmployeeStatus.ACTIVE);
        assertThat(inactive.status()).isEqualTo(EmployeeStatus.INACTIVE);
        assertThat(inactive.name().value()).isEqualTo(" Ana ");
        assertThat(inactive.inactivate()).isSameAs(inactive);
    }

    @Test
    void validatesExistingTextAndReferenceInvariants() {
        assertThatIllegalArgumentException().isThrownBy(
                () -> Employee.fromValues(null, " ", "ana@example.com", 1L, 2L, CREATED, EmployeeStatus.ACTIVE));
        assertThatIllegalArgumentException().isThrownBy(
                () -> Employee.fromValues(null, "Ana", "", 1L, 2L, CREATED, EmployeeStatus.ACTIVE));
        assertThatIllegalArgumentException().isThrownBy(
                () -> Employee.fromValues(null, "x".repeat(256), "ana@example.com", 1L, 2L, CREATED, EmployeeStatus.ACTIVE));
        assertThatIllegalArgumentException().isThrownBy(
                () -> Employee.fromValues(null, "Ana", "ana@example.com", 0L, 2L, CREATED, EmployeeStatus.ACTIVE));
    }

    @Test
    void preservesValuesAndUsesDistinctTypesForReferences() {
        Employee employee = Employee.fromValues(null, " Ana ", "not-an-email", 2L, 3L, CREATED, EmployeeStatus.ACTIVE);

        assertThat(employee.name()).isEqualTo(new EmployeeName(" Ana "));
        assertThat(employee.email()).isEqualTo(new Email("not-an-email"));
        assertThat(employee.departmentId()).isEqualTo(new DepartmentId(2L));
        assertThat(employee.positionId()).isEqualTo(new PositionId(3L));
        assertThat(employee.departmentId()).isNotEqualTo(new PositionId(2L));
    }

    @Test
    void rejectsInvalidValueObjectsAndMissingTypedFields() {
        assertThatIllegalArgumentException().isThrownBy(() -> new EmployeeName(null));
        assertThatIllegalArgumentException().isThrownBy(() -> new Email(" "));
        assertThatIllegalArgumentException().isThrownBy(() -> new Email("x".repeat(256)));
        assertThatIllegalArgumentException().isThrownBy(() -> new DepartmentId(null));
        assertThatIllegalArgumentException().isThrownBy(() -> new PositionId(-1L));
        assertThatIllegalArgumentException().isThrownBy(() -> new Employee(null, null, new Email("test"),
                new DepartmentId(1L), new PositionId(2L), CREATED, EmployeeStatus.ACTIVE));
    }

    @Test
    void rejectsEachMissingEmployeeReferenceOrState() {
        EmployeeName name = new EmployeeName("Pessoa");
        Email email = new Email("test@example.com");
        DepartmentId department = new DepartmentId(1L);
        PositionId position = new PositionId(2L);
        List<Runnable> invalid = List.of(
                () -> new Employee(1L, name, null, department, position, CREATED, EmployeeStatus.ACTIVE),
                () -> new Employee(1L, name, email, null, position, CREATED, EmployeeStatus.ACTIVE),
                () -> new Employee(1L, name, email, department, null, CREATED, EmployeeStatus.ACTIVE),
                () -> new Employee(1L, name, email, department, position, null, EmployeeStatus.ACTIVE),
                () -> new Employee(1L, name, email, department, position, CREATED, null));
        invalid.forEach(create -> assertThatIllegalArgumentException().isThrownBy(create::run));
    }
}
