package com.svava.commons;

import java.time.Clock;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Builds envelopes for one producing service. Time and event IDs are injected so tests control them.
 */
public final class EnvelopeFactory {

    private final String source;
    private final Clock clock;
    private final Supplier<UUID> eventIds;

    public EnvelopeFactory(String source, Clock clock) {
        this(source, clock, UUID::randomUUID);
    }

    public EnvelopeFactory(String source, Clock clock, Supplier<UUID> eventIds) {
        if (source == null || source.isBlank()) {
            throw new IllegalArgumentException("source is required");
        }
        if (clock == null || eventIds == null) {
            throw new IllegalArgumentException("clock and eventIds are required");
        }
        this.source = source;
        this.clock = clock;
        this.eventIds = eventIds;
    }

    public <T> EventEnvelope<T> wrap(String type, CorrelationId correlationId, T payload) {
        return new EventEnvelope<>(eventIds.get(), correlationId, type, source, clock.instant(), payload);
    }
}
