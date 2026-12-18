---
id: 0007-build-screens-with-compose-m3-expressive
type: adr
status: accepted
scope: repo
updated: 2026-12-18
supersedes: none
superseded_by: none
---

# 0007 Build screens with Compose and Material 3 Expressive

Date: 2026-12-16 (Compose and Material 3), 2026-12-17 (Expressive). Decided by the owner.

## Context

J2K uses Conductor controllers, XML layouts and Material Components views. The `next` branch is a
new codebase with Compose, Navigation 3 and Metro. The owner wants the J2K look and flows, and likes
the J2K home screens, but with Material 3 Expressive: spring motion, the shape scale, emphasized
type and clear containment. Expressive is stable in `androidx.compose.material3` 1.5.0 and the rest
sits behind `@ExperimentalMaterial3ExpressiveApi`.

## Decision

- Every screen is Compose with Material 3. No XML layouts, Conductor, Injekt, Storio, RxJava or
  UniFile in new code. Custom views exist only behind `AndroidView` or Canvas in Kotlin components
  when fidelity or speed need them.
- Match J2K behavior and layout first; apply Expressive where J2K has no stronger answer. The guide
  is [m3-expressive-reference.md](../references/m3-expressive-reference.md).
- Motion comes from `MaterialTheme.motionScheme`, shapes from the theme scale; no color literals in
  composables (cover colors are theme tokens).
- New screens get Roborazzi baselines in light, dark, font scale 1.3 and pt-BR, and 48 dp touch
  targets.

## Consequences

- Some J2K details are recreated, not copied; each visible difference is a divergence entry.
- Experimental Expressive APIs need opt-ins and may change with Compose updates.
- Screenshot baselines must be re-recorded on every intended visual change.
