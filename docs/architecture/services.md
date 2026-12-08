# Services

Status: PLANNED. Nothing is built. Detailed designs are written at the start of each phase (see `docs/design/plan.md`).
Package root `com.svava.<service>`. One service, one job.
Package layout inside every service: see "Package layout" in `.claude/rules/code-style.md` (pricing is the reference).

## Flow
```
simulator -> market-data --(Kafka: quotes, trades)--> pricing, risk, oms
PRIMARY (FIX):   client --FIX 4.4--> fix-gateway (acceptor) --(Kafka: orders.in)--> oms --> risk (pre-trade check)
                 oms --(Kafka: orders.out)--> fix-gateway (initiator) --FIX--> exchange-sim
                 exchange-sim --FIX execution reports--> fix-gateway --(Kafka: executions)--> oms
                 oms --(Kafka: order events)--> fix-gateway --FIX execution reports--> client
SECONDARY (HTTP): client --REST /oms/v1/orders--> oms (publishes the same orders.in intake, then the same path as above)
oms --(Kafka: fills, positions)--> risk
```
Both entries converge in `oms`: one state machine, one risk check. Rejections reach a FIX client as a `Reject`/`ExecutionReport`
(`ExecType=Rejected` with the machine-readable reason code) and an HTTP client as a 4xx or an order event.

## Topology map
```
                               YOU (client / tester)
        ┌───────────────────────┬─────────────────────────┬───────────────────┐
        │ FIX 4.4               │ HTTP (REST)             │ WebSocket         │
        │ send orders           │ prices, orders,         │ live quotes       │
        │ (main way)            │ positions, risk         │                   │
        ▼                       ▼                         ▼                   │
 ┌─────────────┐        ┌──────────────┐          ┌──────────────┐           │
 │ fix-gateway │        │ pricing      │          │ market-data  │◄── simulator
 │ (client     │        │ oms  (REST   │          │              │   (scenarios:
 │  session)   │        │ risk  entry) │          └──────┬───────┘    calm, spike,
 └──────┬──────┘        └──────────────┘                 │            expiry, split)
        │                                         Kafka: md.quotes, md.trades
        │ Kafka: orders.in                                │
        ▼                                                 ▼
 ┌─────────────┐  asks "is this order OK?"        pricing, risk, oms
 │     oms     │──────────────────────────►┌──────┐  (use prices and quotes)
 │ order state │◄──────────────────────────│ risk │
 │ fills, P&L  │   approve / reject        └──────┘
 └──────┬──────┘   (limits, fat finger, Greeks exposure)
        │ Kafka: orders.out                 ▲
        ▼                                   │ Kafka: fills, positions
 ┌─────────────┐   FIX    ┌──────────────┐  │
 │ fix-gateway │─────────►│ exchange-sim │  │
 │ (exchange   │◄─────────│ matching     │  │
 │  session)   │ exec     │ engine       │  │
 └──────┬──────┘ reports  └──────────────┘  │
        └─ Kafka: executions ──► oms ───────┘
           and back to you as FIX execution reports
```
- FIX: you to `fix-gateway`, and `fix-gateway` to `exchange-sim`. Kafka: service to service. HTTP: reads and the secondary order entry.
- `fix-gateway` is one service with two FIX sessions (client-facing acceptor, exchange-facing initiator).
- No HTTP API gateway for now: clients call `oms`, `pricing` and `risk` directly; docker compose publishes only client ports.
  An HTTP gateway (auth, rate limits) may be added later (open decision).

## Services
| Service | Job | Interfaces | Data | Phase |
|---|---|---|---|---|
| `commons` | Event envelope (eventId, correlationId, occurredAt), config | library | none | 1 |
| `pricing` | Black-Scholes price, Greeks, implied volatility; later binomial | REST `/pricing/v1/prices`, `/pricing/v1/greeks`, `/pricing/v1/implied-volatility` | none (stateless) | 1 |
| `market-data` | Publish simulated quotes and trades by scenario | Kafka `md.quotes`, `md.trades`; WebSocket `/ws/quotes` | TimescaleDB ticks | 2 |
| `exchange-sim` | Fake exchange with a simple price-time matching engine | FIX acceptor (FIX 4.4) | in memory | 3 |
| `fix-gateway` | The FIX edge: client-facing acceptor (orders in, execution reports out) and exchange-facing initiator; maps FIX to events and back | FIX acceptor (clients), FIX initiator (exchange), Kafka `orders.in`, `orders.out`, `executions` | sequence store | 3 |
| `oms` | Order lifecycle, fills, positions, P&L; one intake for FIX and REST orders | Kafka `orders.in`; REST `/oms/v1/orders` (secondary entry), `/oms/v1/positions`, `/oms/v1/pnl` | Postgres schema `oms` | 4 |
| `risk` | Pre-trade checks and Greeks exposure | REST `/risk/v1/check`, `/risk/v1/exposure`; Kafka | Postgres schema `risk` | 5 |

## Order state machine (owned by `oms`, to be finalized in phase 4)
| From | Event | To |
|---|---|---|
| (none) | order accepted by risk | `NEW` |
| `NEW` | exchange acknowledges | `ACKNOWLEDGED` |
| `NEW`, `ACKNOWLEDGED` | exchange rejects | `REJECTED` |
| `ACKNOWLEDGED`, `PARTIALLY_FILLED` | partial fill | `PARTIALLY_FILLED` |
| `ACKNOWLEDGED`, `PARTIALLY_FILLED` | final fill | `FILLED` |
| `ACKNOWLEDGED`, `PARTIALLY_FILLED` | cancel confirmed | `CANCELLED` |
| `ACKNOWLEDGED`, `PARTIALLY_FILLED` | time in force ends | `EXPIRED` |
| any terminal state | any event | rejected, state unchanged (and logged) |

## Topics (draft)
`md.quotes`, `md.trades`, `orders.in`, `orders.out`, `executions`, `positions`, and a `.dlt` dead-letter topic per consumer group.

## Test modules (draft)
`tests/core` (clients, FIX test client, Kafka helpers, validators, factories, waiter, constants), `tests/pricing`, `tests/market-data`,
`tests/fix`, `tests/oms`, `tests/risk`, `tests/e2e`, `tests/load`, `tests/chaos`, and `tests/manualTests/<service>/` (httpyac `.http` files for manual checks, not a Maven module).
