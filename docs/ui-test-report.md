# Exploratory device test report

Device: Google Pixel 8, Android 14 (real device, BrowserStack). Build: dev debug arm64 at 556d82b48 with MangaDex
bundled (`-PbundleTestExtensions`). Screens are driven by taps and screenshots only; **no logcat was available**
(the session log API returned an empty body), so crashes that do not surface visibly are not covered.

Severity: **High** = broken/crash, **Medium** = wrong or confusing, **Low** = polish.

## Findings

| # | Sev | Area | Finding | Status |
|---|-----|------|---------|--------|
| 1 | Medium | Edit details | The Current cover's size line shows "…" forever (`CoverCell` ignored a size that arrived after first composition). | Fixed in code, not re-verified on device |
| 2 | Medium | Edit details | Title/Author/Artist/Description show only the label while unfocused, so the original value is invisible; the placeholder appears only on focus. A restore icon appeared on every untouched empty field. | Icon fixed; empty-field display open |
| 3 | Low | Edit details | "Reset tags" is offered while tags are untouched (same pattern as 2). | Open |
| 4 | Medium | Manga menu | "Refresh tracking" shown with no tracker linked or logged in (no-op action). | Open |
| 5 | Low | Manga page | First frame after opening showed the first chapter row half-swiped (green background, eye icon). Normal afterwards; unconfirmed. | Open |
| 6 | Low | Manga page | No status-bar scrim: the clock overlaps content while scrolling. | Open |
| 7 | Low | Library grid | Third cover's title sits ~2 px lower than its neighbours. | Open |
| 8 | Low | Library sort | "Title ↓" label is ambiguous about direction. | Open |
| 9 | Medium | Reader, Filter tab | Slider rows mix two layouts: R/G/B/A and brightness are inline (grey, disabled style, one margin); Contrast and Sharpen are label-above with another margin. The "Preview" button is crammed next to "Use custom color filter", which is misaligned (x=310 vs 64). | Open |
| 10 | Low | Reader, Filter tab | Sheet covers ~90% of the screen, so the filter effect is only visible via Preview. | Open |
| 11 | Low | Reader | Whole viewer is dimmed while the menu is visible; confirm intended. | Open |
| 12 | Low | Reader | Page number "1/34" is partly hidden by the bottom bar. | Open |
| 13 | Low | Reader | After closing the settings sheet the top toolbar returns ~1 s late. | Open |
| 14 | Note | Reader | Ch.2 page 1 equals Ch.1 page 1 (likely the scanlator's title page). | Unconfirmed |
| 15 | Note | Browse | "File permissions required" dialog shows on the first Browse visit each session. | Open |
| 16 | Low | Recents, Updates tab | "Fetched Today" lists the newly added manga's chapters oldest first (Ch.1 as header, Ch.9 last) and fully expanded; every chapter of a just-added manga counts as an update. Newest-first would be expected. Already-read Ch.1 is not dimmed. | Open |
| 17 | Low | Recents | Large empty gap (~180 px) between the toolbar and the "Recents" title; same on every large-title screen (Settings, Library settings, Reader settings). | Open |
| 18 | Low | All screens | Status-bar overlap is app-wide (confirmed in Settings): scrolled content runs under the clock with no scrim (see 6). | Open |
| 19 | Low | Settings, Library | "Find duplicates" sits under the Categories section, and a second "Categories" row exists under Global updates; "Device restrictions" summary repeats its title ("Restrictions: Wi-Fi"). | Open |
| 20 | Low | Settings, Library | "Auto reread" is the only toggle-like row without a switch or on/off value in its summary. | Unconfirmed |

## Verified working

Recents Grouped and Updates tabs, Settings index, Library and Reader settings screens, overflow menu (Incognito, Settings, Stats, About, Help); Keiyoushi repo add and full extension list; bundled MangaDex as source (All/English) with catalog and covers;
manga page (description, genres, suggestions, chapters); long-press add to library with snackbar; reader open,
page turns, RTL chapter skip; reader settings sheet; grayscale filter affects the page image only.

## Not covered

Recents History/All tabs, the other Settings screens (only Library and Reader were opened), webtoon/auto-scroll, library selection mode, category dialogs, rotation. Speed and
lag could not be judged (about 1 s screenshot latency). The device session was left open at the manga page.
