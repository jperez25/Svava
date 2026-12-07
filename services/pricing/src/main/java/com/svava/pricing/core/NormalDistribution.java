package com.svava.pricing.core;

/** Standard normal distribution. CDF uses the Hart algorithm as refined by West (double precision). */
public final class NormalDistribution {

    private static final double INV_SQRT_2PI = 0.3989422804014327;

    private NormalDistribution() {
    }

    /**
     * Standard normal density.
     *
     * @param x any real number
     * @return the density at {@code x}, in (0, 0.3989]
     */
    public static double pdf(double x) {
        return INV_SQRT_2PI * Math.exp(-0.5 * x * x);
    }

    /**
     * Standard normal cumulative distribution, accurate to about 1e-15 and symmetric: {@code cdf(x) + cdf(-x) = 1}.
     * Tails are computed directly, so deep negative values keep their relative precision.
     *
     * @param x any real number
     * @return the probability that a standard normal variable is at most {@code x}, in [0, 1]
     */
    public static double cdf(double x) {
        double abs = Math.abs(x);
        double upperTail;
        if (abs > 37.0) {
            upperTail = 0.0;
        } else {
            double e = Math.exp(-abs * abs / 2.0);
            if (abs < 7.07106781186547) {
                double b = 3.52624965998911E-02 * abs + 0.700383064443688;
                b = b * abs + 6.37396220353165;
                b = b * abs + 33.912866078383;
                b = b * abs + 112.079291497871;
                b = b * abs + 221.213596169931;
                b = b * abs + 220.206867912376;
                double numerator = e * b;
                b = 8.83883476483184E-02 * abs + 1.75566716318264;
                b = b * abs + 16.064177579207;
                b = b * abs + 86.7807322029461;
                b = b * abs + 296.564248779674;
                b = b * abs + 637.333633378831;
                b = b * abs + 793.826512519948;
                b = b * abs + 440.413735824752;
                upperTail = numerator / b;
            } else {
                double b = abs + 0.65;
                b = abs + 4.0 / b;
                b = abs + 3.0 / b;
                b = abs + 2.0 / b;
                b = abs + 1.0 / b;
                upperTail = e / b / 2.506628274631;
            }
        }
        return x > 0 ? 1.0 - upperTail : upperTail;
    }
}
