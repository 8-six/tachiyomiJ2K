---
id: agent-workflow
type: rule
status: active
scope: repo
updated: 2026-12-18
---

# Agent workflow

These rules apply to any tool or model that works on this repository, alone or with helpers.

## Roles

Split a large task across helpers with a clean context. The session that talks to the owner is the
coordinator and does not do all implementation itself.

- **Coordinator:** slices the work, writes self-contained briefs, integrates the helpers' commits,
  runs the full gate, owns commits and pushes on the pull request branch, updates `CHANGELOG.md`,
  the active plan in `docs/exec-plans/active/` and
  [j2k-divergences.md](../references/j2k-divergences.md), resolves review findings and owns device
  leases.
- **Implementer:** one fresh helper per coherent code change. It reads `AGENTS.md`, the matching
  rule files and skills, implements code and tests in its assigned files, runs targeted
  verification, and reports changed files, commands, results and open risks. It commits only on its
  own work branch when the brief says so. It never pushes.
- **Reviewer:** one fresh read-only helper per change before it is integrated. It reviews the diff
  against `AGENTS.md`, `docs/rules/`, the specs and the tests, and returns findings ordered by
  severity with file and line references and a verdict. It never edits files.
- **Device verifier:** one fresh helper for device-only validation. It uses only the assigned
  device, follows [device-testing.md](../runbooks/device-testing.md), records commands and evidence,
  and never edits code or commits.

## Briefs and parallel work

- Every brief includes the goal, the worktree path, the file scope, the relevant rules and skills,
  the exact verification commands and the expected output. Never pass the whole conversation.
- Each parallel helper works in its own Git worktree and branch. One writer per worktree at a time.
  Read-only reviews and the final gate or device run may overlap only when they do not edit the same
  files or use the same device or build lock.
- A code change passes a clean-context review before it is integrated. Fix findings or record why
  they are rejected.
- The coordinator integrates each helper as soon as it finishes (cherry-pick), runs the gate of the
  touched modules and of `:app`, and pushes as [commits.md](commits.md) says. Work a helper did not
  finish becomes a new step in the active plan, not a half-done one.
- Before it ends, the coordinator verifies the final state, runs the full gate and updates the
  active plan.

## Memory and handover

- The repository is the only shared memory. Anything another session or machine needs goes into the
  active plan, `docs/exec-plans/tech-debt.md`, the specs or the ADRs.
- Private session notes stay outside Git (`.agents/docs/` is ignored). Copy what matters into the
  active plan before you end.
- Write the plan so that a new session can continue from it alone: no "as discussed", no links to
  chats.

## Processes

- Stop every Gradle daemon, Kotlin daemon, test worker and background build that you started before
  you end a build or a turn. `./gradlew --stop` can leave orphans: find the processes of your own
  checkout by command line and start time, stop them, and check that they are gone.
- Never stop processes of other checkouts or sessions. Where several sessions share one machine and
  one set of daemons, leave the shared daemons to whoever runs that machine, and limit parallel
  builds (for example `--max-workers=2`).

## Skills

`.agents/skills/` holds the skills to load before you work on a topic. Load every skill that matches
the task before you write or review code.

| Skill                                     | Load before you                                                                           |
| ----------------------------------------- | ----------------------------------------------------------------------------------------- |
| `kotlin`                                  | write or review any `.kt` or `.kts` file                                                  |
| `kotlin-coroutines`                       | use `suspend`, `Flow`, `StateFlow`, `Channel` or a `CoroutineScope`                       |
| `tachi-architecture`                      | add a screen, ViewModel, repository, use case, module or Metro binding                    |
| `compose-performance`                     | write a composable, a lazy list or a state-reading modifier                               |
| `tachi-testing`                           | write tests in `src/test`, `src/androidTest` or `e2e/maestro`                             |
| `tachi-benchmarking`                      | touch `benchmark/` or `src/benchmark`, regenerate profiles, or claim a performance change |
| `material3-expressive`                    | design, animate or review any screen: Tachi follows its compact and thin style            |
| `m3-*`                                    | need the parameters or tokens of one Material 3 topic                                     |
| `run-gate`                                | run the full gate or the gate of one module                                               |
| `device-test`                             | install and check a build on a phone                                                      |
| `j2k-parity`                              | port or compare a TachiyomiJ2K behavior                                                   |
| `validate-docs`                           | add or change a file in `docs/`, `.agents/` or `AGENTS.md`                                |
| `kotlin-tooling-native-build-performance` | measure or speed up a build: use its measure, fix, re-measure loop                        |

The `material3-expressive`, `m3-*` and `kotlin-tooling-*` skills come from an outside source. Do not
edit them. The build skill targets Kotlin/Native; Tachi has no native target, so its `~/.konan`,
XCFramework and iOS findings do not apply. Edit the other skills in the same commit as the rule
change they describe. dprint and the hooks skip `.agents/skills`.
