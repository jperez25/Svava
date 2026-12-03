# Git rules
- Always ask the user for confirmation before every `git commit` and every `git push`. Never do either on your own.
  The confirmation is one validation: show the user the commit message and the files to be committed. Once the user
  approves, the AI may run the `git commit` and the `git push` for that change; any other change needs a new validation.
- Every commit message starts with the project key `SVA-<n>`, where `<n>` is the ticket number, e.g. `SVA-12: add put-call parity property test`.
- Each step of a phase is a ticket, named `P<phase>L<step>` (phase numbers in `docs/design/plan.md`, steps start at 1). The ticket number
  `<n>` is `phase * 100 + step`: `P1L1` = `SVA-101`, `P1L3` = `SVA-103`, `P1L10` = `SVA-110`, `P2L1` = `SVA-201`. The scaffold is `P0L1` = `SVA-1`.
  Numeric order matches chronological order. A phase has at most 99 steps; split the phase if it needs more.
- A ticket can have several commits, like a Jira ticket. Repeat the ticket number on each commit and add a suffix when useful,
  e.g. `SVA-104: add observability logging rules (part 1: updating the docs)`, then `(part 2: ...)`.
- When the user gives the ticket (`N=` or `P<x>L<y>`, or says "104"), use it as given, even if it equals the latest commit's number.
- If the ticket is not given, never assume it continues the latest ticket. Read the latest commit (`git log -1`), propose its number plus 1
  (latest `SVA-103` means this commit is `SVA-104`) and say it is a proposal. Show the resulting message to the user for validation before committing.
  Ask the user instead when: there is no commit yet or the latest commit has no `SVA-<n>` key, the latest step is 99, or the work
  starts a new phase (the next phase's first ticket is `phase * 100 + 1`).
- One-person project: commit straight to `main`. No feature branches and no pull requests. The commit and push confirmation above still applies.
- Never commit `.env` or other secrets.
