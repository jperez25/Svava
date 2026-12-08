# Svava progress

Tracks the build per phase, per service, per layer (part 1) and the tests (part 2). Update after every layer.
Work rule: one layer at a time, then stop for questions before the next one. Phases are defined in `docs/design/plan.md`.

Status: `TODO`, `DOING`, `DONE`, `N/A` (the layer does not apply to this service).

## Layers (apply to every service, in this order)
| # | Layer | What it contains |
|---|---|---|
| L1 | Module and build | Maven module, parent wiring, dependencies, package `com.svava.<service>`, app class |
| L2 | Core logic | Pure domain code with no Spring and no I/O (for `pricing`: Black-Scholes, Greeks, implied volatility) |
| L3 | Application | Use cases, input validation rules, conversion to `BigDecimal` with scale and `RoundingMode`, injected `Clock` |
| L4 | API | Controllers, request/response DTO records, error format, pagination where it lists |
| L5 | Platform | Actuator health and readiness, JSON logs with correlation ID, config from environment variables |
| L6 | Messaging and persistence | Kafka topics and consumers/producers, Flyway migrations, schema, dead-letter and replay |
| L7 | Packaging and run | Docker image, docker compose entry, runs locally |

## Part 1: Application

### Phase 1: Pricing
| Service | L1 | L2 | L3 | L4 | L5 | L6 | L7 |
|---|---|---|---|---|---|---|---|
| `commons` (envelope, correlation ID, config) | DONE | N/A | DONE | N/A | N/A | N/A | N/A |
| `pricing` | DONE | DONE | DONE | DONE | DONE | N/A | TODO |

Notes (verified 2026-12-08): `pricing` L3 and L4 are covered by `status.md` (62 tests). `pricing` L5 is done: Actuator health, liveness and
readiness, ECS JSON logs with the correlation ID from the MDC, and the only setting the service has (`PRICING_PORT`, default 8081) comes
from the environment. `commons` L5 is N/A for now: `commons` has no config code; it becomes a layer again if a second service needs shared config.
`pricing` L7 (Dockerfile, compose entry) has not started.

Decision (commons): it stays minimal (envelope, correlation ID, config). Shared plumbing such as idempotent-consumer helpers,
MDC propagation or dead-letter setup is extracted only when a second service needs the same code (expected in phase 2).
Formulas and domain models never go in `commons`.

Open design decisions for `pricing` (decide when the layer needs them):
- DECIDED (L2): an implied volatility that cannot be found is a result, not an exception: `ImpliedVolatilityResult.NotFound(reason)` with `EXPIRED`, `BELOW_INTRINSIC`, `ABOVE_UPPER_BOUND` or `NO_CONVERGENCE`. L3 maps the reason to an error code.
- DECIDED (L2): dividend yield `q` is included; theta uses 365 calendar days.
- Rounding scale and `RoundingMode` per output field.
- Dividend yield in Phase 1 or not.
- One endpoint per calculation or one that returns price, Greeks and volatility together.
- Day count for theta (365 calendar days, check `docs/domain/glossary.md`).

### Phase 2: Market data
| Service | L1 | L2 | L3 | L4 | L5 | L6 | L7 |
|---|---|---|---|---|---|---|---|
| `market-data` | TODO | TODO | TODO | TODO | TODO | TODO | TODO |
| `simulator` | TODO | TODO | TODO | N/A | N/A | N/A | TODO |

### Phase 3: Exchange and FIX
| Service | L1 | L2 | L3 | L4 | L5 | L6 | L7 |
|---|---|---|---|---|---|---|---|
| `exchange-sim` | TODO | TODO | TODO | N/A | TODO | N/A | TODO |
| `fix-gateway` (client acceptor + exchange initiator) | TODO | TODO | TODO | N/A | TODO | TODO | TODO |

### Phase 4: OMS and P&L
| Service | L1 | L2 | L3 | L4 | L5 | L6 | L7 |
|---|---|---|---|---|---|---|---|
| `oms` | TODO | TODO | TODO | TODO | TODO | TODO | TODO |

### Phase 5: Risk
| Service | L1 | L2 | L3 | L4 | L5 | L6 | L7 |
|---|---|---|---|---|---|---|---|
| `risk` | TODO | TODO | TODO | TODO | TODO | TODO | TODO |

### Phases 6 to 9
Not broken into layers yet (scenarios and CI, ML and LLM evaluation, governance, self-healing agent). Layers are defined when the phase starts.

## Part 2: Testing

Test types: `UNIT` reference values and examples; `PROP` jqwik properties; `BOUND` boundary and error cases;
`CONTRACT` black-box through the real interface (REST, Kafka, FIX); `BENCH` JMH; `E2E` several services; `LOAD` Gatling; `CHAOS` fault injection.

### Test platform (`tests/core`)
| Item | Status |
|---|---|
| Module and build (`tests/core`) | TODO |
| REST client and fluent validators | TODO |
| Factories (fictional data) and `Ids` | TODO |
| Waiter (poll with timeout) | TODO |
| Allure steps and report | TODO |
| Constants (HTTP status, order states, topics) | TODO |
| JUnit 5 tags and smoke gate | TODO |
| FIX test client (phase 3) | TODO |
| Kafka helpers (phase 2) | TODO |

### Phase 1: Pricing (`tests/pricing`, unit tests inside `pricing`)
| Test area | Type | Status |
|---|---|---|
| Black-Scholes call and put against independent reference values, explicit tolerance | UNIT | DONE |
| Greeks against reference values, units as in the glossary | UNIT | DONE |
| Greeks against finite differences | UNIT | DONE |
| Put-call parity | PROP | DONE |
| Delta bounds (call 0 to 1, put -1 to 0); gamma and vega never negative | PROP | DONE |
| Price monotonic in volatility; call increasing and put decreasing in the underlying | PROP | DONE |
| Implied volatility round trip (price to volatility to price) | PROP | DONE |
| Zero volatility, expiry day, expired option | BOUND | DONE (expired = negative T is invalid) |
| Deep in-the-money and deep out-of-the-money | BOUND | DONE |
| Very high volatility; price outside no-arbitrage bounds for implied volatility | BOUND | DONE |
| Invalid input (negative price, negative strike, bad right) returns the documented error | BOUND | DONE at service level (`InvalidRequestException` + `ErrorCode`); HTTP mapping in L4 |
| `BigDecimal` rounding at the service boundary | UNIT | DONE |
| REST contract: status codes, response schema, validation errors, health and readiness | CONTRACT | DONE in `pricing` (MockMvc); black-box version in `tests/pricing` TODO |
| Correlation ID required (400 if missing or invalid), returned and logged | CONTRACT | DONE in `pricing` for returned/required; logged is checked by hand only (logs are not a test interface) |
| JMH benchmark of the pure calculation | BENCH | DONE (`MathBenchmark`, run with `./mvnw -pl services/pricing -Pbenchmark test-compile exec:exec`; not part of the normal build) |

### Phase 2: Market data
| Test area | Type | Status |
|---|---|---|
| Ordering, duplicates, late and out-of-order ticks | CONTRACT | TODO |
| Consumer lag, dead-letter and replay | CONTRACT | TODO |
| WebSocket feed | CONTRACT | TODO |
| Scenario determinism (same scenario, same ticks) | UNIT | TODO |

### Phase 3: Exchange and FIX
| Test area | Type | Status |
|---|---|---|
| Logon, logout, heartbeat (client and exchange sessions) | CONTRACT | TODO |
| Sequence gaps and resend | CONTRACT | TODO |
| Malformed messages and rejects | CONTRACT | TODO |
| Partial fills | CONTRACT | TODO |
| Matching engine price-time priority | UNIT | TODO |

### Phase 4: OMS and P&L
| Test area | Type | Status |
|---|---|---|
| Allowed and rejected state transitions | UNIT | TODO |
| Cancel/replace races, duplicate order IDs | CONTRACT | TODO |
| P&L equals the sum of fills | PROP | TODO |
| Same order over FIX and over REST gives the same outcome | CONTRACT | TODO |

### Phase 5: Risk
| Test area | Type | Status |
|---|---|---|
| Boundary tests on every limit | BOUND | TODO |
| Greeks exposure after a fill | CONTRACT | TODO |
| First end-to-end test: read exposure, send FIX order, get fill, check position and exposure | E2E | TODO |

### Phases 6 to 9
Scenario replays, Gatling p99/p99.9, Toxiproxy chaos, ML and LLM evaluation, audit trail, self-healing agent. Defined when each phase starts.
