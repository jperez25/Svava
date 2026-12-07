package com.svava.pricing.model.service;

/**
 * One rejected field of a pricing request.
 *
 * @param field   request field name, for example {@code "spot"}
 * @param code    machine-readable reason
 * @param message human-readable detail for operators; never parsed by clients
 */
public record Violation(String field, ErrorCode code, String message) {
}
