package com.svava.pricing.model.controller;

import java.math.BigDecimal;

/**
 * Response of {@code POST /pricing/v1/greeks}. All values have 6 decimals; units are in docs/domain/glossary.md.
 *
 * @param delta per 1.00 of underlying
 * @param gamma per 1.00 of underlying
 * @param vega  per volatility point
 * @param theta per calendar day
 * @param rho   per percentage point of rate
 */
public record GreeksResponse(BigDecimal delta, BigDecimal gamma, BigDecimal vega, BigDecimal theta, BigDecimal rho) {
}
