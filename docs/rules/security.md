---
id: security
type: rule
status: active
scope: repo
updated: 2026-12-18
---

# Security and secrets

- Never commit a keystore, `keystore.properties`, `local.properties`, tokens or passwords.
  `.gitignore` excludes them.
- gitleaks scans every commit (pre-commit hook) and the full history (CI).
- Never print a secret in a log, a test, a commit message, a document or a report.
- Docs and agent files never hold absolute machine paths, private network addresses or tokens. The
  [validate-docs](../../.agents/skills/validate-docs/SKILL.md) skill checks this.
- Signing keys come only from environment variables or repository secrets. Their names are in
  [release-apk.md](../runbooks/release-apk.md); their values never appear in the repository.
- Keep the same signing key across releases: the updater depends on a stable certificate.
- Tests never use real accounts, tokens or a user's library.
