# Svava status

Update this file at the end of every phase. A new session starts here.

## Done
- Phase 0 scaffold (SVA-1): repo skeleton, root `pom.xml` (no modules yet), Maven wrapper, rules, skills, plan, glossary, job-ad mapping.
- Plan approved (2026-12-02), with FIX as the primary order flow and REST as secondary. Progress per phase, service and layer is in `docs/design/progress.md`.

- Phase 1, `commons` L1 (module and build): done. `commons/pom.xml`, `package-info.java`, module wired into the root `pom.xml`. `./mvnw clean install` passes.

- Phase 1, `commons` L3 (application): done. `CorrelationId`, `EventEnvelope<T>`, `EnvelopeFactory` (injected `Clock` and event-ID supplier). 24 unit tests pass.

## Versions in use
Java 25 (Corretto 25.0.5), Maven 3.9.16 (wrapper), Spring Boot 4.1.2 (BOM), compiler plugin 3.14.1, surefire 3.5.4, enforcer 3.6.2, Jackson 3.1.7 (`tools.jackson`), jackson-annotations 2.21.

## Next
1. Read `docs/domain/glossary.md` sections on options and Greeks.
2. Phase 1, app side, layer by layer (stop for questions after each layer): `commons`, then `pricing`. See `progress.md`.

## Open questions
- None yet.

## Environment notes
- The project is at `/Users/jperez/Projects/Svava`. Reuse patterns from `/Users/jperez/Projects/SafeDrive` (test core: waiter, validators, factories, Allure steps, Gatling load, CI on minikube) and `/Users/jperez/Projects/InsuFind` (fluent tests, unit-test layout). Copy and adapt; do not depend on them.
- SafeDrive uses TestNG; Svava uses JUnit 5, so its `AbstractTest`, suites and listeners need a JUnit 5 equivalent (tags and a smoke gate).
