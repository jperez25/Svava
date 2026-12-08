# Svava plan

Status: APPROVED (2026-12-02). Progress is tracked in `docs/design/progress.md`. Tickets are `SVA-<n>`; the scaffold is SVA-1.

## 1. Goal
Learn trading fundamentals and how trading systems are tested, by building a small paper-trading options platform and a serious
test platform around it. The target skills are in `docs/learning/job-ad-mapping.md`. Services stay thin; the tests are the deliverable.

## 2. What we build
| Part | Job | Notes |
|---|---|---|
| `pricing` | Black-Scholes price and Greeks, implied volatility, later binomial (American) | Pure math plus a REST API |
| `market-data` | Publishes quotes and trades to Kafka and a WebSocket feed from a simulator | Scenarios: calm, volatility spike, expiry day, corporate action |
| `exchange-sim` | Fake exchange: a simple matching engine with a FIX acceptor | Stands in for CBOE/ISE |
| `fix-gateway` | The FIX edge: acceptor for clients (the primary way to enter orders) and initiator toward the exchange; turns FIX into events and back | QuickFIX/J. Two sessions, one job: FIX connectivity |
| `oms` | Order lifecycle, fills, positions, P&L | One intake for both entries. REST order entry is the secondary path; FIX is the primary |
| `risk` | Pre-trade checks (limits, fat finger, expiry) and live exposure by Greeks | The protector: Svava |
| `ml/` | Volatility forecast, drift detection, model gates, LLM evaluation harness | Python, pytest, MLflow |
| `agent/` | Self-healing test agent triggered by deploys | Python, pytest, last phase |
| `tests/` | The test platform: core, per-service, e2e, scenarios, load, chaos | JUnit 5 |

## 3. Phases and tickets
Each phase ends with passing tests and an updated `docs/design/status.md`. Learn the finance first (`docs/domain/glossary.md`), then code.

| # | Phase | What | Learn |
|---|---|---|---|
| 0 | Scaffold | Repo skeleton, rules, skills, plan (SVA-1) | |
| 1 | Pricing | `commons`, `pricing` service, `tests/core`, `tests/pricing`. Unit tests with reference values, jqwik properties (put-call parity, delta bounds, monotonicity), boundary cases (zero vol, expiry day, deep ITM/OTM). JMH benchmark. Deployed in Docker and minikube (layer L7) before the integration tests start (layer L8). | Options, Greeks, implied volatility |
| 2 | Market data | `market-data` and the `simulator`. Kafka topics, WebSocket feed, Testcontainers Kafka tests: ordering, duplicates, late and out-of-order ticks, consumer lag, dead-letter and replay. TimescaleDB for ticks. | Quotes, trades, order book basics, time-series data |
| 3 | Exchange and FIX | `exchange-sim` and `fix-gateway` with QuickFIX/J, both sessions: client acceptor and exchange initiator. A FIX test client in `tests/core` plays the user. Tests for session logon/logout, sequence gaps and resend, heartbeats, malformed messages, rejects, partial fills, on both legs. Until `oms` exists (phase 4), the gateway routes client orders straight to the exchange so the FIX flow is testable end to end. | FIX protocol, execution reports, exchange connectivity |
| 4 | OMS and P&L | `oms`: state machine, fills, positions, realized and unrealized P&L. Takes over the order intake from the gateway (Kafka `orders.in`); REST order entry added as the secondary path. Illegal transitions, cancel/replace races, duplicate order IDs, FIX and REST giving the same result for the same order. Property tests: P&L equals the sum of fills. | Order lifecycle, positions, P&L, OMS vs EMS |
| 5 | Risk | `risk`: pre-trade checks and Greeks exposure. Boundary tests on every limit. | Risk limits, delta/gamma/vega exposure, fat finger |
| 6 | Scenarios, performance, chaos, CI | Scenario replays (volatility spike, expiry, corporate action such as a split). Gatling load with p99/p99.9, JMH. Toxiproxy for Kafka and FIX faults. GitHub Actions quality gates. Allure reports. | Stress testing, latency, fault injection |
| 7 | ML and LLM evaluation | `ml/`: volatility forecast, MLflow tracking, drift detection, model regression, champion/challenger promotion gate, LLM tool (trade summary or alert triage) and its evaluation harness. | ML testing, model lifecycle, hallucination rate |
| 8 | Governance and audit | Audit trail for orders and AI-assisted decisions, tests for it. Notes on SR 11-7, FINRA, SEC, CFTC. | Model risk management, regulation |
| 9 | Self-healing agent | `agent/`: run smoke and e2e on deploy, analyze failures, propose fixes as a pull request. Rules in `.claude/rules/agent.md`. | Test automation with AI, guardrails |

## 3b. Entry points
- **Primary: FIX 4.4** into `fix-gateway` (client acceptor). This is how a real client uses a broker, and the main flow tests follow
  (`NewOrderSingle`, `OrderCancelRequest`, `OrderCancelReplaceRequest`, execution reports back).
- **Secondary: REST** `/oms/v1/orders` on `oms` for convenience, manual testing and comparison. It must give the same outcome as FIX
  for the same order (a dedicated parity test).
- Data in: simulator -> `market-data` (Kafka, WebSocket). Reads: REST on `pricing`, `oms`, `risk`.

## 4. Test platform principles
Same as the other projects, adapted (see `.claude/rules/testing.md`): integration tests (black-box, through real interfaces) in their own modules, fluent validators, factories,
a shared waiter, Allure steps, atomic and parallel-safe tests, smoke gate before regression, and every bug becomes a regression test.
New here: property-based tests, reference-value tests for numerics, scenario replays, latency percentiles, fault injection.

## 5. Out of scope
Real money, real exchanges, real market data, a trading UI (optional blotter page much later, with Playwright), authentication beyond a simple API key.

## 6. Open decisions (decide when the phase starts)
| # | Decision | Default |
|---|---|---|
| 1 | Local runtime | Docker (through Colima: headless, light on memory) with compose, and minikube, both from the first deploy (layer L7 of phase 1); the shared setup lives in `platform/`. The same integration tests run against either, with the base URL from the environment |
| 2 | Kafka client | Spring Kafka; Testcontainers for tests |
| 3 | Time-series store | TimescaleDB (Postgres extension) |
| 4 | WebSocket library | Spring WebSocket |
| 5 | FIX library | QuickFIX/J |
| 6 | Property-based testing | jqwik |
| 7 | Reports | Allure |
| 8 | ML tracking | MLflow local |
| 9 | LLM for the evaluation harness and agent | Claude API (key from env, never committed) |
| 10 | Deploy trigger for the agent | GitHub Actions `workflow_run` or a Kubernetes rollout hook |
| 11 | Build tool for Python | pip + venv, `requirements.txt` |
| 12 | Exact versions | Pick the latest stable at the start of each phase and record them in `status.md` |
