---
paths:
  - "agent/**"
---
# Self-healing test agent rules
The agent runs the smoke and e2e suites when a deploy happens, and when something fails it analyzes the failure and proposes a fix.

- Proposes, never applies: the agent only opens a pull request or writes a report. A human reviews and merges every change.
  It never commits or pushes to `main`, and it follows `git.md` (no commit or push without the user's approval).
- Scope of what it may change: test code, test data, test configuration and environment settings. It never edits trading logic
  (pricing, risk, order handling) or loosens a tolerance or assertion just to make a test pass. A product bug gets a report only.
- Every failure is classified as one of: product bug, test needs update, flaky test, environment problem. The classification, evidence
  (Allure results, logs, deploy diff) and confidence are written into the report.
- Every decision is written to an append-only audit log (what failed, evidence used, model and version, proposed action, outcome).
- The agent is itself tested with pytest: recorded failure fixtures with the expected classification, a guard test that proves it refuses to
  touch production code, and a test that the audit log is written for every decision.
- Bounded: a maximum number of attempts per failure, a timeout per run, and a kill switch (environment variable) that turns it off.
- No real secrets are given to the agent; it works against the local or CI environment only.
