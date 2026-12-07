package com.svava.pricing.model.math;

/**
 * Outcome of an implied volatility search: either a volatility or a machine-readable reason why none exists.
 * A missing implied volatility is a normal market condition, so it is a result, not an exception.
 */
public sealed interface ImpliedVolatilityResult {

    /** A list of reasons why no implied volatility could be found. */
    enum Reason {
        /** The option has expired (T = 0): volatility no longer affects the price. */
        EXPIRED,
        /** The price is below the no-arbitrage lower bound (the discounted forward intrinsic value). */
        BELOW_INTRINSIC,
        /** The price is at or above the no-arbitrage upper bound (spot for a call, discounted strike for a put). */
        ABOVE_UPPER_BOUND,
        /** The price is inside the bounds but needs a volatility above {@link ImpliedVolatility#MAX_VOLATILITY}. */
        NO_CONVERGENCE
    }

    /**
     * A volatility was found.
     *
     * @param volatility annualized volatility as a fraction (0.20 is 20%), zero or more
     */
    record Found(double volatility) implements ImpliedVolatilityResult {
    }

    /**
     * No volatility exists for the given price.
     *
     * @param reason why the search failed
     */
    record NotFound(Reason reason) implements ImpliedVolatilityResult {
    }
}
