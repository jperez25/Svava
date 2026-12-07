package com.svava.pricing.service;

import static com.svava.pricing.model.math.OptionRight.CALL;
import static com.svava.pricing.model.math.OptionRight.PUT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import com.svava.pricing.exception.InvalidRequestException;
import com.svava.pricing.model.math.ImpliedVolatilityResult.Reason;
import com.svava.pricing.model.math.OptionRight;
import com.svava.pricing.model.service.ErrorCode;
import com.svava.pricing.model.service.ImpliedVolatilityQuote;
import com.svava.pricing.model.service.ImpliedVolatilityRequest;
import com.svava.pricing.model.service.Quote;
import com.svava.pricing.model.service.QuoteRequest;
import com.svava.pricing.model.service.Violation;
import org.junit.jupiter.api.Test;

class PricingServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-07T23:30:00Z"), ZoneOffset.UTC);
    private static final PricingService SERVICE = new PricingService(CLOCK);

    private static BigDecimal d(String value) {
        return new BigDecimal(value);
    }

    /** Glossary reference case: S=100, K=100, one year (365 days), r=5%, q=0, sigma=20%. */
    private static QuoteRequest reference(OptionRight right) {
        return new QuoteRequest(right, d("100"), d("100"), TODAY.plusDays(365), d("0.05"), d("0"), d("0.20"));
    }

    private static QuoteRequest with(QuoteRequest r, BigDecimal spot, BigDecimal strike, LocalDate expiry,
            BigDecimal rate, BigDecimal yield, BigDecimal vol, OptionRight right) {
        return new QuoteRequest(right, spot, strike, expiry, rate, yield, vol);
    }

    private static InvalidRequestException rejected(QuoteRequest request) {
        return (InvalidRequestException) catchThrowable(() -> SERVICE.quote(request));
    }

    private static Throwable catchThrowable(Runnable runnable) {
        try {
            runnable.run();
        } catch (Throwable t) {
            return t;
        }
        throw new AssertionError("expected an exception");
    }

    // --- rounding and conversion ---

    @Test
    void referenceCallIsRoundedToTheDocumentedScales() {
        Quote q = SERVICE.quote(reference(CALL));
        assertThat(q.currency()).isEqualTo("USD");
        assertThat(q.price()).isEqualByComparingTo("10.4506").extracting(BigDecimal::scale).isEqualTo(4);
        assertThat(q.delta()).isEqualByComparingTo("0.636831");
        assertThat(q.yearsToExpiry()).isEqualByComparingTo("1.000000");
        assertThat(q).extracting(
                        x -> x.delta().scale(), x -> x.gamma().scale(), x -> x.vega().scale(),
                        x -> x.theta().scale(), x -> x.rho().scale(), x -> x.yearsToExpiry().scale())
                .containsExactly(6, 6, 6, 6, 6, 6);
    }

    @Test
    void referencePutPrice() {
        assertThat(SERVICE.quote(reference(PUT)).price()).isEqualByComparingTo("5.5735");
    }

    @Test
    void roundingIsHalfEvenOnExactTies() {
        assertThat(PricingService.round(2.5, 0)).isEqualByComparingTo("2");
        assertThat(PricingService.round(3.5, 0)).isEqualByComparingTo("4");
        assertThat(PricingService.round(0.125, 2)).isEqualByComparingTo("0.12");
        assertThat(PricingService.round(0.375, 2)).isEqualByComparingTo("0.38");
        assertThat(PricingService.round(-2.5, 0)).isEqualByComparingTo("-2");
    }

    @Test
    void tinyNegativeValuesRoundToZeroWithTheFullScale() {
        BigDecimal zero = PricingService.round(-1e-12, 6);
        assertThat(zero).isEqualByComparingTo("0");
        assertThat(zero.scale()).isEqualTo(6);
    }

    // --- expiry date to T ---

    @Test
    void yearsToExpiryCountsCalendarDaysOver365() {
        assertThat(SERVICE.yearsToExpiry(TODAY)).isZero();
        assertThat(SERVICE.yearsToExpiry(TODAY.plusDays(1))).isEqualTo(1.0 / 365.0);
        assertThat(SERVICE.yearsToExpiry(TODAY.plusDays(730))).isEqualTo(2.0);
    }

    @Test
    void todayIsReadFromTheInjectedClockInUtc() {
        Clock lateUtc = Clock.fixed(Instant.parse("2026-12-07T23:59:59Z"), ZoneOffset.UTC);
        Clock nextDay = Clock.fixed(Instant.parse("2026-12-08T00:00:00Z"), ZoneOffset.UTC);
        QuoteRequest expiryDec8 = reference(CALL);
        expiryDec8 = with(expiryDec8, d("100"), d("100"), LocalDate.of(2026, 12, 8), d("0.05"), d("0"), d("0.2"), CALL);
        assertThat(new PricingService(lateUtc).quote(expiryDec8).yearsToExpiry()).isEqualByComparingTo("0.002740");
        assertThat(new PricingService(nextDay).quote(expiryDec8).yearsToExpiry()).isEqualByComparingTo("0");
    }

    @Test
    void expiryTodayPricesAtIntrinsicValue() {
        QuoteRequest itm = with(null, d("105"), d("100"), TODAY, d("0"), d("0"), d("0.2"), CALL);
        Quote q = SERVICE.quote(itm);
        assertThat(q.price()).isEqualByComparingTo("5.0000");
        assertThat(q.yearsToExpiry()).isEqualByComparingTo("0");
        assertThat(q.gamma()).isEqualByComparingTo("0");
    }

    // --- validation ---

    @Test
    void nullRequestIsRejected() {
        assertThatThrownBy(() -> SERVICE.quote(null)).isInstanceOf(InvalidRequestException.class)
                .extracting(e -> ((InvalidRequestException) e).violations().get(0).code()).isEqualTo(ErrorCode.MISSING);
    }

    @Test
    void missingRightIsRejected() {
        assertThat(rejected(with(null, d("100"), d("100"), TODAY, d("0"), d("0"), d("0.2"), null)).violations())
                .extracting(Violation::field, Violation::code).containsExactly(tuple("right", ErrorCode.MISSING));
    }

    @Test
    void negativeAndZeroSpotAndStrikeAreRejected() {
        assertThat(rejected(with(null, d("-1"), d("0"), TODAY, d("0"), d("0"), d("0.2"), CALL)).violations())
                .extracting(Violation::field, Violation::code)
                .containsExactly(tuple("spot", ErrorCode.MUST_BE_POSITIVE), tuple("strike", ErrorCode.MUST_BE_POSITIVE));
    }

    @Test
    void expiredOptionIsRejectedButTodayIsNot() {
        assertThat(rejected(with(null, d("100"), d("100"), TODAY.minusDays(1), d("0"), d("0"), d("0.2"), CALL))
                .violations()).extracting(Violation::field, Violation::code)
                .containsExactly(tuple("expiry", ErrorCode.EXPIRY_IN_PAST));
    }

    @Test
    void outOfRangeInputsAreRejected() {
        QuoteRequest bad = with(null, d("1000000001"), d("100"), TODAY, d("1.01"), d("-0.01"), d("10.01"), PUT);
        assertThat(rejected(bad).violations()).extracting(Violation::field, Violation::code).containsExactly(
                tuple("spot", ErrorCode.OUT_OF_RANGE), tuple("rate", ErrorCode.OUT_OF_RANGE),
                tuple("dividendYield", ErrorCode.OUT_OF_RANGE), tuple("volatility", ErrorCode.OUT_OF_RANGE));
    }

    @Test
    void rangeLimitsAreInclusive() {
        QuoteRequest edge = with(null, d("1000000000"), d("0.0001"), TODAY, d("-1"), d("1"), d("10"), CALL);
        assertThat(SERVICE.quote(edge).price()).isNotNull();
        assertThat(SERVICE.quote(with(null, d("100"), d("100"), TODAY.plusDays(30), d("0"), d("0"), d("0"), PUT)).price())
                .isNotNull();
    }

    @Test
    void everyMissingFieldIsReportedTogether() {
        assertThat(rejected(new QuoteRequest(null, null, null, null, null, null, null)).violations())
                .extracting(Violation::field).containsExactly(
                        "right", "spot", "strike", "expiry", "rate", "dividendYield", "volatility");
    }

    // --- implied volatility ---

    private static ImpliedVolatilityRequest iv(String price, LocalDate expiry) {
        return new ImpliedVolatilityRequest(CALL, d(price), d("100"), d("100"), expiry, d("0.05"), d("0"));
    }

    @Test
    void impliedVolatilityRecoversTheReferenceVolatility() {
        ImpliedVolatilityQuote out = SERVICE.impliedVolatility(iv("10.4506", TODAY.plusDays(365)));
        assertThat(out.reason()).isNull();
        assertThat(out.volatility().scale()).isEqualTo(6);
        assertThat(out.volatility().doubleValue()).isEqualTo(0.20, org.assertj.core.data.Offset.offset(1e-4));
    }

    @Test
    void impliedVolatilityReportsWhyNoneExists() {
        assertThat(SERVICE.impliedVolatility(iv("0.5", TODAY.plusDays(365))).reason()).isEqualTo(Reason.BELOW_INTRINSIC);
        assertThat(SERVICE.impliedVolatility(iv("100", TODAY.plusDays(365))).reason()).isEqualTo(Reason.ABOVE_UPPER_BOUND);
        assertThat(SERVICE.impliedVolatility(iv("5", TODAY)).reason()).isEqualTo(Reason.EXPIRED);
        assertThat(SERVICE.impliedVolatility(iv("5", TODAY)).volatility()).isNull();
    }

    @Test
    void impliedVolatilityValidatesItsInput() {
        ImpliedVolatilityRequest bad = new ImpliedVolatilityRequest(
                null, d("-1"), d("0"), d("100"), TODAY.minusDays(1), d("0.05"), d("0"));
        assertThatThrownBy(() -> SERVICE.impliedVolatility(bad)).isInstanceOf(InvalidRequestException.class)
                .satisfies(e -> assertThat(((InvalidRequestException) e).violations())
                        .extracting(Violation::field, Violation::code).containsExactly(
                                tuple("right", ErrorCode.MISSING), tuple("optionPrice", ErrorCode.MUST_BE_NON_NEGATIVE),
                                tuple("spot", ErrorCode.MUST_BE_POSITIVE), tuple("expiry", ErrorCode.EXPIRY_IN_PAST)));
        assertThatThrownBy(() -> SERVICE.impliedVolatility(null)).isInstanceOf(InvalidRequestException.class);
    }
}
