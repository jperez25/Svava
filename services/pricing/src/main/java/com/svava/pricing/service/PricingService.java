package com.svava.pricing.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import com.svava.pricing.exception.InvalidRequestException;
import com.svava.pricing.math.BlackScholes;
import com.svava.pricing.math.ImpliedVolatility;
import com.svava.pricing.model.math.Greeks;
import com.svava.pricing.model.math.ImpliedVolatilityResult;
import com.svava.pricing.model.math.OptionRight;
import com.svava.pricing.model.service.ErrorCode;
import com.svava.pricing.model.service.ImpliedVolatilityQuote;
import com.svava.pricing.model.service.ImpliedVolatilityRequest;
import com.svava.pricing.model.service.Quote;
import com.svava.pricing.model.service.QuoteRequest;
import com.svava.pricing.model.service.Violation;
import org.springframework.stereotype.Service;

/**
 * Application layer of the pricing service: validates requests, turns the expiry date into years using the injected
 * {@link Clock}, calls the {@code double} core and converts results to {@link BigDecimal} with a fixed scale per
 * field and {@link RoundingMode#HALF_EVEN}. Stateless and thread-safe.
 */
@Service
public class PricingService {

    /** Currency of every price. */
    public static final String CURRENCY = "USD";
    /** Decimals of prices. */
    public static final int PRICE_SCALE = 4;
    /** Decimals of delta, gamma, vega, theta and rho. */
    public static final int GREEK_SCALE = 6;
    /** Decimals of volatility. */
    public static final int VOLATILITY_SCALE = 6;
    /** Decimals of years to expiry. */
    public static final int TIME_SCALE = 6;
    /** Rounding used for every conversion from {@code double}. */
    public static final RoundingMode ROUNDING = RoundingMode.HALF_EVEN;
    /** Largest accepted spot, strike or option price, in USD. */
    public static final BigDecimal MAX_PRICE = BigDecimal.valueOf(1_000_000_000L);
    /** Largest accepted volatility, as a fraction; same limit as the implied volatility search. */
    public static final BigDecimal MAX_VOLATILITY = BigDecimal.valueOf(ImpliedVolatility.MAX_VOLATILITY);

    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param clock source of today's date (UTC); inject a fixed clock in tests
     */
    public PricingService(Clock clock) {
        this.clock = clock;
    }

    /**
     * Prices one European option and computes its Greeks.
     *
     * @param request the option and market inputs; null is rejected
     * @return price and Greeks rounded to the documented scales
     * @throws InvalidRequestException with every violated field if the request is null or invalid
     */
    public Quote quote(QuoteRequest request) {
        if (request == null) {
            throw new InvalidRequestException(List.of(new Violation("request", ErrorCode.MISSING, "request is required")));
        }
        List<Violation> violations = new ArrayList<>();
        requireRight(violations, request.right());
        requirePrice(violations, "spot", request.spot(), true);
        requirePrice(violations, "strike", request.strike(), true);
        requireExpiry(violations, request.expiry());
        requireRange(violations, "rate", request.rate(), BigDecimal.ONE.negate(), BigDecimal.ONE);
        requireRange(violations, "dividendYield", request.dividendYield(), BigDecimal.ZERO, BigDecimal.ONE);
        requireRange(violations, "volatility", request.volatility(), BigDecimal.ZERO, MAX_VOLATILITY);
        throwIfAny(violations);

        double t = yearsToExpiry(request.expiry());
        double s = request.spot().doubleValue();
        double k = request.strike().doubleValue();
        double r = request.rate().doubleValue();
        double q = request.dividendYield().doubleValue();
        double sigma = request.volatility().doubleValue();
        double price = BlackScholes.price(request.right(), s, k, t, r, q, sigma);
        Greeks greeks = BlackScholes.greeks(request.right(), s, k, t, r, q, sigma);
        return new Quote(
                CURRENCY,
                round(price, PRICE_SCALE),
                round(greeks.delta(), GREEK_SCALE),
                round(greeks.gamma(), GREEK_SCALE),
                round(greeks.vega(), GREEK_SCALE),
                round(greeks.theta(), GREEK_SCALE),
                round(greeks.rho(), GREEK_SCALE),
                round(t, TIME_SCALE));
    }

    /**
     * Finds the volatility implied by an observed option price.
     *
     * @param request the option, price and market inputs; null is rejected
     * @return the volatility, or the reason none exists (expired, price outside no-arbitrage bounds, too high)
     * @throws InvalidRequestException with every violated field if the request is null or invalid
     */
    public ImpliedVolatilityQuote impliedVolatility(ImpliedVolatilityRequest request) {
        if (request == null) {
            throw new InvalidRequestException(List.of(new Violation("request", ErrorCode.MISSING, "request is required")));
        }
        List<Violation> violations = new ArrayList<>();
        requireRight(violations, request.right());
        requirePrice(violations, "optionPrice", request.optionPrice(), false);
        requirePrice(violations, "spot", request.spot(), true);
        requirePrice(violations, "strike", request.strike(), true);
        requireExpiry(violations, request.expiry());
        requireRange(violations, "rate", request.rate(), BigDecimal.ONE.negate(), BigDecimal.ONE);
        requireRange(violations, "dividendYield", request.dividendYield(), BigDecimal.ZERO, BigDecimal.ONE);
        throwIfAny(violations);

        ImpliedVolatilityResult result = ImpliedVolatility.solve(
                request.right(),
                request.optionPrice().doubleValue(),
                request.spot().doubleValue(),
                request.strike().doubleValue(),
                yearsToExpiry(request.expiry()),
                request.rate().doubleValue(),
                request.dividendYield().doubleValue());
        return switch (result) {
            case ImpliedVolatilityResult.Found found ->
                    new ImpliedVolatilityQuote(round(found.volatility(), VOLATILITY_SCALE), null);
            case ImpliedVolatilityResult.NotFound notFound -> new ImpliedVolatilityQuote(null, notFound.reason());
        };
    }

    /**
     * Time to expiry in years: whole calendar days from today (UTC, from the injected clock) to the expiry date,
     * divided by 365 (the same divisor as theta per day). Expiry today gives 0. Expects a validated, non-past date.
     */
    double yearsToExpiry(LocalDate expiry) {
        long days = ChronoUnit.DAYS.between(LocalDate.now(clock), expiry);
        return days / BlackScholes.DAYS_PER_YEAR;
    }

    private void requireExpiry(List<Violation> violations, LocalDate expiry) {
        if (expiry == null) {
            violations.add(missing("expiry"));
        } else if (expiry.isBefore(LocalDate.now(clock))) {
            violations.add(new Violation("expiry", ErrorCode.EXPIRY_IN_PAST, "expiry is before today (UTC): " + expiry));
        }
    }

    private static void requireRight(List<Violation> violations, OptionRight right) {
        if (right == null) {
            violations.add(missing("right"));
        }
    }

    private static void requirePrice(List<Violation> violations, String field, BigDecimal value, boolean positive) {
        if (value == null) {
            violations.add(missing(field));
        } else if (positive && value.signum() <= 0) {
            violations.add(new Violation(field, ErrorCode.MUST_BE_POSITIVE, field + " must be greater than 0"));
        } else if (value.signum() < 0) {
            violations.add(new Violation(field, ErrorCode.MUST_BE_NON_NEGATIVE, field + " must be 0 or more"));
        } else if (value.compareTo(MAX_PRICE) > 0) {
            violations.add(new Violation(field, ErrorCode.OUT_OF_RANGE, field + " must be at most " + MAX_PRICE));
        }
    }

    private static void requireRange(
            List<Violation> violations, String field, BigDecimal value, BigDecimal min, BigDecimal max) {
        if (value == null) {
            violations.add(missing(field));
        } else if (value.compareTo(min) < 0 || value.compareTo(max) > 0) {
            violations.add(new Violation(
                    field, ErrorCode.OUT_OF_RANGE, field + " must be from " + min.toPlainString() + " to " + max.toPlainString()));
        }
    }

    private static Violation missing(String field) {
        return new Violation(field, ErrorCode.MISSING, field + " is required");
    }

    private static void throwIfAny(List<Violation> violations) {
        if (!violations.isEmpty()) {
            throw new InvalidRequestException(violations);
        }
    }

    /** Exact binary value of the double rounded once, so no decimal-string double rounding. */
    static BigDecimal round(double value, int scale) {
        return new BigDecimal(value).setScale(scale, ROUNDING);
    }
}
