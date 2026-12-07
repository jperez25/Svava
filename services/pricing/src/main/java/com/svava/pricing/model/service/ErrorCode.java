package com.svava.pricing.model.service;

/** Machine-readable reason why a pricing request was rejected. Stable: clients and tests match on these names. */
public enum ErrorCode {
    /** A required field is absent (null). */
    MISSING,
    /** The value must be greater than zero. */
    MUST_BE_POSITIVE,
    /** The value must be zero or more. */
    MUST_BE_NON_NEGATIVE,
    /** The value is outside the allowed range documented on the request field. */
    OUT_OF_RANGE,
    /** The expiry date is before today (UTC). Expiry today is valid and prices at intrinsic value. */
    EXPIRY_IN_PAST
}
