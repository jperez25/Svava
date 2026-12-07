package com.svava.pricing.math;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

class NormalDistributionTest {

    @Test
    void knownValues() {
        assertThat(NormalDistribution.cdf(0.0)).isCloseTo(0.5, within(1e-15));
        assertThat(NormalDistribution.cdf(1.96)).isCloseTo(0.9750021048517795, within(1e-12));
        assertThat(NormalDistribution.cdf(-1.96)).isCloseTo(0.0249978951482205, within(1e-12));
        assertThat(NormalDistribution.cdf(0.35)).isCloseTo(0.6368306511756191, within(1e-12));
    }

    @Test
    void symmetry() {
        for (double x = -8.0; x <= 8.0; x += 0.25) {
            assertThat(NormalDistribution.cdf(x) + NormalDistribution.cdf(-x)).isCloseTo(1.0, within(1e-14));
        }
    }

    @Test
    void tails() {
        assertThat(NormalDistribution.cdf(-40.0)).isZero();
        assertThat(NormalDistribution.cdf(40.0)).isEqualTo(1.0);
        assertThat(NormalDistribution.cdf(-10.0)).isCloseTo(7.619853024160527e-24, within(1e-30));
    }

    /** Independent check: integrate the density with Simpson's rule and compare to the CDF. */
    @Test
    void matchesNumericalIntegrationOfTheDensity() {
        for (double x = -6.0; x <= 6.0; x += 0.5) {
            assertThat(NormalDistribution.cdf(x)).isCloseTo(0.5 + simpson(x), within(1e-10));
        }
    }

    private static double simpson(double upper) {
        int n = 2000;
        double h = upper / n;
        double sum = NormalDistribution.pdf(0.0) + NormalDistribution.pdf(upper);
        for (int i = 1; i < n; i++) {
            sum += NormalDistribution.pdf(i * h) * (i % 2 == 0 ? 2.0 : 4.0);
        }
        return sum * h / 3.0;
    }
}
