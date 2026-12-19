---
id: commits
type: rule
status: active
scope: repo
updated: 2026-12-18
---

# Branches, commits, pushes and pull requests

## Branches

Branch from `next`: `<type>/<short-kebab-description>`, for example `feat/library-grid`. The open
pull request of PR 1 uses `feat/complete-migration`; its plan is
[2026-12-18-pr1-parity.md](../exec-plans/active/2026-12-18-pr1-parity.md).

## Commits

Conventional Commits, checked by the `commit-msg` hook.

| Type       | Use for                                                                 |
| ---------- | ----------------------------------------------------------------------- |
| `feat`     | A new user-visible feature                                              |
| `fix`      | A bug fix                                                               |
| `perf`     | A performance change (with numbers in `docs/references/performance.md`) |
| `refactor` | A code change that does not change behavior                             |
| `test`     | Tests only                                                              |
| `docs`     | Documentation only                                                      |
| `build`    | Gradle, dependencies, build-logic                                       |
| `ci`       | GitHub Actions                                                          |
| `style`    | Formatting only                                                         |
| `chore`    | Other maintenance                                                       |
| `revert`   | A revert                                                                |

Scopes (optional, one per module or area): `app`, `designsystem`, `ui`, `common`, `domain`, `data`,
`database`, `network`, `preferences`, `testing`, `library`, `updates`, `history`, `browse`,
`reader`, `settings`, `more`, `manga`, `reader-manga`, `reader-novel`, `reader-shared`,
`extensions`, `downloads`, `migration`, `webview`, `novel`, `extension`, `download`, `track`,
`backup`, `source-api`, `source-local`, `source-novel-plugins`, `updater`, `benchmark`,
`microbenchmark`, `build`, `ci`, `deps`, `docs`, `e2e`, `release`. Add a new scope to
`.pre-commit-config.yaml` when you add a module.

- Subject: imperative mood, lower case first letter, no final period, at most 72 characters.
- No body: the commit message is the subject line only. Put the why in the pull request description
  or the changelog.
- One coherent change per commit. Never mix formatting with logic in one commit.
- Commit when the change builds and its checks pass (exit code 0).
- Author and committer: `Mauricio Braz <165234226+8-six@users.noreply.github.com>` (the 8-six
  identity), set per worktree with `git config --worktree`.
- Commits are unsigned (`commit.gpgsign=false` in the worktree config). A plain `git commit` is
  enough.
- Never add `Co-authored-by` trailers or any other trailer.

## Pushes

- Push the branch of the open pull request after each finished step (each block of the active plan),
  once the gate passes. The owner set this for PR 1.
- Never push to `next`, merge into it or tag it without the owner's explicit request.
- Never force-push a shared branch. Never rewrite pushed history.
- Outside these cases, push only when the owner asks.
- After a push, check the pull request's CI before you mark a task as verified.

## Pull requests

- Target `next`. One topic per pull request.
- The description says what changed, why, and how it was tested, with screenshots for UI changes.
- CI must pass. Update `CHANGELOG.md` in the same pull request (see [changelog.md](changelog.md)).

## Git hooks

`prek` runs the hooks in `.pre-commit-config.yaml`. Install them once: `prek install`.

| Stage      | Hooks                                                                                                                          |
| ---------- | ------------------------------------------------------------------------------------------------------------------------------ |
| pre-commit | trailing whitespace, end of file, merge conflict markers, gitleaks, dprint (staged files), ktlint format (staged Kotlin files) |
| commit-msg | Conventional Commits                                                                                                           |
| pre-push   | `./gradlew quality unitTest` (all modules)                                                                                     |

A formatting hook that changes files fails the commit. Stage the changes and commit again. The hooks
skip `.agents/skills`.
