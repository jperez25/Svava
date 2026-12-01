# Domain rules
- Svava models US equity options, paper trading only. Instruments, accounts and prices in seeds and fixtures are fictional
  (symbols like `ACME`, `GLOB`, `ZETA`); never use real tickers with real prices as if they were live data.
- Option contract identity: underlying, expiry (date), strike, right (call or put), style (European first, American later).
- Order lifecycle states: `NEW`, `ACKNOWLEDGED`, `PARTIALLY_FILLED`, `FILLED`, `CANCELLED`, `REJECTED`, `EXPIRED`. Allowed transitions
  are defined once in the OMS and documented in `docs/architecture/services.md`; tests assert both the allowed and the rejected ones.
- Greeks sign conventions and units (per 1 vol point or per 1.00, per day or per year) are fixed in `docs/domain/glossary.md`
  and used the same way in code and tests.
- Fills are immutable facts; positions and P&L are derived from fills and can always be recomputed from them.
- Every rejected order carries a machine-readable reason code.
