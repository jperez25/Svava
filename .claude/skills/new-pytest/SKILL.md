---
name: new-pytest
description: Write a new pytest test for Svava's Python parts (ml/ and agent/) following project conventions. Use when adding or extending tests in ml/ or agent/.
---
# New pytest test
Args: directory (`ml` or `agent`) and scenario.

1. Put the test under `<dir>/tests/` mirroring the package layout, one file per module, plain functions and fixtures (see `.claude/rules/python.md`).
2. Fix random seeds and use synthetic or fictional data from `tests/data/`; state the tolerance for any numeric check.
3. ML checks: data quality, output boundaries, drift (shifted sample must be flagged, same sample must not), baseline regression, promotion gate.
4. LLM evaluation: stub the LLM client; test the scoring and the prompt-regression comparison on stored responses, not on live calls.
5. Agent checks (`agent/`): recorded failure fixture to expected classification; the guard test that it never edits production code; the audit log entry.
6. Run `pytest` in that directory and show the result.
