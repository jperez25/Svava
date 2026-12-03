package com.svava.commons;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EventEnvelopeTest {

    private static final UUID EVENT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final CorrelationId CORRELATION_ID = CorrelationId.of("corr-1");
    private static final Instant NOW = Instant.parse("2026-01-02T03:04:05Z");

    @Test
    void holdsAllFields() {
        EventEnvelope<String> envelope = new EventEnvelope<>(EVENT_ID, CORRELATION_ID, "md.quote", "market-data", NOW, "x");

        assertThat(envelope.eventId()).isEqualTo(EVENT_ID);
        assertThat(envelope.correlationId()).isEqualTo(CORRELATION_ID);
        assertThat(envelope.type()).isEqualTo("md.quote");
        assertThat(envelope.source()).isEqualTo("market-data");
        assertThat(envelope.occurredAt()).isEqualTo(NOW);
        assertThat(envelope.payload()).isEqualTo("x");
    }

    @Test
    void rejectsMissingFields() {
        assertThatThrownBy(() -> new EventEnvelope<>(null, CORRELATION_ID, "t", "s", NOW, "p"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("eventId");
        assertThatThrownBy(() -> new EventEnvelope<>(EVENT_ID, null, "t", "s", NOW, "p"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("correlationId");
        assertThatThrownBy(() -> new EventEnvelope<>(EVENT_ID, CORRELATION_ID, " ", "s", NOW, "p"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("type");
        assertThatThrownBy(() -> new EventEnvelope<>(EVENT_ID, CORRELATION_ID, "t", null, NOW, "p"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("source");
        assertThatThrownBy(() -> new EventEnvelope<>(EVENT_ID, CORRELATION_ID, "t", "s", null, "p"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("occurredAt");
        assertThatThrownBy(() -> new EventEnvelope<>(EVENT_ID, CORRELATION_ID, "t", "s", NOW, null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("payload");
    }
}
