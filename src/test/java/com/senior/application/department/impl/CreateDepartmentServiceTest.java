package com.senior.application.department.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.senior.application.department.interfaces.DepartmentStore;
import com.senior.domain.department.Department;
import org.junit.jupiter.api.Test;

class CreateDepartmentServiceTest {
    private final DepartmentStore store = mock(DepartmentStore.class);
    private final CreateDepartmentService service = new CreateDepartmentService(store);

    @Test
    void savesValidDepartmentAndReturnsStoredResult() {
        Department input = new Department(null, " RH ", "100");
        Department stored = new Department(42L, " RH ", "100");
        when(store.save(input)).thenReturn(stored);

        assertThat(service.create(" RH ", "100")).isEqualTo(stored);
        verify(store).save(input);
    }

    @Test
    void rejectsInvalidDepartmentBeforeSaving() {
        assertThatIllegalArgumentException().isThrownBy(() -> service.create(" ", "100"));
        verifyNoInteractions(store);
    }

    @Test
    void propagatesPersistenceFailure() {
        Department input = new Department(null, "RH", "100");
        IllegalStateException failure = new IllegalStateException("store unavailable");
        when(store.save(input)).thenThrow(failure);

        assertThatThrownBy(() -> service.create("RH", "100")).isSameAs(failure);
    }
}
