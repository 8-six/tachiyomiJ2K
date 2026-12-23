---
name: material3-expressive
description: "Material 3 Expressive for Jetpack Compose (material3 1.5.0+): theme, components, layout and adaptive design, motion springs, screen transitions, animation recipes, a compact and thin variant modelled on Tachiyomi J2K, and a review checklist. Use when writing or reviewing Android Compose UI, especially its motion, transitions or layout."
---

# Material 3 Expressive (Compose)

If an `m3-*` skill for a single component is installed, use it for that component's parameters and this skill for the choices around it.

## Read the file for the task

| Task | File |
| --- | --- |
| Versions, dependencies, theme, migration | [references/setup.md](references/setup.md) |
| Springs, motion schemes, which spec to use | [references/motion.md](references/motion.md) |
| Screen changes, shared elements, predictive back | [references/transitions.md](references/transitions.md) |
| "How do I animate X" | [references/animations.md](references/animations.md) |
| Scaffold, panes, breakpoints, navigation, spacing | [references/layout.md](references/layout.md) |
| Buttons, toolbars, app bars, lists, menus, sheets, search | [references/components.md](references/components.md) |
| Shape, color, type, hero moments | [references/expression.md](references/expression.md) |
| **Compact, thin, less bold** (dense utility apps) | [references/compact-thin.md](references/compact-thin.md) |
| Accessibility and reviewing a screen | [references/review.md](references/review.md) |
| Where claims come from | [references/sources.md](references/sources.md) |

The references describe everything in text; the pictures of the original are not in this repository. If `references/` is missing, this skill was installed without its folder; follow the rules below and say so.

## Pick the style first

- **Expressive** (default): `MotionScheme.expressive()`, larger buttons, emphasized type, one or two hero moments. Consumer and brand screens.
- **Compact and thin**: `MotionScheme.standard()`, segmented groups, small regular-weight text, quick fades. When the user says compact, dense, thin, minimal, or "like J2K", or the screen is mostly lists and settings.

If unsure, ask which one, or follow what the app already does.

## Rules that always hold

- material3 1.5.0 or newer; no Material 2.
- Theme with `MaterialExpressiveTheme`; no color, radius or motion literals in screens.
- One main action per screen.
- Motion from `MaterialTheme.motionScheme`: **spatial** specs for position, size and shape (may overshoot), **effects** specs for color and alpha (never overshoot). Fast for small controls, default for partial screen, slow for full screen.
- Transitions: container transform (element becomes detail), forward/back (hierarchy), lateral without fade (tabs), fade through (nav destinations), enter/exit (overlays).
- Touch targets ≥ 48 dp. Keep text labels. Honor "Remove animations".
- Do not invent parameters. Check signatures against the project's material3 version; the snippets here are not compiled.

## Before you finish

Run the [review checklist](references/review.md#review-checklist).
