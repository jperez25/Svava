package com.svava.commons;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EnvelopeFactoryTest {

    private static final Instant NOW = Instant.parse("2026-01-02T03:04:05Z");
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final CorrelationId correlationId = CorrelationId.of("corr-1");

    @Test
    void usesInjectedClockSourceAndCorrelationId() {
        EnvelopeFactory factory = new EnvelopeFactory("pricing", clock);

        EventEnvelope<String> envelope = factory.wrap("price.calculated", correlationId, "payload");

        assertThat(envelope.occurredAt()).isEqualTo(NOW);
        assertThat(envelope.source()).isEqualTo("pricing");
        assertThat(envelope.type()).isEqualTo("price.calculated");
        assertThat(envelope.correlationId()).isEqualTo(correlationId);
        assertThat(envelope.payload()).isEqualTo("payload");
    }

    @Test
    void everyEventGetsADifferentId() {
        EnvelopeFactory factory = new EnvelopeFactory("pricing", clock);

        EventEnvelope<String> first = factory.wrap("t", correlationId, "p");
        EventEnvelope<String> second = factory.wrap("t", correlationId, "p");

        assertThat(first.eventId()).isNotEqualTo(second.eventId());
    }

    @Test
    void eventIdSourceCanBeInjected() {
        UUID fixed = UUID.fromString("00000000-0000-0000-0000-0000000000aa");
        EnvelopeFactory factory = new EnvelopeFactory("pricing", clock, () -> fixed);

        assertThat(factory.wrap("t", correlationId, "p").eventId()).isEqualTo(fixed);
    }

    @Test
    void rejectsInvalidSetup() {
        assertThatThrownBy(() -> new EnvelopeFactory(" ", clock)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new EnvelopeFactory("pricing", null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new EnvelopeFactory("pricing", clock, null)).isInstanceOf(IllegalArgumentException.class);
    }
}
