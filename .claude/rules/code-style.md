# Code style rules
- Java 25 Corretto, Maven. Package root `com.svava.<service>` (`com.svava.pricing`, `com.svava.oms`); tests under `com.svava.tests`.
- Structured JSON logs that always include the correlation ID. No secrets in logs; no account identifiers beyond fictional test IDs.
- Config via environment variables; `.env` is gitignored and never committed.
- Keep services thin: prefer simple, readable code over frameworks and abstraction.
- Do not commit until asked (see `git.md`); no code before the plan is approved (see `docs/design/plan.md`).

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
