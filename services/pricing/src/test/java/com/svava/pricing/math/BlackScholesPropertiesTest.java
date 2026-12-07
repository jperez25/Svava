package com.svava.pricing.math;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.svava.pricing.model.math.Greeks;
import com.svava.pricing.model.math.ImpliedVolatilityResult;
import com.svava.pricing.model.math.ImpliedVolatilityResult.Found;
import com.svava.pricing.model.math.OptionRight;
import net.jqwik.api.Assume;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.DoubleRange;
import net.jqwik.api.constraints.Scale;

/** Property-based tests: invariants that must hold for any valid input. */
class BlackScholesPropertiesTest {

    private static final double STRIKE = 100.0;

    @Property
    void putCallParity(
            @ForAll @DoubleRange(min = 1, max = 500) double s,
            @ForAll @DoubleRange(min = 0.01, max = 5) double t,
            @ForAll @DoubleRange(min = 0.01, max = 2) double sigma,
            @ForAll @DoubleRange(min = -0.02, max = 0.15) double r,
            @ForAll @DoubleRange(min = 0, max = 0.1) double q) {
        double call = BlackScholes.price(OptionRight.CALL, s, STRIKE, t, r, q, sigma);
        double put = BlackScholes.price(OptionRight.PUT, s, STRIKE, t, r, q, sigma);
        double expected = s * Math.exp(-q * t) - STRIKE * Math.exp(-r * t);
        assertThat(call - put).isCloseTo(expected, within(1e-8));
    }

    @Property
    void deltaStaysWithinItsBounds(
            @ForAll @DoubleRange(min = 1, max = 500) double s,
            @ForAll @DoubleRange(min = 0.01, max = 5) double t,
            @ForAll @DoubleRange(min = 0.01, max = 2) double sigma,
            @ForAll @DoubleRange(min = -0.02, max = 0.15) double r,
            @ForAll @DoubleRange(min = 0, max = 0.1) double q) {
        double callDelta = BlackScholes.greeks(OptionRight.CALL, s, STRIKE, t, r, q, sigma).delta();
        double putDelta = BlackScholes.greeks(OptionRight.PUT, s, STRIKE, t, r, q, sigma).delta();
        assertThat(callDelta).isBetween(0.0, 1.0);
        assertThat(putDelta).isBetween(-1.0, 0.0);
    }

    @Property
    void gammaAndVegaAreNeverNegativeAndSameForCallAndPut(
            @ForAll @DoubleRange(min = 1, max = 500) double s,
            @ForAll @DoubleRange(min = 0.01, max = 5) double t,
            @ForAll @DoubleRange(min = 0.01, max = 2) double sigma) {
        Greeks call = BlackScholes.greeks(OptionRight.CALL, s, STRIKE, t, 0.03, 0.01, sigma);
        Greeks put = BlackScholes.greeks(OptionRight.PUT, s, STRIKE, t, 0.03, 0.01, sigma);
        assertThat(call.gamma()).isGreaterThanOrEqualTo(0.0);
        assertThat(call.vega()).isGreaterThanOrEqualTo(0.0);
        assertThat(put.gamma()).isEqualTo(call.gamma());
        assertThat(put.vega()).isEqualTo(call.vega());
    }

    @Property
    void priceNeverDecreasesWithVolatility(
            @ForAll @DoubleRange(min = 20, max = 300) double s,
            @ForAll @DoubleRange(min = 0.05, max = 3) double t,
            @ForAll @DoubleRange(min = 0.05, max = 1.5) double sigma,
            @ForAll @DoubleRange(min = 0.001, max = 0.5) @Scale(3) double extra) {
        for (OptionRight right : OptionRight.values()) {
            double low = BlackScholes.price(right, s, STRIKE, t, 0.03, 0.0, sigma);
            double high = BlackScholes.price(right, s, STRIKE, t, 0.03, 0.0, sigma + extra);
            assertThat(high).isGreaterThanOrEqualTo(low - 1e-12);
        }
    }

    @Property
    void callRisesAndPutFallsWithTheUnderlying(
            @ForAll @DoubleRange(min = 20, max = 300) double s,
            @ForAll @DoubleRange(min = 0.05, max = 3) double t,
            @ForAll @DoubleRange(min = 0.05, max = 1.5) double sigma,
            @ForAll @DoubleRange(min = 0.01, max = 20) double move) {
        double callLow = BlackScholes.price(OptionRight.CALL, s, STRIKE, t, 0.03, 0.0, sigma);
        double callHigh = BlackScholes.price(OptionRight.CALL, s + move, STRIKE, t, 0.03, 0.0, sigma);
        double putLow = BlackScholes.price(OptionRight.PUT, s, STRIKE, t, 0.03, 0.0, sigma);
        double putHigh = BlackScholes.price(OptionRight.PUT, s + move, STRIKE, t, 0.03, 0.0, sigma);
        assertThat(callHigh).isGreaterThanOrEqualTo(callLow - 1e-12);
        assertThat(putHigh).isLessThanOrEqualTo(putLow + 1e-12);
    }

    @Property
    void impliedVolatilityRoundTrip(
            @ForAll @DoubleRange(min = 50, max = 200) double s,
            @ForAll @DoubleRange(min = 0.05, max = 3) double t,
            @ForAll @DoubleRange(min = 0.05, max = 2) double sigma,
            @ForAll @DoubleRange(min = 0, max = 0.08) double r,
            @ForAll @DoubleRange(min = 0, max = 0.05) double q) {
        for (OptionRight right : OptionRight.values()) {
            double price = BlackScholes.price(right, s, STRIKE, t, r, q, sigma);
            ImpliedVolatilityResult result = ImpliedVolatility.solve(right, price, s, STRIKE, t, r, q);
            // Prices that are numerically at a bound have no usable implied volatility; skip those draws.
            Assume.that(result instanceof Found);
            double back = BlackScholes.price(right, s, STRIKE, t, r, q, ((Found) result).volatility());
            assertThat(back).isCloseTo(price, within(1e-8));
        }
    }
}
