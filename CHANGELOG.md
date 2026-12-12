# Changelog

All notable changes to this fork (8-six/tachiyomiJ2K) are documented in this file. Changes that come
from upstream TachiyomiJ2K are not repeated here.

- `Added` - new features.
- `Changed` - changes in existing functionality.
- `Fixed` - bug fixes.
- `Removed` - removed features.
- `Technical` - build, migrations, tests and other internal changes.

## [Unreleased]
### Added
- Reader → Filter: a color preset (sepia, warm, cool, or "Dark pages, same colors", which turns white pages dark while keeping hues) and a contrast slider (−50 to +50). These are the parts of Hyoukan's GPU reader that the current reader can do well. Grayscale, inverted colors, the preset and contrast now combine into one color matrix on the hardware layer the reader already used for grayscale. Any combination costs the same single pass, and with every filter off no layer paint is set at all.
- App updates: after tapping Update, a dialog shows the download progress inside the app (as Mihon does), on top of the notification. It closes when the download ends, and "Hide" closes it without stopping the download.
- Database protection (inspired by Hyoukan, re-implemented here): once a day, 30 seconds after start, the app checks the library database (SQLite quick_check) and keeps a copy of it if it is healthy. Three copies are kept, in the app's private files; a damaged database is never copied, so it can't push out the good copies. If SQLite later reports the file as corrupt, it is moved aside instead of deleted (Android's default, which wiped the library), and the newest copy takes its place. A one-time message then says which day's copy was restored. Without a copy the app starts empty as before, but the damaged file is still kept. The two most recent damaged files are kept.
- Settings → Backup and restore → "Export database": saves a consistent copy of the whole library database to a file you choose, while the app keeps running.
- Edit categories: a Sort button reorders categories by name (A–Z or Z–A), date added (newest or oldest first) or date modified (inspired by Hyoukan). The new order is saved, so the library tabs follow it. Subcategories stay under their parent, sorted among themselves. Drag-to-reorder still works afterwards. Categories created before this update have no recorded date and sort by creation order.
- Find duplicates (inspired by Hyoukan): the ⋮ menu has "Find duplicates", a screen listing every series that is in the library more than once (same title, ignoring case and extra spaces, as the browse "Duplicate" badge does). Each copy shows its source and read progress and opens its page; "Migrate" sends the group to the existing migration screen to keep one copy. The list reloads when you return to it. Hyoukan's side-by-side open isn't included: this app's screens stack one at a time.
- Upcoming screen (calendar icon in the Recents toolbar): ongoing library series grouped by the day their next chapter is expected, with Recents-style day headings ("Tomorrow · 3 manga") and each series' usual interval. Dates are estimates from each series' own release history (median gap between recent release days, listed up to 60 days ahead), since sources do not announce release dates. Series with fewer than four release days or releases rarer than every 90 days are not listed. Like Mihon's and Komikku's Upcoming screens in purpose; this fork's own estimate, and a list rather than a month grid. Not device-tested.
- `AGENTS.md` with the rules for working on this fork (anonymous local commits, feature branches, no
  pushing, fork markers, verification commands, changelog upkeep), adapted from Komikku's guide.

- Reader automation: a start/stop item and a settings dialog in the reader toolbar overflow menu.
  Webtoons scroll continuously, paged modes turn the page on a timer. Speed, seconds per page and a
  stop-after duration are saved. It stops at the end of the reader, when the app is paused, when the
  reading mode changes or when the duration runs out, and keeps the screen on while running. Adapted
  from Komikku's automation feature, not its code.
- Optional webhook (Settings > Advanced): library updates post new chapters as JSON to a URL you set,
  with a Discord embed when it is a Discord webhook. Delivery uses a small bounded queue in the
  background, failures are only logged, and the URL is stored as a private preference so it is not in
  backups. Adapted from Komikku's webhooks; Discord Rich Presence is not ported.
- Storage usage in Settings > Downloads: lists the downloads folder per source with its size and deletes the sources you tick after a confirmation. Only folders inside the downloads directory are listed. Simpler than Komikku's storage screen: no per-type categories and no merged-manga handling.
- Date headings on the Recents Updates view show how many different manga that day had, so three chapters of one series count once. Adapted from Komikku's History screen; the plain History view has no date headings in this app.
- Ongoing series with enough release history show "next around <date>" next to the chapter count on the manga page. It is the median gap between recent release days added to the latest one, hidden once the date passes or when releases are rarer than every 90 days. It is a guess, not a source-confirmed date. Adapted from Komikku's release prediction idea; the algorithm is this fork's own.
- Source categories (Settings > Browse): group sources under names, and limit Global Search to one category. It takes precedence over "pinned only" and only includes enabled, visible sources in enabled languages. Categories are stored as a JSON preference, so they are included in preference backups. Adapted from Komikku; there is no category filter on the Sources list itself, and the category is chosen in settings rather than inside Global Search.
- Webtoon "Disable pinch to zoom" option in the reader sheet and Settings > Reader (adapted from Komikku). Not device-tested.
- Webtoon "Gap between pages" slider (0-32dp) in Settings > Reader, drawn as an item decoration between page items. Not device-tested; not in the reader sheet.
- Edit panel switches to a panorama cover header when the cover is wide (width/height >= 1.2). Not device-tested.
- Tracker sheet marks a tracker whose last refresh failed with an error-colored title and warning icon until a later refresh succeeds (in memory only). Not device-tested.
- Colored chapter bookmarks: long-press a chapter on the manga page > "Bookmark color" picks one of 8 colors (also bookmarks the chapter). The color tints the bookmark in the chapter list and reader chapter list. Adapted from Komikku. Not device-tested; no color picker in the reader yet.
- Chapter blacklist: long-press a chapter > "Hide chapter" removes it from the manga chapter list, reader navigation, next-unread lookups and Recents without deleting it, its history or bookmarks. "Show hidden chapters" in the manga overflow menu reveals them (not persisted) so they can be unhidden. Adapted from Komikku. Library read/unread/bookmark counts and the Recents new-chapters list ignore hidden chapters. Not device-tested.
- Scanlator priority and smart merge: the manga overflow menu gets "Scanlator priority" (pick scanlators in order of preference), and Settings > Library gets "Smart scanlator merge" (off by default). When on, each chapter number shows a single release, the one from the best ranked scanlator, then the earliest in the source list; excluded scanlators and hidden chapters are applied first and stay hidden. Chapters without a recognized number are never merged, and nothing is deleted. Adapted from Komikku. The manga overflow menu has a per-manga "Smart scanlator merge" override (follow global / always on / always off), and library unread/read counts follow the merge. Not device-tested.
- Source category chooser: the Global Search overflow menu can switch the active source category for that search, and the Sources list overflow menu filters the list to one category (new `browse_source_category` preference). Adapted from Komikku. Not device-tested.

- Auto Reread (adapted from Komikku): Settings > Library > Auto Reread (off / always ask / reset automatically). Opening the first chapter of a fully read series offers to mark every chapter unread (or does it automatically). When a reread starts, linked AniList, MangaBaka, Hikka and Shikimori entries are set to Rereading with progress restarted (other trackers are left unchanged).

- Library search by bookmark color (adapted from Komikku): `bookmark_color:red` (also `bmcolor:`, colors default/red/orange/yellow/green/blue/purple/pink) finds manga with a visible chapter bookmarked in that color; an empty value finds manga without bookmarks. Supports negation like other field terms.


- Nested categories (adapted from Komikku): a category can be given a parent in Manage category. Child categories show as "Parent › Child" in the library header and category manager. Parent choices exclude the category itself and its descendants.
- Smart categories: a category can be bound to a tracker status (reading, completed, plan to read) and manga move into or out of it when their tracking changes; bound subcategories only apply to manga already in the parent branch. Each category can also have its own automatic update interval (6h to weekly).
- Source feeds: Sources > Feeds opens a Material 3 sheet with persistent feeds (latest, popular or a saved search of a source). Each feed loads, fails and retries on its own, can be reordered or removed, and Refresh all reloads every feed.

- Per-manga preferred tracker: choose which tracker supplies metadata autofill for a manga (overflow menu, shown when more than one tracker with metadata is linked), overriding the global preference.

- Reader chapter sheet: long-press a chapter's bookmark button to choose its bookmark color (also bookmarks the chapter).

- Smart categories can also be bound to the tracker statuses On hold and Dropped (services without those statuses are ignored).

- Library search filter sheet: Bookmark color field (red, orange, yellow, green, blue, purple, pink) that builds the `bmcolor:` search term.
- "Edit all trackers" sheet (Compose Material 3) in the manga overflow menu: status, chapter progress and score for every linked tracker in one place (adapted from Komikku's unified tracker editor).
- Edit panel: a cover picker (grid like search results) with the current cover, the source's own and every cover the linked trackers offer, including all MangaBaka covers; picking one downloads it. Each field (title, author, artist, description, status, tags) has a sync button that asks the linked trackers and shows a preview of what each has before applying it.
- Manga details: a "Suggestions" row of covers under the description with related manga found in the manga's own source by searching the keywords of its title (like Komikku's related manga; the extension related-manga API of Komikku does not exist in this app); tapping a cover opens that manga, and the arrow opens the full list. It replaces the AniList/MangaBaka "Related manga" menu entry added earlier in this release, which is gone; the tracker relation lookups it used are not shown anywhere at the moment. The title and arrow are now drawn in the theme colors instead of black.
- Edit panel cover picker: 2-column grid with the outline of the library covers, and MangaBaka covers show the kind (volume or season and its number), the language as a badge and the uploader's note (like "Cover from Naver Webtoon").

### Changed
- Upcoming ("Próximos lançamentos"), both the Recents section and the full screen, now uses the same rows as the other Recents sections: contained cards with the Recents cover size, rounded ends for each group and the same small gaps between cards, instead of library list rows. The section shows the expected day with the release interval below it; the full screen groups the cards under each day.
- Manga page suggestions now use the same carousel row as global search results (the cards shrink and fade as they scroll, and show "In library"), with the source name under the heading. The arrow opens a full screen of every suggestion in the same grid or list as a source's search results, instead of a plain list of titles in a dialog. As in global search, suggestions are stored as library-database entries (not added to the library), so they open instantly.
- Scanlators (inspired by Hyoukan, re-implemented for this app): the manga page's Chapters menu has a "Scanlators" sheet replacing the priority dialog. It sets the smart merge mode, orders groups by long-press dragging, shows or hides groups, and shows each group's coverage ("24 chapters · 1–20, 22–25"). "Smart scanlator merge" is now a checkable quick toggle in the same menu, and it is on by default for anyone who never changed it. Groups you haven't ranked now follow the group covering the most chapters instead of the source order. Groups that split a series still keep all their chapters, since only chapters with the same number compete. No database or backup change: it uses the existing priority, filter and merge-mode columns.
- Recents: Upcoming is now a section of the Grouped tab, below the other sections, showing the next three expected releases with the day and usual interval, and a "View all upcoming" row that opens the full screen. It replaces the toolbar button, whose icon was also black on dark themes. The estimate is reused for five minutes instead of being recomputed on every refresh.
- Brazilian Portuguese: translated the 292 strings that were still shown in English (fork features such as feeds, merged sources, tracker details, Upcoming, FlareSolverr, auto-scroll and storage usage).
- Manga page: download states are read from the queue once per load instead of searching the whole queue for every chapter, so manga with many chapters open faster while a large download queue is active.
- Library: scrolling no longer creates two settings objects on every frame to check the hopper and bottom bar auto-hide options; the settings are still read live, so changing them still takes effect immediately.
- Manga page: the cover used to pick the page's accent color is decoded at 256 px on its short side instead of full size. The color picker only samples about 112x112 pixels, so the full decode only cost several MB of memory per page and the garbage collection afterwards. The sampled pixels differ slightly, so in rare cases the chosen accent can shift slightly.
- Every screen asks Android for the display's highest refresh rate at the current resolution (for example 120 Hz). Some phones, Samsung and Xiaomi in particular, otherwise keep apps at 60 Hz. Android can still lower it for battery saver, heat, or a 60 Hz system setting; on phones that would otherwise lower the rate this can use somewhat more battery.
- "Show hidden chapters" on the manga page is now remembered (across manga and restarts) instead of resetting whenever the page is left.
- The new-chapter webhook settings moved from Settings > Advanced to Settings > Library > Global updates, next to the other library update settings. The stored values are unchanged.
- Source categories: the name prompt uses the same outlined text field as Save search, the OK button stays disabled for an empty or existing name (with an error message), and deleting a category asks for confirmation.
- Bookmark colors follow the theme: they are drawn from color resources with lighter variants in dark mode (yellow is darker in light mode for contrast), and the picker shows round swatches instead of a colored "●" character. Stored values and backups are unchanged; colors from other apps' backups are still drawn as stored.
- Manga page overflow menu: the fork's per-manga options are grouped into a "Chapters" submenu (Show hidden chapters, Scanlator priority, Smart scanlator merge) and a "Tracking" submenu (Edit all trackers, Preferred tracker, Sync details from trackers) instead of six more top-level entries. A submenu is hidden when none of its entries apply.
- Compose screens use the same 8dp card corners as the XML cards, and sheets opened from a manga page (edit panel, Edit all trackers) and the suggestions row use the cover-based accent color when "Theme buttons based on cover" is on.
- Compose sheets (manga edit panel, Edit all trackers, Feeds) now look and behave like the app's other bottom sheets: the app's drag pill instead of the Material 3 handle, the sheet's own rounded themed background instead of a square surface, padding above the navigation bar, and the light/dark bar icons re-applied when the sheet is shown, as `E2EBottomSheetDialog` does.
- Manga page suggestions are now loaded by the presenter, at most three searches one after another (stopping at the first error) instead of six in parallel, cached for the session, and no longer re-run after every tracker refresh. A new setting in Settings > Browse > Suggestions chooses never / over Wi-Fi only (default) / always, and explains that each manga page sends extra requests to its source.
- About and the overflow menu show the version number together with the build commit SHA (debug builds: commit count and SHA), so the version used by the updater and bug reports stays visible.
- Removed the "next chapter around <date>" estimate from the manga page chapter header.
- The edit panel opens as a half-height drawer with a fixed header (drag handle, title, Save/Cancel) instead of covering the whole screen, and stops below the status bar when expanded.
- Tracking settings are reorganized: a short main page (progress, services, enhanced services) and a separate "Tracker details" page grouped into Syncing, Cover, Tags and titles, Trackers used and MangaBaka. The per-tracker "details from" pickers were removed from the UI (existing values still apply); each tracker keeps its on/off switch, and any tracker can still be picked by hand when editing a series.
- Source browsing sends each request a snapshot of the selected filters, so changing filters while a request is loading cannot alter it (adapted from Komikku).
- The manga edit panel is rewritten as a Compose Material 3 bottom sheet, adapted from Komikku's
  edit dialog. Fields have "restore original" buttons, tags are input chips, and pasting a cover
  from the clipboard moved to the cover's long-press menu. Tapping a tag offers "Move earlier" and
  "Move later" instead of Komikku's drag-reordering.
- Release and beta builds are signed with a stable local key read from the git-ignored
  `keystore.properties`, so updates install over each other.
- The issue templates, About screen and tracker User-Agents link to this fork instead of upstream.

### Fixed
- Opening a manga no longer freezes the app before the page appears: its chapters and trackers were read from the database on the main thread. The page now opens at once with its header and the chapters fill in a moment later, without the row animation.
- Settings → Advanced: "Check for beta releases" is greyed out while nightly builds are on, since nightlies replace release checks and the beta choice had no effect.
- Adding a tracker: chapters the tracker already counts as read are now shown as read right away (with the "Marked chapters as read up to…" message) instead of only after leaving the page. The sync now uses the tracker's answer, and no longer runs when linking the tracker failed.
- Library updates: "Auto sync progress with trackers" now also runs when an update finds new chapters, as its description says. Each manga with new chapters is refreshed on its trackers, chapters the tracker already counts as read are marked read and not auto-downloaded, and further local progress is pushed to the tracker. Manga without new chapters are not synced, so updates don't call trackers for the whole library.
- Library fast scroll: with a category sorted by last read or date fetched, the scroll bubble queried the database on the UI thread for every update while dragging, loading a whole chapter list or history each time. The times for all manga are now loaded once in the background (two grouped queries) whenever the library data changes; the old per-item query is only used if that load has not finished yet. The bubble text is unchanged.
- Upcoming screen: it loaded every chapter of every library series as full objects to read their upload dates, which is slow and can run out of memory on big libraries. It now reads only the series id and upload date of ongoing library series in one query. Its title no longer depends on the view existing.
- Bookmark color picker on Android 8-9: the swatches used a vertical alignment that only exists from Android 10 and were drawn at the bottom of the line; they now use baseline alignment there.
- Manga page "Chapters" submenu: in the toolbar copy of the menu, "Scanlator priority" and "Smart scanlator merge" could show checkboxes because MainActivity made the whole group checkable, and the "Show hidden chapters" tick could go stale because the copy never updated checked states. The toggle now has its own checkable group, and checked states are copied on every update.
- Manga page suggestions: the session cache was read on the UI thread while a background search wrote to it. Being access-ordered, even reads modify it, so this could corrupt the cache; access is now synchronized.
- Opening any Compose sheet (manga edit panel, Edit all trackers, Feeds) crashed: the drag pill was loaded with Compose's `painterResource`, which cannot load the XML shape drawable `draggable_pill`. The pill is now drawn directly with the same size, shape and color.
- Edit panel: after scrolling the content down it can be scrolled back up without closing the sheet (nested scrolling is enabled for Compose bottom sheets).
- Recents query no longer fails: the "newly added manga" branch was missing the `bookmark_color` and `blacklisted` chapter columns added by this fork, which made the UNION invalid.
- Leaving the extension repositories screen refreshes the available extensions when the set of enabled repos changed, so adding, removing, enabling or disabling a repo shows up without a manual refresh or restart. Matches Komikku's behavior.

### Technical
- Tests: `ReaderColorMatrixTest` (identity when off, inversion unchanged from before, dark pages keep hue, contrast keeps mid grey).
- Database copies use SQLite's `VACUUM INTO`, supported on every Android version because the app bundles its own SQLite (requery 3.49). `DatabaseHelper` exposes its open helper for this. Backup restore already ran in transactions of 100 entries, so it needed no change for Hyoukan's "batched restore". SQLCipher encryption was not added (by choice). Tests: `DatabaseSnapshotsTest` (newest copy restored, damaged file and WAL kept aside, nothing deleted without a copy, quarantine limit).
- Database v29: categories get `date_added` and `date_modified` columns (0 for existing ones). They are set when a category is created, renamed or has its settings changed; reordering doesn't count as a change. Backups store them as category fields 806/807; older backups restore with unknown dates. Tests: `CategorySorterTest` and a backup round trip in `BackupCategoryTest`.
- Tests: `LibraryDuplicatesTest` covers title grouping, one entry per series across categories, and group order.
- Tests: `ScanlatorCoverageTest` covers chapter ranges, coverage ordering, the most complete group winning duplicates, and split groups keeping their chapters.
- Gradle resolves Maven Central artifacts through Google's Maven Central mirror first (root and `buildSrc`, including a new `buildSrc/settings.gradle.kts` for the kotlin-dsl plugin). The nightly CI build had failed because repo.maven.apache.org answered HTTP 429 (Too Many Requests) to the GitHub runner.
- `ReleasePrediction` exposes the median release interval; tests for the Upcoming list.
- `.editorconfig`: ktlint no longer flags `@Composable` functions for starting with a capital letter (the Compose naming convention), which removes 30 of the existing `lintKotlin` errors. `lintKotlin` still fails on about 290 older upstream/fork issues (mostly property naming).
- Build/CI: commit count, commit SHA and build time moved from `BuildConfig` to generated string resources read through `BuildInfo`, so a new commit no longer invalidates the Kotlin compilation of the whole app; the nightly workflow reads/writes the Gradle cache only on `master` with cleanup, and the CI Gradle properties use 4 workers, parallel execution and the build cache.
- The CI release workflow (`build_push.yml`) no longer runs on push; it is manual-only for now, so nightly builds are the only automatic releases.
- The Nightly workflow now runs on every push to `master` (ignoring docs/markdown-only changes) instead of the daily schedule; manual runs still work.
- `SqlDumpTest` writes the real schema, v22-v28 migration and raw query SQL when `SQL_DUMP_DIR` is set, so they can be run against `sqlite3` (verified: migrated v21 schema equals a fresh install, all raw queries run on both).
- Reader auto-scroll steps once per display frame using the screen refresh rate instead of a fixed 16 ms tick.
- Database version 28 adds `mangas.preferred_tracker`; backups carry it in `BackupManga` ProtoNumber 813 (existing local value is kept on restore when the backup has none).
- Added `BackupCategoryTest` for category hierarchy, tracker status and update interval backup fields (including old backups without them). Source refresh was reviewed and keeps bookmark color and hidden flags of existing chapters.
- Feeds are stored as one JSON string preference (`source_feeds`), so they travel with app preference backups; saved-search feeds reference the saved search by id and are dropped when it is deleted. No database change. `SourceFeedsTest` covers ordering, de-duplication and serialization.
- Database version 27 adds `categories.tracker_status`, `update_interval` and `update_last_run`. Backups carry the first two as `BackupCategory` ProtoNumber 804 and 805. `SmartCategorySyncTest` covers branch scoping and schedules.
- Database version 26 adds `categories.parent_id`; `getCategories()` now uses a raw query joining the parent name. Backups carry the parent by name (`BackupCategory` ProtoNumber 803) and restore re-links parents after inserting categories.
- Database version 25 adds `mangas.smart_merge_mode` (INTEGER NOT NULL DEFAULT 0; 0 global, 1 on, 2 off), backed up as `BackupManga` ProtoNumber 812.
- Database version 24 adds `mangas.scanlator_priority` (TEXT, scanlators joined with ` & `, best first). Backups carry it as `BackupManga` ProtoNumber 811; older backups restore with no priority and a restore over an existing manga keeps its local priority.
- Database version 23 adds `chapters.blacklisted` (INTEGER NOT NULL DEFAULT 0). Backups carry it as `BackupChapter` ProtoNumber 802; older backups restore as not hidden and a restore keeps a local hidden flag. `ChapterBlacklistTest` covers the filter and the protobuf field.
- Database version 22 adds `chapters.bookmark_color` (INTEGER NOT NULL DEFAULT 0, ARGB, 0 = theme default). Backups carry it as `BackupChapter` ProtoNumber 801; older backups restore with no color, and a restore keeps an existing local color when the backup has none. `BackupChapterTest` covers the field.
- Manual "Version bump" workflow backed by `.github/scripts/bump_version.py`: bumps `versionName`/`versionCode` in `buildSrc`, rolls a patch bump past .10 over to the next minor, fails on missing or ambiguous declarations, and can tag. The script was run locally; the workflow itself has not run on GitHub.
- The dev flavor no longer tries to upload Crashlytics mapping files, which broke
  `assembleDevRelease` without `google-services.json`.
- Raised the Gradle and Kotlin daemon heaps to 3 GB in `gradle.properties`. A debug build of the app
  ran out of memory in the Kotlin compiler with the previous 2 GB limit.
