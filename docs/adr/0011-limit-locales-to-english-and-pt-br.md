---
id: 0011-limit-locales-to-english-and-pt-br
type: adr
status: accepted
scope: repo
updated: 2026-12-18
supersedes: none
superseded_by: none
---

# 0011 Limit locales to English and Brazilian Portuguese

Date: 2026-12-16. Decided by the owner in the product spec.

## Context

J2K has about 75 locales, managed by translators. The port rewrites most screens; copying every
locale would mean checking thousands of strings that may no longer match.

## Decision

- The app ships English (`values/strings.xml`) and Brazilian Portuguese
  (`values-pt-rBR/strings.xml`).
- J2K strings are copied with their original English text; new strings are added in English and
  pt-BR in the same commit.
- `app_language` offers English, pt-BR and follow system. A restored value outside these falls back
  to follow system.

## Consequences

- Users of other languages see English.
- Other locales can come back later through a translation platform; that needs a new ADR.
