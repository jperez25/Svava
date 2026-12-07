# Glossary and fundamentals

Read this before phase 1. Conventions here are the ones code and tests use.

## Options
- **Call**: the right (not the obligation) to buy the underlying at the strike. **Put**: the right to sell it.
- **Strike (K)**: the agreed price. **Expiry (T)**: the date the right ends. **Underlying (S)**: the asset the option is on.
- **Premium**: the price of the option. One equity option contract covers 100 shares, so a premium of 2.50 costs 250.00 per contract.
- **Moneyness**: in the money (ITM: call S > K, put S < K), at the money (ATM: S near K), out of the money (OTM).
- **Intrinsic value**: call `max(S - K, 0)`, put `max(K - S, 0)`. **Time value**: premium minus intrinsic value; it falls to zero at expiry.
- **Style**: European options exercise only at expiry (Black-Scholes applies); American options exercise any time (binomial tree, phase 1 later).
- **Long / short**: long owns the option, short sold (wrote) it. Short options have the opposite risk of long ones.

## Black-Scholes (European, continuous dividend yield q)
Inputs: S, K, T (in years), r (risk-free rate), q (dividend yield), σ (volatility, annualized).

    d1 = ( ln(S/K) + (r - q + σ²/2) T ) / ( σ √T )
    d2 = d1 - σ √T
    Call = S e^(-qT) N(d1) - K e^(-rT) N(d2)
    Put  = K e^(-rT) N(-d2) - S e^(-qT) N(-d1)

N is the standard normal CDF, φ its density.

**Put-call parity** (a property test): `Call - Put = S e^(-qT) - K e^(-rT)`.

**Reference values** (S=100, K=100, r=5%, q=0, σ=20%, T=1): call ≈ 10.4506, put ≈ 5.5735, call delta ≈ 0.6368,
gamma ≈ 0.018762, vega ≈ 0.37524 per vol point, call theta ≈ -6.4140 per year (-0.017573 per day), put theta ≈ -1.6579 per year,
call rho ≈ 0.532325 per percentage point, put rho ≈ -0.418905.
Check each reference value against a published source before committing it to a test, and state the tolerance (for example 1e-4).

**Boundaries to test**: T → 0 (price becomes intrinsic value), σ → 0, very deep ITM/OTM, S or K ≤ 0 (invalid), negative T (invalid).

## Greeks (sensitivities of the price)
| Greek | Measures change in price when... | Call formula | Notes |
|---|---|---|---|
| Delta | S rises by 1 | `e^(-qT) N(d1)` | Call in [0, 1]; put = call delta - `e^(-qT)`, in [-1, 0] |
| Gamma | delta changes as S rises by 1 | `e^(-qT) φ(d1) / (S σ √T)` | Same for call and put; always ≥ 0 |
| Vega | σ rises | `S e^(-qT) φ(d1) √T` | Same for call and put; always ≥ 0 |
| Theta | one day passes | see formulas below | Usually negative for long options |
| Rho | r rises | `K T e^(-rT) N(d2)`; put `-K T e^(-rT) N(-d2)` | Small for short expiries |

Theta per year (divide by 365 for the Svava unit), with `A = -S e^(-qT) φ(d1) σ / (2 √T)`:

    Call theta = A - r K e^(-rT) N(d2)  + q S e^(-qT) N(d1)
    Put  theta = A + r K e^(-rT) N(-d2) - q S e^(-qT) N(-d1)

Degenerate cases (T = 0 or σ = 0): the price is the intrinsic value of the forward, `max(±(S e^(-qT) - K e^(-rT)), 0)`;
N(d) becomes 1 if the option is in the money on the forward and 0 otherwise (a forward exactly at the strike counts as out
of the money for the call); gamma and vega are 0. Greeks at T = 0 are conventions, not market values.

**Svava units** (fixed so tests agree): vega per 1 volatility point (0.01), theta per calendar day, rho per 1 percentage point of rate,
delta and gamma per 1.00 of underlying price. Document any change here first.

**Implied volatility**: the σ that makes the model price equal the market price. Solved numerically (Newton-Raphson with a bisection fallback).
A **volatility surface** is implied volatility across strikes and expiries; skew and term structure are its two shapes.

## Market structure
- **Quote**: bid (best price a buyer offers), ask (best price a seller wants), sizes. **Spread**: ask minus bid. **Mid**: their average.
- **Trade (tick)**: an executed price and size. **Order book**: resting buy and sell orders by price level.
- **Order types**: market, limit, (later) stop, IOC (immediate or cancel), FOK (fill or kill), day.
- **Matching**: price-time priority. A marketable order takes resting liquidity; the rest rests on the book.
- **Exchange**: where orders match (CBOE, ISE are US options exchanges). **Broker / OMS**: manages the client's orders.
  **OMS** (order management system) tracks order state and positions; **EMS** (execution management system) decides where and how to route.
- **Market hours**: US options trade 09:30–16:00 Eastern on business days. Test with the clock, including pre-open and holidays.

## Order lifecycle
`NEW` → `ACKNOWLEDGED` → (`PARTIALLY_FILLED` →)* `FILLED`; or `CANCELLED`, `REJECTED`, `EXPIRED`.
Terminal states (`FILLED`, `CANCELLED`, `REJECTED`, `EXPIRED`) accept no further change. Every transition is caused by a
message (a new order, an execution report, a cancel); the allowed transition table lives in `docs/architecture/services.md`.

## FIX protocol
Text protocol of `tag=value` pairs separated by SOH (0x01). Version used: FIX 4.4.
- Session layer: Logon (35=A), Heartbeat (35=0), TestRequest (35=1), ResendRequest (35=2), SequenceReset (35=4), Logout (35=5).
  Sequence numbers (tag 34) must be gapless; a gap triggers a resend.
- Application layer: NewOrderSingle (35=D), OrderCancelRequest (35=F), OrderCancelReplaceRequest (35=G), ExecutionReport (35=8), OrderCancelReject (35=9).
- Key tags: ClOrdID 11, OrderID 37, ExecID 17, Symbol 55, Side 54 (1 buy, 2 sell), OrdType 40, OrderQty 38, Price 44,
  OrdStatus 39, ExecType 150, LastQty 32, LastPx 31, CumQty 14, LeavesQty 151.

## Positions and P&L
- **Position**: net quantity per contract (long positive, short negative), with an average cost.
- **Realized P&L**: profit locked in by closing quantity. **Unrealized P&L**: mark-to-market of what is still open, using the mid or last price.
- Invariant: P&L is derived from fills only and can be recomputed from them; positions never go through a state a sequence of fills cannot produce.
- **Mark-to-market**: valuing positions at current prices. Cost basis method: average cost (state any change here first).

## Risk
- **Pre-trade checks**: maximum order size, maximum notional, price band (fat-finger check against the last or mid price), position limit, no trading expired contracts.
- **Exposure by Greeks**: net delta, gamma, vega, theta of the whole book, summed across positions (times contract multiplier).
- **Fat finger**: an order with an obviously wrong price or size, such as an extra zero.

## Corporate actions and expiry
- **Expiry**: standard monthly options expire on the third Friday; after expiry the contract is worthless or exercised/assigned.
- **Split**: a 2-for-1 split halves the share price; existing options are adjusted so their value is unchanged (strike halves, number of contracts doubles).
- **Special dividend / merger**: adjusts contract terms; start with splits only.

## Testing vocabulary
- **Property-based test**: asserts an invariant over many generated inputs (jqwik).
- **Reference-value test**: a known input with a known published result and a stated tolerance.
- **Drift**: input or output distribution changes versus training data (PSI, KS test). **Champion/challenger**: the live model versus a candidate; promote only if it passes the gates. **Shadow mode**: the candidate runs on live inputs but its output is not used.
- **Fault injection / chaos**: deliberately breaking the network, broker or service to see how the system behaves.
- **p99**: the latency under which 99% of requests finish; trading cares about the tail, not the average.
