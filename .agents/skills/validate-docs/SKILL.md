---
name: validate-docs
description: >-
  Checks the docs and agents contract of this repository with scripts/check_docs.py (Python 3 standard
  library only): AGENTS.md size, encoding, file names, docs layout, frontmatter, ADR and plan names,
  SKILL.md frontmatter, broken relative links, machine paths, private IPs, tokens and vendor harness
  files. Holds templates for new ADRs, specs, plans, rules, runbooks and references. Use when you add,
  move, rename or edit anything in AGENTS.md, docs/ or .agents/, before every commit that touches them,
  and when the CI step "Docs contract" fails.
---

# Validate docs

## Run it

From the repository root, on Linux, macOS or Windows:

```bash
python3 .agents/skills/validate-docs/scripts/check_docs.py
python3 .agents/skills/validate-docs/scripts/check_docs.py --root <repo>   # from another folder
```

On Windows use `py -3` if `python3` is not on the path. The script asks git for the file list
(tracked and untracked files that are not ignored), so private folders such as `.agents/docs/` are
skipped. Outside a git work tree, or with `--no-git`, it walks the folder and skips `build/`,
`.gradle/`, `.kotlin/`, `.git/`, `node_modules/` and `__pycache__/`.

Exit codes: `0` clean, `1` one or more problems, `2` usage error. Each problem is one line:

```text
docs/rules/testing.md:4: status 'done' must be one of draft, active, accepted, deprecated, superseded
```

Fix every line, run it again, and commit only when it exits 0. CI runs the same command and the unit
tests in the `Docs contract` job of `.github/workflows/ci.yml`.

The unit tests build a temporary tree for each rule:

```bash
python3 -B -m unittest discover -s .agents/skills/validate-docs/scripts
```

`-B` keeps `__pycache__` out of the skill folder. The checker ignores it anyway.

## Rules it enforces

Scope: the root `AGENTS.md`, every nested `AGENTS.md`, and every file under `.agents/` and `docs/`.

| Area | Rule |
| --- | --- |
| AGENTS.md | Root file exists, at most 150 lines and 8192 bytes |
| Encoding | UTF-8, no byte order mark, LF line endings only (no CR) |
| Vendor files | No root `CLAUDE.md` (symlink included), `GEMINI.md`, `.gemini/`, `.claude/`, `.cursor/`, `.cursorrules`, `.windsurfrules`, `.github/copilot-instructions.md`; no `CLAUDE.md` or `GEMINI.md` anywhere |
| Retired files | No root `TODO.md` (now in `docs/exec-plans/active/`) or `SPEC.md` (now in `docs/product-specs/`) |
| Names | Folders and files in `docs/` and `.agents/`: lowercase letters, digits and hyphens. `README.md`, `SKILL.md`, `AGENTS.md` and `.gitkeep` are exempt. `docs/` holds `.md` files and binary assets only. `scripts/` and `assets/` of a skill may use other lowercase extensions, and `scripts/` may use underscores |
| Docs layout | `docs/` top level holds `README.md` and the folders `rules`, `product-specs`, `adr`, `exec-plans`, `runbooks`, `references`, `generated`. `docs/exec-plans/` has only `active/` and `completed/` as folders. `docs/README.md` exists |
| Skills layout | `.agents/` holds `skills/` only. `.agents/skills/` holds `README.md` and skill folders. A skill folder holds `SKILL.md` and the folders `scripts/`, `references/`, `assets/` |
| ADR names | `docs/adr/NNNN-verb-slug.md` (four digits, then a slug that starts with a verb) |
| Plan names | `docs/exec-plans/active/` and `completed/`: `YYYY-MM-DD-slug.md` |
| Frontmatter | Every `.md` in `docs/` except `docs/README.md` and `docs/generated/`: flat `key: value` lines between `---` lines, keys `id`, `type`, `status`, `scope`, `updated` and no others |
| Values | `id` equals the file name without `.md`. `type`: rule, spec, adr, plan, runbook, reference. `status`: draft, active, accepted, deprecated, superseded. `scope`: `repo` or a relative path that exists. `updated`: a real date `YYYY-MM-DD` |
| ADRs | Live in `docs/adr/` and have type adr (both ways). Also `supersedes` and `superseded_by`: `none` or the id of an existing ADR. An ADR with `superseded_by` set has status superseded |
| Sections | type spec: `Behavior`, `Edge cases`, `Acceptance criteria`, `Differences from J2K`. A plan in `active/` or `completed/`: `Objective`, `Context`, `Steps`, `Next step`, `Verification`. Any heading level, outside code blocks |
| SKILL.md | YAML frontmatter; `name` equals the folder name, lowercase letters, digits and single hyphens, at most 64 characters; `description` present, at most 1024 characters; keys limited to name, description, license, compatibility, metadata, allowed-tools; at most 500 lines |
| Links | Relative Markdown links and reference definitions resolve to an existing file or folder inside the repository. `#fragment` and `?query` are stripped. Web, mailto and `#anchor` links and links inside code are ignored. A leading `/` means the repository root |
| Machine paths | No absolute paths under the home, Users, mnt or tmp roots, and no drive-letter paths, anywhere, code blocks included. Write repo-relative paths or placeholders such as `<android-sdk>` |
| Addresses | No IPv4 address in the private (10/8, 172.16/12, 192.168/16), loopback (127/8), link-local (169.254/16) or carrier-grade NAT (100.64/10) ranges, code blocks included. Write `<phone-ip>:<port>`. The word `localhost` is allowed |
| Secrets | No GitHub tokens (classic or fine-grained), AWS access key ids, PEM blocks or Slack tokens. A bare prefix with no token body after it is allowed, so a rule can name it |

## Write a new document

Copy the template from `assets/`, rename it, then replace `<file-name>` with the file name without
`.md` and `YYYY-MM-DD` with today's date:

| Template | Goes to | Name |
| --- | --- | --- |
| `assets/adr.md` | `docs/adr/` | `NNNN-verb-slug.md` with the next free number |
| `assets/spec.md` | `docs/product-specs/` | `<feature>.md`, and add it to `docs/product-specs/spec-index.md` |
| `assets/exec-plan.md` | `docs/exec-plans/active/` | `YYYY-MM-DD-slug.md`; move to `completed/` when done |
| `assets/rule.md` | `docs/rules/` | `<topic>.md` |
| `assets/runbook.md` | `docs/runbooks/` | `<task>.md` |
| `assets/reference.md` | `docs/references/` | `<subject>.md` |

Then link it from `docs/README.md` and run the checker. ADRs are append-only: to change a decision,
write a new ADR with `supersedes: <old id>`, and set `superseded_by` and `status: superseded` on the
old one. That is the only edit an accepted ADR gets.

## Common fixes

- `missing frontmatter`: add the block from the matching template at line 1.
- `id ... must equal the file name`: rename the file or the id; update every link to it.
- `broken link`: links are relative to the file that holds them. From `docs/rules/x.md` the root
  `AGENTS.md` is `../../AGENTS.md`.
- `absolute OS path`: write the path from the repository root, or a placeholder such as
  `<worktree>`, `<android-sdk>` or `<log-file>`.
- `local or private IP address`: write `<phone-ip>:<port>` or `<host>`.
- `AGENTS.md has N lines`: move detail into `docs/rules/` or `docs/references/` and link to it.
- A new kind of check belongs in `check_docs.py` with a unit test in `test_check_docs.py`, in the same
  commit, and a row in the table above.
