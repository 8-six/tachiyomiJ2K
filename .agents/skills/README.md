# Skills

Each folder holds one skill: a `SKILL.md` whose frontmatter `name` equals the folder name and whose
`description` says what it does and when to load it, plus optional `scripts/`, `references/` and
`assets/`. Any agent harness can read them; nothing here depends on one vendor. The `validate-docs`
skill checks this layout.

## Project skills

| Skill | Load before you |
| --- | --- |
| kotlin | write or review any `.kt` or `.kts` file |
| kotlin-coroutines | use `suspend`, `Flow`, `StateFlow`, `Channel` or a `CoroutineScope` |
| tachi-architecture | add a screen, ViewModel, repository, use case, module or Metro binding |
| compose-performance | write a composable, a lazy list or a state-reading modifier |
| tachi-testing | write tests in `src/test`, `src/androidTest` or `e2e/maestro` |
| tachi-benchmarking | touch `benchmark/` or `src/benchmark`, regenerate profiles, or claim a performance change |
| run-gate | commit, push or call a block done: the Gradle gate, the APK budget and the docs check |
| device-test | install, launch and check a build on a phone or emulator |
| j2k-parity | compare a screen or behavior with TachiyomiJ2K and record a difference |
| validate-docs | add, move or edit anything in `AGENTS.md`, `docs/` or `.agents/` |

## Kotlin tooling skills

Copied, without its `evals/` folder and with this repo's shell format, from [Kotlin/kotlin-agent-skills](https://github.com/Kotlin/kotlin-agent-skills) (Apache-2.0, see
`references/license.md`).

| Skill | Load before you |
| --- | --- |
| kotlin-tooling-native-build-performance | measure or speed up a build. It targets Kotlin/Native, which Tachi does not use: take its method and its Gradle caching advice, ignore `~/.konan`, XCFramework and iOS findings |

## Material 3 skills for native Android

They come from an outside source: edit them only to keep them passing `validate-docs`.

`material3-expressive` covers the choices, then one model-invoked skill per M3 topic. Each covers Jetpack Compose and XML Views (MDC-Android) side by side, including M3 Expressive. Sources: m3.material.io, the androidx Compose Material 3 tokens/APIs, and the MDC-Android docs (as of Dec 2026). 

| Skill | Covers |
|---|---|
| material3-expressive | Start here for any screen: the choices around the components, motion and transition patterns, the compact and thin style modelled on J2K, and a review checklist. Added by the owner, without its pictures |
| m3-theming | Setup, tokens, theme wiring, Theme Builder, M2 → M3 and Views → Compose migration |
| m3-color | Color roles, schemes, dynamic color, contrast, harmonization |
| m3-typography | Type scale, emphasized styles, fonts |
| m3-shape | Corner scale, shape library, morphing |
| m3-elevation | Levels, tonal surfaces, shadows, scrims |
| m3-icons | Material Symbols |
| m3-motion | Motion schemes, easing/duration, transitions |
| m3-interaction | States, state layers, gestures, selection, inputs |
| m3-layout | Window classes, panes, canonical layouts, spacing, RTL, desktop/Wear/XR |
| m3-components | Choosing and implementing every M3 component |
| m3-accessibility | Labels, semantics, focus, targets, contrast, usability |
| m3-content-design | UX writing, alt text, localization, resizing/truncation, notifications |

MDC-Android 1.14 is the last Views feature release (maintenance mode); new work should prefer Compose.
