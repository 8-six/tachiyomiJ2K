---
id: anti-slop
type: rule
status: active
scope: repo
updated: 2026-12-18
---

# Anti-slop policy

Slop is content that looks finished but carries no information: filler comments, boilerplate docs,
speculative code, vague commit messages, inflated reports. It costs every future reader time. Remove
it on sight, in your own changes and in the code you touch.

## Code

- Write the smallest change that fully solves the task. No unrequested features, options, flags or
  abstractions "for later".
- No interface with one implementation, no wrapper that only forwards, no helper used once, unless a
  test or a module boundary needs it.
- No dead code, commented-out code, unused parameters or `TODO` without an issue link.
- No defensive checks for states that cannot happen. Fail loudly on programmer errors.
- Do not add a dependency for something a few lines of code or the standard library already do.

## Comments

- Default to no comment. Good names and small functions explain what the code does.
- A comment explains **why**: a constraint, a workaround, a non-obvious decision, a link to a bug.
  Never what the next line does, never the history of the change ("now uses", "changed to").
- No KDoc that repeats the signature (`/** The start screen. */` on `StartScreen`). Write KDoc only
  for a public API whose contract is not obvious from its name and types: units, threading,
  nullability, side effects, errors.
- No section-banner comments (`// Gradle`, `# IDE`) in config files. Blank lines group the content.
- No comment that repeats a rule from `AGENTS.md` or `docs/rules/`. Link to the rule file when the
  rule is easy to break at that spot.

## Documentation and reports

- State facts. No marketing words ("robust", "seamless", "blazing fast", "powerful",
  "comprehensive").
- No filler openings or closings ("Great question", "In summary", "I hope this helps").
- Every number has a source: a command, a date and a machine. Never claim a test, a measurement or a
  speed-up that did not happen. Say what you did not verify.
- One fact in one place. Link to it instead of copying it.

## UI copy

- Short, concrete labels. No exclamation marks, emoji or decorative text in the UI.
- Error messages say what failed and what the user can do, not "Something went wrong".
- Load the [m3-content-design](../../.agents/skills/m3-content-design/SKILL.md) skill before you
  write or review UI strings.

## Commits and pull requests

- The subject says what changed. No body. No "various fixes", "update files" or "WIP".
- No generated summaries that list every touched file. Reviewers read the diff.

## Review

Reviewers, human or agent, reject slop the same way they reject a bug. When you delete slop in a
file you touch, do it in a separate `style` or `refactor` commit if the change is large.
