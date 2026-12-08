# Manual tests

`.http` requests, run with httpyac, for exploring a running service by hand. One directory per service, one `.http` file per feature.
Rules: `.claude/rules/testing.md` (Manual testing).

- Tool: [httpyac](https://httpyac.github.io). Install the VS Code extension, or use the CLI (needs Node, no install with `npx`).
- Start the service, then run one request from the editor (select the `local` environment), or from the terminal:
  `npx httpyac tests/manualTests/pricing/prices.http --all -e local` (all requests in a file), or
  `npx httpyac "tests/manualTests/pricing/*.http" --all -e local` (every pricing file).
- IntelliJ Ultimate's HTTP Client also reads these files, but it is not required.
- Hosts and shared values are in `http-client.env.json` (fictional data only, no secrets). Personal overrides go in
  `http-client.private.env.json` (gitignored).
- `expiry` in the env file must be today (UTC) or later: bump it when it passes.
- Every business request sends `X-Correlation-Id` (see `architecture.md`); the examples use `{{$uuid}}`.
- A bug found by hand becomes an automated regression test (see `testing.md`).
