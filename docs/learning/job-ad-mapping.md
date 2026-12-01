# Job ad mapping

Source: SDET posting at SpiderRock Technology Solutions (Chicago), read 2026-11-30. Salary band and requirements are as the ad states them.
The ad is a testing role: 4+ years SDET with 2+ in financial services, Python and/or Java/C++, options knowledge, real-time systems, ML testing.

## Responsibilities to phases
| Ad item | Where in Svava |
|---|---|
| E2E, integration and unit suites for options pricing, order lifecycle, P&L | Phases 1, 4 |
| Test and validate ML models (drift, model regression, output boundaries) | Phase 7 |
| Evaluation harness for internal LLM tools (accuracy, hallucination rate, latency) | Phase 7 |
| Simulate market scenarios (volatility events, expiry, corporate actions) | Phases 2, 6 |
| Validate FIX messaging, OMS/EMS integrations, exchange connectivity | Phases 3, 4 |
| Verify Greeks and pricing accuracy with quants | Phase 1 |
| Performance and load harnesses for sub-millisecond latency | Phases 1 (JMH), 6 (Gatling) |
| Data quality pipelines for training data and features | Phase 7 |
| Push for testability in design; code reviews | All phases (injected clock, ports, contracts) |
| CI/CD quality gates, ML promotion gates (shadow, A/B, champion/challenger) | Phases 6, 7 |
| Investigate incidents and turn them into regression tests | All phases (rule in `testing.md`) |

## Qualifications to phases
| Ad item | Where in Svava | Already covered by SafeDrive? |
|---|---|---|
| Python and/or Java for test automation | Java (JUnit 5), Python (pytest) | Java yes |
| Options concepts, Greeks, volatility surfaces | Phase 1, glossary | No |
| Real-time event-driven systems (Kafka, FIX, WebSockets) | Phases 2, 3 | Kafka yes; FIX, WebSockets no |
| pytest, JUnit, TestNG | JUnit 5, pytest | TestNG yes |
| ML concepts and pipelines tested end to end | Phase 7 | No |
| Data structures, algorithms, distributed systems | Matching engine, idempotency, ordering | Partly |
| SQL and time-series databases (kdb+, InfluxDB, TimescaleDB) | Phase 2 (TimescaleDB) | Postgres only |
| CI/CD (Jenkins, GitLab CI, GitHub Actions) | Phase 6 | GitHub Actions yes |
| Read and reason about quantitative models | Phase 1 | No |
| LLM evaluation frameworks | Phase 7 | No |
| MLflow, W&B, SageMaker | Phase 7 (MLflow) | No |
| AI governance, SR 11-7 | Phase 8 | No |
| Market simulators or exchange emulators | Phases 2, 3 | No |
| FINRA, SEC, CFTC, audit trail testing | Phase 8 | No |
| Co-location, FPGA | Reading only; out of scope | No |
| Chaos engineering, fault injection | Phase 6 (Toxiproxy) | Open item in SafeDrive |
| kdb+/q tick data validation | Optional, after phase 2 | No |
| Open-source contributions | Optional: publish the evaluation harness or test core | No |

## Beyond the ad
Phase 9, the self-healing test agent, is not in the ad. It shows test automation with AI under guardrails, which fits the ad's AI governance and audit trail items.
