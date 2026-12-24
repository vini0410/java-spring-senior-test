package com.senior.domain.position;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PositionTest {
    @Test
    void acceptsAndPreservesFieldsAtMaximumLengthAndUnicodeWhitespace() {
        String title = "x".repeat(255);
        Position position = new Position(null, title, "\u2003");
        assertThat(position.title()).isEqualTo(title);
        assertThat(position.level()).isEqualTo("\u2003");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void rejectsBlankFields(String value) {
        assertThatIllegalArgumentException().isThrownBy(() -> new Position(null, value, "Pleno"));
        assertThatIllegalArgumentException().isThrownBy(() -> new Position(null, "Analista", value));
    }

    @Test
    void rejectsFieldsBeyondMaximumLength() {
        String tooLong = "x".repeat(256);
        assertThatIllegalArgumentException().isThrownBy(() -> new Position(null, tooLong, "Pleno"));
        assertThatIllegalArgumentException().isThrownBy(() -> new Position(null, "Analista", tooLong));
    }
}
