package com.svava.commons;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Identifier created at the edge of the platform and carried through every event, log line,
 * HTTP call and FIX message of one request. Serialized as a plain string.
 *
 * <p>The format is restricted (letters, digits, '-' and '_', at most 64 characters) so an
 * incoming value can be trusted in logs and headers.
 */
public record CorrelationId(String value) {

    /** HTTP header and Kafka header name. FIX uses a mapping (custom tag or ClOrdID) in fix-gateway. */
    public static final String HEADER = "X-Correlation-Id";

    /** Key used for the logging context (MDC). */
    public static final String LOG_KEY = "correlationId";

    private static final Pattern VALID = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    /**
     * Validates the value.
     *
     * @throws IllegalArgumentException if the value is null or not 1 to 64 characters of A-Z, a-z, 0-9, '-' and '_'
     */
    public CorrelationId {
        if (value == null || !VALID.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "Invalid correlation ID: use 1 to 64 characters from A-Z, a-z, 0-9, '-' and '_'");
        }
    }

    /** Creates a new random correlation ID (called at the edge only). */
    public static CorrelationId generate() {
        return new CorrelationId(UUID.randomUUID().toString());
    }

    /**
     * Parses a correlation ID received from outside (HTTP header, Kafka header, JSON).
     *
     * @param value the raw value
     * @return the validated ID
     * @throws IllegalArgumentException if the value is not a valid correlation ID
     */
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static CorrelationId of(String value) {
        return new CorrelationId(value);
    }

    @JsonValue
    public String value() {
        return value;
    }

    @Override
    public String toString() {
        return value;
    }
}
