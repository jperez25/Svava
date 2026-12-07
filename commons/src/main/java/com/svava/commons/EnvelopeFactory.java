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

    /**
     * Creates a factory that generates random event IDs.
     *
     * @param source name of the producing service, never blank
     * @param clock  time source for {@code occurredAt}; inject a fixed clock in tests
     * @throws IllegalArgumentException if the source is blank or the clock is null
     */
    public EnvelopeFactory(String source, Clock clock) {
        this(source, clock, UUID::randomUUID);
    }

    /**
     * Creates a factory with a custom event-ID supplier, so tests can produce predictable IDs.
     *
     * @param source   name of the producing service, never blank
     * @param clock    time source for {@code occurredAt}
     * @param eventIds supplier of unique event IDs
     * @throws IllegalArgumentException if the source is blank or the clock or supplier is null
     */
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

    /**
     * Wraps a payload in a new envelope with a fresh event ID and the current time from the injected clock.
     *
     * @param type          event type name, never blank
     * @param correlationId correlation ID of the flow this event belongs to
     * @param payload       event body, never null
     * @return the envelope
     * @throws IllegalArgumentException if any argument is missing (see {@link EventEnvelope})
     */
    public <T> EventEnvelope<T> wrap(String type, CorrelationId correlationId, T payload) {
        return new EventEnvelope<>(eventIds.get(), correlationId, type, source, clock.instant(), payload);
    }
}
