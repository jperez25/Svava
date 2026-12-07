package com.svava.pricing.model.math;

/**
 * Sensitivities in Svava units (see docs/domain/glossary.md): delta and gamma per 1.00 of underlying,
 * vega per 1 volatility point (0.01), theta per calendar day, rho per 1 percentage point of rate.
 */
public record Greeks(double delta, double gamma, double vega, double theta, double rho) {
}
