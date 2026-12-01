---
name: new-test
description: Write a new Java test for Svava following project conventions (JUnit 5, AssertJ, jqwik, REST Assured, Allure, validators, factories). Use when adding or extending tests in services/ or tests/.
---
# New test
Args: service and scenario, and the layer (unit, property, black-box, scenario, performance, chaos).

1. Pick the layer from `.claude/rules/testing.md`. Unit and property tests go in the service; black-box, scenario, performance and chaos tests go in `tests/<service>/` under the feature's package.
2. Black-box: add to the feature's `<Feature>PositiveTest` or `<Feature>NegativeTest` (both extend `Abstract<Feature>Test`, which extends `AbstractTest` from `core`).
3. Build input with a factory from `core` that returns the model (`aLimitOrder().withQuantity(0)`); use unique data per test (own symbol or account) so it is parallel-safe.
4. Assert with fluent validators (`Validator.with(...)`, master then child) and constants from `core/model/constants`; wait with the shared waiter, never `Thread.sleep`.
5. Property tests: state the invariant in the test name, use jqwik generators that only produce valid inputs, and add a separate example test for each known edge case.
6. Tag the test `smoke` or `regression` (exactly one) and add Allure `@Epic`, `@Feature`, `@Story`.
7. Add best-effort cleanup. If the test reproduces a bug, name it after the bug.
