package com.svava.pricing.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import com.svava.pricing.service.PricingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Contract tests of the REST edge: paths, status codes, response schema, errors and the correlation ID. */
@WebMvcTest(PricingController.class)
@Import({PricingService.class, CorrelationIdFilter.class, PricingControllerTest.FixedClock.class})
class PricingControllerTest {

    /** Today is 2026-12-07, so expiry 2027-12-07 is exactly 365 days (T = 1). */
    static class FixedClock {
        @Bean
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-12-07T12:00:00Z"), ZoneOffset.UTC);
        }
    }

    private static final String ID = "client-req-42";
    private static final String OPTION = """
            {"right":"CALL","spot":100,"strike":100,"expiry":"2027-12-07","rate":0.05,"dividendYield":0,"volatility":0.20}""";

    @Autowired
    MockMvc mvc;

    private ResultActions send(String path, String body, String correlationId) throws Exception {
        var request = post(path).contentType(MediaType.APPLICATION_JSON).content(body);
        if (correlationId != null) {
            request.header("X-Correlation-Id", correlationId);
        }
        return mvc.perform(request);
    }

    // --- happy paths ---

    @Test
    void pricesReturnsPriceCurrencyAndTime() throws Exception {
        send("/pricing/v1/prices", OPTION, ID)
                .andExpect(status().isOk())
                .andExpect(header().string("X-Correlation-Id", ID))
                .andExpect(jsonPath("$.currency").value("USD"))
                .andExpect(jsonPath("$.price").value(10.4506))
                .andExpect(jsonPath("$.yearsToExpiry").value(1.0));
    }

    @Test
    void greeksReturnsTheFiveGreeks() throws Exception {
        send("/pricing/v1/greeks", OPTION, ID)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.delta").value(0.636831))
                .andExpect(jsonPath("$.gamma").exists())
                .andExpect(jsonPath("$.vega").exists())
                .andExpect(jsonPath("$.theta").exists())
                .andExpect(jsonPath("$.rho").exists())
                .andExpect(jsonPath("$.price").doesNotExist());
    }

    @Test
    void impliedVolatilityReturnsTheVolatility() throws Exception {
        send("/pricing/v1/implied-volatility", """
                {"right":"CALL","optionPrice":10.4506,"spot":100,"strike":100,"expiry":"2027-12-07","rate":0.05,"dividendYield":0}""", ID)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.volatility").exists())
                .andExpect(jsonPath("$.reason").doesNotExist());
    }

    @Test
    void impliedVolatilityWithoutASolutionIsStill200WithAReason() throws Exception {
        send("/pricing/v1/implied-volatility", """
                {"right":"CALL","optionPrice":0.5,"spot":100,"strike":100,"expiry":"2027-12-07","rate":0.05,"dividendYield":0}""", ID)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reason").value("BELOW_INTRINSIC"))
                .andExpect(jsonPath("$.volatility").doesNotExist());
    }

    // --- correlation ID ---

    @Test
    void missingCorrelationIdIs400AndNothingIsInvented() throws Exception {
        send("/pricing/v1/prices", OPTION, null)
                .andExpect(status().isBadRequest())
                .andExpect(header().doesNotExist("X-Correlation-Id"))
                .andExpect(jsonPath("$.correlationId").value(nullValue()))
                .andExpect(jsonPath("$.errors[0].code").value("CORRELATION_ID_REQUIRED"))
                .andExpect(jsonPath("$.errors[0].field").value("X-Correlation-Id"));
    }

    @Test
    void blankAndInvalidCorrelationIdsAre400() throws Exception {
        send("/pricing/v1/prices", OPTION, " ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].code").value("CORRELATION_ID_REQUIRED"));
        send("/pricing/v1/prices", OPTION, "bad id with spaces")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].code").value("CORRELATION_ID_INVALID"));
        send("/pricing/v1/prices", OPTION, "x".repeat(65))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].code").value("CORRELATION_ID_INVALID"));
    }

    @Test
    void everyBusinessEndpointRequiresTheHeader() throws Exception {
        for (String path : new String[] {"/pricing/v1/prices", "/pricing/v1/greeks", "/pricing/v1/implied-volatility"}) {
            send(path, OPTION, null).andExpect(status().isBadRequest());
        }
    }

    // --- validation and malformed input ---

    @Test
    void validationErrorsListEveryFieldAndEchoTheCorrelationId() throws Exception {
        send("/pricing/v1/prices", """
                {"right":"PUT","spot":-1,"strike":0,"expiry":"2020-01-01","rate":0.05,"dividendYield":0,"volatility":0.2}""", ID)
                .andExpect(status().isBadRequest())
                .andExpect(header().string("X-Correlation-Id", ID))
                .andExpect(jsonPath("$.correlationId").value(ID))
                .andExpect(jsonPath("$.errors", hasSize(3)))
                .andExpect(jsonPath("$.errors[0].field").value("spot"))
                .andExpect(jsonPath("$.errors[0].code").value("MUST_BE_POSITIVE"))
                .andExpect(jsonPath("$.errors[1].field").value("strike"))
                .andExpect(jsonPath("$.errors[2].code").value("EXPIRY_IN_PAST"));
    }

    @Test
    void missingFieldsAreReportedAsMissing() throws Exception {
        send("/pricing/v1/greeks", "{}", ID)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasSize(7)))
                .andExpect(jsonPath("$.errors[0].code").value("MISSING"));
    }

    @Test
    void unknownRightIsMalformed() throws Exception {
        send("/pricing/v1/prices", OPTION.replace("CALL", "CALLL"), ID)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].code").value("MALFORMED_REQUEST"));
    }

    @Test
    void brokenJsonWrongTypesAndBadDatesAreMalformed() throws Exception {
        for (String body : new String[] {
                "{not json", "[]", OPTION.replace("0.20", "\"high\""), OPTION.replace("2027-12-07", "07/12/2027")}) {
            send("/pricing/v1/prices", body, ID)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].code").value("MALFORMED_REQUEST"))
                    .andExpect(jsonPath("$.correlationId").value(ID));
        }
    }

    @Test
    void emptyBodyIsMalformed() throws Exception {
        mvc.perform(post("/pricing/v1/prices").contentType(MediaType.APPLICATION_JSON).header("X-Correlation-Id", ID))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].code").value("MALFORMED_REQUEST"));
    }

    @Test
    void errorBodiesNeverLeakInternals() throws Exception {
        String body = send("/pricing/v1/prices", "{not json", ID).andReturn().getResponse().getContentAsString();
        org.assertj.core.api.Assertions.assertThat(body).doesNotContain("Exception", "jackson", "at com.");
    }
}
