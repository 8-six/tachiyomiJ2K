---
id: 0002-remove-flaresolverr
type: adr
status: accepted
scope: core/network
updated: 2026-12-18
supersedes: none
superseded_by: none
---

# 0002 Remove FlareSolverr

Date: 2026-12-18. Requested by the owner.

## Context

J2K can send requests through a FlareSolverr server to pass Cloudflare checks. Tachi had ported it
as an optional interceptor in `:core:network`, configured by the `flaresolverr_enabled`,
`flaresolverr_url` and `flaresolverr_timeout` preference keys. The owner asked on 2026-12-18 to
remove it. It needs a server the user runs, it was never tested against a real FlareSolverr instance
or a real challenge, and the WebView flow already covers Cloudflare and log-in errors in the
readers, Browse, global search and Details.

## Decision

- Remove the FlareSolverr interceptor, its network configuration and the `flaresolverr_*` preference
  keys (also from the J2K preference parity table). Cleartext traffic stays allowed, because some
  extension sources still use HTTP, as in J2K.
- A J2K or older Tachi backup that carries `flaresolverr_*` values restores without error; those
  values are ignored.
- Do not bring FlareSolverr back, in any form, unless the owner asks again and a new ADR supersedes
  this one.

The divergence is [D-238](../references/j2k-divergences.md#d-238-flaresolverr).

## Consequences

- Sources behind Cloudflare rely on the WebView solver ("Open in WebView", then the operation runs
  again once).
- J2K users who used a FlareSolverr server lose that path.
- Settings never show FlareSolverr rows, and settings search does not list them.
