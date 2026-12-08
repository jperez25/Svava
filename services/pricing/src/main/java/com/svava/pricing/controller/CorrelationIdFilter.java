package com.svava.pricing.controller;

import java.io.IOException;
import java.util.List;

import com.svava.commons.CorrelationId;
import com.svava.pricing.model.controller.ApiErrorCode;
import com.svava.pricing.model.controller.ErrorDetail;
import com.svava.pricing.model.controller.ErrorResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

/**
 * Requires a valid {@code X-Correlation-Id} header on every {@code /pricing/**} request, puts it in the logging
 * context, echoes it in the response, and writes one log line per request (method, path, status, latency).
 * A missing or invalid header gets 400; the service never creates an ID for the client. Actuator paths are not filtered.
 */
@Component
public class CorrelationIdFilter extends OncePerRequestFilter {

    private static final Logger LOG = LoggerFactory.getLogger(CorrelationIdFilter.class);
    private static final String PREFIX = "/pricing/";

    private final JsonMapper jsonMapper;

    /**
     * Creates the filter.
     *
     * @param jsonMapper the shared Jackson mapper, used to write the 400 body
     */
    public CorrelationIdFilter(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long start = System.nanoTime();
        String raw = request.getHeader(CorrelationId.HEADER);
        CorrelationId id = null;
        ApiErrorCode problem = null;
        if (raw == null || raw.isBlank()) {
            problem = ApiErrorCode.CORRELATION_ID_REQUIRED;
        } else {
            try {
                id = CorrelationId.of(raw);
            } catch (IllegalArgumentException e) {
                problem = ApiErrorCode.CORRELATION_ID_INVALID;
            }
        }
        try {
            if (id != null) {
                MDC.put(CorrelationId.LOG_KEY, id.value());
                response.setHeader(CorrelationId.HEADER, id.value());
                chain.doFilter(request, response);
            } else {
                reject(response, problem);
            }
        } finally {
            log(request, response, start);
            MDC.remove(CorrelationId.LOG_KEY);
        }
    }

    private void reject(HttpServletResponse response, ApiErrorCode problem) throws IOException {
        ErrorDetail detail = new ErrorDetail(CorrelationId.HEADER, problem.name(),
                CorrelationId.HEADER + " must be 1 to 64 characters from A-Z, a-z, 0-9, '-' and '_'");
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.setContentType("application/json");
        jsonMapper.writeValue(response.getOutputStream(), new ErrorResponse(null, List.of(detail)));
    }

    private static void log(HttpServletRequest request, HttpServletResponse response, long start) {
        int status = response.getStatus();
        var builder = status >= 500 ? LOG.atError() : status >= 400 ? LOG.atWarn() : LOG.atInfo();
        builder.addKeyValue("method", request.getMethod())
                .addKeyValue("path", request.getRequestURI())
                .addKeyValue("status", status)
                .addKeyValue("latencyMs", (System.nanoTime() - start) / 1_000_000.0)
                .log("request handled");
    }
}
