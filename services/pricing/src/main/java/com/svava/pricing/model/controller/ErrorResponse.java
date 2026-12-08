package com.svava.pricing.model.controller;

import java.util.List;

/**
 * Body of every 4xx and 5xx response.
 *
 * @param correlationId the client's correlation ID, or null when the request had none or an invalid one
 * @param errors        at least one reason
 */
public record ErrorResponse(String correlationId, List<ErrorDetail> errors) {
}
