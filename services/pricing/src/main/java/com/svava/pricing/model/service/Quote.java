package com.svava.pricing.model.service;

import java.math.BigDecimal;

/**
 * Price and Greeks rounded at the service boundary: the price to {@code PricingService.PRICE_SCALE} decimals, the
 * Greeks to {@code PricingService.GREEK_SCALE}, both {@code HALF_EVEN}. Units are in docs/domain/glossary.md.
 *
 * @param currency      currency of the price, always {@code "USD"} for now
 * @param price         option price per share, zero or more
 * @param delta         per 1.00 of underlying
 * @param gamma         per 1.00 of underlying
 * @param vega          per volatility point
 * @param theta         per calendar day
 * @param rho           per percentage point of rate
 * @param yearsToExpiry time to expiry used, in years (calendar days / 365)
 */
public record Quote(
        String currency,
        BigDecimal price,
        BigDecimal delta,
        BigDecimal gamma,
        BigDecimal vega,
        BigDecimal theta,
        BigDecimal rho,
        BigDecimal yearsToExpiry) {
}
