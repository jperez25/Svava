# Services

Status: PLANNED. Nothing is built. Detailed designs are written at the start of each phase (see `docs/design/plan.md`).
Package root `com.svava.<service>`. One service, one job.

## Flow
```
simulator -> market-data --(Kafka: quotes, trades)--> pricing, risk, oms
client --REST--> oms --> risk (pre-trade check) --> fix-gateway --FIX--> exchange-sim
exchange-sim --FIX execution reports--> fix-gateway --(Kafka: order events, fills)--> oms
oms --(Kafka: fills, positions)--> risk
```

## Services
| Service | Job | Interfaces | Data | Phase |
|---|---|---|---|---|
| `commons` | Event envelope (eventId, correlationId, occurredAt), config | library | none | 1 |
| `pricing` | Black-Scholes price, Greeks, implied volatility; later binomial | REST `/api/prices`, `/api/greeks`, `/api/implied-volatility` | none (stateless) | 1 |
| `market-data` | Publish simulated quotes and trades by scenario | Kafka `md.quotes`, `md.trades`; WebSocket `/ws/quotes` | TimescaleDB ticks | 2 |
| `exchange-sim` | Fake exchange with a simple price-time matching engine | FIX acceptor (FIX 4.4) | in memory | 3 |
| `fix-gateway` | FIX initiator; map orders to FIX and execution reports to events | FIX initiator, Kafka `orders.out`, `executions` | sequence store | 3 |
| `oms` | Order lifecycle, fills, positions, P&L | REST `/api/orders`, `/api/positions`, `/api/pnl`; Kafka | Postgres schema `oms` | 4 |
| `risk` | Pre-trade checks and Greeks exposure | REST `/api/risk/check`, `/api/exposure`; Kafka | Postgres schema `risk` | 5 |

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
`md.quotes`, `md.trades`, `orders.out`, `executions`, `positions`, and a `.dlt` dead-letter topic per consumer group.

## Test modules (draft)
`tests/core` (clients, FIX test client, Kafka helpers, validators, factories, waiter, constants), `tests/pricing`, `tests/market-data`,
`tests/fix`, `tests/oms`, `tests/risk`, `tests/e2e`, `tests/load`, `tests/chaos`.
