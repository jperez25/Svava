package com.svava.commons;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CorrelationIdTest {

    @Test
    void generatedIdsAreValidAndUnique() {
        CorrelationId first = CorrelationId.generate();
        CorrelationId second = CorrelationId.generate();

        assertThat(first).isNotEqualTo(second);
        assertThat(CorrelationId.of(first.value())).isEqualTo(first);
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "A-1_b", "0", "550e8400-e29b-41d4-a716-446655440000"})
    void acceptsAllowedCharacters(String value) {
        assertThat(CorrelationId.of(value).value()).isEqualTo(value);
    }

    @Test
    void acceptsMaximumLength() {
        assertThat(CorrelationId.of("a".repeat(64)).value()).hasSize(64);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "has space", "new\nline", "semi;colon", "ünï", "{jndi}"})
    void rejectsInvalidValues(String value) {
        assertThatThrownBy(() -> CorrelationId.of(value)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsTooLong() {
        assertThatThrownBy(() -> CorrelationId.of("a".repeat(65))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void toStringIsTheValue() {
        assertThat(CorrelationId.of("abc")).hasToString("abc");
    }
}
