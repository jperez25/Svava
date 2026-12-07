package com.svava.pricing.math;

import com.svava.pricing.model.math.ImpliedVolatilityResult.NotFound;
import com.svava.pricing.model.math.ImpliedVolatilityResult.Reason;
import com.svava.pricing.model.math.ImpliedVolatilityResult;
import com.svava.pricing.model.math.OptionRight;

/**
 * Solves for the volatility that makes the Black-Scholes price equal a market price: Newton-Raphson steps kept
 * inside a bisection bracket, so it always converges when a solution exists. Pure {@code double} math.
 */
public final class ImpliedVolatility {

    /** Largest volatility searched, as a fraction (10.0 is 1000%). */
    public static final double MAX_VOLATILITY = 10.0;

    private static final double PRICE_TOLERANCE = 1e-10;
    private static final double BOUND_TOLERANCE = 1e-12;
    private static final int MAX_ITERATIONS = 200;

    private ImpliedVolatility() {
    }

    /**
     * Finds the implied volatility of a European option price. On success the Black-Scholes price at the returned
     * volatility is within 1e-10 of the given price (the volatility itself is less precise when vega is tiny,
     * for example deep out of the money). A price equal to the lower bound returns volatility zero.
     *
     * @param right call or put
     * @param price market price of the option, zero or more
     * @param s     spot price of the underlying, positive
     * @param k     strike, positive
     * @param t     time to expiry in years, zero or more (zero returns {@link Reason#EXPIRED})
     * @param r     continuously compounded risk-free rate, per year as a fraction
     * @param q     continuous dividend yield, per year as a fraction
     * @return the volatility, or the reason none exists
     * @throws IllegalArgumentException if an argument is null, NaN, infinite or outside the ranges above
     */
    public static ImpliedVolatilityResult solve(
            OptionRight right, double price, double s, double k, double t, double r, double q) {
        // Reuses the pricing validation for every argument except the market price.
        BlackScholes.price(right, s, k, t, r, q, 0.0);
        if (!Double.isFinite(price) || price < 0.0) {
            throw new IllegalArgumentException("price must be non-negative and finite: " + price);
        }
        if (t == 0.0) {
            return new NotFound(Reason.EXPIRED);
        }

        double discountedSpot = s * Math.exp(-q * t);
        double discountedStrike = k * Math.exp(-r * t);
        double lower = BlackScholes.price(right, s, k, t, r, q, 0.0);
        double upper = right == OptionRight.CALL ? discountedSpot : discountedStrike;

        if (price < lower - BOUND_TOLERANCE * Math.max(1.0, lower)) {
            return new NotFound(Reason.BELOW_INTRINSIC);
        }
        if (price >= upper - BOUND_TOLERANCE * Math.max(1.0, upper)) {
            return new NotFound(Reason.ABOVE_UPPER_BOUND);
        }
        if (price <= lower + PRICE_TOLERANCE) {
            return new ImpliedVolatilityResult.Found(0.0);
        }
        if (BlackScholes.price(right, s, k, t, r, q, MAX_VOLATILITY) < price) {
            return new NotFound(Reason.NO_CONVERGENCE);
        }

        double low = 0.0;
        double high = MAX_VOLATILITY;
        // Brenner-Subrahmanyam starting guess, clamped into the bracket.
        double sigma = Math.min(Math.max(Math.sqrt(2.0 * Math.PI / t) * price / s, 0.01), 5.0);
        for (int i = 0; i < MAX_ITERATIONS; i++) {
            double diff = BlackScholes.price(right, s, k, t, r, q, sigma) - price;
            if (Math.abs(diff) <= PRICE_TOLERANCE) {
                return new ImpliedVolatilityResult.Found(sigma);
            }
            if (diff > 0) {
                high = sigma;
            } else {
                low = sigma;
            }
            // BlackScholes.greeks reports vega per volatility point; Newton needs it per 1.00.
            double vega = BlackScholes.greeks(right, s, k, t, r, q, sigma).vega() * 100.0;
            double next = vega > 1e-12 ? sigma - diff / vega : Double.NaN;
            if (!(next > low && next < high)) {
                next = 0.5 * (low + high);
            }
            if (high - low < 1e-15) {
                return new ImpliedVolatilityResult.Found(next);
            }
            sigma = next;
        }
        return new NotFound(Reason.NO_CONVERGENCE);
    }
}
