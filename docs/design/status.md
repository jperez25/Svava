# Svava status

Update this file at the end of every phase. A new session starts here.

## Done
- Phase 0 scaffold (SVA-1): repo skeleton, root `pom.xml` (no modules yet), Maven wrapper, rules, skills, plan, glossary, job-ad mapping.
  Not committed yet.

## Next
1. Review and approve `docs/design/plan.md` (including the open decisions in section 6).
2. Read `docs/domain/glossary.md` sections on options and Greeks.
3. Phase 1: `commons`, `pricing`, `tests/core`, `tests/pricing`.

## Open questions
- None yet.

## Environment notes
- The project is at `/Users/jperez/Projects/Svava`. Reuse patterns from `/Users/jperez/Projects/SafeDrive` (test core: waiter, validators, factories, Allure steps, Gatling load, CI on minikube) and `/Users/jperez/Projects/InsuFind` (fluent tests, unit-test layout). Copy and adapt; do not depend on them.
- SafeDrive uses TestNG; Svava uses JUnit 5, so its `AbstractTest`, suites and listeners need a JUnit 5 equivalent (tags and a smoke gate).
