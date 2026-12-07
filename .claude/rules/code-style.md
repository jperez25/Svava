# Code style rules
- Java 25 Corretto, Maven. Package root `com.svava.<service>` (`com.svava.pricing`, `com.svava.oms`); tests under `com.svava.tests`.
- Structured JSON logs that always include the correlation ID. No secrets in logs; no account identifiers beyond fictional test IDs.
- Config via environment variables; `.env` is gitignored and never committed.
- Keep services thin: prefer simple, readable code over frameworks and abstraction.
- Do not commit until asked (see `git.md`); no code before the plan is approved (see `docs/design/plan.md`).
- Every `public` class, record, enum, interface and method (main code) has Javadoc: what it does, units and valid ranges for
  numeric parameters, and what it throws or returns on bad input. `@Override` methods, test code and trivial record accessors
  are exempt. Package-private and private members get a comment only when the why is not obvious.

# Package layout (every service)
Packages under `com.svava.<service>`; create one only when it has content. Tests mirror the same packages.
- `<area>/` the logic of one area, named after what it does (pricing: `math`, the pure `double` numerics, no Spring, no I/O).
  A service with a single area may use `service/` for it.
- `model/<area>/` records and enums that belong to that area; `model/<area>` mirrors the package that uses them
  (pricing: `model/math`, `model/service`). Data only, no behavior beyond validation of its own fields.
- `service/` application layer: validates requests, orchestrates, converts at the boundary (e.g. `double` to `BigDecimal`).
  Holds the `@Service` classes only; its request/response records and error codes live in `model/service`.
- `exception/` exception classes only. Never under `model`.
- `controller/` REST controllers and the HTTP error mapping (`@RestControllerAdvice`); return DTO records from `model`, never entities.
- `repository/` persistence (Flyway migrations stay in resources); entities live here and never leave the service.
- `messaging/` Kafka producers and consumers; `fix/` FIX sessions and mapping (only `fix-gateway` and `exchange-sim`).
- `config/` Spring configuration (`Clock` bean, Kafka, Jackson).
- Dependencies point inward: `controller`/`messaging`/`fix` -> `service` -> `<area>` and `model`. `<area>` and `model` never import Spring or `service`.

# Money and numbers
- Money, prices, quantities and P&L use `BigDecimal` with an explicit scale and `RoundingMode`; never `double`/`float`.
- The numerical core of pricing (Black-Scholes, Greeks, implied volatility) may use `double` internally, but results are
  converted at the service boundary with a documented rounding rule. Tests compare with an explicit tolerance, never `==`.
- Quantities are whole contracts (`long`); one equity option contract covers 100 shares (a constant, not a literal).
- Currency is always carried with the amount (USD only for now).

# Spring Boot and Jackson
- Spring Boot 4.x only. Do not add Spring Boot 3.x dependencies or starters.
- Jackson 3+ only (`tools.jackson.*`: `tools.jackson.databind.json.JsonMapper`, `tools.jackson.core`). Never use Jackson 2 (`com.fasterxml.jackson.databind` / `com.fasterxml.jackson.core`) and never add the Spring Boot Jackson 2 compatibility module.
- Exception: the Jackson annotations package stays `com.fasterxml.jackson.annotation` (Jackson 3 still uses it). Nothing else under `com.fasterxml.jackson` is allowed.
- Exception: `tests/load` (Gatling) and the Allure report generator may bring Jackson 2 onto their classpath. Test code still uses Jackson 3 only. `commons` and services keep the ban.
- Test libraries (REST Assured, Testcontainers, etc.) must use the Jackson 3 mapper; check `./mvnw dependency:tree` so Jackson 2 does not leak in.
- Use `JsonMapper` (built via builder, one shared instance from Spring), not `new ObjectMapper()`.
