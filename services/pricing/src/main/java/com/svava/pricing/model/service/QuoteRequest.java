package com.svava.pricing.model.service;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.svava.pricing.model.math.OptionRight;

/**
 * Input of a price and Greeks calculation for one European option. Rates and volatility are fractions (0.05 is 5%).
 *
 * @param right         call or put, required
 * @param spot          underlying price in USD, greater than 0 and at most {@code PricingService.MAX_PRICE}
 * @param strike        strike in USD, same range as spot
 * @param expiry        expiry date; today (UTC) or later
 * @param rate          risk-free rate per year, from -1 to 1
 * @param dividendYield continuous dividend yield per year, from 0 to 1
 * @param volatility    annualized volatility, from 0 to {@code PricingService.MAX_VOLATILITY}
 */
public record QuoteRequest(
        OptionRight right,
        BigDecimal spot,
        BigDecimal strike,
        LocalDate expiry,
        BigDecimal rate,
        BigDecimal dividendYield,
        BigDecimal volatility) {
}
