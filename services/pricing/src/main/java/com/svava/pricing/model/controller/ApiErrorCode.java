package com.svava.pricing.model.controller;

/**
 * Error codes that exist only at the HTTP edge. Request validation codes come from the service's
 * {@code ErrorCode}; these cover what happens before the service is called. Stable: clients match on the names.
 */
public enum ApiErrorCode {
    /** The {@code X-Correlation-Id} header is absent. */
    CORRELATION_ID_REQUIRED,
    /** The {@code X-Correlation-Id} header is not 1 to 64 characters of A-Z, a-z, 0-9, '-' and '_'. */
    CORRELATION_ID_INVALID,
    /** The body is missing, not valid JSON, or has a value of the wrong type (for example an unknown option right). */
    MALFORMED_REQUEST,
    /** An unexpected failure; the body carries no internal detail. */
    INTERNAL_ERROR
}
