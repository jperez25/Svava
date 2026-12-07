package com.svava.pricing.math;

import static com.svava.pricing.math.BlackScholes.greeks;
import static com.svava.pricing.math.BlackScholes.price;
import static com.svava.pricing.model.math.OptionRight.CALL;
import static com.svava.pricing.model.math.OptionRight.PUT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.svava.pricing.model.math.Greeks;
import com.svava.pricing.model.math.OptionRight;
import org.junit.jupiter.api.Test;

class BlackScholesTest {

    // Reference case from docs/domain/glossary.md: S=100, K=100, T=1, r=5%, q=0, sigma=20%.
    private static final double S = 100, K = 100, T = 1, R = 0.05, Q = 0.0, SIGMA = 0.20;
    private static final double REF_TOLERANCE = 1e-4;

    @Test
    void referencePrices() {
        assertThat(price(CALL, S, K, T, R, Q, SIGMA)).isCloseTo(10.4506, within(REF_TOLERANCE));
        assertThat(price(PUT, S, K, T, R, Q, SIGMA)).isCloseTo(5.5735, within(REF_TOLERANCE));
    }

    @Test
    void referenceCallGreeksInSvavaUnits() {
        Greeks g = greeks(CALL, S, K, T, R, Q, SIGMA);
        assertThat(g.delta()).isCloseTo(0.6368, within(REF_TOLERANCE));
        assertThat(g.gamma()).isCloseTo(0.018762, within(1e-6));
        assertThat(g.vega()).isCloseTo(0.37524, within(1e-5));
        assertThat(g.theta()).isCloseTo(-6.4140 / 365.0, within(1e-5));
        assertThat(g.rho()).isCloseTo(0.532325, within(1e-6));
    }

    @Test
    void referencePutGreeksInSvavaUnits() {
        Greeks g = greeks(PUT, S, K, T, R, Q, SIGMA);
        assertThat(g.delta()).isCloseTo(-0.3632, within(REF_TOLERANCE));
        assertThat(g.gamma()).isCloseTo(0.018762, within(1e-6));
        assertThat(g.vega()).isCloseTo(0.37524, within(1e-5));
        assertThat(g.theta()).isCloseTo(-1.6579 / 365.0, within(1e-5));
        assertThat(g.rho()).isCloseTo(-0.418905, within(1e-6));
    }

    // Greeks against finite differences of the price (central differences, in Svava units).
    @Test
    void greeksMatchFiniteDifferences() {
        double q = 0.02;
        for (OptionRight right : OptionRight.values()) {
            Greeks g = greeks(right, 105, 100, 0.75, R, q, 0.3);

            double h = 0.01;
            double up = price(right, 105 + h, 100, 0.75, R, q, 0.3);
            double mid = price(right, 105, 100, 0.75, R, q, 0.3);
            double down = price(right, 105 - h, 100, 0.75, R, q, 0.3);
            assertThat(g.delta()).as("%s delta", right).isCloseTo((up - down) / (2 * h), within(1e-6));
            assertThat(g.gamma()).as("%s gamma", right).isCloseTo((up - 2 * mid + down) / (h * h), within(1e-6));

            double dv = 1e-4;
            double vega = (price(right, 105, 100, 0.75, R, q, 0.3 + dv) - price(right, 105, 100, 0.75, R, q, 0.3 - dv))
                    / (2 * dv) / 100.0;
            assertThat(g.vega()).as("%s vega", right).isCloseTo(vega, within(1e-6));

            double dt = 1e-5;
            double theta = -(price(right, 105, 100, 0.75 + dt, R, q, 0.3) - price(right, 105, 100, 0.75 - dt, R, q, 0.3))
                    / (2 * dt) / 365.0;
            assertThat(g.theta()).as("%s theta", right).isCloseTo(theta, within(1e-6));

            double dr = 1e-5;
            double rho = (price(right, 105, 100, 0.75, R + dr, q, 0.3) - price(right, 105, 100, 0.75, R - dr, q, 0.3))
                    / (2 * dr) / 100.0;
            assertThat(g.rho()).as("%s rho", right).isCloseTo(rho, within(1e-6));
        }
    }

    @Test
    void expiryDayReturnsIntrinsicValue() {
        assertThat(price(CALL, 110, 100, 0, R, Q, SIGMA)).isEqualTo(10.0);
        assertThat(price(CALL, 90, 100, 0, R, Q, SIGMA)).isZero();
        assertThat(price(PUT, 90, 100, 0, R, Q, SIGMA)).isEqualTo(10.0);
        assertThat(price(PUT, 110, 100, 0, R, Q, SIGMA)).isZero();
    }

    @Test
    void zeroVolatilityReturnsForwardIntrinsicValue() {
        double expected = 100 - 90 * Math.exp(-R * 2);
        assertThat(price(CALL, 100, 90, 2, R, Q, 0.0)).isCloseTo(expected, within(1e-12));
        assertThat(price(PUT, 100, 90, 2, R, Q, 0.0)).isZero();
    }

    @Test
    void degenerateGreeksAreStepLike() {
        Greeks itmCall = greeks(CALL, 110, 100, 0, R, Q, SIGMA);
        assertThat(itmCall.delta()).isEqualTo(1.0);
        assertThat(itmCall.gamma()).isZero();
        assertThat(itmCall.vega()).isZero();
        assertThat(greeks(CALL, 90, 100, 0, R, Q, SIGMA).delta()).isZero();
        assertThat(greeks(PUT, 90, 100, 0, R, Q, SIGMA).delta()).isEqualTo(-1.0);
        assertThat(greeks(PUT, 110, 100, 0, R, Q, SIGMA).delta()).isZero();
        assertThat(Double.isFinite(greeks(CALL, 110, 100, 0, R, Q, SIGMA).theta())).isTrue();
    }

    @Test
    void deepInTheMoneyCallApproachesDiscountedForward() {
        double expected = 1000 - 100 * Math.exp(-R * T);
        assertThat(price(CALL, 1000, 100, T, R, Q, SIGMA)).isCloseTo(expected, within(1e-9));
        assertThat(greeks(CALL, 1000, 100, T, R, Q, SIGMA).delta()).isCloseTo(1.0, within(1e-9));
    }

    @Test
    void deepOutOfTheMoneyIsTinyButNeverNegative() {
        double call = price(CALL, 10, 1000, 0.1, R, Q, SIGMA);
        double put = price(PUT, 1000, 10, 0.1, R, Q, SIGMA);
        assertThat(call).isBetween(0.0, 1e-12);
        assertThat(put).isBetween(0.0, 1e-12);
        assertThat(greeks(PUT, 1000, 10, 0.1, R, Q, SIGMA).delta()).isBetween(-1e-12, 0.0);
    }

    @Test
    void veryHighVolatilityStaysBelowTheSpot() {
        double call = price(CALL, S, K, T, R, Q, 5.0);
        assertThat(call).isLessThan(S).isGreaterThan(90.0);
        assertThat(Double.isFinite(greeks(CALL, S, K, T, R, Q, 5.0).vega())).isTrue();
    }

    @Test
    void invalidInputIsRejected() {
        assertThatThrownBy(() -> price(null, S, K, T, R, Q, SIGMA)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> price(CALL, 0, K, T, R, Q, SIGMA)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> price(CALL, -1, K, T, R, Q, SIGMA)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> price(CALL, S, 0, T, R, Q, SIGMA)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> price(CALL, S, -5, T, R, Q, SIGMA)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> price(CALL, S, K, -0.1, R, Q, SIGMA)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> price(CALL, S, K, T, R, Q, -0.2)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> price(CALL, Double.NaN, K, T, R, Q, SIGMA)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> price(CALL, S, K, T, Double.NaN, Q, SIGMA)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> greeks(PUT, S, K, T, R, Double.POSITIVE_INFINITY, SIGMA))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
