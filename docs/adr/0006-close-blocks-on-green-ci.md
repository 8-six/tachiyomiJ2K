---
id: 0006-close-blocks-on-green-ci
type: adr
status: accepted
scope: repo
updated: 2026-12-18
supersedes: none
superseded_by: none
---

# 0006 Close blocks on green CI and validate devices in Q2

Date: 2026-12-17. Decided by the owner when milestone B6 closed.

## Context

The PR 1 plan (see [2026-12-18-pr1-parity.md](../exec-plans/active/2026-12-18-pr1-parity.md)) was
first written with a device run on the Moto G53 before each task was marked verified. Device runs
need a free phone and a person or a session at it; waiting for them held every block. On 2026-12-17
the owner closed milestone B6 with the green CI of the PR only and asked to work the same way for
the rest of the plan.

## Decision

- A block is `pronto` (done) when the local gate of the touched modules exits 0 and the CI of the PR
  is green on the commit that closes it.
- Device validation of every UI block is gathered in the last block, Q2, which runs the old "Done
  when" device scripts with evidence per block. Q2 holds no other block.
- Since 2026-12-18 another session tests the green CI APK on the Moto G53 and the Galaxy A54 and
  reports findings. Findings wait in the device queue of [tech-debt.md](../exec-plans/tech-debt.md)
  until every block of the plan is done.
- Nothing is published to `next` without an explicit request from the owner.

## Consequences

- Blocks finish faster; bugs that only a phone shows surface later, in the device queue and in Q2.
- A row marked "integrado, aguardando CI" is not done until CI is green.
- The PR is not ready to merge until Q2 is done.
