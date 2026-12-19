# Documentation

This folder holds everything a person or an agent needs to continue the project from the repository
alone, in any tool and on any machine. Start with the root [AGENTS.md](../AGENTS.md): it holds the
gate commands, the module boundaries, the invariants and the routing to the files below.

## Folders

| Folder                                             | Holds                                                               | Lifecycle                                                                                        |
| -------------------------------------------------- | ------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------ |
| [rules/](rules/)                                   | Stable mandates: code style, Compose, testing, commits, security    | `active`; change in the same commit as the code or tool that enforces them                       |
| [product-specs/](product-specs/)                   | One file per feature or area: behavior, edge cases, acceptance      | `draft` until accepted, then `active`; `deprecated` when the feature goes                        |
| [adr/](adr/)                                       | Architecture decision records, `NNNN-verb-slug.md`                  | Append-only: `accepted`, later `superseded` with `superseded_by`; never edit a decision in place |
| [exec-plans/active/](exec-plans/active/)           | The running plan, `YYYY-MM-DD-slug.md`                              | Updated after each step; moved to `exec-plans/completed/` when done                              |
| [exec-plans/completed/](exec-plans/completed/)     | Finished plans                                                      | Read-only                                                                                        |
| [exec-plans/tech-debt.md](exec-plans/tech-debt.md) | Known debt by priority, including the device-testing queue          | Updated when debt is found or paid                                                               |
| [runbooks/](runbooks/)                             | Step-by-step procedures: CI, release APKs, device testing           | `active`; fix a step as soon as it stops working                                                 |
| [references/](references/)                         | Background: module map, J2K divergences, M3 Expressive, performance | Updated as facts change                                                                          |

The old `SPEC.md` section numbers (§N.N) map to spec files in
[spec-index.md](product-specs/spec-index.md). The active plan for PR 1 is
[2026-12-18-pr1-parity.md](exec-plans/active/2026-12-18-pr1-parity.md).

## Rules for files in docs/

- **Names:** lowercase letters, digits and hyphens, ending in `.md`. Exceptions: `README.md`,
  `SKILL.md`, `AGENTS.md`. An ADR starts with four digits and a verb
  (`0002-remove-flaresolverr.md`); a plan starts with its date.
- **Frontmatter:** every `.md` file in `docs/` except this README starts with flat `key: value`
  lines:

  ```yaml
  ---
  id: <file name without .md>
  type: rule | spec | adr | plan | runbook | reference
  status: draft | active | accepted | deprecated | superseded
  scope: repo | <path prefix, for example feature/reader/novel>
  updated: YYYY-MM-DD
  ---
  ```

  ADRs also have `supersedes: none | <adr id>` and `superseded_by: none | <adr id>`.
- **Product specs** have the sections Behavior, Edge cases, Acceptance criteria and Differences from
  J2K. **Plans** have Objective, Context, Steps, Next step and Verification, and stand alone.
- **Forbidden:** CRLF line endings, a UTF-8 BOM or other encodings; absolute paths of a machine
  (home folders, mount points, drive letters); private network addresses; tokens, keys or secrets;
  relative links that do not resolve; files that belong to one agent tool.
- One fact in one place. Link to it instead of copying it (see [anti-slop.md](rules/anti-slop.md)).

## Checking

Run the [validate-docs](../.agents/skills/validate-docs/SKILL.md) skill's script before you commit a
change to `docs/`, `.agents/` or `AGENTS.md`:

```bash
python3 .agents/skills/validate-docs/scripts/check_docs.py
```

It exits 1 on any rule above, on an `AGENTS.md` longer than 150 lines or 8 KiB, and on a `SKILL.md`
without a valid `name` and `description`. CI runs it as its own step.
