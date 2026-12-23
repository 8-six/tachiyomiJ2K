# Sources and what was verified

Collected December 23, 2026.

## Read
- https://m3.material.io/blog/building-with-m3-expressive (May 13, 2025, updated December 2026)
- https://m3.material.io/blog/2026-wrapped (December 17, 2026)
- https://m3.material.io/blog/m3-expressive-motion-theming
- https://m3.material.io/styles/motion/overview/how-it-works
- https://m3.material.io/styles/motion/transitions/transition-patterns
- https://m3.material.io/styles/motion/transitions/applying-transitions
- https://m3.material.io/foundations/layout/grids-spacing/density, plus the spacing, breakpoint and scaffold pages
- https://developer.android.com/jetpack/androidx/releases/compose-material3
- https://developer.android.com/develop/ui/compose/animation/shared-elements (and its navigation and customize pages)
- androidx-main source: motion, list, shape, type tokens; `ListItem.kt`; `NavigationTransitions.kt`; material3 and animation samples

## How claims were checked
- API names and signatures: material3 `api/1.5.0-beta01.txt` and androidx-main `current.txt`. **Not compiled or run.** Snippets leave out imports, your data types and most `@OptIn`s.
- Motion values: token source files, matching the m3 blog diagram.
- Compact-style behavior and timings: still frames of a screen recording; sizes are estimates.
- Version numbers inside the older motion blog post are outdated; use [setup.md](setup.md).

## Images
The original skill has pictures from m3.material.io and from screen recordings, for private use only. They are left out here because this repository is public.
