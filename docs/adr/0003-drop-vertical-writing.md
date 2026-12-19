---
id: 0003-drop-vertical-writing
type: adr
status: accepted
scope: feature/reader/novel
updated: 2026-12-18
supersedes: none
superseded_by: none
---

# 0003 Drop vertical writing in the novel reader

Date: 2026-12-18. Approved by the owner.

## Context

`feat/novel-support` parses `writing-mode: vertical-rl` and the product spec asked the novel reader
to lay such chapters out in vertical columns (block R5d). Compose text and Android `StaticLayout`
have no vertical layout. Doing it needs a text engine of its own: column breaking, ruby beside the
glyphs, rotated punctuation, and new geometry for everything that works on text offsets, such as
progress, highlights, search and selection, in the scroll, chapter and paged modes. That is a large,
risky change for a small share of content.

## Decision

- Do not build vertical writing. Chapters that declare `vertical-rl` or `vertical-lr` are shown
  horizontally, as `vertical-lr` already was.
- `NovelVerticalText` in `:core:novel` stays, unused by the reader, so the parsed information is not
  lost if this is reopened.
- Block R5d keeps only "Imagens e tabelas também no modo paginado" (images and tables in the paged
  mode too).

## Consequences

- Japanese and Chinese light novels that use vertical text read horizontally.
- Progress, highlights, search and selection keep one horizontal geometry.
- Reopening this needs a new ADR that supersedes this one and a design for the text engine.
