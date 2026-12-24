package com.senior.application.employee.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.senior.application.employee.interfaces.EmployeeQueries;
import com.senior.application.employee.interfaces.EmployeeResourceNotFoundException;
import com.senior.application.employee.interfaces.EmployeeTransaction;
import com.senior.application.employee.interfaces.EmployeeUnitOfWork;
import com.senior.domain.employee.Employee;
import com.senior.domain.employee.EmployeeCreatedEvent;
import com.senior.domain.employee.EmployeeStatus;
import com.senior.domain.employee.EmployeeStatusChangedEvent;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class EmployeeServicesTest {
    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final EmployeeTransaction transaction = mock(EmployeeTransaction.class);
    private final EmployeeUnitOfWork unitOfWork = new EmployeeUnitOfWork() {
        @Override public <T> T execute(Function<EmployeeTransaction, T> operation) {
            return operation.apply(transaction);
        }
    };

    @Test
    void createsActiveEmployeeAndRecordsCreationEvent() {
        Employee saved = Employee.fromValues(7L, "Ana", "ana@example.com", 2L, 3L, NOW, EmployeeStatus.ACTIVE);
        when(transaction.insert(any())).thenReturn(saved);

        Employee result = new CreateEmployeeService(unitOfWork, clock).create("Ana", "ana@example.com", 2L, 3L);

        assertThat(result).isEqualTo(saved);
        verify(transaction).requireDepartment(2L);
        verify(transaction).requirePosition(3L);
        ArgumentCaptor<EmployeeCreatedEvent> event = ArgumentCaptor.forClass(EmployeeCreatedEvent.class);
        verify(transaction).addEvent(event.capture());
        assertThat(event.getValue().employeeId()).isEqualTo(7L);
        assertThat(event.getValue().occurredAt()).isEqualTo(NOW);
    }

    @Test
    void doesNotInsertWhenAReferenceIsMissing() {
        doThrow(new EmployeeResourceNotFoundException()).when(transaction).requirePosition(3L);
        assertThatThrownBy(() -> new CreateEmployeeService(unitOfWork, clock)
                .create("Ana", "ana@example.com", 2L, 3L))
                .isInstanceOf(EmployeeResourceNotFoundException.class);
        verify(transaction, never()).insert(any());
        verify(transaction, never()).addEvent(any());
    }

    @Test
    void inactivationWritesOneStatusEventAndIsIdempotent() {
        Employee active = Employee.fromValues(7L, "Ana", "ana@example.com", 2L, 3L, NOW, EmployeeStatus.ACTIVE);
        when(transaction.findForUpdate(7L)).thenReturn(Optional.of(active), Optional.of(active.inactivate()));
        InactivateEmployeeService service = new InactivateEmployeeService(unitOfWork, clock);

        service.inactivate(7L);
        service.inactivate(7L);

        verify(transaction).updateStatus(active.inactivate());
        ArgumentCaptor<EmployeeStatusChangedEvent> event = ArgumentCaptor.forClass(EmployeeStatusChangedEvent.class);
        verify(transaction).addEvent(event.capture());
        assertThat(event.getValue().previousStatus()).isEqualTo(EmployeeStatus.ACTIVE);
        assertThat(event.getValue().newStatus()).isEqualTo(EmployeeStatus.INACTIVE);
    }

    @Test
    void inactivationOfMissingEmployeeDoesNotWrite() {
        when(transaction.findForUpdate(7L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> new InactivateEmployeeService(unitOfWork, clock).inactivate(7L))
                .isInstanceOf(EmployeeResourceNotFoundException.class);
        verify(transaction, never()).updateStatus(any());
        verify(transaction, never()).addEvent(any());
    }

    @Test
    void queriesAreDelegatedWithoutAlteringResults() {
        EmployeeQueries queries = mock(EmployeeQueries.class);
        Employee employee = Employee.fromValues(7L, "Ana", "ana@example.com", 2L, 3L, NOW, EmployeeStatus.ACTIVE);
        when(queries.findActive("RH")).thenReturn(List.of(employee));
        assertThat(new FindEmployeesService(queries).list("RH")).containsExactly(employee);
    }
}
