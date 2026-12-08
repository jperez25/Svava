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
| L7 | Packaging and deploy | Docker image, docker compose entry, minikube manifests (Deployment, Service, probes on the Actuator endpoints). The app runs in both Docker and minikube. The platform part (compose file, cluster setup, scripts in `platform/`) is shared by all services; each service adds only its own image and manifests |
| L8 | Integration tests | The service's tests in `tests/<service>`, run against the deployed stack. The first service to reach L8 also builds the shared framework (`tests/core`); see Part 2 |

## Part 1: Application

### Phase 1: Pricing
| Service | L1 | L2 | L3 | L4 | L5 | L6 | L7 | L8 |
|---|---|---|---|---|---|---|---|---|
| `commons` (envelope, correlation ID, config) | DONE | N/A | DONE | N/A | N/A | N/A | N/A | N/A |
| `pricing` | DONE | DONE | DONE | DONE | DONE | N/A | DONE | TODO |

Notes (verified 2026-12-08): `pricing` L3 and L4 are covered by `status.md` (62 tests). `pricing` L5 is done: Actuator health, liveness and
readiness, ECS JSON logs with the correlation ID from the MDC, and the only setting the service has (`PRICING_PORT`, default 8081) comes
from the environment. `commons` L5 is N/A for now: `commons` has no config code; it becomes a layer again if a second service needs shared config.
`pricing` L7 is done (SVA-108): `services/pricing/Dockerfile` (jar built by `mvnw`, thin Corretto 25 image, non-root), `platform/infra/docker-compose.yml`,
`platform/services/pricing/pricing.yaml` (Deployment, Service, probes on `/actuator/health/{liveness,readiness}`), namespace `svava`. Verified in both
runtimes with a quote request (200) and a request without `X-Correlation-Id` (400). `pricing` L8 starts after L7.

Platform scripts (`platform/scripts/`, shared helpers in `lib.sh`). Docker runs through Colima. Every script starts what it needs (Colima, then minikube) when it is down;
`CPUS` (default 4) and `MEMORY` in GB (default 8, minikube gets 1 less) size the VM.
- `deploy.sh [all|down|status]`: all services in order, each through its own script; services without a script are skipped.
- `deploy-<service>.sh` (`deploy-pricing.sh`): one service alone, for isolated testing. A new service adds one three-line script.
- `docker.sh up [service...] | down | status`: the same stack in plain Docker with compose.
- `teardown.sh <service>|all|minikube|colima`: one single-word argument. A service is removed from minikube and Docker; `all` deletes the namespace and runs compose down; `minikube` stops minikube; `colima` stops minikube, then the VM. It never starts anything and is safe to run twice. `deploy.sh down` is the same as `teardown.sh all`.
- `port-forward.sh [down]`: minikube services on `localhost` (pricing on 8081).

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
| Service | L1 | L2 | L3 | L4 | L5 | L6 | L7 | L8 |
|---|---|---|---|---|---|---|---|---|
| `market-data` | TODO | TODO | TODO | TODO | TODO | TODO | TODO | TODO |
| `simulator` | TODO | TODO | TODO | N/A | N/A | N/A | TODO | TODO |

### Phase 3: Exchange and FIX
| Service | L1 | L2 | L3 | L4 | L5 | L6 | L7 | L8 |
|---|---|---|---|---|---|---|---|---|
| `exchange-sim` | TODO | TODO | TODO | N/A | TODO | N/A | TODO | TODO |
| `fix-gateway` (client acceptor + exchange initiator) | TODO | TODO | TODO | N/A | TODO | TODO | TODO | TODO |

### Phase 4: OMS and P&L
| Service | L1 | L2 | L3 | L4 | L5 | L6 | L7 | L8 |
|---|---|---|---|---|---|---|---|---|
| `oms` | TODO | TODO | TODO | TODO | TODO | TODO | TODO | TODO |

### Phase 5: Risk
| Service | L1 | L2 | L3 | L4 | L5 | L6 | L7 | L8 |
|---|---|---|---|---|---|---|---|---|
| `risk` | TODO | TODO | TODO | TODO | TODO | TODO | TODO | TODO |

### Phases 6 to 9
Not broken into layers yet (scenarios and CI, ML and LLM evaluation, governance, self-healing agent). Layers are defined when the phase starts.

## Part 2: Testing

Test types: `UNIT` reference values and examples; `PROP` jqwik properties; `BOUND` boundary and error cases;
`CONTRACT` black-box through the real interface (REST, Kafka, FIX); `BENCH` JMH; `E2E` several services; `LOAD` Gatling; `CHAOS` fault injection.

### Integration testing (the `tests/` modules; called black-box in older docs)
Integration tests run against the real, running stack (services deployed in Docker or minikube, see L7). They integrate all
the components and check that everything works together, only through the real interfaces (REST, Kafka, FIX). They never import
service code or touch a service database. Unit and property tests stay inside the services.

The framework is general: it serves every service, not only `pricing`. It is built in steps (each a ticket) when the first service
reaches L8, which needs L7 done first (there is nothing to run against before that).

| Step | What | Status |
|---|---|---|
| I1 | Shared framework module and build (`tests/core`): JUnit 5, AssertJ, REST Assured on Jackson 3, Allure; wired into the root `pom.xml`; enforcer keeps Jackson 2 out. Each service later gets its own `tests/<service>` module that depends on it | TODO |
| I2 | Constants (HTTP status, error codes, paths) and `Ids` (correlation IDs) | TODO |
| I3 | Config and REST client: base URLs from environment variables (same tests run against Docker and minikube), `X-Correlation-Id` on every business request | TODO |
| I4 | Models and factories (fictional data): `aCallQuoteRequest()`, `anExpiredOption()`; Lombok `@With` and `@Builder` records | TODO |
| I5 | Fluent validators: master validator for any response, children for the specific part; no waiting or fetching inside | TODO |
| I6 | Waiter (poll with timeout, never `Thread.sleep`) | TODO |
| I7 | Allure steps and report | TODO |
| I8 | JUnit 5 tags and smoke gate (a failing `smoke` run skips `regression`) | TODO |
| I9 | `tests/pricing`, the first service module: health and readiness (smoke), then the pricing contract and error cases (regression) | TODO |
| I10 | FIX test client (Phase 3) | TODO |
| I11 | Kafka helpers (Phase 2) | TODO |

Order: L7 first, then I1 to I9 in sequence. I10 and I11 wait for their phases.

### Phase 1: Pricing (integration tests in `tests/pricing`, unit tests inside `pricing`)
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
| REST contract: status codes, response schema, validation errors, health and readiness | CONTRACT | DONE in `pricing` (MockMvc); integration version in `tests/pricing` TODO (step I9, layer L8) |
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
