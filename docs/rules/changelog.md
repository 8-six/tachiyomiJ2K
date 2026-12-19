---
id: changelog
type: rule
status: active
scope: repo
updated: 2026-12-18
---

# Changelog

`CHANGELOG.md` at the repository root has an `Unreleased` section with these groups: **Added**,
**Changed**, **Fixed**, **Removed**, **Technical** (build, CI, tests, migrations, backup format).

- Describe what changed and why, in plain words.
- Update it in the same commit as the change.
- Record database migrations and backup format changes under **Technical**.
- Do not list existing J2K behavior as new. Do not claim tests or gains that did not happen.
- Do not rewrite released sections.
