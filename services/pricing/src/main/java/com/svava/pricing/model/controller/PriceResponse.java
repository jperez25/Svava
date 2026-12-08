package com.svava.pricing.model.controller;

import java.math.BigDecimal;

/**
 * Response of {@code POST /pricing/v1/prices}.
 *
 * @param currency      currency of the price, "USD"
 * @param price         option price per share, 4 decimals
 * @param yearsToExpiry time to expiry in years (calendar days / 365), 6 decimals
 */
public record PriceResponse(String currency, BigDecimal price, BigDecimal yearsToExpiry) {
}
