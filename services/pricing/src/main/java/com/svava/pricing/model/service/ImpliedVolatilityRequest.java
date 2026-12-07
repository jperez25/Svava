package com.svava.pricing.model.service;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.svava.pricing.model.math.OptionRight;

/**
 * Input of an implied volatility search for one European option. Ranges as in {@link QuoteRequest}.
 *
 * @param right         call or put, required
 * @param optionPrice   observed option price in USD, zero or more and at most {@code PricingService.MAX_PRICE}
 * @param spot          underlying price in USD
 * @param strike        strike in USD
 * @param expiry        expiry date; today (UTC) or later
 * @param rate          risk-free rate per year, from -1 to 1
 * @param dividendYield continuous dividend yield per year, from 0 to 1
 */
public record ImpliedVolatilityRequest(
        OptionRight right,
        BigDecimal optionPrice,
        BigDecimal spot,
        BigDecimal strike,
        LocalDate expiry,
        BigDecimal rate,
        BigDecimal dividendYield) {
}
