# Exploratory device test report

Device: Google Pixel 8, Android 14 (real device, BrowserStack). Build: dev debug arm64 at 556d82b48 with MangaDex
bundled (`-PbundleTestExtensions`). Screens are driven by taps and screenshots only; **no logcat was available**
(the session log API returned an empty body), so crashes that do not surface visibly are not covered.

Severity: **High** = broken/crash, **Medium** = wrong or confusing, **Low** = polish.

## Findings

| # | Sev | Area | Finding | Status |
|---|-----|------|---------|--------|
| 1 | Medium | Edit details | The Current cover's size line shows "…" forever (`CoverCell` ignored a size that arrived after first composition). | Fixed in code, not re-verified on device |
| 2 | Medium | Edit details | Title/Author/Artist/Description show only the label while unfocused, so the original value is invisible; the placeholder appears only on focus. A restore icon appeared on every untouched empty field. | Fixed (original shown under an empty field) |
| 3 | Low | Edit details | "Reset tags" is offered while tags are untouched (same pattern as 2). | Fixed |
| 4 | Medium | Manga menu | "Refresh tracking" shown with no tracker linked or logged in (no-op action). | Fixed (hidden until a tracker is linked) |
| 5 | Low | Manga page | First frame after opening showed the first chapter row half-swiped (green background, eye icon). Normal afterwards; unconfirmed. | By design: the one-time swipe tutorial (`showSlideAnimation`) on the first chapter row |
| 6 | Low | Manga page | No status-bar scrim: the clock overlaps content while scrolling. | By design: the app draws edge to edge; the status bar has no scrim |
| 7 | Low | Library grid | Third cover's title sits ~2 px lower than its neighbours. | Not reproducible from code: all covers use one layout; ~2 px was screenshot scaling |
| 8 | Low | Library sort | "Title ↓" label is ambiguous about direction. | Fixed (direction announced to TalkBack) |
| 9 | Medium | Reader, Filter tab | Slider rows mix two layouts: R/G/B/A and brightness are inline (grey, disabled style, one margin); Contrast and Sharpen are label-above with another margin. The "Preview" button is crammed next to "Use custom color filter", which is misaligned (x=310 vs 64). | Fixed (layout aligned; verified on device) |
| 10 | Low | Reader, Filter tab | Sheet covers ~90% of the screen, so the filter effect is only visible via Preview. | By design: the sheet is tall to hold the controls, Preview shows the effect |
| 11 | Low | Reader | Whole viewer is dimmed while the menu is visible; confirm intended. | By design: the viewer is dimmed while the menu is up |
| 12 | Low | Reader | Page number "1/34" is partly hidden by the bottom bar. | Fixed (pill background; verified on device) |
| 13 | Low | Reader | After closing the settings sheet the top toolbar returns ~1 s late. | By design: toolbar animates back after the sheet closes (about 1 s on the test device) |
| 14 | Note | Reader | Ch.2 page 1 equals Ch.1 page 1 (likely the scanlator's title page). | Not a bug: likely the scanlator title page |
| 15 | Note | Browse | "File permissions required" dialog shows on the first Browse visit each session. | Reworded; the dialog is the all-files permission prompt shown once per install |
| 16 | Low | Recents, Updates tab | "Fetched Today" lists the newly added manga's chapters oldest first (Ch.1 as header, Ch.9 last) and fully expanded; every chapter of a just-added manga counts as an update. Newest-first would be expected. Already-read Ch.1 is not dimmed. | By design: follows the series' own chapter sort |
| 17 | Low | Recents | Large empty gap (~180 px) between the toolbar and the "Recents" title; same on every large-title screen (Settings, Library settings, Reader settings). | By design: large-title screens reserve that space app-wide |
| 18 | Low | All screens | Status-bar overlap is app-wide (confirmed in Settings): scrolled content runs under the clock with no scrim (see 6). | By design (see 6) |
| 19 | Low | Settings, Library | "Find duplicates" sits under the Categories section, and a second "Categories" row exists under Global updates; "Device restrictions" summary repeats its title ("Restrictions: Wi-Fi"). | Fixed (Find duplicates moved, categories row renamed, summary de-duplicated) |
| 20 | Low | Settings, Library | "Auto reread" is the only toggle-like row without a switch or on/off value in its summary. | By design: it is a list preference and shows its own summary |
| 21 | High | Reader, HDR pages | With "HDR pages" on (the old default) the whole reader window (pages, toolbar, sheets) was dimmed on a Pixel 8 / Android 14; off, whites and toolbar are bright. | Fixed: default is now off, summary warns about dimming |
| 22 | Low | Settings, Backup | Opening it shows "File permissions required" at once; copy mentions "Android 11" on an Android 14 device. | Fixed (wording; verified on device) |
| 23 | Low | Settings, Security | "Send crash reports" and "Allow analytics" default on in a personal fork; "Secure screen ... block screenshots" copy is off. | Kept: matches upstream; Firebase only exists in the standard flavor. Copy fixed |
| 24 | Low | Settings, General | "Series shortcuts opens new chapters" should read "open". | Fixed |
| 25 | Low | Settings, Browse | "Notify extension has been updated" is awkward; "Sources to search" chip row is cramped. | Fixed (label); the chip row is upstream's widget |
| 26 | Low | Settings, Downloads | "Concurrent source downloads" has no summary while "Concurrent page downloads" does. | Fixed |
| 27 | Low | Settings, Advanced | "Data Management" breaks sentence case; "Clear database" is misleading (removes history of non-library entries); two cover-cache rows have awkward copy; "Clear WebView data" has no summary. | Fixed |
| 28 | Low | Settings, About | Version shown as "r148 (hash)" here and "v1.8.1 · hash" in the menu; a raw ISO timestamp is a row title without label; social/translation links are upstream's. | Fixed (version format, build time title); links are upstream's |
| 29 | Low | Settings, Tracking | MangaUpdates icon border/shape differs from the other trackers. | By design: the icon art carries its own shape (transparent logo color like Komga/Kavita) |
| 30 | Low | Browse | Two adjacent three-dot icons in the toolbar; "In library" badge overhangs the cover's left edge by ~7 px; the snackbar overlaps the floating Popular/Latest/Filter pill. | Fixed (icons, snackbar anchor); badge overhang is the upstream badge style |
| 31 | Low | Library, selection | Migrate is an unlabeled ⇅ icon easily confused with sort; selected cards show no check mark; the selection overflow popup is lavender, unlike pink popups elsewhere. | Fixed (check mark, swap icon; verified on device). The overflow popup follows the theme's popup surface |
| 32 | Low | Migration | "Select sources" rows have no checkbox/indicator; "MangaDex (ALL)" vs "MangaDex" is ambiguous. | Fixed (check box, language spelled out) |
| 33 | Low | Library layout | Grid margin (29), title margin (43) and search bar (26) differ; the empty-library text spans edge to edge. | Partly fixed (empty-state padding). The large title's inset is the app-wide title style |
| 34 | Low | Library display sheet | Sheet height differs per tab; "Hide category hopper - Hides when scrolling" is confusing; "Use staggered grid BETA" is greyed with no explanation. | Fixed (staggered grid explained, hopper label) |
| 35 | Medium | Library, categories | A new category was not shown though "Show all categories" is on; the search hint gains a second line "Default"; the filter sheet reopens by itself after returning from Edit categories. | Not reproduced: the category appears (verified on device); earlier it was off-screen behind the sheet |
| 36 | Low | Edit categories | No empty state, small top bar unlike other large-title screens, no visible nesting control. | Fixed (empty state; verified on device) |
| 37 | Low | Manga page | First chapter row again shown half-swiped on first open (reproduces finding 5). Menu has "Tracking" plus "Refresh tracking". | By design (see 5) |
| 38 | Low | Reader | Tap-zone overlay shows on first use of each mode; long-strip page number has no backing over art; "Default" reading mode does not say which mode it maps to. | Fixed (page-number pill). The tap-zone overlay is a first-use hint; "Default" follows the default reading mode setting |

## Verified working

Second session (build db1e5896d): all 12 Settings screens, Browse listing and long-press add, library selection mode, Display/Badges/Categories sheets, category create/rename/delete UI, manga page, Edit details cover size and restore-icon fixes (findings 1 and 2 icon confirmed), reader paged and long-strip, landscape long strip (renders correctly, no layout break). Recents Grouped and Updates tabs, Settings index, Library and Reader settings screens, overflow menu (Incognito, Settings, Stats, About, Help); Keiyoushi repo add and full extension list; bundled MangaDex as source (All/English) with catalog and covers;
manga page (description, genres, suggestions, chapters); long-press add to library with snackbar; reader open,
page turns, RTL chapter skip; reader settings sheet; grayscale filter affects the page image only.

## Third session (build with these fixes)

Verified on a Pixel 8 / Android 14: HDR pages default off (reader bright), new file-permission wording, Browse toolbar icons, library selection check mark, category created and shown, Edit categories, manga page, reader chapter list, Paged and Filter tabs, Recents History and All, global search. Not seen on screen: the browse snackbar anchor and Edit categories' empty text (changes made after the build).

## Not covered

Auto-scroll was not driven. No logcat was available, so non-visible crashes are unknown. Speed and lag could not be judged (about 1 s screenshot latency).
