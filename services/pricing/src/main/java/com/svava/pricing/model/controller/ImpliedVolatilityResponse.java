package com.svava.pricing.model.controller;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.svava.pricing.model.math.ImpliedVolatilityResult.Reason;

/**
 * Response of {@code POST /pricing/v1/implied-volatility}, always status 200. Exactly one field is present.
 *
 * @param volatility annualized volatility as a fraction, 6 decimals; absent when none exists
 * @param reason     why none exists; absent when found
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ImpliedVolatilityResponse(BigDecimal volatility, Reason reason) {
}
