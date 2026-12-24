package com.senior.application.position.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.senior.application.position.interfaces.PositionStore;
import com.senior.domain.position.Position;
import org.junit.jupiter.api.Test;

class CreatePositionServiceTest {
    private final PositionStore store = mock(PositionStore.class);
    private final CreatePositionService service = new CreatePositionService(store);

    @Test
    void savesValidPositionAndReturnsStoredResult() {
        when(store.save(new Position(null, " Analista ", "Pleno")))
                .thenReturn(new Position(42L, " Analista ", "Pleno"));
        assertThat(service.create(" Analista ", "Pleno")).isEqualTo(new Position(42L, " Analista ", "Pleno"));
    }

    @Test
    void rejectsInvalidPositionBeforeSaving() {
        assertThatIllegalArgumentException().isThrownBy(() -> service.create(" ", "Pleno"));
        verifyNoInteractions(store);
    }

    @Test
    void propagatesPersistenceFailure() {
        IllegalStateException failure = new IllegalStateException("store unavailable");
        when(store.save(new Position(null, "Analista", "Pleno"))).thenThrow(failure);
        assertThatThrownBy(() -> service.create("Analista", "Pleno")).isSameAs(failure);
    }
}
