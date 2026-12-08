# Architecture rules
- One service, one job. No shared tables: one schema and one DB user per service. A user only has grants on its own schema; no cross-schema joins or foreign keys.
- Services talk through Kafka (async). HTTP only at the edges (read APIs, order entry). FIX only at `fix-gateway` (client-facing acceptor, exchange-facing initiator) and `exchange-sim` (acceptor).
- FIX is the primary order flow: a client FIX session into `fix-gateway` is the "real user" path. REST order entry on `oms` is the secondary path and must converge with FIX into the same `oms` order intake (Kafka `orders.in`), so both paths share one state machine and one set of rules.
- Delivery is at-least-once: every event has a unique event ID and consumers are idempotent.
- A correlation ID is created at the edge and propagated through every event, log line, HTTP call and FIX message (custom tag or ClOrdID mapping). For inbound FIX, `fix-gateway` creates it at logon-to-order time and keeps the client ClOrdID mapped to it. For REST, the client creates it and must send `X-Correlation-Id` on every business request (not on Actuator); a missing or invalid value gets `400`, so an error the client sees can always be traced by an ID the client already holds. The service never invents one for a REST call.
- `commons` holds only the envelope, correlation ID and config. Never put business logic there.
- REST paths are `/<service>/<version>/<resource>`, e.g. `/pricing/v1/prices`. The service name is the Maven module name, the version starts at `v1` and changes only on a breaking change. Actuator stays at `/actuator`, outside the versioned path.
- Every service exposes health and readiness endpoints (Actuator).
- Unprocessable events go to a dead-letter topic and must be replayable.
- Every list endpoint is paginated and sorted deterministically.
- Schema changes only through Flyway migrations (never edit an applied one). Seed data is fictional.
- Time is injected (`java.time.Clock`), never read from `Instant.now()` inside business logic, so tests can control expiry, market hours and replays. All timestamps are UTC.
- Entities never leave a service: controllers return DTO records. Black-box tests never import service code or touch a service database.
- Safety: paper trading only. No real broker, exchange or market-data credentials in the repo, ever.

# Observability (logging)
- Log at boundaries, not at every internal call. Each log line follows the format rules in `code-style.md` (structured JSON, correlation ID, no secrets).
- Mandatory log points:
  - Inbound: every request, Kafka event and FIX message received (event ID, correlation ID, topic or message type).
  - Outbound: every call to another service, Kafka publish and FIX message sent, plus its result (success or failure, latency).
  - Decisions and state changes: every order state transition, every rejection with its reason code, every risk check pass or fail, every duplicate skipped by idempotency.
  - Failure handling: every retry, dead-letter routing and replay.
  - Lifecycle: startup, shutdown, FIX logon and logout, Kafka rebalance, config errors.
- An internal call is logged only when it can fail and the failure changes the flow; log the failure where it is caught, once.
- Do not log in hot paths (e.g. each Black-Scholes call); use metrics or `DEBUG` there.
- Levels: `INFO` boundary crossings and state changes, `WARN` rejections, retries and duplicates, `ERROR` dead-lettered events and unhandled failures, `DEBUG` internals.
- Logs are for operators and debugging, not a test interface. Black-box tests verify behavior only through APIs, FIX and Kafka messages, never by reading service logs.
