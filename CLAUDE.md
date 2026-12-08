# Svava

Mini options trading platform built to learn trading fundamentals and how trading systems are tested.
Named after the valkyrie Sváva, a protector in battle. The test platform is the main deliverable; services stay
thin. Everything is paper trading with fictional data: no real money, no real exchange, no real market data.
The goal is the skill set in the SpiderRock SDET job ad (see `docs/learning/job-ad-mapping.md`).

Status: skeleton only. No code before the plan is approved: read `docs/design/plan.md` and `docs/design/status.md`
first, then continue from the next open phase.

## Layout
- `commons/` shared lib (event envelope, correlation ID, config). No business logic. (not created yet)
- `services/{pricing,market-data,exchange-sim,fix-gateway,oms,risk}/` one service, one job. See `docs/architecture/services.md`.
- `tests/` JUnit 5 black-box tests: `core` (clients, validators, factories, waiter), one dir per service, `e2e`, `load`, `manualTests` (httpyac `.http` files, one dir per service).
- `ml/` Python: volatility forecast, drift checks, LLM evaluation harness (pytest).
- `agent/` Python: self-healing test agent that reacts to deploys (pytest). Last phase.
- `simulator/` market scenarios (volatility spike, expiry, corporate action).
- `platform/{infra,scripts}/` local infrastructure and scripts. `docs/` plan, domain notes, decisions.

## Stack
Java 25, Spring Boot 4.x, Maven multi-module (wrapper), Kafka, Postgres + TimescaleDB, QuickFIX/J,
JUnit 5, AssertJ, jqwik (property-based), Testcontainers, REST Assured, Allure, Gatling/JMH.
Python 3.12+, pytest, MLflow for `ml/` and `agent/`. Root package: `com.svava`.
Exact versions are chosen when each phase starts (see open decisions in `docs/design/plan.md`).

## Commands (placeholders until the phases exist)
- Build: `./mvnw clean install`
- Unit tests: `./mvnw test`
- Black-box tests: `./mvnw -pl tests/<module> -am test` (stack must be running)
- Deploy: `platform/scripts/deploy.sh` (minikube, all services), `platform/scripts/deploy-<service>.sh` (one service), `platform/scripts/docker.sh up` (plain Docker). Tear down: `platform/scripts/teardown.sh <service|all|minikube|colima>`. Docker runs through Colima; the deploy scripts start Colima and minikube if needed.
- Python tests: `cd ml && pytest` / `cd agent && pytest`

## Rules
Detailed rules are in `.claude/rules/`. Skills are in `.claude/skills/`.
