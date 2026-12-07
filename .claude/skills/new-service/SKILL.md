---
name: new-service
description: Scaffold a new Svava service module (Maven module, health endpoints, Kafka config, migration dir, test dir). Use when adding a service under services/.
---
# New service
Args: service name (kebab-case), e.g. `pricing`.

1. Create `services/<name>/` with a Maven module (parent `com.svava:svava-parent`) and add it to the root pom modules. Package `com.svava.<name>`, subpackages as in "Package layout" in `.claude/rules/code-style.md`.
2. Add a Spring Boot 4.x main class (Jackson 3 only, see `.claude/rules/code-style.md`), Actuator health and readiness endpoints, and the correlation ID filter from `commons`.
3. Inject `java.time.Clock` for anything time-dependent (see `architecture.md`).
4. If the service uses Kafka: consumer/producer config with the shared event envelope; consumers idempotent on `eventId`; a dead-letter topic.
5. If the service has data: a Flyway migration dir and a dedicated schema and user `<name>` (grants only on that schema; dummy password `changeme`).
6. Add the unit test dir and a first test. Create `tests/<name>/` (depends on `tests/core`) with one package per feature.
7. Add the service to `docs/architecture/services.md` and update `docs/design/status.md`.
