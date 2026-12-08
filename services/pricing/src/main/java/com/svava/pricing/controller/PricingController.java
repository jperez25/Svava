package com.svava.pricing.controller;

import com.svava.pricing.model.controller.GreeksResponse;
import com.svava.pricing.model.controller.ImpliedVolatilityResponse;
import com.svava.pricing.model.controller.PriceResponse;
import com.svava.pricing.model.service.ImpliedVolatilityQuote;
import com.svava.pricing.model.service.ImpliedVolatilityRequest;
import com.svava.pricing.model.service.Quote;
import com.svava.pricing.model.service.QuoteRequest;
import com.svava.pricing.service.PricingService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST edge of the pricing service. Every request needs the {@code X-Correlation-Id} header (checked by
 * {@link CorrelationIdFilter}). Bad input returns 400 with an {@code ErrorResponse} (see {@link ApiExceptionHandler}).
 */
@RestController
@RequestMapping("/pricing/v1")
public class PricingController {

    private final PricingService service;

    /**
     * Creates the controller.
     *
     * @param service the application layer
     */
    public PricingController(PricingService service) {
        this.service = service;
    }

    /**
     * Prices a European option.
     *
     * @param request option and market inputs; ranges are on {@link QuoteRequest}
     * @return 200 with the price and years to expiry; 400 if the body or a field is invalid
     */
    @PostMapping("/prices")
    public PriceResponse prices(@RequestBody QuoteRequest request) {
        Quote quote = service.quote(request);
        return new PriceResponse(quote.currency(), quote.price(), quote.yearsToExpiry());
    }

    /**
     * Computes the Greeks of a European option.
     *
     * @param request option and market inputs; ranges are on {@link QuoteRequest}
     * @return 200 with the five Greeks; 400 if the body or a field is invalid
     */
    @PostMapping("/greeks")
    public GreeksResponse greeks(@RequestBody QuoteRequest request) {
        Quote quote = service.quote(request);
        return new GreeksResponse(quote.delta(), quote.gamma(), quote.vega(), quote.theta(), quote.rho());
    }

    /**
     * Finds the volatility implied by an option price.
     *
     * @param request option, price and market inputs; ranges are on {@link ImpliedVolatilityRequest}
     * @return 200 with the volatility or the reason none exists; 400 if the body or a field is invalid
     */
    @PostMapping("/implied-volatility")
    public ImpliedVolatilityResponse impliedVolatility(@RequestBody ImpliedVolatilityRequest request) {
        ImpliedVolatilityQuote quote = service.impliedVolatility(request);
        return new ImpliedVolatilityResponse(quote.volatility(), quote.reason());
    }
}
