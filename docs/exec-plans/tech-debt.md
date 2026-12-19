---
id: tech-debt
type: plan
status: active
scope: repo
updated: 2026-12-18
---

# Known technical debt

Prioritized list of what is known to be missing, unverified or wrong. The active plan is
[2026-12-18-pr1-parity.md](active/2026-12-18-pr1-parity.md). Add an item when a block closes with
something left out; remove it in the commit that fixes it.

Priorities:

- **P1:** a user-visible defect or missing J2K ability found on a phone.
- **P2:** a known gap in a done block, or a feature path never exercised.
- **P3:** test coverage, documentation or code health.

## P1: device-testing queue

Found by the testing session on the Moto G53 with the CI APK of commit `666c620`. By the owner's
instruction (2026-12-18), these wait until every block of the active plan is done; then they become
`U` blocks (UI parity) or `R9` blocks with a suffix (bugs). Already fixed from the same runs:
MangaDex showing 0 chapters (`05a75174f`) and the commit missing from About (`9003552a1`).

| # | Finding                                                                                  | Area                                | First action                                                                                                                                    |
| - | ---------------------------------------------------------------------------------------- | ----------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------- |
| 1 | Recents shows no ⋮ menu, and the Library ⋮ menu does nothing                             | `:feature:recents`, U1b             | The code wires both. Re-test with an APK whose About shows the commit, to rule out a stale build, then compare with J2K 1.8.1 on the Galaxy A54 |
| 2 | No launcher shortcuts (X2) and no "Export EPUB" in Details (R8b)                         | `:app`, `:feature:manga`            | Same re-test with a build that shows its commit                                                                                                 |
| 3 | "Ler como livro" (Read as book) has no visible effect                                    | Details, R8                         | After the choice the menu must flip to "Ler como quadrinho" (Read as comic) and the chapter must open in the novel reader                       |
| 4 | Migration: the automatic search finds nothing for a test work                            | `:feature:migration`, N1            | Check the search query and the source; check that manual search is found: the ⋮ of each batch row, and the "Online" field of single migration   |
| 5 | The More menu shows "Import backup" (`library_import_backup`); J2K 1.8.1 has no such row | `:feature:more`, `:feature:library` | Decide on the Q2 run: keep it and record it as D-243, or remove it to match J2K                                                                 |

## P2: known gaps

| #  | Gap                                                                                            | Where                                  | Plan                                                                                  |
| -- | ---------------------------------------------------------------------------------------------- | -------------------------------------- | ------------------------------------------------------------------------------------- |
| 5  | The novel reader's paged mode shows no images or tables                                        | `:feature:reader:novel`                | Block R5d                                                                             |
| 6  | The novel layout cache is used only by the paged viewer; the scroll modes have none            | `NovelLayoutCache`, R6b                | Measure long chapters in the continuous mode first; add the cache only if frames drop |
| 7  | A manual tracker sync from the edit dialog is not wired                                        | `:feature:tracking`, T2b               | New block after the plan, J2K behavior as reference                                   |
| 8  | Per-tracker fields of the tracker details screen have no UI                                    | `:feature:tracking`, T2b               | New block after the plan                                                              |
| 9  | The manga reader's end-of-strip step to the next chapter was never checked on a device (D-190) | `:feature:reader:manga`                | Q2                                                                                    |
| 10 | Every UI block since B2 waits for its device run                                               | all screens                            | Q2, with the old "Done when" scripts of the plan appendix                             |
| 11 | Macrobenchmarks never ran on a device; the baseline profile files are empty                    | `:benchmark`, `:app`                   | Q1, recorded in [performance.md](../references/performance.md)                        |
| 12 | SAF downloads skip the free-space check (`availableBytes` is null)                             | `:core:download`, `SafDownloadStorage` | Keep unless a user reports full-disk failures                                         |
| 13 | Tracker logins and the Cloudflare WebView flow were tested only with fakes and stubs           | `:core:track`, `:feature:webview`      | Optional real-account run, never with the owner's accounts in tests                   |
| 14 | The library has no full filter sheet (series type, tracker, filter order), though `LibraryFilter` already carries `seriesType` and `trackerId` | `:feature:library`, `ExpandedFilterSheet` in J2K | Own block; J2K `FilterBottomSheet.kt:218` is the reference |
| 15 | The library search has no token sheet (`author:`, `tag:`, AND/OR/NOT); the parser exists, the UI does not | `:feature:library`, J2K `LibraryController.kt:2216` | Own block, after item 14 |
| 16 | "Search in all categories" while the library shows one category is not widened, and the preference is never read | `LibrarySectionBuilder.kt` | Seed `isSearchAllCategories` from the preference and add the toggle to the search card |
| 17 | The drawer has no predictive back, and the cover to detail transition is a plain navigation | `:feature:library`, `:app` | Own block after the Home visual pass |
| 18 | Home pieces other screens could reuse still live in `:feature:library`: the search card and field (Browse and Recents repeat it), the selection bar shell, the section header shell and the swipe actions | `:feature:library`, `:feature:browse`, `:feature:recents` | Move each to `:core:ui` when its second screen needs it; the settings rows and the transitions already moved (audit 4) |
| 19 | Home layout risks found by reading, not measured: the 20 dp drawer handle, four controls beside the active search field, the selection count at font scale 2.0, the layout picker and the badge flag at large fonts | `:feature:library` | Check on a device at font scale 2.0 and 320 dp, then fix what clips |
| 20 | Audit 5 (roast) found gaps outside the Home: Recents has no visible mode selector in portrait and no per-row download action, entry action labels break words in Portuguese, chapter rows show no dates or download icons, the read button covers the last chapter rows, the reader error text sits under the reader chrome, Settings lacks grouped cards and a labeled search field, and Display options has no entry in Library settings | `:feature:recents`, `:feature:manga`, `:feature:reader:manga`, `:feature:settings` | Own blocks after the Home; the roast report is kept by the owner |
| 21 | Landscape wastes about a third of the width on navigation and shows two huge covers without titles | `:app`, `:feature:library` | Rail below 1200 dp, column count by width, titles in landscape |
| 22 | The container transform key is the work, so a work shown in two categories at once gives two covers one shared key and the transform may start from either | `:feature:library`, `:app` | Pass the clicked copy through the navigation request, or key only the clicked copy |
| 23 | Opening an entry on the Moto G53 with the app built non-debuggable and compiled `speed`: 52 to 54 frames, 4 to 8 percent janky, p99 44 to 113 ms; going back p99 73 to 93 ms; the drawer's first open is 2 percent, p99 48 ms. A debuggable build runs the main thread in the ART interpreter (seen with simpleperf) and gives 9 to 12 percent and p99 300 to 450 ms, so only a non-debuggable build is a valid measure. The minified release (R8, debug signature and the debug id so the imported library stays, compiled `speed`) on the same phone: cold start 480 ms, library scroll 237 frames 2.95 percent janky p99 21 ms, drawer 3.0 percent p99 40 ms, tab switches 3.9 percent p99 36 ms, but open an entry and back 193 frames 8.8 percent janky with a median of 30 ms and p99 69 ms. The default NavDisplay slide of two whole screens was the cost: with a 180 ms cross-fade the median fell to 15 to 17 ms and the jank to 2 to 6 percent (3 runs each); what is left is about 2 slow frames of 60 to 90 ms from the first composition of the entry Compose slices (tracing build, ADR 0013, accepted) showed the rest of the first frame: the cross-fade rendered two full-screen offscreen layers (`flush layers` 28 ms on the render thread), the header backdrop blur cost a render-effect layer and a 720x1030 decode, and the description laid out its whole text in every pass. Fixed by a no-layer transition, a 48 px backdrop and a 600 character folded text; the list now reveals header, four rows, then the rest over three frames. Slowest frame in `openm.sh`: 55-60 ms before, 32-40 ms after; 43 text layouts still run in that frame. 2026-12-19: the same phone now gives 35-40 ms for that commit too; the description, genres and count moved one frame later and the action labels only auto-size when a long word or a larger font needs it, giving 25-30 ms over three frames of about 25 ms (recompose 7-13 ms and 20-30 text measures each) | `:feature:manga` | A perfetto trace of the open shows the one slow frame is a 60 ms frame whose draw phase runs 44 ms of `measureAndLayout` (text measures of about 1.8 ms each plus the first recompose of the entry's lazy list); sharing the date and number formatters changed nothing. A/B builds on the Moto (slowest frame of 3 opens, baseline 54 to 60 ms): without the header actions and description 53 to 59, without the cover backdrop blur 55 to 64, without the shared cover bounds 52 to 58, without the suggestions and relations rows 50 to 52, without the chapter rows 40 to 51, without the whole header 49 to 67. So no single part of the entry screen owns the frame; it is the first navigation frame itself (two screens, the view model and the scaffold). Next: trace Compose (`androidx.compose.runtime:runtime-tracing`, needs an ADR) |
| 24 | Left out of PR 1 on the owner's call to finish: Settings grouped cards (13 screens and their goldens), landscape cover titles (the column count already follows the width; check titles on a device), chapter transition policy and `skip` of transition pages (needs a `core:domain` interface), subcategories (needs a parent id and a migration), the `new` duplicate-read option (needs the library update), the container transform key for a work in two categories (item 22) and the Recents gaps (item 20) | `:feature:*`, `:core:*` | One PR each after PR 1 merges |

## P3: tests, docs and code health

| #  | Item                                                                                                                                                                                                                     | Where                                                  |
| -- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ------------------------------------------------------ |
| 14 | Backup: coverage of the cancel path and of the malformed branches of the legacy field remapper (A4)                                                                                                                      | `:core:backup`                                         |
| 15 | `LibraryRepository.kt` is large; split it when the next change touches it (A5)                                                                                                                                           | `:core:data`                                           |
| 16 | Three minor findings and three nits left from the download engine review (C6)                                                                                                                                            | `:core:download`                                       |
| 17 | Stale divergence notes: D-221 says the next-chapter shortcut is not wired (X2c wired it), and the extension notes say `automatic_ext_updates` has no switch (S5e added it)                                               | [j2k-divergences.md](../references/j2k-divergences.md) |
| 18 | Roborazzi tests sometimes render a blank image when several Gradle builds share the machine (`EntryContentTest`, `EntryListSheetTest`, `NovelTextToolsPanelsTest`); alone they pass. In `:feature:manga` the blank capture follows any earlier Compose test class run in the same JVM (`EditWorkDialogTest` or `MergedSourcesContentTest` then `EntryContentTest.entryMissing`), so the module now forks one JVM per test class (`forkEvery = 1`); three full runs passed. `:feature:reader:novel` is not changed yet | `:feature:manga`, `:feature:reader:novel`, test setup  |
