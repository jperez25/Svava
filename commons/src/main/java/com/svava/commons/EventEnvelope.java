package com.svava.commons;

import java.time.Instant;
import java.util.UUID;

/**
 * Wrapper around every event on Kafka. Delivery is at-least-once, so consumers use
 * {@code eventId} to ignore duplicates.
 *
 * @param eventId       unique per event, never reused
 * @param correlationId the request this event belongs to, from the edge to the last service
 * @param type          event type, for example {@code md.quote}; consumers route on it
 * @param source        service that produced the event, for example {@code pricing}
 * @param occurredAt    UTC instant from the producer's injected clock
 * @param payload       business content, defined by the producing service
 * @param <T>           payload type
 */
public record EventEnvelope<T>(
        UUID eventId,
        CorrelationId correlationId,
        String type,
        String source,
        Instant occurredAt,
        T payload) {

    /**
     * Validates that every field is present.
     *
     * @throws IllegalArgumentException if a field is null, or {@code type} or {@code source} is blank
     */
    public EventEnvelope {
        require(eventId, "eventId");
        require(correlationId, "correlationId");
        requireText(type, "type");
        requireText(source, "source");
        require(occurredAt, "occurredAt");
        require(payload, "payload");
    }

    private static void require(Object value, String name) {
        if (value == null) {
            throw new IllegalArgumentException(name + " is required");
        }
    }

    private static void requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
    }
}
