package com.svava.pricing.math;

import com.svava.pricing.model.math.Greeks;
import com.svava.pricing.model.math.OptionRight;

/**
 * Black-Scholes for European options with a continuous dividend yield. Pure functions on {@code double}; no Spring,
 * no I/O. Rounding to money types happens at the service boundary, not here. Formulas and units: docs/domain/glossary.md.
 *
 * <p>Inputs: S spot, K strike, T years to expiry, r risk-free rate, q dividend yield, sigma annualized volatility.
 * Invalid inputs throw {@link IllegalArgumentException}; the application layer validates first and maps to error codes.
 * T = 0 or sigma = 0 return the intrinsic value of the forward.
 */
public final class BlackScholes {

    /** Calendar days per year, the divisor that turns theta per year into theta per day. */
    public static final double DAYS_PER_YEAR = 365.0;
    private static final double PER_POINT = 100.0;

    private BlackScholes() {
    }

    /**
     * Black-Scholes price of a European option, in the same currency unit as the spot and strike.
     *
     * @param right call or put
     * @param s     spot price of the underlying, positive
     * @param k     strike, positive
     * @param t     time to expiry in years, zero or more (zero returns the intrinsic value)
     * @param r     continuously compounded risk-free rate, per year as a fraction (0.05 is 5%)
     * @param q     continuous dividend yield, per year as a fraction
     * @param sigma annualized volatility as a fraction (0.20 is 20%), zero or more (zero returns the forward intrinsic value)
     * @return the option price, zero or more
     * @throws IllegalArgumentException if an argument is null, NaN, infinite or outside the ranges above
     */
    public static double price(OptionRight right, double s, double k, double t, double r, double q, double sigma) {
        validate(right, s, k, t, r, q, sigma);
        double discountR = Math.exp(-r * t);
        double discountQ = Math.exp(-q * t);
        if (isDegenerate(t, sigma)) {
            double forwardValue = s * discountQ - k * discountR;
            return Math.max(right == OptionRight.CALL ? forwardValue : -forwardValue, 0.0);
        }
        double sqrtT = Math.sqrt(t);
        double d1 = (Math.log(s / k) + (r - q + 0.5 * sigma * sigma) * t) / (sigma * sqrtT);
        double d2 = d1 - sigma * sqrtT;
        if (right == OptionRight.CALL) {
            return s * discountQ * NormalDistribution.cdf(d1) - k * discountR * NormalDistribution.cdf(d2);
        }
        return k * discountR * NormalDistribution.cdf(-d2) - s * discountQ * NormalDistribution.cdf(-d1);
    }

    /**
     * Greeks of a European option in Svava units: delta and gamma per 1.00 of underlying, vega per volatility point,
     * theta per calendar day, rho per percentage point of rate. At T = 0 or sigma = 0 the values follow the degenerate
     * convention in docs/domain/glossary.md.
     *
     * @param right call or put
     * @param s     spot price of the underlying, positive
     * @param k     strike, positive
     * @param t     time to expiry in years, zero or more
     * @param r     continuously compounded risk-free rate, per year as a fraction
     * @param q     continuous dividend yield, per year as a fraction
     * @param sigma annualized volatility as a fraction, zero or more
     * @return the five Greeks
     * @throws IllegalArgumentException if an argument is null, NaN, infinite or outside the ranges above
     */
    public static Greeks greeks(OptionRight right, double s, double k, double t, double r, double q, double sigma) {
        validate(right, s, k, t, r, q, sigma);
        double discountR = Math.exp(-r * t);
        double discountQ = Math.exp(-q * t);

        double nd1;
        double nd1Neg;
        double nd2;
        double nd2Neg;
        double gamma;
        double vegaPerUnit;
        double decay; // the sigma-driven part of theta, per year
        if (isDegenerate(t, sigma)) {
            boolean callInTheMoney = s * discountQ > k * discountR;
            nd1 = callInTheMoney ? 1.0 : 0.0;
            nd2 = nd1;
            nd1Neg = 1.0 - nd1;
            nd2Neg = nd1Neg;
            gamma = 0.0;
            vegaPerUnit = 0.0;
            decay = 0.0;
        } else {
            double sqrtT = Math.sqrt(t);
            double d1 = (Math.log(s / k) + (r - q + 0.5 * sigma * sigma) * t) / (sigma * sqrtT);
            double d2 = d1 - sigma * sqrtT;
            double phi1 = NormalDistribution.pdf(d1);
            nd1 = NormalDistribution.cdf(d1);
            nd1Neg = NormalDistribution.cdf(-d1);
            nd2 = NormalDistribution.cdf(d2);
            nd2Neg = NormalDistribution.cdf(-d2);
            gamma = discountQ * phi1 / (s * sigma * sqrtT);
            vegaPerUnit = s * discountQ * phi1 * sqrtT;
            decay = -s * discountQ * phi1 * sigma / (2.0 * sqrtT);
        }

        double delta;
        double thetaPerYear;
        double rhoPerUnit;
        if (right == OptionRight.CALL) {
            delta = discountQ * nd1;
            thetaPerYear = decay - r * k * discountR * nd2 + q * s * discountQ * nd1;
            rhoPerUnit = k * t * discountR * nd2;
        } else {
            delta = -discountQ * nd1Neg;
            thetaPerYear = decay + r * k * discountR * nd2Neg - q * s * discountQ * nd1Neg;
            rhoPerUnit = -k * t * discountR * nd2Neg;
        }
        return new Greeks(delta, gamma, vegaPerUnit / PER_POINT, thetaPerYear / DAYS_PER_YEAR, rhoPerUnit / PER_POINT);
    }

    private static boolean isDegenerate(double t, double sigma) {
        return t == 0.0 || sigma == 0.0;
    }

    private static void validate(OptionRight right, double s, double k, double t, double r, double q, double sigma) {
        if (right == null) {
            throw new IllegalArgumentException("right must not be null");
        }
        requirePositive("spot", s);
        requirePositive("strike", k);
        requireNonNegative("time to expiry", t);
        requireNonNegative("volatility", sigma);
        requireFinite("rate", r);
        requireFinite("dividend yield", q);
    }

    private static void requirePositive(String name, double value) {
        if (!(value > 0.0) || Double.isInfinite(value)) {
            throw new IllegalArgumentException(name + " must be positive and finite: " + value);
        }
    }

    private static void requireNonNegative(String name, double value) {
        if (!(value >= 0.0) || Double.isInfinite(value)) {
            throw new IllegalArgumentException(name + " must be non-negative and finite: " + value);
        }
    }

    private static void requireFinite(String name, double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be finite: " + value);
        }
    }
}
