package com.svava.pricing.exception;

import java.util.List;
import java.util.stream.Collectors;

import com.svava.pricing.model.service.Violation;

/** Thrown when a pricing request breaks one or more validation rules. Carries every violation, not only the first. */
public class InvalidRequestException extends RuntimeException {

    private final transient List<Violation> violations;

    /**
     * Creates the exception.
     *
     * @param violations the rejected fields, at least one; copied defensively
     */
    public InvalidRequestException(List<Violation> violations) {
        super(violations.stream().map(v -> v.field() + ":" + v.code()).collect(Collectors.joining(", ")));
        this.violations = List.copyOf(violations);
    }

    /**
     * Returns the rejected fields.
     *
     * @return an unmodifiable list in field order, never empty
     */
    public List<Violation> violations() {
        return violations;
    }
}
