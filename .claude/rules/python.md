---
paths:
  - "ml/**"
  - "agent/**"
---
# Python rules (`ml/`, `agent/`)
- Python 3.12+, one virtualenv per directory (`.venv`, gitignored), dependencies pinned in `requirements.txt` (or `pyproject.toml`).
- Tests use pytest with plain functions and fixtures; no unittest classes. Run with `cd ml && pytest`.
- Type hints on every public function; keep modules small and readable. Config through environment variables.
- Models are tested like code: fixed random seeds, reference datasets in `tests/data/` (fictional or synthetic only), tolerances stated.
- What to test in `ml/`: data quality (schema, nulls, ranges), feature output boundaries, drift detection (PSI or KS test on a shifted sample),
  model regression against a stored baseline, promotion gate (champion vs challenger), and LLM evaluation (prompt regression, scoring,
  consistency across model versions, hallucination rate on a labelled set).
- Log every AI-assisted decision (input id, model and version, output, timestamp) to an append-only audit file or table. No secrets or real PII.
- LLM calls go through one small client module so tests can stub it; evaluation sets are versioned in git.
