package com.senior.domain.department;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class DepartmentTest {
    @Test
    void acceptsAndPreservesFieldsAtMaximumLength() {
        String name = "n".repeat(255);
        String code = "c".repeat(255);
        Department department = new Department(null, name, code);

        assertThat(department.name()).isEqualTo(name);
        assertThat(department.costCenterCode()).isEqualTo(code);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void rejectsBlankFields(String value) {
        assertThatIllegalArgumentException().isThrownBy(() -> new Department(null, value, "100"));
        assertThatIllegalArgumentException().isThrownBy(() -> new Department(null, "RH", value));
    }

    @Test
    void rejectsFieldsBeyondMaximumLength() {
        String tooLong = "x".repeat(256);
        assertThatIllegalArgumentException().isThrownBy(() -> new Department(null, tooLong, "100"));
        assertThatIllegalArgumentException().isThrownBy(() -> new Department(null, "RH", tooLong));
    }

    @Test
    void preservesWhitespaceAcceptedByTheExistingTransportValidator() {
        Department department = new Department(null, "\u2003", "\u2003");
        assertThat(department.name()).isEqualTo("\u2003");
        assertThat(department.costCenterCode()).isEqualTo("\u2003");
    }
}
