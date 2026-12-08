package com.svava.pricing.controller;

import java.util.List;

import com.svava.commons.CorrelationId;
import com.svava.pricing.exception.InvalidRequestException;
import com.svava.pricing.model.controller.ApiErrorCode;
import com.svava.pricing.model.controller.ErrorDetail;
import com.svava.pricing.model.controller.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps exceptions to {@link ErrorResponse} bodies. Never exposes stack traces or internal messages. */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /**
     * Maps a rejected request to 400 with every violated field.
     *
     * @param e the validation failure
     * @return 400 and the list of violations
     */
    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ErrorResponse> invalid(InvalidRequestException e) {
        List<ErrorDetail> errors = e.violations().stream()
                .map(v -> new ErrorDetail(v.field(), v.code().name(), v.message()))
                .toList();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse(correlationId(), errors));
    }

    /**
     * Maps an unreadable body (missing, bad JSON, wrong type, unknown option right or bad date) to 400.
     *
     * @param e the parse failure; its message is not echoed
     * @return 400 with {@link ApiErrorCode#MALFORMED_REQUEST}
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> unreadable(HttpMessageNotReadableException e) {
        ErrorDetail detail = new ErrorDetail(null, ApiErrorCode.MALFORMED_REQUEST.name(),
                "request body is missing, not valid JSON, or has a value of the wrong type");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse(correlationId(), List.of(detail)));
    }

    /**
     * Maps any other failure to 500 with a generic body; the cause is logged once here.
     *
     * @param e the unexpected failure
     * @return 500 with {@link ApiErrorCode#INTERNAL_ERROR}
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> unexpected(Exception e) {
        LOG.error("unhandled failure", e);
        ErrorDetail detail = new ErrorDetail(null, ApiErrorCode.INTERNAL_ERROR.name(), "internal error");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse(correlationId(), List.of(detail)));
    }

    private static String correlationId() {
        return MDC.get(CorrelationId.LOG_KEY);
    }
}
