package com.svava.pricing.model.service;

import java.math.BigDecimal;

import com.svava.pricing.model.math.ImpliedVolatilityResult.Reason;

/**
 * Outcome of an implied volatility request. Exactly one of the two fields is set: a market price with no implied
 * volatility is a normal outcome, not an error.
 *
 * @param volatility annualized volatility as a fraction, rounded to {@code PricingService.VOLATILITY_SCALE}
 *                   decimals {@code HALF_EVEN}; null when none exists
 * @param reason     why none exists; null when found
 */
public record ImpliedVolatilityQuote(BigDecimal volatility, Reason reason) {
}
