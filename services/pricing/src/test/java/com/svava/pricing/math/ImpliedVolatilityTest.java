package com.svava.pricing.math;

import static com.svava.pricing.model.math.OptionRight.CALL;
import static com.svava.pricing.model.math.OptionRight.PUT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.svava.pricing.model.math.ImpliedVolatilityResult.Found;
import com.svava.pricing.model.math.ImpliedVolatilityResult.NotFound;
import com.svava.pricing.model.math.ImpliedVolatilityResult.Reason;
import com.svava.pricing.model.math.ImpliedVolatilityResult;
import com.svava.pricing.model.math.OptionRight;
import org.junit.jupiter.api.Test;

class ImpliedVolatilityTest {

    // Glossary reference case: S=100, K=100, T=1, r=5%, q=0, sigma=20%.
    private static final double S = 100, K = 100, T = 1, R = 0.05, Q = 0.0;

    private static double volatilityOf(ImpliedVolatilityResult result) {
        assertThat(result).isInstanceOf(Found.class);
        return ((Found) result).volatility();
    }

    @Test
    void recoversTheReferenceVolatility() {
        assertThat(volatilityOf(ImpliedVolatility.solve(CALL, 10.4506, S, K, T, R, Q))).isCloseTo(0.20, within(1e-4));
        assertThat(volatilityOf(ImpliedVolatility.solve(PUT, 5.5735, S, K, T, R, Q))).isCloseTo(0.20, within(1e-4));
    }

    @Test
    void roundTripOnAGrid() {
        double[] spots = {60, 100, 150};
        double[] times = {0.05, 0.5, 2};
        double[] vols = {0.05, 0.2, 0.6, 1.5};
        double[] yields = {0.0, 0.03};
        for (OptionRight right : OptionRight.values()) {
            for (double s : spots) {
                for (double t : times) {
                    for (double v : vols) {
                        for (double q : yields) {
                            double price = BlackScholes.price(right, s, K, t, R, q, v);
                            ImpliedVolatilityResult result = ImpliedVolatility.solve(right, price, s, K, t, R, q);
                            if (result instanceof Found found) {
                                double back = BlackScholes.price(right, s, K, t, R, q, found.volatility());
                                assertThat(back).as("%s s=%s t=%s v=%s q=%s", right, s, t, v, q)
                                        .isCloseTo(price, within(1e-9));
                            } else {
                                // Only allowed when the price is numerically at a bound (vega underflow far from the money).
                                assertThat(((NotFound) result).reason()).as("%s s=%s t=%s v=%s q=%s", right, s, t, v, q)
                                        .isIn(Reason.BELOW_INTRINSIC, Reason.ABOVE_UPPER_BOUND);
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    void priceBelowIntrinsicIsReported() {
        // Call S=110, K=100: lower bound is about 14.88.
        assertThat(ImpliedVolatility.solve(CALL, 10.0, 110, K, T, R, Q)).isEqualTo(new NotFound(Reason.BELOW_INTRINSIC));
        assertThat(ImpliedVolatility.solve(PUT, 1.0, 90, K, T, R, Q)).isEqualTo(new NotFound(Reason.BELOW_INTRINSIC));
    }

    @Test
    void priceAtOrAboveTheUpperBoundIsReported() {
        assertThat(ImpliedVolatility.solve(CALL, 100.0, S, K, T, R, Q)).isEqualTo(new NotFound(Reason.ABOVE_UPPER_BOUND));
        assertThat(ImpliedVolatility.solve(CALL, 120.0, S, K, T, R, Q)).isEqualTo(new NotFound(Reason.ABOVE_UPPER_BOUND));
        double discountedStrike = K * Math.exp(-R * T);
        assertThat(ImpliedVolatility.solve(PUT, discountedStrike + 1, S, K, T, R, Q))
                .isEqualTo(new NotFound(Reason.ABOVE_UPPER_BOUND));
    }

    @Test
    void priceEqualToTheLowerBoundGivesZeroVolatility() {
        double lower = BlackScholes.price(CALL, 110, K, T, R, Q, 0.0);
        assertThat(volatilityOf(ImpliedVolatility.solve(CALL, lower, 110, K, T, R, Q))).isZero();
        assertThat(volatilityOf(ImpliedVolatility.solve(CALL, 0.0, 90, 200, T, R, Q))).isZero();
    }

    @Test
    void priceJustInsideTheUpperBoundNeedsMoreThanTheMaximumVolatility() {
        assertThat(ImpliedVolatility.solve(CALL, 99.9999999, 100, 100, 1, 0.0, 0.0))
                .isEqualTo(new NotFound(Reason.NO_CONVERGENCE));
    }

    @Test
    void expiredOptionHasNoImpliedVolatility() {
        assertThat(ImpliedVolatility.solve(CALL, 10.0, 110, K, 0.0, R, Q)).isEqualTo(new NotFound(Reason.EXPIRED));
    }

    @Test
    void invalidInputIsRejected() {
        assertThatThrownBy(() -> ImpliedVolatility.solve(null, 5, S, K, T, R, Q))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ImpliedVolatility.solve(CALL, -1, S, K, T, R, Q))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ImpliedVolatility.solve(CALL, Double.NaN, S, K, T, R, Q))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ImpliedVolatility.solve(CALL, 5, 0, K, T, R, Q))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ImpliedVolatility.solve(CALL, 5, S, K, -1, R, Q))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
