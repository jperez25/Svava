package com.svava.pricing.model.controller;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * One reason a request was rejected.
 *
 * @param field   the request field, or null when the problem is not tied to one field
 * @param code    machine-readable code: a service {@code ErrorCode} name or an {@link ApiErrorCode} name
 * @param message human-readable detail, never parsed by clients
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorDetail(String field, String code, String message) {
}
