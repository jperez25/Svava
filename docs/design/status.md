# Svava status

Update this file at the end of every phase. A new session starts here.

## Done
- Phase 0 scaffold (SVA-1): repo skeleton, root `pom.xml` (no modules yet), Maven wrapper, rules, skills, plan, glossary, job-ad mapping.
- Plan approved (2026-12-02), with FIX as the primary order flow and REST as secondary. Progress per phase, service and layer is in `docs/design/progress.md`.

- Phase 1, `commons` L1 (module and build): done. `commons/pom.xml`, `package-info.java`, module wired into the root `pom.xml`. `./mvnw clean install` passes.

- Phase 1, `commons` L3 (application): done. `CorrelationId`, `EventEnvelope<T>`, `EnvelopeFactory` (injected `Clock` and event-ID supplier). 24 unit tests pass.
- Phase 1, `pricing` L1 (module and build, SVA-104): done. `services/pricing` module wired into the root `pom.xml`, `PricingApplication`, UTC `Clock` bean, Actuator health, liveness and readiness (port `PRICING_PORT`, default 8081), 3 tests. `./mvnw clean install` passes (enforcer: no Jackson 2).
- Phase 1, `pricing` L2 (core), part 1: `core.BlackScholes` (price, Greeks in Svava units), `NormalDistribution`, `OptionRight`, `Greeks`. Theta formulas and degenerate cases added to the glossary. 16 new tests. Committed in SVA-105.
- Phase 1, `pricing` L2 (core), part 2: `ImpliedVolatility.solve` (Newton with bisection bracket, result type `ImpliedVolatilityResult`), jqwik 1.10.2 added (works with the Boot 4.1 JUnit), 6 properties at 1000 tries each. `pricing` has 33 tests, all passing. L2 is complete. Committed in SVA-105.
- Phase 1, `pricing` L3 (application): `service.PricingService` (`quote`, `impliedVolatility`), `QuoteRequest`, `Quote`, `ImpliedVolatilityRequest/Quote`, `ErrorCode` (MISSING, MUST_BE_POSITIVE, MUST_BE_NON_NEGATIVE, OUT_OF_RANGE, EXPIRY_IN_PAST), `Violation`, `InvalidRequestException` (all violations at once). Scales: price 4, delta/gamma/vega/theta/rho/volatility/T 6, `HALF_EVEN`, rounded once from the exact double. T = calendar days from today (UTC, injected `Clock`) / 365; expiry today = T 0, past = `EXPIRY_IN_PAST`. Limits: spot/strike/price up to 1e9, rate -1..1, yield 0..1, volatility 0..10. Committed in SVA-106.
- Phase 1, `pricing` L4 (REST edge): `PricingController` (`POST /pricing/v1/prices`, `/greeks`, `/implied-volatility`; path rule `/<service>/<version>/<resource>` added to `architecture.md` and applied to all services in the docs), `ApiExceptionHandler` (400 `ErrorResponse{correlationId, errors[{field, code, message}]}`, `MALFORMED_REQUEST`, 500 `INTERNAL_ERROR`), `CorrelationIdFilter`. Decision: the client must send `X-Correlation-Id` or gets 400 (`CORRELATION_ID_REQUIRED` / `CORRELATION_ID_INVALID`); the service never invents one (rule updated in `architecture.md`). One ECS JSON log line per request. `Clock` bean moved to `config/ClockConfig`. 62 tests pass. Committed in SVA-106.
- Phase 1, `pricing` JMH benchmark: `MathBenchmark` (call and put price, Greeks, implied volatility, normal CDF at spot 60/100/160), JMH 1.37, `benchmark` profile in `services/pricing/pom.xml`. First numbers on this machine: price 22-42 ns, Greeks 50-87 ns, implied volatility 0.3-1.2 us. Committed in SVA-107.

## Versions in use
Java 25 (Corretto 25.0.5), Maven 3.9.16 (wrapper), Spring Boot 4.1.2 (BOM), compiler plugin 3.14.1, surefire 3.5.4, enforcer 3.6.2, Jackson 3.1.7 (`tools.jackson`), jackson-annotations 2.21.
- Phase 1, `pricing` L7 (SVA-108): Dockerfile, compose entry, minikube manifest, `platform/scripts` (`deploy.sh`, `deploy-pricing.sh`, `docker.sh`, `teardown.sh`, `port-forward.sh`, `lib.sh`). Docker runs through Colima. Verified in Docker and minikube. Not yet committed.

## Next
1. Phase 1, `pricing` L8: integration testing framework (`tests/core`, steps I1 to I9 in `progress.md`), then `tests/pricing`. Starts only after L7.
2. Stop for questions after each layer.

## Open questions
- None yet.

## Environment notes
- The project is at `/Users/jperez/Projects/Svava`. Reuse patterns from `/Users/jperez/Projects/SafeDrive` (test core: waiter, validators, factories, Allure steps, Gatling load, CI on minikube) and `/Users/jperez/Projects/InsuFind` (fluent tests, unit-test layout). Copy and adapt; do not depend on them.
- SafeDrive uses TestNG; Svava uses JUnit 5, so its `AbstractTest`, suites and listeners need a JUnit 5 equivalent (tags and a smoke gate).
