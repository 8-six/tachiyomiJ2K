# Changelog

All notable changes to Tachi are recorded here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## Unreleased

### Added

- Foldables: the two-pane details and the double page reader keep clear of a separating hinge or a
  half-opened fold.
- Settings > Library: the Display options row opens the library's display sheet, as in J2K.
- Library: the filter drawer follows the back gesture to the step it would leave it on.
- Settings, Global search: the source categories manager and the category the global search is
  limited to, as in J2K. Settings search finds both.
- Library settings: "Mark duplicate read chapter as read" has J2K's second choice, after fetching: a
  new chapter whose number you already read arrives read and is not announced or downloaded.
- Storage: "Refresh the download cache" finds the downloads again after files changed outside the
  app, and says how many it found.
- Settings search looks through what each row shows now, such as a folder, a category or a font, and
  through the Tracking and Tracker details rows, with each tracker and whether it is logged in.
- Novel reader: any background and text color as a hex code, from the reader sheet and from
  Settings, with a sample of the page and a warning when the text would be hard to read.
- Reading settings, Novel: import a font, see the imported ones and delete one, as the reader sheet
  does.
- Details: a tablet in landscape shows the header on the left, with the whole description, the read
  button and the suggestions, while the chapters scroll on the right, as J2K does.
- Debug info: a page with the schema of the backup file, which can be copied.
- Library: a button in the open search builds J2K's search terms: include, exclude or optional, with
  menus for series type and bookmark color, comparisons, a score and a calendar for the date added.
- Library: a row of the detailed statistics opens the works it counts in a filtered library, with
  group and display options, as J2K does.
- Downloads: queued chapters can be dragged into a new order inside their source, and sources past
  each other; screen readers get "Move up" and "Move down".
- Local source: an edit of a local title, and a new cover, are also written to its folder, as J2K
  does.
- Browse and global search: sources can be grouped into categories, and each list limited to one, as
  in J2K. Browse's menu and a chip of the global search open the picker, which also edits the
  categories.
- Source: the filter sheet starts with a way to the saved searches when there are any.
- Links: a shared link that an installed extension handles opens in that extension, and a search the
  extension sends back asks only its sources until the "Only ..." chip is cleared. A search intent
  that names a source by id runs in that source.
- Extensions: a running install or update can be cancelled from its row or its details page, and all
  running updates from the group header. The install button says "Add" while the private installer
  is on, as J2K does.
- Migration: one work gets J2K's pre-migration step and picks the best match by itself. The step
  lists the sources with checkboxes and a menu to select all, none, the enabled or the pinned ones,
  and takes an extra search parameter. A work can be left out with "Don't migrate", and the source
  list links to the migration guide.
- Details: copy and paste the cover with a long press, replace it from the full cover, compare each
  detail with the trackers' in the editor, and add a source from the merged sources sheet.
- Details: a picked or pasted cover can be moved and zoomed in a cover-shaped frame, by gesture or
  with buttons, or used as it is. Photos up to 32 MiB are accepted and stored in 4 MiB or less.
- Extensions: the image decoder library J2K ships, which GalleryEpic needs to read its pages.
- Recents: an Upcoming calendar of predicted releases for ongoing manga and novels, worked out from
  the days their last chapters came out, with a list by day.
- Tracking: the sheet reads the linked trackers again when it opens and after a visit to the
  browser, has a refresh button, and "Edit trackers" changes the status, chapters and score of every
  linked tracker in one list.
- Tracker details: "Details by tracker" limits which details each tracker may provide.
- Backup: share a new backup, stop a restore or open the log of skipped items from the notification;
  the result says how long the restore took, and hidden notification content also hides the entry
  being restored.
- Backup: a warning on MIUI devices whose MIUI optimization is off.
- Details: the edit sheet offers MangaBaka volume covers, auto fill, per-field reset and unused
  source tags; the page follows J2K's header, grouped chapter cards, filter button and menus.
- Reader: smart fit page scaling, split double pages as a page layout, Ctrl + mouse wheel zoom,
  swipe past a chapter transition into that chapter, the "always show chapter transition" setting
  and bookmark colours in the chapter list, plus the shift-one-page and view-chapters bottom
  buttons.
- Novel reader: a full screen illustration can be saved or shared.
- Appearance: palette style and Material color specification.
- Appearance: animation speed, display size for this app only and a floating bottom bar.
- Extensions: trusting one asks first; links open the app settings, update every extension or add a
  repository.
- Downloads: a page that fails is retried three times, and a large bulk download shows J2K's
  warning.
- Recents: the next chapter offered follows the entry's own sort, hidden scanlators and bookmark
  filter.
- Reader: the two smart background colours read each page's margins, as J2K does (one colour per
  page, no gradient).
- The chapter list has a draggable scroll bar with a bubble naming the top chapter, volume, season
  or missing range, and gap dividers say how many chapters are missing as in J2K.
- The chapter list marks gaps in the chapter numbers and the count says how many are missing, as J2K
  does with its missing chapter warnings setting.
- The chapter list scrolls clear of the floating read button.
- Chapter rows show the upload date beside the scanlator and a download button at the end, as J2K
  does.
- While the library search has the focus, chips type `author:`, `artist:`, `tag:`, `source:`,
  `type:`, `lang:`, `-` and `||` into it, as J2K's advanced search.
- Recents shows J2K's Grouped, All, History and Updates row above the feed, so the view is one tap
  away in portrait.
- The expanded filter drawer lists the trackers you are logged in to and filters the library by one
  of them, as J2K does.
- The entry header buttons shrink their label so a Portuguese word no longer breaks across two
  lines.
- With one category shown, a search keeps the picked category by name, and the search-all option
  reacts at once to a change made elsewhere.
- The expanded filter drawer has the J2K series type filter (manga, manhwa, manhua, comic, webtoon).
- The narrow side rail sizes its labels in dp, so a large font scale shrinks them to fit instead of
  clipping them.
- Search all categories: with one category shown, a search can look in every category, as in J2K.
  Pulling down to update is off while a search is typed.
- A closed drawer drops its display options, the drawer resize follows reduced motion, and the
  handle has a button role and a label.
- An unset filter chip is outlined and empty, so only a picked one reads as selected; the display
  options no longer re-measure the grid while they grow.
- The open display options no longer close the drawer when they scroll, and a hidden drawer takes no
  keyboard focus.
- The side navigation stays narrow below 1200 dp of width, so a phone in landscape keeps its room
  for the content.
- Opening an entry from the library grows its cover into the cover of the detail page, as a Material
  container transform. It is skipped when reduced motion is on.
- The sort and group sheets keep their last rows above the navigation bar, the filter button steps
  the drawer from the chips to the options, and the large title folds while entries are selected.
- The display options open inside the filter drawer as its next stage, the drawer stays composed so
  its first open does not stall, and every switch row keeps one background whether it is on or off.
- The library grid, list rows and section headers follow the density setting. The drawer, the layout
  swap and the selection count stop moving when reduced motion is on, and screen readers get the
  start reading, refresh and edit category actions by name.
- The library search offers a row that searches all sources while a query is typed, and an empty
  search lists the categories to jump to.
- The library filter drawer keeps the list and the category selector clear of it, steps back to its
  chips on Back, opens the display options from the filter button when expanded, and hides after a
  long scroll, as in J2K.
- The density setting defaults to Comfortable, its roomiest step is named Material, and the Library
  sort, group and display sheets pack their rows by it.
- Library category headers swipe right to refresh and left to edit categories. The selection count
  rolls, icon buttons show a tooltip on long press, the snackbar rides above the filter drawer, and
  the selector lists item counts. The big title folds in any short window.
- The library search card centers its content and swaps its icon and hint with a short fade. A cover
  shows a start reading button that opens the entry for now, with a switch to hide it, and "Always
  show current category" is a switch that is off by default. The selection, the pull to refresh and
  the drawer scrim move with the Material motion specs.
- The library can keep one layout per category, shows one category at a time when "Show all
  categories" is off, and places the category selector by `hopper_gravity`. The selector's arrows
  follow what the list can still scroll, with a long press to the start or the end. The search folds
  the big title while it is active, and the overflow menu has groups, a summary for incognito and an
  icon on the backup import.
- The library hides the category refresh button by default, with a switch in the display options.
  The filter drawer moves with J2K's sheet timings.
- The library's section refresh button turns while its update runs, the sort arrow turns between
  directions and the selection circle scales. The cover badge draws J2K's flag pictures with the
  slanted divider, the section header has no fill, and the search card, selection bar, filter drawer
  and sheets share a 640 dp width.
- The display options are one sheet with Display, Badges and Categories in turn. The layout is
  picked from small previews of the list and the grids, and the section headers are rounded cards.
- The cover badge shows the flag of the language, and the cover's top-left corner no longer cuts it.
  Switching between list and grid fades through, and the drawer and items move with Material motion.
- Library display options use Material 3 Expressive: connected buttons for layout, badge mode and
  tabs, and grouped list items for the switches. Categories adds Hide category selector (Never,
  While scrolling, Always) and the long press action of the selector: search, fold all, display
  options, group by or a random series.
- The library has the J2K filter drawer above the navigation bar: it peeks as one row of filter
  chips and expands to group by, fold all and display options. Tapping the current page's navigation
  icon steps it, and the toolbar filter button opens it.
- Statistics has detailed views by series type, status, score, length, language, source, tracker,
  category, tag, start year and reading time, with a chart, row search, ranks and percentages, J2K
  filter chips with clear all, and weeks that follow the locale with day and week steps and a date
  range picker. A read-duration row opens the series. The overview counts downloaded chapters of
  library series.
- The novel reader's paged mode shows illustrations, with tap to zoom, and table grids, paginated
  with the text. A table taller than a page continues on the next page, and a table at the start of
  a chapter opens.
- About has an Open source licenses row that opens the list of libraries with their licenses.
- Statistics details look like J2K: search in the top bar, one row of filter chips, a sort control,
  a donut chart and cards with count, read chapters and read duration.
- Settings > Reader has the J2K rows for the bottom buttons, the vertical seekbar, HDR, a `.cube`
  LUT file and saving pages in separate folders.
- Details' selection bar can export the selected chapters as an EPUB.
- A series shortcut opens the next unread chapter, or Details when everything is read, and shows the
  cover.
- Migration marks sources whose extension is gone as ORPHANED and lists obsolete sources first.
- Settings > Advanced can export the database through the system file picker, and can share crash
  logs with personal data removed, debug info and worker info.
- Settings > Downloads has sliders for simultaneous downloads (1 to 10) and per source (1 to 15) and
  shows storage use. Extension updates can install on their own.
- Settings search finds the DoH, user agent, battery optimization and Don't kill my app rows and
  highlights the row.
- The webtoon reader can zoom, zoom out wide pages and pinch, and double pages show right-to-left
  labels.
- The manga reader has color presets, contrast, sharpen and `.cube` LUTs (sharpen and LUT on Android
  13 and up).
- A long press on a page can save it, share it or set it as the cover.
- The novel reader's paged mode can select text and save highlights and notes. A tap on a highlight
  edits it.
- The novel contents shows the heading of chapters named only by a number, a file name or a path.
- Links to another chapter of the book open that chapter at the linked spot, even when it is not
  loaded. Tapping an illustration opens a zoomable viewer. Tables are drawn as grids.
- Novel reader paragraph spacing, per-series rotation, fullscreen, imported .ttf and .otf fonts and
  saved custom themes.
- Details shows tracker recommendations and a Related row (sequels, prequels and so on) from AniList
  and MangaBaka, a suggestions screen and an "In library" badge. The sort sheet can hide the row.
- Tracker details can reorder the trackers used and the title style, and has a MangaBaka section.
  "Sync details when adding a tracker" and "Keep details in sync" now work.
- The app checks for its own updates in the background, downloads them with a progress notification
  and installs them. About has "Check for updates" and shows the build's commit, so two builds of
  one version can be told apart.
- Readers queue the next chapters for download while you read downloaded chapters (J2K's download
  ahead).
- Settings > Browse has J2K's "Clear search history".
- A global search error and a failed refresh in Details offer "Open in WebView", and the refresh
  runs again when you come back.
- Settings > Advanced has the Network group (DoH provider, user agent) and the Background activity
  group (battery optimization, Don't kill my app).
- Settings > Advanced shows the chapter cache size and can clear it, and can refresh the library's
  covers or details from their sources. Settings search finds these rows.
- The library's large header shows J2K's small "Library" title on the toolbar row while the big
  title scrolls away.
- The migration source list shows source icons, and a source's work list shows covers, as in J2K.
- Turning "Require unlock" on or off, or changing "Lock when idle", asks for your fingerprint or
  device PIN first.
- The extension details screen has an Incognito switch: reading from that extension's sources saves
  no progress. Novel plugins have it too.
- Settings > Advanced has J2K's "Clear history of non-library entries": pick sources by their count
  of non-library entries, optionally keep entries with read chapters, and clear them in one step.
  Library works, their chapters, merged entries, downloads and backups are never touched.
- Before a restore, the dialog lists sources that are not installed and trackers you are not logged
  in to. A file that is not a backup, or has no entries, is refused.
- The restore notification counts works (X of N) and shows the current title.
- Details can export a novel's downloaded chapters as an EPUB to a folder you pick, with progress
  and the result shown on screen.
- Downloaded novel chapters keep their HTML and images, the reader keeps the last two EPUB books
  open instead of reopening the file for each chapter, and novel plugins installed before the reader
  scripts existed get them at app start.
- Remove after read works in the manga and novel readers, following the position and category
  settings.
- A load error in a Browse web source offers Open in WebView next to Retry, as J2K does, says when a
  Cloudflare check or a log-in is the cause, and loads the list again when you come back.
- J2K's recent updates home screen widget, built with Glance, shows a locked state while the app
  lock is on and refreshes after a library update.
- Cloudflare and log-in errors in the manga and novel readers offer Open in WebView, and the chapter
  loads again once when you come back. Novel plugin log-ins kept in the site's web storage are saved
  when the WebView closes.
- Settings > Advanced > Clear WebView data, after a confirmation.
- Local works have Read as book or Read as comic in the Details menu. The choice is locked, so the
  startup repair leaves it alone.
- Browse and global search mark results whose title is already in your library from another source,
  when Show duplicates is on.
- Launcher shortcuts for recently read works and recently used sources, following the Shortcuts
  settings. J2K's shortcut and search intents (Library, Recents, Updates, History, Browse,
  Extensions, Downloads, a work, a source, global search from the system or shared text) open the
  right screen, on a cold start too.
- Recents and Browse have J2K's ⋮ menu (Incognito mode, Settings, Statistics, About, Help). About
  shows the build time on release and nightly builds, and Extension stores shows how many stores are
  set up.
- Browse has a Migration entry, as in J2K. It lists the sources that hold library works with their
  counts, sorted alphabetically, by most entries or with missing sources first. A source opens its
  works to migrate one, and All migrates every work of that source.
- Settings > Library > Find duplicates lists works added more than once, grouped by title, and lets
  you open or migrate each group.
- Settings > Browse can open the extension stores and revoke trusted unknown extensions after a
  confirmation.
- Settings > General has J2K's auto-update rows (update the app, nightly builds, beta releases with
  J2K's warning). They only store the choice until the in-app updater arrives.
- App lock, as in J2K. Require unlock asks for a fingerprint, face or the device PIN, pattern or
  password, and Lock when idle sets how long the app may stay in the background. Unlocking returns
  to the same screen.
- Secure screen (Always, Incognito mode or Never) hides the app in recents and blocks screenshots,
  and follows the setting and incognito at once.
- Settings > Backup and restore, as in J2K. You can create a backup and choose what goes in it,
  including sensitive settings behind a warning, restore one and see what came back and what was
  skipped, and schedule automatic backups with a frequency, a folder and how many to keep.
- Settings lists Security and privacy (hide notification content) and About, and every section sits
  in J2K's order and groups.
- The Library ⋮ menu has J2K's entries: Incognito mode, Settings, Statistics, About and Help.
  Statistics and About are now reachable in the app.
- Turning off the large toolbar gives the Library J2K's search-only bar, which hides on scroll down
  and comes back on scroll up. Short landscape windows use it automatically.
- The WebView screen has J2K's bar with the page title and link, back and forward, a progress bar,
  Retry on errors, and a menu to refresh, open in the browser, copy the link or clear the site's
  data after a confirmation. The details button opens the work's page there with the source's user
  agent and headers.
- Extensions, J2K style: Extensions in the Browse menu lists pending updates with Update all, the
  installed extensions with J2K's sort menu, then the available ones by language. Each row installs,
  updates, trusts or retries in place and shows its download and install step. LNReader plugins sit
  in the same list behind a type chip, and the repositories are read again when the list opens.
  Tapping an installed extension opens J2K's details: version, language, 18+ and package, Update or
  Trust, Uninstall (Remove for a private copy or a plugin) after a confirmation, App info, the
  obsolete or untrusted warning, and a switch per source with its settings.
- Extension stores: a screen opened from the extension list adds, edits, deletes with Undo and turns
  on or off extension stores, with LNReader plugin repositories in a second tab. A URL is checked
  before it is saved, each store shows its name and how its last read went, and the list is read
  again after each change, even if you leave the screen first.
- Migration, J2K style: migrate several works at once from the library selection. The batch searches
  each work, lets you skip one, search by hand or migrate one row now, then applies the rest after a
  confirmation and shows one report. You choose what carries over (chapters, history, categories,
  tracking, custom info, downloads), and a single migration now asks before it applies.
- Manga reader: double pages (single, double, or automatic in landscape) that keep the cover and
  wide pages alone, with an invert option; wide pages split into two halves; crop borders, scale
  type and zoom start position; pinch and double-tap zoom in the paged modes.
- Novel reader: long-press to select text, then copy it, highlight it in four colours or add a note;
  a list of highlights and notes per work that jumps to each passage and exports to Markdown; search
  in the chapter ignoring case and accents; and a contents sheet that opens any chapter.
- Suggestions on the details screen: a row between the chapter count and the chapters shows up to 30
  works found by searching the work's own source, loaded only when the row is reached, with Retry
  when the search fails. The manga suggestions setting turns it off.
- Manga reader colour: brightness from -75 to 100 (a dim layer below zero), a colour filter with six
  blend modes and its own colour sliders, grayscale and invert, all in the reader sheet, and an HDR
  pages toggle on Android 14 and newer.
- Tracker details: Settings > Tracking opens J2K's tracker details screen (syncing, cover, tags and
  titles), stored under J2K's keys.
- Manga reader auto-scroll: long strips scroll on their own and paged modes turn pages on a timer.
  It starts from the top bar and stops on a touch, a key, leaving the reader, the end of the last
  chapter or an optional time limit, using J2K's settings.
- Optional flash on page change in the manga reader, which reduces ghosting on e-ink screens, with
  its duration, how often it flashes and its colour.
- Settings > Library: J2K's options for categories (default category, subcategories, a link to Edit
  categories) and global updates (frequency, device restrictions, titles to skip, categories to
  include or exclude, cover refresh), all searchable and resettable.
- Novel chapters now show their formatting, images, links, footnotes and ruby instead of plain
  paragraphs. Progress and highlights saved before stay in place, and a chapter whose HTML can't be
  read falls back to plain text.
- Long-strip settings in the manga reader sheet: crop borders, split wide pages into two stacked
  halves, invert them, side padding and page gap, using J2K's saved settings. The page slider moves
  one spread at a time in double-page mode and shows both pages, such as "3-4".
- Settings > Reader: the defaults new manga start with, in J2K's groups (reading mode, orientation,
  background, fullscreen, cutout, transitions, e-ink flash, auto-scroll, skipping chapters, tap
  zones, scale and zoom, double pages, long strip, volume keys, preload), searchable and resettable.
- Merged sources: a merged work shows its members' chapters in priority order, without duplicate
  chapter numbers, and keeps each scanlator. Library updates fetch only the members that take
  updates and write them with the merge in one step. Removing a merged work or a member leaves no
  stray chapters, history or hidden works.
- Settings > Reader has Manga and Novel tabs. The Novel tab sets the novel reader's defaults
  (reading mode, page animation, keep screen on, theme, font, size, spacing, alignment, margins,
  volume keys and more) on the keys the reader sheet already writes, and search names the tab.
- Merge a work with the same series from another source with "Merge with…" in the details menu,
  which opens a search to pick it. A merged work has a "Merged sources" sheet to reorder sources,
  pick the one that gives the details, turn chapter updates on or off per source, remove a source or
  unmerge.
- The novel reader can scroll on its own from a play button, at the speed set in Settings; the paged
  mode turns pages instead, and a touch, a key or leaving the reader stops it.
- Settings > Downloads (location, Wi-Fi only, CBZ, split tall images, remove after read, download
  new chapters by category, download ahead, delete removed chapters), and Settings > Browse gains
  hide entries in library, the duplicate badge, extension update checks, sources to search, recent
  searches and the NSFW switch. Some of these are saved before the app acts on them (block S5b).
- More, About and Statistics screens: incognito mode and links to the download queue, categories,
  statistics, settings, About and help; About with version, release notes and this fork's GitHub;
  Statistics with library totals, last week's reading and charts by status, type, source and
  tracker. They are reachable from the app once the menu entry lands (block U1).
- The reader error screen has a Retry button in the manga and novel readers, and errors now say
  whether the site limited requests, took too long, could not be reached or the source failed.
- Novel plugins that ship a reader script now have it applied to chapters; if it fails, the original
  chapter is shown.
- Merging keeps what you read, your last page and your bookmarks from every merged source, and
  unmerging gives them back. A merged entry keeps the title and details you edited.
- Trackers update by themselves: when a chapter ends in either reader, or chapters are marked read
  from the details screen or the library, linked trackers get the new chapter count when it is
  higher. Updates made offline wait in a queue and are retried later, and a failing tracker never
  stops reading. Library updates can also sync read progress from the trackers, as in J2K.
- Settings, J2K style: the main page lists the sections with optional icons and a search over the
  title and summary of every setting. A changed setting shows a mark and a button that restores its
  default. General adds the start screen, back to start, date format, shortcuts and language, and
  Appearance adds J2K's light and dark theme pickers, pure black, contrast, style and details page
  options.
- Shizuku install mode for extensions: Settings > Browse picks Default, Shizuku or Private as in
  J2K, and the extension list opens it. When Shizuku is missing, not running or its permission is
  denied, the install goes through the system installer and a message says why.
- Bulk chapter selection on the details screen: a long press starts it, a second long press selects
  the range, and the top bar selects all or inverts. The floating toolbar marks read or unread,
  marks previous as read, bookmarks, downloads or deletes downloads (after a confirmation) for the
  picked chapters, using the same actions as a single chapter.
- Novel reader: continuous, one-chapter and paged modes chosen per series, with an optional
  page-turn animation; previous and next chapter buttons and a progress slider; a settings sheet for
  theme, custom colours, font, size, line height, letter spacing, indent, margins and alignment.
- Tracking, J2K style: the details header shows Tracking or Tracked with how many trackers link the
  work, and its sheet has one card per tracker for status, chapters, score and reading dates, with
  search and link, private tracking, open in browser, copy link and remove. Settings > Tracking
  lists the trackers with log in (browser or user name and password) and log out, the progress
  options and AniList's score type.
- Global search looks for a title in every enabled source, J2K style, with one row of covers per
  source, Pinned only and Has results filters, the manga or novel type, a retry for a failed source
  and a search history. A tap on a genre in the details header searches the work's source, and a
  long press searches every source.
- The manga reader has J2K's reading modes (left to right, right to left, vertical, webtoon and
  continuous vertical, per work or by default), its top and bottom bars with the page slider and
  buttons, tap zones per mode, volume and keyboard keys, rotation, keep screen on and full screen,
  and J2K's page between chapters that warns about missing chapters.
- The library selection menu can edit several works at once (status, series type and shared tags,
  with Undo) and share the links of the picked works, as J2K's selection menu does.
- Entry details show J2K's header above the chapters: the cover (tap for full screen), title, author
  and artist, status, source, genres, and a description that folds and unfolds with links and
  optional images. Its In library, Browser and Share buttons replace the top bar ones, and the
  header takes the cover's colors when "Theme manga details" is on.
- Opening a source from Browse shows its Popular, Latest and search results with infinite paging and
  retry, in grid or list; a filter sheet with reset and saved searches, and search history, work for
  extensions and LNReader plugins. A long press adds a work to the library or removes it.
- Entry details have J2K's chapter controls: sort by source, chapter number or upload date, unread,
  downloaded and bookmarked filters, hidden titles, a scanlator picker with priority and merge, and
  a chapter menu to mark it or the previous ones read or unread, bookmark it with a color, and
  download, start, cancel, retry or delete it. The entry can be shared or opened in the browser.
- A download queue screen, opened from the Recents top bar, lists downloading, queued, failed and
  recently completed chapters by work, with pause, reorder, move to top or bottom, cancel, retry and
  cancel all; a storage screen shows the space each work's downloads use and deletes them.
- Browse has a local folders screen that adds folders through the system picker, keeps each one's
  permission and shows lost ones; the local source reads EPUB, CBZ, ZIP and image folders from them.
- Each source and LNReader plugin has a settings screen, opened from its row menu in Browse.
- Pull down on the library to update the shown category, or the whole library while every category
  shows; each section header also has an update button, and the snackbar can cancel the run.
- Chapter rows in Recents, History and Updates have J2K's download button (download, cancel, start
  now, delete, retry, with progress), shown by the "Show download button" option.
- Updates can start a library update by pulling down or with its Refresh button.
- The Browse tab lists extension, LNReader plugin and local sources by language, with Pinned and
  Last used sections, search, All / Manga / Novel chips, pin, swipe to hide with undo and Latest; a
  sources filter screen enables languages and sources in the J2K keys.
- The library can update itself: a scheduled or manual run, on WorkManager with the interval, Wi-Fi,
  charging and battery rules and the category include and exclude lists, fetches each work's
  chapters from its source (up to five sources at once, one work at a time per source) and its
  details when new chapters arrive, then posts a notification of new chapters that opens Updates,
  and one for errors. Local folders are rescanned too.
- New chapters download on their own when "Download new chapters" is on and the work's categories
  allow it, and downloads of chapters a source removed go when the preference asks for it.
- J2K's confirmation before a selection read mark: Mark as read or unread in the selection menu
  first shows the picked covers stacked over "Mark all chapters as read?", and only Confirm marks
  them, still with Undo afterwards.
- J2K's Migrate in the library selection bar. With one work from an online source picked, it ends
  the selection and opens migration for that work.
- J2K Edit entry, opened from the pencil on a work's screen. It edits the title, author, artist,
  description, status and genres, each field hinting the source's value, and changes or resets the
  cover from the photo picker. The new cover waits for Save, and a file over 4 MiB or one that is
  not a picture is refused with a message instead of being saved.
- J2K Edit categories, opened from Add/Edit categories in the library display sheet's Categories
  tab. It lists the open tab's categories under a Create new category row; a row's handle drags it
  to a new place, its buttons rename or delete it, and Delete asks first and offers Undo. A name
  already used in the tab, in any case, or a blank name can't be saved (D-110).
- J2K Manage category boxes in the category dialog: Download new chapters and Include in global
  update each move from not set to included to excluded, and save into J2K's include and exclude
  lists. Including a category turns Download new chapters on; removing the last included category
  turns it off, and stops automatic library updates, instead of widening either to every category
  (D-111).
- J2K library selection: a long press picks an entry and, in a category, still drags it (a real move
  ends the selection). While entries are picked a tap picks or drops one, a long press picks the
  range from the last pick, and each section header shows a circle that picks the whole section.
  Picked covers sit in a secondary container frame with a check. The selection bar takes the search
  card's place with the count, select all, invert and close; back closes it too. Its menu marks the
  picked works read or unread, and "Move to categories" checks each category of their kinds (partly
  checked when only some are in it) and changes only the rows you touch. Both end the selection with
  a snackbar whose Undo puts the chapters or categories back. "Remove" always deletes the downloads
  and, unless you uncheck it, takes the works out of the library: Undo brings them back in their
  categories and the downloads go only once the snackbar is gone. "Download unread" queues every
  unread chapter of the picked works, oldest first, and says how many.
- J2K Recents display options: the button in the search bar of Recents, History and Updates opens
  the General, History and Updates tabs on the screen's own tab. They hold the reset history button,
  read chapters in Grouped and All, title first, history grouping (by series, week, day or never),
  collapsed groups, clearing the history after a confirmation, the updated time and the sort by
  fetched time. The download button option comes with downloads in Recents.
- J2K Recents tab: the grouped view shows "New chapters", "Continue reading" and "Newly added"
  sections (4, up to 9 and 4 rows, as in J2K), and the All view lists the same rows newest first
  with more loaded at the end. Reading rows offer the next unread chapter and the X button with the
  reset dialog; new chapter rows show when the chapter was fetched and uploaded; additions show when
  the series was added. Search shows every match, and manga and novel chips filter by kind. Both
  Recents tabs show it in place of the placeholder.
- J2K Updates tab: new chapters grouped by the day they were fetched under a "Fetched today · 2
  series" header, one row per series with the first unread chapter and the rest listed under it
  (expanded by default), small covers unless "Show updated time" is on, search, manga and novel
  chips, and swipe to mark a chapter read or unread with Undo. Chapters fetched before a work was
  added stay out, as in J2K. It replaces the Updates placeholder.
- J2K History tab in its own `:feature:recents` module: the reading log grouped by series and week
  by default (day, series only or every entry also work), J2K rows with the next unread chapter,
  greyed read chapters, pages left and a fold with the earlier chapters, search, manga and novel
  chips, the "Reset chapter?" dialog with the whole-series box, and swipe to remove with Undo
  (D-108). It replaces the History placeholder; a chapter opens the reader and a cover the entry.
- J2K drag to reorder in the library: with the library grouped by category and nothing filtered, a
  long press lifts an entry, the others make room, and letting go saves the category's manual order
  and switches it to drag and drop. Letting go on an entry of another category moves the entry
  there, with a "Moved to" snackbar whose Undo puts it back (D-107).
- J2K library search hint: with search suggestions on, the hint reads `Search "…"` with a source,
  title or tag from the library, changes at most every two hours, and a long press on the search
  icon searches it. The open search card lists this session's recent searches (D-106).
- J2K sort label on section headers: the sort's name and direction arrow open `Sort by`, which stays
  open, flips the direction of the current sort and saves the choice on the category; the default
  category and dynamic groups change the library sort (D-105).
- J2K `Display options` sheet from the filter sheet, with `Display`, `Badges` and `Categories` tabs:
  layout, grid size with its per-row count, uniform, staggered and outlined covers, compact grid
  authors, unread, language, source and download badges, item counts, and the dynamic and empty
  category switches (D-244).
- J2K `Group library by…` sheet from the filter sheet: categories, tag, sources, status, author,
  tracking status, language and ungrouped, with J2K's icons and the picked grouping as a filled pill
  (D-103).
- J2K library filters behind the filter button beside the search card: not started or in progress,
  unread or read, downloaded, completed, bookmarked and tracked, as Material 3 Expressive connected
  toggle buttons, with clear filters and expand or collapse all categories (D-102). The button turns
  the primary color while a filter is on.
- J2K library top bar: a big title that scrolls away and a floating search card that stays, with the
  section on screen as its subtitle. Typing searches the library, and the keyboard action saves the
  search in the history.
- J2K category hopper on a Material 3 Expressive floating toolbar: previous section, a menu of all
  sections and next section. It hides while scrolling down and returns on the way up.
- Library section headers in the J2K style: a collapse arrow, the category or group name and the
  item count. A tap folds the section, and screen readers hear it as a heading with its state.
- Library grid and list items in the J2K style: compact, comfortable and cover-only grids with the
  unread and download badge on the cover, and a list row with a small cover. Each item reads its
  title, author and unread count to screen readers.
- `:core:track` brings the J2K tracker contract and the AniList, MyAnimeList and Kitsu clients as a
  pure JVM module. Calls are cancellable, responses are size-capped, failures are typed, OAuth
  logins check the redirect and its `state`, and tokens never reach a log or an exception message.
  Client secrets come from the build instead of the source.
- `:core:track` adds the Shikimori, Bangumi, MangaUpdates, Hikka, MangaBaka and ComicK clients.
- `:core:track` adds the Komga, Kavita and Suwayomi trackers, which follow a work from its own
  source without searching.
- `:core:track` adds the shared tracker metadata model with title, description, tag and cover
  choice, and the AniList, MyAnimeList, MangaUpdates and ComicK recommendation readers.
- Each tracker in `:core:track` reads its own work metadata, and AniList, MyAnimeList, MangaUpdates,
  MangaBaka and ComicK read recommendations.
- Browse logic for the source list: pinned and last used sources, language sections, content type,
  NSFW, name search, repository grouping, the sources filter and local folders.
- `:core:novel` brings the J2K novel document model, HTML and CSS parser, EPUB reader, writer and
  exporter, highlights with Markdown export, search, selection, bionic and vertical text as a pure
  JVM module. Loading runs on injected dispatchers, source failures are typed, and extracted EPUB
  images and fonts are written through a temporary file so an interrupted read never leaves a
  truncated resource.
- Library state, events and ViewModel now drive category tabs, sections, filters, search, sorting,
  grouping, collapse, badges, cover metadata and backup import from the existing J2K preferences.
  Filters and search run before tab counts and sections, empty categories follow
  `show_empty_categories_filtering`, and the selected category falls back to All when it disappears.
  Sorts round-trip through J2K codes plus Tachi codes 8 to 11 and `remove_articles`; search
  suggestions persist through `library_search_suggestion`, while custom filters and library search
  history stay session-only. Cover ratios and colors round-trip through `cover_ratio` and
  `cover_colors`, and `isLastUsedCategoryAtTop` is exposed in state. Display metadata loads in one
  batch query and `LibraryRepository` exposes `getCustomCover(workId)`. Load failures use typed
  errors, flow failures are logged, and retried or errored collectors restart and reload while a
  healthy resume refreshes entries without resubscribing.
- First-open dialog offering to import the TachiyomiJ2K library, also in Settings → Advanced. It
  stays silent when there is nothing to import, remembers "Not now" and never changes the old
  database; imports survive screen recreation, refresh the Library and report when a manual open
  finds no old library.
- Library domain, data and database layers add library filters, sorts, search, smart merge, series
  type classification, category sorting and library entry mapping. Reactive library entries stream
  updates with a constant number of queries, stored preferences escape filter values, and the app
  wires source and download metadata into the library repository.
- Persistent download engine in `:core:download`: `DownloadManager` exposes a read-only
  `StateFlow<DownloadQueueState>`, persists the queue atomically and restores it after process
  death, schedules chapters per source and pages concurrently with cooperative cancellation, and
  deletes only indexed files on removal and cleanup. Includes progress, retry and reorder actions
  plus pure policies for new-chapter, read-ahead, removal and tall-image decisions.
- Full J2K backup and restore in `:core:backup`, `:core:data`, `:core:database`, `:core:preferences`
  and `:app`: protobuf wire models carry every J2K field number plus Tachi-only custom cover and
  genre override fields (1000/1001), with `BackupConst` flags, backup filename and regex, generated
  schema and debug info. Export and restore honor category, chapter, history, tracking, custom info,
  read-not-in-library, app, extension-repo, source and private-preference flags; preferences use
  typed batches and the J2K conversions (`library_sorting_mode`, the five Mihon Long-to-Int keys and
  `extension_installer`), omit `__PRIVATE_` keys unless requested, keep extension repository keys
  separate and validate `source_<digits>` stores. Restore validates gzip or raw protobuf input
  against a 32 MiB cap, remaps legacy field-0 `brokenSources`/`brokenHistory` messages so non-empty
  backups decode, applies preferences before one database transaction, and rolls back both the
  database and every accepted preference key (including removing keys that were absent before) when
  either side fails; runtime and Android/desktop SQLite failures return `Result.failure` while
  cancellation is rethrown. It reports skipped items, preserves local metadata, progress and
  content-type locks, restores category parents, highlights, merged members, custom info and covers,
  and repeats idempotently. `BackupPreferenceStore` and `PreferenceStore` gain `removeAll` for
  key-absence rollback. Tests: `BackupFormatTest` (9), `LibraryBackupPreferencesTest` (8),
  `LibraryBackupFlagsTest` (5), `LibraryBackupInputTest` (3), `LibraryBackupCustomInfoTest` (5),
  `LibraryBackupValidationTest` (2), `LibraryBackupAtomicityTest` (4), `LibraryBackupRoundTripTest`
  (2), `LibraryBackupTest` (3), `AndroidBackupPreferenceStoreTest` (2),
  `AndroidBackupSourcePreferenceProviderTest` (1), plus existing `:core:data` restore tests; JVM
  only, no device run or real J2K file verified (`RealLegacyBackupTest` skipped without
  `TACHI_J2K_BACKUP`).
- Typed preferences module (`:core:preferences`): `Preferences` exposes typed `Preference<T>`
  accessors for Boolean, Int, Long, Float, String and StringSet with synchronous reads, writes
  through one `SharedPreferences.Editor.apply()`, and `changes()` flows that emit the current value,
  only distinct updates and unregister their listener on cancellation. `TypeSafeSharedPreferences`
  removes a wrong-typed stored value and logs the reset; `MappedPreference` and `getEnum` persist
  enum names as strings and fall back to the default on invalid values. `PreferenceKeys` and the
  category accessors copy all 145 J2K keys and 282 `PreferencesHelper.kt` getters from
  `feat/novel-support` (including inline keys, `novel_reading_mode_<seriesKey>`, `app_language`,
  `use_shizuku` and private `__PRIVATE_webhook_url`) with J2K defaults: dynamic
  `light_theme`/`dark_theme` names `MONET`/`DEFAULT` selected by the same Material 1.14.0
  `DynamicColors.isDynamicColorAvailable()` criteria (API < 31 false, API >= 33 true, API 31-32
  OEM/brand allowlist with Samsung gated on One UI 4.1), backup and download directory URIs under
  the fixed J2K app folder `TachiyomiJ2K`, default user agent, language set, `filter_order`,
  `default_orientation_type` 8, `reader_bottom_buttons`, `novel_custom_background` and
  `check_for_betas=false` (Tachi has no beta build type; D-71). `lightTheme` and `darkTheme` are
  String preferences because `Themes` is not in this module; repository metadata and search
  history/saved searches are raw JSON strings with `"{}"`/`"[]"` defaults; String enums persist
  names and Int enums keep J2K values (D-71). `PreferenceSnapshot.capture`/`restoreTo` and
  `Preferences.snapshot`/`restore` round-trip supported values, skip private keys unless asked,
  validate existing storage types, restore accepted keys in one editor write and report private or
  mismatched keys. `Context.sourcePreferenceStore(preferenceKey)` isolates per-source files, and
  `PreferenceDefaults` keeps J2K's fixed directory names with injectable user agent and dynamic
  color availability. Tests: `PreferenceParityTest` (static 283-key table across 145 constants and
  inline keys), `DynamicColorSupportTest`, `PreferenceFlowTest`, `PreferenceSnapshotTest`,
  `AndroidPreferenceStoreTest`, `SourcePreferencesTest`, `PreferencesDefaultsTest` (42 tests); the
  full gate passed on 2026-12-16 (log `/tmp/opencode/gate-preferences-review-fixes.log`). No device
  run; backup integration is A4.
- Theme, typography, icons and shared components (`:core:designsystem`, `:core:ui`):
  `:core:designsystem` ports the eleven J2K `Themes` with persisted enum names, complete light/dark
  M3 palettes (including the 12 `*Fixed` roles derived per theme) passing WCAG AA in every theme,
  AMOLED pure-black surfaces with tonal elevation disabled, and contrast, corner, font, density and
  reduce-motion options. `TachiTheme` keeps `dynamicColor = false` previews on the existing colors,
  applies dynamic color only for `Themes.MONET` on Android 12+, exposes `TachiAppearance`,
  `LocalTachiSpacing` and `LocalReduceMotion`, follows the system animator scale (0 disables
  animations), disables tonal elevation like J2K, and ships `TachiMotion`, `TachiTokens`, Nunito
  rounded/serif font options with the Nunito OFL license asset and the copied J2K reader/novel
  icons. `:core:ui` adds `CoverPalette` and `CoverImage` (Coil 3 with themed placeholder/error,
  crop, crossfade and image semantics), `EmptyState`, `ErrorState` with retry, `LoadingState`,
  `LibraryBadge` with semantic descriptions for unread, download, language and novel badges,
  `TachiModalBottomSheet`, `TachiAlertDialog`, `TachiSearchField`, tabs, chips and segmented buttons
  with 48 dp targets. Strings are added in English and pt-BR. Tests: `:core:designsystem`
  `ThemesTest`, `ThemeContrastTest` (all themes in light, dark, dark AMOLED and every AMOLED ×
  contrast-level combination, including fixed-role contrast and baseline checks), `TachiMotionTest`,
  `TachiThemeTest` (including AMOLED tonal-elevation pixel check), `ThemesResourceTest` (28);
  `:core:ui` `CoverPaletteTest`, `CoverImageTest` (Robolectric, no network), `LibraryBadgeTest`,
  `StatesTest`, `SearchFieldTest`, `TabsAndChipsTest`, `ButtonsAndTargetsTest`, `DialogSheetTest`
  and `ComponentShowcaseTest` with seven Roborazzi baselines (light, dark, AMOLED, contrast, font
  scale 1.3 and 2.0, states) (37). Targeted `:core:designsystem:unitTest` and `:core:ui:unitTest`
  passed on 2026-12-16; full gate `ktlintFormat quality unitTest --build-cache --max-workers=2`
  passed (BUILD SUCCESSFUL in 22s, log `/tmp/opencode/gate-a3-review.log`; 1173 tests, 0 failures, 7
  skipped); `checkComposeStability -Ptachi.composeReports=true` passed. On a Moto G53 on 2026-12-16,
  the debug build opened the Start screen in light and dark mode and at font scale 1.3 and 2.0 with
  all text visible and no crash; after the review fixes, light and dark mode were checked again on
  the rebuilt APK with the same result.
- Next-chapter preload (`:feature:reader:shared`, `:feature:reader:manga`, `:feature:reader:novel`,
  `:app`): `NextChapterPreloader` applies the `PreloadPolicy` in the manga and novel readers at 80%
  progress or on the visible transition, allows one request at a time, cancels on chapter change and
  when the ViewModel scope ends, retries failed targets only after leaving and re-entering the
  transition or advancing 5%, and clears the cached source facts after `NO_AVAILABLE_SOURCE` or a
  failed prefetch so a later trigger can recover when the network or download state changes.
  `ReaderContentLoader` adds `isChapterDownloaded`, `isNetworkAvailable`, `prefetchMangaChapter` and
  `prefetchNovelChapter`; `AppReaderContentLoader` caches page names and novel text keyed by source
  id, chapter path and `ContentOrigin`. A DOWNLOADED prefetch reads only the downloaded artifact and
  never falls back to the network; a NETWORK prefetch reads only the local source for source id 0 or
  the remote source. Remote manga prefetch warms the page names and first page bytes, and the reader
  cache bounds novel text at 32 MiB in addition to page bytes. `AndroidReaderNetworkStatus` reports
  `NET_CAPABILITY_INTERNET` through `ACCESS_NETWORK_STATE`. The novel reader emits
  `ContentFitsViewport` once per chapter text when the text fits the viewport, so short chapters
  preload the next chapter without marking the current chapter read. Tests:
  `AppReaderContentLoaderTest` (19), `ReaderCacheTest` (4), `AndroidReaderNetworkStatusTest` (3),
  `MangaReaderViewModelTest` (18), `NovelReaderViewModelTest` (18), `NovelReaderContentTest` (11);
  the full gate passed on 2026-12-16 (BUILD SUCCESSFUL in 1m 34s, log
  `/tmp/opencode/gate-preload-final4.log`; 1100 tests, 0 failures, 1 pre-existing skipped). On a
  Moto G53 (`moto_g53_5G`) on 2026-12-16, after the review fixes, with the rebuilt debug build and
  seeded source-id-0 works whose chapters 1 and 2 are downloaded, `Preload Manga` opened Chapter 1
  at `Page 1 of 2`, swiped to `Page 2 of 2` and Next chapter opened Chapter 2 at `Page 1 of 2`;
  `Preload Novel` opened Chapter 1 (both paragraphs, chapter stayed unread after
  `ContentFitsViewport`) and Next chapter opened Chapter 2 (both paragraphs); no fatal exception and
  the app/seed were removed. Network prefetch is covered by JVM tests with `MockWebServer` and a
  fake `NovelTextSource`; it was not validated on a device, and prefetch speed was not measured.
- Offline downloaded-chapter reading (`:app`, `:core:download`, `:core:data`, `:source-local`):
  `AppReaderContentLoader` now prefers the downloaded artifact from `filesDir/downloads` before
  local files or the remote source. `OfflineReaderContent` maps a library chapter to a
  `DownloadTarget` through the new narrow `chapterDownloadInfo` SQLDelight query (work title,
  chapter title, source order) and `LibraryRepository.chapterDownloadInfo`, then reads manga
  directory/CBZ pages and novel HTML/TEXT/EPUB chapters with `OfflineChapterReader`. A missing
  artifact, a missing library entry or an unresolvable source directory name falls back to
  local/remote; an existing artifact that is corrupt, incomplete or unreadable returns
  `ChapterContentFailure.UNREADABLE` (or `TOO_LARGE`, `EMPTY`, `PAGE_MISSING`) and never falls back.
  Prefetch skips remote page loading when the chapter is downloaded.
  `OfflineChapterReader.readMangaPage` resolves one manga page and its bytes with one artifact
  lookup/archive decode, and `OfflineReaderContent` owns the IO dispatcher for storage reads after
  the repository query so `withContext` is not nested on the same dispatcher. `EpubBook.open(bytes:
  ByteArray)` opens a downloaded `content.epub` without a temporary file; `BytesArchive` parses the
  central directory in memory (bounded EOCD scan and entry offsets, no inflation while indexing),
  rejects ZIP64/multi-disk/encrypted/unsupported entries and archives over 50,000 entries, keeps
  backslash names and path safety, and reads each entry through a bounded raw inflater. EPUB novel
  text caps each section and the 16 MiB aggregate text budget. `DownloadBindings` provides one
  shared `DownloadStorage`, `DownloadLayout` and `OfflineChapterReader` for the reader and migration
  relocator. Tests: `OfflineReaderContentTest` (13), `AppReaderContentLoaderTest` (9),
  `LibraryDownloadInfoTest` (1), `OfflineChapterReaderTest` (15), `EpubBookTest` (26); the full gate
  passed on 2026-12-15 (BUILD SUCCESSFUL in 23s, log `/tmp/opencode/gate-offline-final2.log`; 1042
  tests, 0 failures, 1 pre-existing skipped). On a Moto G53 (`moto_g53_5G`) on 2026-12-15 with the
  debug build and seeded local works with no local-source folders, all four offline artifacts
  opened: `Offline Manga` (directory pages, Page 1 of 2 to Page 2 of 2), `Offline CBZ` (CBZ pages,
  Page 1 of 2 to Page 2 of 2), `Offline Novel` (`content.html`, both paragraphs) and `Offline Epub`
  (`content.epub`, both paragraphs); no fatal exception and the app/seed were removed. Finding a
  downloaded artifact still needs a resolvable source directory name (the local source or an
  installed extension/plugin), and the download management UI is not implemented yet.
- LNReader plugin backend (`:core:extension`, `:source-novel-plugins`, `:app`): `NovelPluginEntry`
  parses an LNReader index (`plugins.min.json`), rejects extension repository indexes (`pkg`), maps
  native language names to ISO codes and compares dotted versions numerically. `NovelPluginStore`
  keeps each plugin under a safe, collision-free folder name (`pluginFileName`), writes `plugin.js`,
  `meta.json` and the optional `icon` atomically and writes `entry.json` last, caps code at 8 MiB
  raw / 4 Mi characters and the icon at 1 MiB, and ignores incomplete or corrupt folders.
  `FileNovelPluginStorage` stores per-plugin JSON with expiry, rejects reserved web-storage keys,
  caps keys/values and treats corrupt files as empty. `NovelPluginManager` exposes `installed:
  StateFlow`, `fetchIndex`, `install`, `install(entry, code)`, `uninstall` and `reloadInstalled`; it
  validates the plugin's `meta.id` against the repository entry, caches bytecode, creates QuickJS
  contexts lazily through one `NovelRuntimePool`, registers each plugin as a `NovelPluginSource` in
  `SourceRegistry` under `lnreader:<id>`, serializes installs and reloads with a mutex, limits
  index/code downloads to 8 MiB, rejects URL credentials, downloads icons without redirects on
  public hosts only and maps failures to `Result`. The app provides the backend in
  `NovelPluginBindings` and reloads installed plugins at startup in `ExtensionStartup` without
  failing extension loading. Debug builds expose `NOVEL_SOURCES`, `NOVEL_INDEX`, `NOVEL_INSTALL`,
  `NOVEL_UNINSTALL` and `NOVEL_BROWSE` broadcasts. `:source-novel-plugins` ships a consumer ProGuard
  rule that keeps `kotlin.UByteArray` fields: without it, R8 renames the package-private `storage`
  field and the first Uint8Array crossing a host binding into JS aborts the process in
  `QuickJs.invokeJsFunction` (`fid == null`). Tests: `NovelPluginEntryTest` (4),
  `NovelPluginStoreTest` (4), `FileNovelPluginStorageTest` (4), `NovelPluginManagerTest` (6); the
  full gate passed on 2026-12-15 (BUILD SUCCESSFUL in 1m4s, app 64, core:extension 218,
  source-novel-plugins 44, 0 failures). On a Moto G53 (`moto_g53_5G`) on 2026-12-15 with the debug
  build, the real LNReader index returned 394 entries, `eternalune` 2.5.0 downloaded with its icon
  and registered, browse returned 12 popular titles, 50 chapters and 16696 characters of Chapter 1,
  and a force-stop/relaunch reloaded the plugin. The nightly R8 build (arm64, debug key) returned
  the same index and browse results after the consumer rule; before the rule it crashed with JNI
  `fid == null`. Plugin management UI, automatic plugin updates and reader CSS/JS assets are not
  implemented yet; the device apps were uninstalled and the lease released.
- Migration enhanced tracking and custom metadata (`:core/domain`, `:core/data`, `:core/database`,
  `:core/backup`): `MigrationEnhancedTracker` mirrors the J2K acceptance check. In the planner, a
  source-origin track whose `tracking_url` equals the source path is rewritten to the destination
  path when a tracker accepts both source and destination, and is dropped when the tracker accepts
  the source but not the destination; existing destination identity wins over an enhanced source
  track, and tracks with another URL are copied unchanged. `MigrationRepository` accepts the tracker
  list, though Tachi has no tracker service implementation yet so the app currently passes none.
  Custom metadata is modelled by `WorkCustomInfo` and size-capped `WorkCustomCover` (4 MiB):
  nullable title, author, artist, description and status, a nullable genre list (empty hides
  genres), and optional cover bytes. Schema version 3 (`2.sqm`) adds `work_custom_info` and
  `work_custom_genre`. Snapshots used by migration read only whether a cover exists; the full
  snapshot loads bytes for backup. The J2K backup fields 602/800/801/802/804/805 are read and
  written, plus Tachi-only fields 1000 (cover bytes) and 1001 (genres-overridden flag) so an empty
  genre override survives a roundtrip; J2K ignores the extra fields. J2K no-override markers (blank
  title, non-positive custom status) become absent overrides, an oversized cover is ignored and
  reported, and restoring custom info without cover bytes keeps an existing cover. The migration
  plan carries custom info and cover presence, and the writer copies metadata, genres and cover
  bytes from the source row inside the same transaction, preserving destination metadata when the
  source has only a cover. Tests: `MigrationPlannerTest` (11), `MigrationCustomInfoTest` (3),
  `LibraryBackupCustomInfoTest` (5), `LibraryMigrationTest` (2); the full gate passed on 2026-12-15
  (app 64, core:domain 218, core:data 59, core:backup 16 with 1 pre-existing skipped test,
  core:database 2, 0 failures). On a Moto G53 (`moto_g53_5G`) on 2026-12-15 with the debug build and
  two seeded local works, Migrate -> Move copied title, artist, author, description, status, two
  custom genres and the five cover bytes to the destination rows and unfavorited the source. Editing
  and displaying custom info in the UI, real tracker services, and SAF backup validation of these
  fields were not tested.
- FlareSolverr preferences (`:app`, `:core:network`): `PreferencesNetworkConfig` reads
  `flaresolverr_enabled`, `flaresolverr_url` and `flaresolverr_timeout` from the default shared
  preferences using the J2K keys, so an existing J2K setting keeps its value and changes apply on
  the next request without rebuilding the client. `NetworkBindings` provides it as the app
  `NetworkConfig`, replacing the static default, and a blank FlareSolverr URL disables the
  interceptor instead of sending a request to an invalid endpoint. `AndroidNetworkHelperTest` now
  covers live setting reads and a blank URL falling back to the built-in solver, and
  `PreferencesNetworkConfigTest` covers defaults, saved values and a non-positive timeout fallback.
  The manifest now points to `network_security_config.xml` with cleartext traffic permitted:
  FlareSolverr defaults to `http://localhost:8191` and extension sources may use HTTP, as in J2K;
  before this, a cleartext local FlareSolverr request failed with `UnknownServiceException`. The
  full gate passed on 2026-12-15 (app 64 and core:network 38 tests, 0 failures). On a Moto G53 on
  2026-12-15 with the debug build and the preferences above pointing to a local
  FlareSolverr-compatible server, `FETCH` to a challenge-returning endpoint returned 200 `Flare
  Device OK` after one `/v1` call with `maxTimeout` 30000, the clearance cookie and the solved user
  agent. A real FlareSolverr instance and a real Cloudflare challenge were not tested.
- Reader session control (`:feature:reader:manga`, `:feature:reader:novel`, `:app`): the manga pager
  now reports the target page during a swipe (`PagePrefetchRequested`) and
  `ReaderContentLoader.prefetchMangaPage` warms the next page's bytes in `ReaderCache` without
  decoding a bitmap; `RemoteReaderContent` fetches the page with the source client and headers and
  the local source does nothing. `MangaReaderViewModel` also prefetches the page after the shown
  one, joins an in-flight prefetch for the same target, cancels the old prefetch or page load when
  the chapter or page changes, and ignores stale results. `NovelReaderViewModel` cancels the
  previous chapter load and discards a result for an old chapter. Marking a chapter unread while a
  reader session is open can no longer overwrite the reset: `LibraryRepository.setChapterRead`
  clears the position for unread and keeps it for read, `saveReaderProgress` takes the previous
  snapshot and ignores a delayed write when the stored chapter was reset or marked unread, and
  `ReadingProgressRecorder` reloads a stale read snapshot. Tests: `MangaReaderViewModelTest` (5),
  `NovelReaderViewModelTest` (2), `LibraryChapterReadTest` (2), added cases in
  `ReadingProgressRecorderTest` (4 total), `ApplicationReaderExitProgressTest` (2),
  `AppReaderContentLoaderTest` (9 total) and the reducer; the full gate passed on 2026-12-15 (app
  61, core:data 56, reader manga 16, novel 12, shared 2, 0 failures). On a Moto G53 on 2026-12-15
  with the trusted MangaDex extension and the seeded `The Infinite Mage` entry, Chapter 1 swiped
  from `Page 1 of 63` to `Page 2 of 63` and two quick swipes reached `Page 4 of 63` without a crash.
  Offline downloads, SAF local folders and remote novel plugins remain open.
- Reader remote sources (`:app`, `:feature:reader:shared`): `AppReaderContentLoader` replaces
  `LocalReaderContentLoader` and keeps local folders, ZIP, CBZ and EPUB for source id 0 while
  resolving installed extensions through `SourceRegistry` for other sources. Manga chapters call
  `HttpSource.getPageList`, resolve a missing `imageUrl` with `getImageUrl`, download each page with
  the source client and headers (`getImage`), decode it with `BitmapFactory` and map failures to
  typed errors. Novel chapters call `NovelTextSource.getChapterText` from LNReader plugins and
  extract paragraphs with Jsoup. `ReaderCache` bounds cached chapter page lists (4), novel texts
  (4), page byte arrays (12) and total page bytes (32 MiB); `RemoteReaderContent` caps a chapter at
  1000 pages and a page at 16 MiB. `ChapterContentFailure` and `ReaderError` gain missing-source,
  missing-page, network and too-large cases with messages. Tests: `AppReaderContentLoaderTest` (8,
  MockWebServer), `ReaderCacheTest` (2) and the expanded `ReaderErrorTest`; the full gate passed on
  2026-12-15 (app 59, reader shared 2, manga 11, novel 10, 0 failures). On a Moto G53 on 2026-12-15
  with the trusted MangaDex extension and a seeded `The Infinite Mage` entry, Chapter 1 showed `Page
  1 of 63` with the real page image and swiping moved to `Page 2 of 63` without a crash. Remote
  novel text with a real LNReader plugin was validated on the Moto G53 on 2026-12-16: after
  migrating a novel work online to the `eternalune` plugin, Chapter 59 loaded real text and Next
  chapter opened Chapter 60 with real text. Cancellation/prefetch and download/SAF integration were
  wired later (D-65, D-69, D-70).
- Migration online search: `MigrationOnlineSource` in `:core:domain` and `ExtensionMigrationSource`
  in `:core:extension` search every installed source of the same kind at the same time (manga
  extensions for manga, LNReader plugins for novels), skip the entry's own source and duplicate
  source ids, allow 15 s per source and count a failing or timed-out source instead of failing the
  whole search. `MigrationRepository` ranks the results with the existing `MigrationCandidateRanker`
  (title 0.8, author 0.2, threshold 0.4), drops the entry itself and works already in the library,
  and caps the list at 30. The migration screen shows the ranked rows with author and source name,
  the number of sources that did not respond, an empty message and Try again. Choosing an online row
  fetches details and chapters with `getMangaUpdate` (30 s limit) and writes the destination into
  the library in one transaction before the plan is built: work row left unfavorited, genres, and
  only the chapters that are missing. A failed fetch shows `DESTINATION_FETCH_FAILED` and builds no
  plan. `DatabaseBindings` provides the online source from `SourceRegistry`. Tests:
  `ExtensionMigrationSourceTest` (own source excluded, manga and novel split, failing and timed-out
  sources, fetch mapping), `MigrationOnlineTest` (ranking and filters, prepare, plan and apply,
  failed fetch leaves the library unchanged, foreign kind not overwritten, format rejection), plus
  new reducer, ViewModel and Compose cases in `:feature:migration`. On a Moto G53 (`moto_g53_5G`) on
  2026-12-15, with the MangaDex extension installed and trusted and a real J2K backup imported,
  Migrate on `Infinite Mage` listed `The Infinite Mage` (MangaDex) as the only candidate, the plan
  previewed 1 chapter and 2 tracking entries with 196 unmatched source chapters, and Move
  unfavorited the source, favorited the destination, wrote tracking rows 11 and 12 and marked the
  merged chapter read. On the Moto G53 on 2026-12-16, with the real LNReader plugin `eternalune`
  2.5.0 installed and a seeded source-id-0 novel `To the Lover Who Will Betray Me`, Migrate listed
  the Eternalune candidate with no failed-source note, the plan showed 60 chapters and no conflicts,
  and Move wrote 60 chapters, unfavorited the source and favorited the destination. The destination
  then opened Chapter 59 with real plugin text and Next chapter opened Chapter 60.
- Migration download reassociation: `DownloadRelocator` in `:core:download` finds the downloaded
  directory or CBZ of each mapped source chapter on disk, moves it into the destination work folder
  (MOVE) or copies it and keeps the source file (COPY), keeps an existing destination artifact,
  updates `DownloadIndex` and returns counts for reassociated, existing, missing and failed chapters
  without throwing on disk errors. `MigrationDownloadRelocator` in `:core:data` lets
  `MigrationRepository.plan` include downloaded source chapters and `apply` run the relocation after
  the database transaction, with the counts in `MigrationApplyReport`. `DownloadBindings` provides
  `AppMigrationDownloadRelocator`, using an app-private `FileDownloadStorage` under
  `filesDir/downloads`, `DownloadLayout`, `DownloadIndex` and a text index saved at
  `filesDir/download-index`, resolving source names from `SourceRegistry` and the local source id 0.
  The result screen shows linked and failed download counts. Tests: `DownloadRelocatorTest` (11),
  `MigrationDownloadTest` (3), `AppMigrationDownloadRelocatorTest` (3), plus Compose and ViewModel
  cases in `:feature:migration`. On a Moto G53 (`moto_g53_5G`) on 2026-12-15, with the debug build
  and a seeded library, Migrate on `Moto Download Test` previewed `1 downloaded chapter to
  reassociate`; Move to destination moved `files/downloads/Local source/Moto Download Test/Chapter
  1/01.jpg` to `files/downloads/MangaDex/Moto Download Test 2/Chapter 1/01.jpg` with the same bytes,
  saved `files/download-index` with the destination key and `chapter 1`, unfavorited the source work
  and showed `1 downloaded chapter linked to the destination`.
- Migration screen (`:feature:migration`) opened from Migrate on the entry top bar: ranks same-kind
  works already in the local library by title similarity, previews the merge counts (chapters,
  history, categories, tracking, unmatched chapters and conflicts), offers Move or Copy, applies
  through `MigrationRepository` in one transaction and shows the result. Enhanced tracking and
  custom cover/info are not connected yet. JVM tests cover the reducer, ViewModel and Compose
  screen, and the repository candidates, plan and apply paths. Validated on a Samsung SM-A546E
  (Android 16) on 2026-12-15 with synthetic local works: Migrate listed the destination copy, Move
  previewed 2 chapters and 2 history entries with 2 unmatched source chapters and no conflicts,
  applied, removed the source from the library, wrote both chapter positions (54 and 3814), kept
  Short chapter read and both history entries, and the destination entry showed Short chapter Read
  and Long chapter In progress. The Moto G53 was not tested.
- Entry details screen (`:feature:manga`), opened from a library row: work title, chapter list with
  read, page or started labels, empty and missing states, and a click that opens the reader. The
  chapter list follows J2K reading order: source order descending, path ascending on ties.
- Manga and novel readers (`:feature:reader:manga`, `:feature:reader:novel`,
  `:feature:reader:shared`): chapter navigation with previous and next, loading and error states,
  exit save on pause, and a progress save that merges the maximum position and keeps a chapter read
  after either side marked it read. The manga reader loads one page bitmap at a time. The chapter
  bar keeps clear of the system navigation bar. The novel reader turns local EPUB sections into text
  and restores the start of the visible line in UTF-16 units. Content comes from
  `LocalReaderContentLoader` (local folders, CBZ, ZIP and EPUB); other sources show an unsupported
  source error. Tested in the JVM gate of 2026-12-15 (quality, all unit tests, debug APK) and
  validated on a Samsung SM-A546E (Android 16) on 2026-12-15 with synthetic local files: a novel
  chapter reopened at the same visible line (saved offset 3814 in UTF-16 units), next and previous
  chapter moves, empty-chapter error; a 3-page CBZ manga opened page 1, swiped to page 2, saved the
  page and reopened on page 2 of 3, and the malformed CBZ showed its error. The device run found the
  chapter bar under the system navigation bar, so taps hit Back; the bar now applies navigation bar
  insets and the taps work. On 2026-12-15 the same reader saved position 929 on pause, survived `am
  kill` and reopened near the same paragraph; a CBZ with 2400×3600 JPEG pages opened page 1, swiped
  to pages 2 and 3 without a crash (PSS up to 298 MiB). Network sources, SAF local folders, page
  prefetch, cancellation, a direct reader open/switch timing, other large-image shapes and the Moto
  G53 remain untested.
- Library screen (`:feature:library`), opened from Library on the start screen: a list of the
  entries in the app database with kind and read progress, and Import backup, which restores a
  `.tachibk` file picked in the system file picker. The app now opens the real SQLite database
  (`tachi.db`, SQLDelight Android driver). Checked on a Samsung SM-A546E on 2026-12-14 with a backup
  from the J2K debug app: 33 entries and 3419 chapters restored, 0 skipped; the list survived a
  process restart; read counts of 4 entries matched the J2K database. This is a plain list, not the
  J2K grid with categories, covers, filters and badges.
- `SafDownloadStorage` stores downloads in a folder picked through the Storage Access Framework,
  with no new dependency (J2K uses UniFile). It refuses a name the provider changed ("name (1)" or
  an added extension), because the download layout depends on exact names, and reports no free
  space, so the pre-download space check is skipped. Checked on a Samsung SM-A546E on 2026-12-14
  with the debug `DebugSafActivity`: write and read of 300 KB, truncating overwrite, rename, move
  across folders, list and recursive delete passed, again after a restart with the persisted grant.
  Not wired to downloads yet; no JVM test covers it.
- Cloudflare challenges are solved in a hidden WebView (`WebViewChallengeSolver`), replacing the
  solver that always gave up. It follows J2K: 30 s limit, success only with a new `cf_clearance`
  cookie, and an early stop when the WebView gets the page without a challenge. Checked on a Samsung
  SM-A546E on 2026-12-14: novelupdates.com stopped after 2.5 s (only OkHttp was challenged),
  sushiscan.net failed after 30 s (WebView challenged, not solved), example.com returned 200. No
  site was solved; a manual WebView screen does not exist yet. The tests ran with the screen kept
  on: in light Doze the phone blocks app network and every host fails with `UnknownHostException`.
- Legacy `tachiyomi.db` importer (`:core:data`, `:app`): `LegacyImport` checks and imports
  `tachiyomi.db` v29 (J2K master) and v30 (novel-support) into schema v4 in one transaction. It maps
  works (manga/novel, `content_type_locked`, all `WorkMetadata` fields and genres), categories
  including valid parent names, work-category memberships, chapters with all fields, history,
  tracking, highlights v30, merged members and optional `search_metadata`; unknown content types,
  duplicate/orphan rows, invalid parent/tracking/highlight data, unknown tables and omitted
  `novel_plugin_storage` rows are ignored and reported. v29/v30 imports report
  `CUSTOM_INFO_AND_COVERS` because J2K keeps `edits.json` and custom covers outside the database
  (D-76), and v30 reports `NOVEL_PLUGIN_STORAGE` with `omittedPluginStorageEntries` (D-77).
  `AndroidLegacyDatabaseSource` copies `tachiyomi.db` and any `tachiyomi.db-wal` to a private
  temporary snapshot under the app cache, opens the snapshot with `SQLiteDatabase.OPEN_READONLY` and
  deletes it on close, so the legacy directory and its `-wal`/`-shm` sidecars stay unchanged and WAL
  transactions are still read. Non-WAL databases are probed read-only at the original path to
  preserve the typed `Locked` error before snapshotting; WAL-mode headers and existing `-wal` files
  skip the probe so the legacy directory gains no sidecars. Missing, locked, corrupt,
  unsupported-version, missing-schema and invalid-data cases return typed `LegacyImportError` values
  before writing `tachi.db`. Existing target works of any kind and categories of the same kind/name
  are reported as ignored conflicts and left unchanged: their rows, chapters, history, tracking and
  search metadata are not overwritten, and existing categories are still reused for new work
  memberships without counting as restored. Merged members of newly restored works are written only
  when the member work is also new and has the same kind; links to existing or cross-kind works are
  filtered out and reported as ignored conflicts, and `mergedMembers` counts only written links. The
  import writes works, merge links and search metadata in one transaction through an internal
  repository entry point; the public `LibraryRepository.restore(state)` behavior is unchanged, and
  re-running the import leaves the target snapshot unchanged. Tests: `LegacyDatabaseImportTest`
  (v29/v30 full mapping, report, rerun idempotency with conflict report, legacy file
  hash/bytes/entries unchanged), `LegacyDatabaseImportIgnoredTest` (duplicates, orphans, invalid
  parents/tracking/highlights/merge/search metadata), `LegacyDatabaseImportErrorsTest` (absent,
  locked, corrupt, versions 28/31, missing tables/columns, invalid value, unchanged `tachi.db`,
  rollback at every target statement, existing kind conflict), `LegacyDatabaseImportExistingTest`
  (existing work/category conflicts preserved; new work joins existing category; new merge work
  ignores existing and cross-kind member links) and `AndroidLegacyDatabaseSourceTest`
  (Robolectric/JUnit4 adapter, blob mapping, exception mapping, WAL fixture and WAL-mode header
  without `-wal` and rollback databases with legacy directory entries/bytes/hashes compared after
  `check()` and `importLibrary()`, locked/corrupt adapter paths, legacy file hash/bytes unchanged).
  Targeted `:core:data:unitTest` (BUILD SUCCESSFUL in 3s, 109 tests, log
  `/tmp/opencode/a5-rereview-core-data-unitTest.log`) and `:app:unitTest` (BUILD SUCCESSFUL in 19s,
  100 tests, log `/tmp/opencode/a5-rereview-app-unitTest.log`) passed on 2026-12-16, along with
  `ktlintCheck` and detekt for `:core:data` main/test and `:app` debug/debugUnitTest (0 issues, log
  `/tmp/opencode/a5-rereview-static.log`). The A7 dialog and legacy import were validated on the
  Moto G53 on 2026-12-16, and the full gate passed with 1439 tests and 0 failures.
- Library data in `:core:data`: `getLibraryEntries()` builds `LibraryEntry` rows (one per
  work-category link, same path for manga and novel), library preferences persisted to a file store,
  and transactional category and membership edits that roll back on any failed write.
- Catalog navigation state machine in `:core:domain` (`domain.catalog`): popular, latest and search
  sections, pagination, per-page failure and retry, de-duplication by work key, in-library marks. No
  UI or network yet.
- Reading session rules in `:core:domain` (`domain.session`): ordered chapters, next and previous,
  skip read, resume (page index for manga, UTF-16 offset for novel), progress save policy that never
  regresses, history, preload decision, downloaded content preferred over network. Wired to the
  readers; preload execution is in `NextChapterPreloader`.
- Migration rules in `:core:domain` (`domain.migration`) and `MigrationRepository`/`MigrationStore`
  in `:core:data`: candidate ranking, chapter mapping, plan as a value, one transaction with full
  rollback on failure. The UI reads candidates from the local database; network search and download
  file reassociation remain pending.
- Download core for manga and novel in `:core:download`: J2K-compatible source/work/chapter layout
  with sanitized names, `_tmp` and CBZ suffixes, a downloadable-chapter index with versioned text
  snapshot, an ordered queue with pause, resume, reorder and retry, an atomic downloader that cleans
  temporary files on failure, and offline reading (manga pages from folders or CBZ; novel text, HTML
  or EPUB plus resources). 82 JVM tests; not wired to the app yet.
- Library backup and restore in `:core:backup` now import and export categories, reading history,
  tracking, chapter progress/flags and manga/novel metadata in the J2K protobuf+gzip envelope.
  Restore validates the payload before one transaction, rolls back on failure, reports skipped
  invalid items and preserves local progress on repeat. No app screen yet; verified by JVM tests,
  not against a backup written by the J2K app or on a device.
- Library rules in `:core:domain` (`domain.library`): filters, natural-order sorting, search,
  grouping and badges, one suite for manga and novel. No UI or storage yet; 67 JVM tests.
- Extension update setting: `ExtensionUpdateSettings` in `:core:extension`, stored by
  `PreferencesExtensionUpdateSettings` under J2K's `automatic_ext_updates` key (default on). The
  periodic scheduler cancels when it is off, and `ExtensionUpdateWorker` returns without a fetch. No
  settings UI yet.
- Navigation shell, themes and settings (`:app`, `:feature:settings`): bottom navigation or a side
  rail, Library/Novels, Recents, Browse and Settings destinations, Material 3 themes with AMOLED and
  contrast options, and General/Appearance settings. On Android 13+ the app language follows the
  system per-app language setting, applies in-app and backup-restored choices, and keeps the chosen
  language across platform changes and restarts.
- Tachi theme with dynamic color on Android 12 and later.
- Debug ("Tachi Debug") and nightly ("Tachi Nightly") builds install beside the release build and
  have tinted launcher icons.
- The manual order of works in each category is stored and imported from the TachiyomiJ2K database.
  Importing into a category that already exists keeps its order and adds the new works at the end.
- Downloads are now wired into the app: downloads use a granted SAF tree or app-private storage,
  fetch manga pages and novel content through registered sources with bounded file sizes, respect
  concurrency, CBZ, tall-split and Wi-Fi-only preferences, and show progress and new-error
  notifications. A unique background worker runs the persisted queue without pausing it on a
  temporary network loss, and the download index is shared with library and migration code.

### Changed

- Library and Recents rows and gaps follow the app's density.
- Buttons that stay on or off are the app's own.
- The search fields in the library, source and global search bars are one component.
- Chips are the app's own.
- Dividers, cards, tabs, the date picker and tooltips are the app's own.
- Page frames and snackbars are the app's own.
- Menu entries are the app's own.
- Every icon button follows the app's density.
- Checkboxes and radio buttons are the app's own.
- Sliders and labelled floating buttons are the app's own.
- Buttons take the app's corners and motion when pressed.
- Source and extension icons are one component, with the app's corner.
- Every checkbox, radio and switch row is the same component.
- Top bars are one component, with a long title cut to one line.
- Text fields share one shape, and the search fields inside bars have no box or line.
- Every alert dialog is the app's own, with the theme's corner.
- Updates installed from the app are compiled as they install (Android 12 and newer), so the first
  screens after an update no longer stutter. The build that installs the update must have this too.
- One loading spinner across the app, and shared progress bars and rings.
- Every switch is the same one, with the check in its thumb while on.
- Library, Recents, source results and global search: the tapped cover moves into the details page
  and back.
- Library: the search card names the category on screen whenever there are several, and "Always show
  current category" adds J2K's card over the list.
- Browse and Extensions: each section's rows sit together in a card, as in J2K.
- Recents: larger section headings and row titles, and "View all" at the start of its row, as in
  J2K.
- Library, Recents, Browse and the settings pages: the large title and the search card sit where J2K
  puts them, the same on the three tabs.
- Text is the size J2K shows: titles, rows, buttons and dialogs are larger than before.
- Library, Recents and Browse: the large title and the search card sit where J2K puts them, the same
  on the three tabs.
- Settings: Sources, Downloads, Backup and Storage have a page each. The Reading page switches
  between the manga and the novel reader with a button group.
- Library: covers a screenful ahead are loaded before they scroll in, and more decoded covers stay
  in memory, as in J2K.
- Library: each cover costs less to draw as it scrolls into view.
- Extensions have one list, the Browse sheet's, as in J2K: a long press on Browse, the update
  notification and repository links open it there, and the separate page is gone. The progress line
  of a read lies over the list instead of pushing it down.
- Library: loading is faster, as the database now counts the chapters.
- Controls and lists move with less bounce: the app uses Material's standard motion, as the compact
  style asks. The animation speed setting still applies.
- Bottom sheets open with a small title in one style: display options, chapter filter and sort,
  source filter, sort, group and the reader lists.
- Portuguese: retrying reads "Tentar novamente" and "novamente" everywhere, no longer "de novo".
- Library: the mark as read confirmation asks once, in its title, over the picked covers.
- Picking chapters shows the same rounded selection bar as picking series in the library.
- Empty screens look alike: an icon, a title and what to do, centred.
- Confirmation dialogs name the action and, where there is one, the count; clearing the database is
  confirmed with "Clear" instead of "OK".
- Edit details is a shorter sheet in the app's own design: the cover sits beside the title, author
  and artist, the services' covers are a strip of small pictures, and the other fields and the tags
  are grouped rows without borders.
- The narrow side rail has one Recents item, as in J2K, so Browse and Settings show without
  scrolling on a phone in landscape. The expanded rail still lists every view.
- Downloads: the queue groups the chapters of each status by source, as J2K does, and each row names
  its series. The series actions moved into the chapter menu, and "Move to top" and "Move to bottom"
  act inside the source.
- Details: more compact chapter rows, header buttons and editor, closer to J2K. The active sort
  order carries an arrow that a tap turns, and every menu item has an icon.
- Details: the cover and title show in the first frame when opened from the library or a source.
- Recents: the view chips change only the list, which cross-fades; the title, search, chips and
  buttons stay, and a view opened again is there at once. "Update library" moved into the menu.
- Details: "Search library" on a title or author opens the matches in a filtered library, as J2K
  does, and leaves the library tab alone.
- Browse: extensions, repositories and migration moved from the overflow menu into a bottom sheet
  with three tabs.
- Settings are grouped by subject: Appearance, Library, Reading, Sources and downloads, Tracking,
  Backup and storage, Security, Advanced and About. General is gone; its rows moved to Appearance,
  Security and About, and no setting was removed.
- Appearance: one theme picker shows each theme half light and half dark and sets both, with Auto,
  Light and Dark below it. Two different themes picked before stay until you pick another.
- Appearance: contrast, palette, corners, density, toolbar and settings icons are folded under
  "Advanced appearance".
- Every screen is more compact, at J2K's proportions: smaller text, lower rows, chips, buttons,
  search fields, page titles and bottom bar. Controls still answer a touch in 48 dp.
- Screens move as in J2K: a shared axis on open and back, a fade through between tabs, and an
  animated back gesture. The cover no longer flies over the chapter list.
- Bottom navigation: J2K's animated icons, the press shows on the pill only, and the bar slides away
  and back.
- Library, Recents and Browse titles line up; chips, buttons, the search card and the bottom bar are
  closer to J2K's sizes.
- Recents modes keep one title, search and fold; lists and empty screens fade in.
- The library search no longer lists field prefixes or categories to jump to.
- Settings, Tracking, More and About follow Material 3 Expressive: rows sit on grouped cards under a
  large title, Settings has a labeled search pill, choices of two or three short options are a
  connected button group on the card, notes carry an info icon and switches show a check while on.
- Screens cross-fade instead of sliding, so opening an entry and going back keeps the frame time
  near 16 ms.
- The library cover badge is a small pill on the cover corner, with 4 dp corners, slanted dividers
  and a thin outline, as in J2K.
- The library filter and overflow buttons sit on the toolbar row above the big title, as in J2K, and
  join the search card once it floats alone.
- "Read as" for a local work is offered only for EPUB files, and a rescan of local files keeps the
  kind you locked.
- Hide entries already in library also applies to global search.
- Browse's menu no longer has its own Settings entry; Settings is in the shared menu.
- The reader says when a site wants a Cloudflare check or a log-in, instead of a generic source
  error.
- A single migration started from the migration list returns to that list instead of the library.
- The Library header follows J2K's large toolbar: the big title sits lower and folds away on scroll,
  and the search card stays, with a shadow when it floats alone.
- The comfortable grid shows the author under the title when the title fits on one line, as in J2K.
- The library draws its sections as the J2K grid or list, with headers, badges and cover ratios. It
  now shows a loading indicator, an error with Retry, an empty library with a Browse button and a
  no-matches message with Clear filters. Import backup moved to the overflow menu, and the Novels
  tab opens the novel library.
- Loading states show the Material 3 Expressive loading indicator in place of the circular spinner.
- The app theme uses the Material 3 Expressive spring motion. With reduced motion on, it keeps the
  standard motion.
- Replaced the Start screen with the app shell and moved starting-tab and backup import settings
  into the General settings screen.
- The tracking sheet follows the tracker order, logged-in trackers first.
- The paged novel reader keeps up to 12 measured chapters and does not measure them again on reopen
  or theme change. Changing highlights or the selection no longer lays the chapter out again.
- Illustrations in novels keep their real proportions and are decoded at the size shown.

### Removed

- FlareSolverr support, at the owner's request: the interceptor, its settings and the
  `flaresolverr_*` keys. Old values in a backup are ignored.

### Fixed

- Downloads limited to Wi-Fi say there is no Wi-Fi, on the queue and in the notification.
- Chapters read in the manga and novel readers go into the history again, with the time spent,
  except in incognito.
- Details: series of newer extensions, such as those that refused with "must not be called
  concurrently", load their description, tags and chapters again.
- Details: the chapter rows, header and gaps follow the app's density setting.
- Migration: the gaps on its screens follow the app's density setting.
- Recents: the gaps in updates, history, the calendar and the grouped view follow the density
  setting.
- A cover's placeholder title no longer shows through as a page fades, and a returning search cover
  comes back as dim as it was, with no pale slot under it.
- Marking a chapter read or unread from its row can be undone, and its download and trackers wait
  until then.
- Manga reader: opening a chapter in the dark theme no longer flashes white before the first page.
- Chapters of sources that build their own image requests, such as MangaDex, download again.
- An installed extension that fails to load says why and can be updated or removed, instead of
  showing Install again.
- Lists with swipe actions do less work for each row as they scroll.
- Extensions that read ProtoBuf, such as MANGA Plus, open again, and an extension that does not fit
  the app shows an error instead of closing it.
- Details: scrolling the chapter list does about a seventh less work for each new row.
- Details: coming back from the reader, the chapter list is there at once and does not fade in.
- Extensions that set the request headers of their source by reflection, such as MangaDex, load
  again: the release build renamed the field they look for.
- A tile's badge and title fade with the page as its cover flies, its place stays empty until the
  cover is back, and the returning cover is never blank.
- Opening details from Recents draws the header at once, so the cover flies there too.
- The details' cover no longer turns into the placeholder when its picture is being replaced; a
  removed cover still does.
- Settings pages: the folded title sits beside the back arrow, as in J2K, and not in the middle.
- Details: the whole cover's close button stands out on the dark background.
- A long press now names the library's filter and search buttons and a source's Latest and Filter,
  where the press does nothing else.
- With button navigation, the filter strip and the Browse sheet no longer slide behind the system
  bar as the bottom bar hides.
- Details: the toolbar is solid before the cover or title pass under it, and unfolding the
  description no longer flies in tags that were off screen.
- About: "Check for updates" answers on its row with progress, "no new updates" or why it failed,
  and the update dialog names a nightly by its day and commit.
- The update dialog draws the release notes instead of showing their Markdown.
- A tap in the Library no longer waits while the library is being read again.
- Details: the reading button is there on a short screen too, and its label is never seen cut as it
  folds.
- Details: a saved chapter shows J2K's filled arrow; the check only marks the moment it finishes.
- Details: the scroll bubble names one ten of chapters, not one past the last.
- Manga reader: the bottom controls stay put as the system bars hide.
- About: the version row says each thing once, and the update switches keep their height.
- Sources and global search show one kind of loading indicator.
- Details: the title starts at the top of the cover, and the author follows it, as in J2K.
- Details: the header cover keeps its picture when coming back from the reader.
- Details: the whole cover grows out of the header's and goes back into it, also with the back
  gesture.
- Pages with a large title keep it when their content fits the screen.
- Recents: "View all" and the rows are no longer drawn over each other as the list changes.
- Global search: the keyboard closes when a search that already has its words opens.
- Menus have J2K's round corners, and Browse's menu entries have icons like the rest.
- Details: nothing shows through the toolbar while the header scrolls under it fast.
- Details: a description's Markdown is drawn: bold, italic, struck and code text, headings, lists,
  quotes and rules, also mixed with HTML. Folded, it keeps its line breaks and styles.
- Details: the genre tags sit closer, as in J2K, and move to their places as the description folds
  and unfolds.
- Details: the reading button shows just the chapter, as in J2K.
- Tabs: switching back and forth quickly no longer leaves blank or jumping pages.
- Library: the filter drawer leaves at once when display options or group by take its place.
- Source categories: one name everywhere, a new category's field takes the focus and its button says
  Create, Cancel goes back one step, the dimming no longer flashes between steps, and the Browse
  menu's texts line up.
- Library: leaving the search shows the large title at once, without the small one flashing first.
- Browse sheet: a tap that slides a little picks the tab instead of dragging the sheet, and the
  other tabs are in a neutral color.
- Details: read chapters are dimmer, the download button of a chapter is an outline, and it is gone
  when the source is not installed.
- Bottom sheets: rows no longer show under the three button navigation bar, half open or moving.
- Startup: the library is no longer watched for automatic tracking unless a Komga, Kavita or
  Suwayomi tracker is logged in, and the updates widget redraws only when the app lock changes.
- Sources: the loader shows at once, not after a blank page, when opening one or switching feeds.
- Migration: a source that is not installed showed its number as name and icon. It goes by the name
  it had, from before it was removed, the repositories or a restored backup, with a generic icon.
- App update: Install opens Android's confirmation at once, as in J2K. It was only offered in a
  notification, so with notifications off the button did nothing. A failed install also says so.
- Every icon button shows its name on a long press.
- Global search: a source's name is no longer drawn over another's covers while the results arrive,
  and a list at its top stays there.
- Library: Reorder filters is done by dragging, as in J2K, not with arrows.
- Tracking: "Log in" in the tracking sheet starts that login and stays on the work instead of
  opening the settings. With a tracker signed in, the sheet lists only the signed in ones.
- Manga reader: a chapter that fails to load shows its title and no page slider, and the message no
  longer moves as the system bars hide.
- Novel reader: the settings sheet has a title, its chip rows no longer touch and Back closes it.
- Novel reader: rotating keeps the reading position.
- Details: the scroll bar names the chapter under the toolbar, and a drag lands that chapter there
  instead of behind it.
- Details: the page no longer says there is no description while it is still being fetched, and the
  suggestions no longer push the chapters down as they arrive.
- Details: the cover's color was missing the first time a work was opened. It is applied in one
  step, and is there from the start when the work is opened again.
- Details: unfolding the description moves the chapter count and the chapters with it; rows no
  longer cross over them.
- Novel reader: Nunito drew extra light; it has its regular and bold weights now.
- Novel reader: the text no longer moves when the system bars show or hide.
- Opening or closing a full screen from a tab no longer makes the page jump as the bottom bar or the
  side rail moves.
- Scrolling hides the bottom bar without resizing the page: lists run behind it, and the buttons and
  the filter drawer slide down with it.
- Library search: the hints no longer overlap as they change, the search across all sources keeps up
  with the typing, and categories without a match are not listed.
- Library: folding or unfolding a category moves everything at once, with no header drawn over
  fading covers and no gap left behind.
- Starting the app does less before the first screen: the background jobs are scheduled and the
  launcher shortcuts are published off the main thread.
- Library: the grid size text matches the columns on screen, covers no longer fly over each other
  when the columns change, and large covers are sharp.
- Novel reader: progress is saved at most once a second while scrolling, not at every line.
- Settings: opening a page read every setting once for each setting; it now reads them once.
- Recents: the lists are no longer read again for each page saved while the reader covers them.
- Downloads: the queue is prepared off the main thread as its progress moves.
- Library: during a library update it is read at most twice a second, not without pause.
- Library: it was read again in the background at every page the reader saved. It now waits until
  its screen is shown.
- Library: the preferences are no longer parsed on the main thread at each reload.
- Library: opening it rebuilt the page once for each of 52 preferences; it now loads them once.
- Library: picking more series redraws only the covers that changed.
- Manga reader: opening a sheet or flashing the screen no longer redraws the pages.
- Manga reader: a decoded page starts uploading to the GPU before a page turn first draws it, except
  for very tall pages.
- The app ships a baseline profile, so Android compiles the start, tabs, library, Recents and
  settings ahead of use instead of while you scroll.
- Details: the chapter list is prepared off the main thread, so a long series opens without that
  stall.
- Categories: subcategories are listed right after their parent everywhere, the selector names the
  parent and the category dialogs indent. Dragging moves a category with its subcategories.
- Details: scrolling a long chapter list no longer redraws the scroll handle at every frame.
- Details: a running download no longer rebuilds the whole chapter list at each step of its
  progress.
- Novel reader: scrolling no longer redraws the whole reader at every line.
- Details: picking chapters at the top of the list no longer cuts the backdrop with a hard edge
  under the selection bar.
- Details: a work opened from a source could show "0 chapters" for a long while. The chapters are
  now asked for first and shown as they arrive, the page says it is loading until then, and
  suggestions are searched afterwards.
- Reduce motion: the details top bar and the library search hint no longer animate.
- Back on a tab with nowhere left to return to shows the system's back to home preview.
- Library filters: the open drawer no longer dims the list under the header, which left a hard edge;
  as in J2K there is no dimming.
- Readers: a right to left system language turned pages the opposite way, mirrored the tap zones'
  names and swapped the two pages of a spread. Only the reading mode decides now, as in J2K.
- The category dialogs of the library selection and of the details page have J2K's "New category",
  so moving to categories is no longer a dead end without any.
- Extensions: an extension installed on the system can be uninstalled again; the button did nothing.
- Edit details: when no service has details to offer, a line says so in place of "Fill in" and
  "Compare".
- Pages opened in the app send no usage metrics to Google again, and the readers get J2K's larger
  memory limit for very tall pages.
- Library filters: the filter buttons are J2K's 32 dp high with less side padding, so more fit in a
  row. They still take a 48 dp touch.
- Portuguese: a library entry is always "série"; it was also "obra", "entrada" and "item". "Mangá"
  and "novel" stay where the kind matters.
- The empty library message is two sentences and names the Browse tab; in Portuguese the extension
  uninstall dialog calls that tab "Navegar" too.
- One wording for retrying and for failures: "Retry" ("Tentar novamente") and "Could not".
- Icon buttons ignored the alignment their screen gave them, as the full cover's close button did.
- Source search: the clear button was drawn over the typed words, the bar had two X at once, and a
  tag search raised the keyboard over its results.
- Novel reader: the font, "Import font" and "Save theme" buttons are as compact as the other chips.
- Novel reader: theme swatches that looked alike now have their names under them.
- Details: chapter rows no longer flash the swipe colour while they fade in.
- Details: "In library" no longer wraps under the other actions on a narrow screen with large text.
- Details: the chapters no longer jump up when the suggestions search fails.
- Details: the chapter count and its filter sit right above the chapters again, below the related
  works and suggestions, as in J2K.
- Details: the backdrop behind the header is J2K's faint blurred wash; shapes of the cover no longer
  compete with the title.
- Details: the description, tags, related works, suggestions and chapter count have J2K's space
  between them.
- Details: the bar shows the title as soon as the header's own title scrolls under it.
- Manga reader: the "Reading long strip" notice covered the bottom bar and the vertical page bar; it
  now sits clear of both.
- Library: the filter and overflow buttons sit in the search field, as on Browse and Recents.
- AMOLED: the search field of Library, Browse and Recents shows again on pure black.
- Library filters: the series type buttons have the height and shape of the other filters.
- Library: the category name field fills its dialog.
- Extensions: the repositories help text named Tachiyomi instead of Tachi.
- Browse and extensions: a short load no longer flashes "Loading", and extensions no longer say
  there are none while the repositories are still being read.
- Browse, Recents and Downloads: rows flashed their swipe icon as the screen appeared.
- Recents, Library, Downloads and details: a short load shows no indicator, and the screen no longer
  goes blank before the content appears.
- Browse: adding a removed work back while "Removed" shows calls off the deletion of its downloads.
- Browse: a second removal while "Removed" still showed kept the first message and its time to undo.
- Manga reader: the S Pen remote turns pages, changes chapter and goes back again, as in J2K.
- Browse: a quick second tap on a source, a result or an extension opened its screen twice.
- Library display options: the rows follow J2K's order, "Always show current category" is off limits
  while one category shows, the grid size slider names both orientations while it moves, the
  staggered grid is marked beta, and the sheet opened from Settings has no category button.
- Library: J2K's two first-use tips are back. The category selector starts at a random side and
  slides until it is dragged once, and the first fold of a category tells about the long press.
- Library: a subcategory's header reads "Parent › Child" and Edit categories indents the tree, as in
  J2K. Deleting a parent moves its subcategories to the top level.
- Extensions: an extension still to install has J2K's WebView button for its website, and the
  untrusted dialog offers to uninstall.
- Extensions: opening the app checks for extension updates when the last check is six hours old, as
  in J2K, so the Browse badge does not wait for the periodic check.
- Extensions: the first "Update all" says some may still prompt, as in J2K, and the notification's
  "Update all" waits for the repositories instead of finding nothing after a cold start.
- Edit details: J2K's series type is back, which swaps the type tag and resets the reading mode, and
  a tap on a tag moves it earlier, later or to the start.
- Edit details: the trackers' covers have J2K's "See all" grid again, sort by your cover languages
  and by volume as J2K does, and show the size of covers a tracker doesn't describe.
- Browse and global search: "Added" and "Removed", with its Undo, stay on screen; they were gone at
  once. A work removed there loses its downloads when Undo is no longer offered, as in J2K.
- Extensions: leaving the list cancelled installs and updates, "Update all" included. They now go
  on, as in J2K, and the list shows them again.
- Library: the categories screen of the novel library says so in its title, as in J2K.
- Incognito mode shows J2K's glasses on the search card of the tabs again, and asks the keyboard not
  to learn what is typed.
- Library: J2K's two swipes are back. With one category shown, a sideways swipe over the list
  changes category, and dragging the category selector moves it to that side.
- Library: the default category has its own sort again and its works can be dragged, within it and
  to and from other categories. Both are kept in J2K's `default_manga_order`, so a restored J2K
  order applies.
- Novel reader: the settings sheet has J2K's button to the reader settings.
- Library: while picking entries, a tap on a category's title picks the whole category, as in J2K.
- Library: a long press or left swipe on a category header opens that category's dialog, as in J2K,
  instead of the whole category list.
- Manga reader: the settings sheet has J2K's background colour, page number, fullscreen, keep screen
  on, chapter transition, vertical seekbar, page animation, pan, double page zoom and cutout rows
  again; they could only be changed in the app's settings. The sheet has J2K's General, viewer and
  Filter tabs.
- Details: the chapter menu names the chapter, its date, its scanlator and when it was last read at
  the top, as J2K's does.
- Manga reader: the page between chapters marks a chapter ahead as downloaded or not when that
  differs from the one being left, as in J2K.
- The navigation shows J2K's marks again: the number of extension updates on Browse and a dot on
  Recents while downloads wait in the queue.
- Novel reader: a tap on the title opens the work's details, as in J2K.
- Manga reader: a tap on the title opens the work's details too.
- Details: the full cover can be zoomed again, by pinch or double tap, as in J2K.
- Details: a long press on the full cover offers copy and paste again.
- Novel reader: a highlight's editor copies its passage again, as in J2K.
- Turning the screen no longer drops the category or scanlator picks, a note being written, or what
  a Markdown export writes; closing the full cover no longer stops a save.
- Novel reader: the search has J2K's list of every match, and the contents show each chapter's date,
  scanlator, read state and bookmark.
- Novel reader: the highlights list shows each chapter's name once, over its highlights, as in J2K.
- Novel reader: the settings sheet has J2K's hyphenation, bionic reading and auto-scroll speed
  again, and the menu has "Reload chapter".
- Library: with one category shown, a tap on its header opens the category picker, as in J2K,
  instead of folding the only category away.
- Recents opens on the view picked last (`recents_view_type`), as in J2K. A view opened by a
  shortcut is not kept, and back returns from it to the picked one.
- Notifications: on Android 13 and later the app never asked for the permission, so none showed. It
  now asks as J2K does, once there is a library or a download, and again when an automatic update or
  backup is turned on.
- Library webhook: the switch and the address were stored but nothing was sent. A library update now
  posts each work's new chapters, as J2K does, with an embed for Discord.
- New chapter notifications open the first new chapter and have J2K's "Mark as read" and "View
  chapters" buttons; all of them opened Updates.
- Download notifications have Pause again, and a paused queue shows Resume and Cancel all.
- Incognito mode shows J2K's standing notification, and a tap turns it off.
- The new version notification has Download and Release page buttons again, and a tap shows the
  update even after the app was closed.
- Komga, Kavita and Suwayomi track a series by themselves again when it is added to the library.
- WebView: "Open in app" is back, for a page an installed extension can open.
- The extension update notification opens the extensions again and has J2K's "Update all".
- A crash shows J2K's crash screen again, with the error, "Share crash logs" and a restart.
- "Precache cover choices" had no effect: opening a series now fetches its trackers' covers ahead of
  Edit details, as the setting allows.
- A library update says which works it skipped and why, and both that notification and the one of
  failed works have J2K's "Open log".
- A library update that asks one source for more than 60 works warns about it, as J2K does.
- `cubari.moe` chapter links can open in the app again, through the Cubari extension.
- `tachiyomi://add-repo` links, which repository sites use, open the app again.
- Manga reader: a series opened for the first time reads as a webtoon or left to right when its tags
  or source say so, as in J2K, not always in the default mode.
- Navigation: tapping the Recents or Browse tab already shown opens the download queue or the
  extensions, as in J2K.
- Details: after a refresh drops downloaded chapters, the downloads are deleted, kept or asked
  about, as the setting says and as in J2K. They were left on disk without a word.
- Browse: the tab shows how many installed extensions and plugins have an update, as in J2K.
- Details: a chapter's page opens in the app's WebView, as in J2K, not in another browser.
- Recents: the grouped New chapters and Continue reading sections end with "View all updates" and
  "View history", as in J2K.
- Navigation: a long press on Recents opens the download queue, on Browse the extensions, and on
  Library updates the library, as in J2K.
- Manga reader: the tap zones show over the pages on first use and when the reading mode changes,
  and hide at the first touch, as in J2K.
- Manga reader: with "Skip filtered chapters" off, moving between chapters could open a hidden
  chapter, a hidden scanlator's or a smart merge duplicate.
- Library filters, as in J2K: Tracked shows only with a logged-in tracker and the series types only
  in a library with more than manga. Trackers are offered while Tracked or Not tracked is on and
  keep that choice, turning it off forgets the tracker, the filters in use come first, and the open
  drawer shows them all without scrolling sideways.
- Library: with "Show all categories" off, the list could stay on one category with no selector to
  leave it. The selector now lists every category and remembers the pick, and "Search all
  categories" widens a search, with J2K's button in the search field.
- Details: on a phone the chapter scroll handle no longer takes the taps meant for the download
  button under it. A tap reaches the row, and only a drag scrolls, as in J2K.
- Downloads: reading the download folder again counted a half written archive as a finished chapter.
- Reading settings, Novel: the theme list was one place off, so "Light" stored the app theme and
  "Custom" stored Black. It now has every reading theme, and the text size goes up to 36 sp as in
  the reader.
- Novel reader: a font file that is cut short no longer stops an import with a crash, and text falls
  back to the default font when a stored font breaks.
- Novel reader: the automatic text color is the one that reads best on the page, as in J2K, also on
  a mid-tone background.
- Migration: the automatic search found nothing for a work whose destination had been opened in
  Browse, credited another author, was listed under another title as the only result, or when the
  saved sources were no longer installed. It also asked every installed source at once; it now asks
  the picked ones in order, as J2K does.
- Extensions: the default repository listed nothing because Keiyoushi removed `repo.json`. Its
  `index.pb` is read instead, also for a list that still holds the old address, and extensions get
  the app's version.
- Extensions: a downloaded APK was refused as "not signed" on Android versions that read its signers
  only when the older signature flag is asked for too.
- Tracking: two quick edits of the same tracker could undo each other, since the second one started
  from the values before the first.
- Tracker details: a malformed answer from a tracker searched without an account is skipped, and no
  longer stops the details sync of a library update.
- Backup: the extension update check followed a restored setting only after the app was opened
  again.
- Library: the shade behind a compact title spans the whole cover, also under the play button.
- Details: search and download no longer leave the top bar while chapters load or are missing.
- Details: a tracker that fails or is slow no longer holds the editor or a tracking refresh back;
  the editor names it and offers another try.
- Details: a cover that arrived late no longer replaces the one a later save chose.
- The details page has a back button in its toolbar.
- Local series no longer offer to download chapters, and their reader no longer offers WebView.
- A cover that cannot load shows a neutral book placeholder instead of a red warning.
- The clear button of global search no longer covers the query, and migration option chips no longer
  touch.
- Opening a work shows the cover, title and actions first and the description a frame later, which
  cuts the slowest frame on a mid-range phone from about 38 to 28 ms.
- The landscape zoom setting is back: a wide page in a portrait reader starts zoomed to the screen's
  height, as in J2K.
- The local source is named in the app's language everywhere, and the work's action and theme labels
  no longer break inside a word.
- On a phone on its side the read button waits until the list scrolls instead of covering the header
  actions, and the side rail gives the three recents views their own icons.
- Settings no longer show the reader switches for chapter transitions and landscape zoom, or the
  duplicate choice for fetching new chapters, until they act.
- The library's display options open as a bottom sheet, like Sort by and Group by, instead of inside
  the filter drawer.
- Opening a work shows its screen sooner: the header, a few chapter rows and then the rest appear
  over three frames, and the cover backdrop no longer blurs the full image.
- A manga page that is being opened no longer waits for the pages preloaded after it.
- A tap at the side of a zoomed manga page pans across it before it turns the page, as J2K's
  navigate to pan setting does.
- Reading a manga chapter to its end marks the unread copies of the same chapter number as read when
  the duplicate setting asks for it.
- The read button of a fully read work starts it over as the auto reread setting says: it asks, or
  marks the chapters unread and opens the first.
- The chapter list names its rows by the chapter names setting: the source's names, number and
  title, or the number alone when a title is missing.
- The manga reader skips the chapters the entry's filters hide when the skip filtered chapters
  setting is on, as J2K does.
- The side rail hides its label when the navigation labels setting is never.
- The reader follows the landscape cutout setting while the phone is on its side.
- The double tap zoom in the reader takes as long as the double tap speed setting says, as in J2K.
- The manga reader skips another release of the chapter it is on when the skip duplicates setting is
  on, as J2K does.
- The reader warms as many pages ahead as the preload size setting says, six by default as in J2K.
- The bottom bar follows the navigation labels setting: always, selected only or never.
- Chapter dates follow the date format setting, as in J2K; the default is the system's short date.
- The filter drawer handle has a 48 dp touch target.
- The category header no longer shows the swipe's edit icon at rest.
- Covers from sources that reject Coil's user agent load through the app's own client. The large
  title no longer lingers under the status bar while the finger holds a scroll, and the search no
  longer takes the focus when the library comes back.
- Overlapping novel highlights show through each other, and a tap edits the innermost one.
- Novel illustrations no longer draw over the text around them.
- The novel reader saves J2K's percent left (`pages_left`).
- Works from newer extensions such as MangaDex loaded no details and no chapters: the app now asks
  the source through its newer update call, which those extensions implement.
- The DoH provider and user agent settings now reach the network client.
- Every web source error in Browse offers "Open in WebView", as in J2K.
- On Android 11 and later, when the app can't write to J2K's default backup path, automatic backups
  go to the app's own folder, and Settings says so.
- Images in exported EPUBs get safe file names, so names with spaces or symbols no longer break the
  book.
- Local EPUB books added to the library as manga before the earlier fix move to the novels when the
  app starts. They open in the novel reader and keep their chapters, read marks, history, tracking
  and categories; works whose content type you locked, and merged works, are left alone.
- Local EPUB novels, short ones included, open in the novel reader instead of showing "This chapter
  has no readable content". The local source listed them as manga, so they opened in the comic
  reader. Works added to the library before this fix keep the manga type until a later repair.
- The app could only import a backup; it can now create one.
- Chapters of a merged entry open and download through the source they came from, and leaving
  chapters take their downloads with them.
- The novel reader now follows the bionic reading, hyphenation and volume-key settings; before, they
  were saved but ignored.
- Images in downloaded novel chapters and inside local EPUB books now show offline, from the
  download folder or the book instead of the website.
- The manga reader no longer tries to fetch upcoming pages from the network while offline.
- Opening a source no longer crashes when a stored last used entry is malformed.
- MyAnimeList and MangaBaka recommendations load instead of always failing.
- A cancelled metadata refresh on Shikimori or MangaBaka stops instead of going on.
- Metadata from AniList no longer lists translation staff as artists, Hikka one-shots keep their
  type, and MangaUpdates names no longer show HTML entities.
- Removing works from the library now deletes their downloads even when the library screen closes
  while the Undo snackbar is still showing; before, those downloads stayed on the device.
- A cover the user set on a work now shows in the library instead of the source thumbnail. The app's
  image loader reads it from the database and keys it by its size, so a replaced cover shows at
  once.
- The library now shows a work's edited title, author, artist, description, status and genres
  instead of the source values, and updates when they change.
- A new manual order in a library category now shows at once, also when only the positions changed
  and the entries stream saw nothing new.
- MangaBaka scores are saved as the chosen value instead of its position in the list.
- A forged ComicK or Hikka login redirect no longer signs the user out.
- Suwayomi no longer crashes a sync when the server has no chapter with the last read number, and
  one broken Kavita server no longer stops tracking on the others.
- Library screen strings (`:feature:library`) are translated to Brazilian Portuguese for the empty
  library, entry rows, backup import action and backup report messages.
- Library refresh on resume (`:feature:library`): `LibraryEvent.Resumed` leaves the reducer state
  unchanged, `LibraryViewModel` re-queries the library entries when the screen resumes and
  `LibraryScreen` calls it from `LifecycleResumeEffect(Unit)` like `EntryScreen`. After a migration
  Move, tapping Back to library now shows the destination row instead of the stale source row.
  `LibraryUiStateTest` (3), `LibraryViewModelTest` (2, in-memory SQLDelight: a new work appears and
  an unfavorited work disappears after resume) and `LibraryContentTest` (6) pass; the full gate
  passed on 2026-12-16 (BUILD SUCCESSFUL in 1m 36s, log `/tmp/opencode/gate-library-refresh.log`;
  1103 tests, 0 failures, 1 pre-existing skipped). On the Moto G53 on 2026-12-16, after migrating
  the novel work to `eternalune`, Back to library immediately showed `Novel · 0 of 60 chapters read`
  without restarting the app.
- Bounded CBZ archive decoding (`:core:download`): `CbzArchive.decode` now streams every entry
  through a fixed buffer and rejects archives over 64 MiB per entry, 256 MiB total inflated bytes or
  50,000 entries with `IOException`, counting directory, invalid-name and duplicate entries toward
  the limits. Declared entry sizes are not trusted, so a small deflated zip bomb fails as
  `OfflineReadFailure.Incomplete`/`UNREADABLE` before unbounded allocation. `CbzArchiveTest` (14)
  covers exact limits, a deflated bomb, total/entry limits, ignored and duplicate entries; the full
  gate passed on 2026-12-15 (BUILD SUCCESSFUL in 17s, log `/tmp/opencode/gate-cbz-final.log`; 1052
  tests, 0 failures, 1 pre-existing skipped). On a Moto G53 on 2026-12-15 the rebuilt debug APK
  opened the downloaded CBZ chapter from `Page 1 of 2` to `Page 2 of 2` with pages `CBZ Page 1`/`CBZ
  Page 2` and no fatal exception.

### Technical

- ktlint rule `tachi:raw-component`: a screen that imports a raw Material component `core/ui` has
  fails the check.
- `ProgressSnapshot.pagesLeft`, `TrackService.relations` and `TrackingRepository.libraryMediaIds`
  are new shared contracts; no DB migration. Tracker suggestions are cached on disk for 3 days (300
  files).
- Reader orientation and window effects moved to the shared reader module.
- Tracker detail settings keep J2K's keys and older single choices for backup compatibility.
- CI, nightly and release builds record the commit in the APK, so the updater can compare nightly
  builds by commit.
- The library update has a covers target.
- New `:updater` module: checks the fork's GitHub releases on the stable, beta and nightly channels,
  picks the APK for the device's ABI and verifies the download against the release's SHA256SUMS. The
  app does not use it yet.
- New `ClearDatabase.sq` queries and `ClearDatabaseRepository`. Restores take an optional per-work
  progress listener, and backups can be inspected without restoring them.
- Adds Glance 1.2.0 for the updates widget. Android 12 widget attributes live in `xml-v31`.
- The app no longer adds the novel plugins module a second time for debug builds.
- CI sets `TACHI_BUILD_TIME` for release and nightly builds; debug builds leave it empty so they
  stay cacheable.
- Deep links go through a pure intent-to-route mapping with unit tests; Local reads an exported EPUB
  back in a test.
- No database migration: two new queries change a stored work's kind in place, moving its categories
  to novel categories with the same name.
- A failed Cloudflare check is now a typed `CloudflareChallengeException`, still an `IOException`,
  and `cf-mitigated: challenge` also counts as a check.
- Added androidx.biometric 1.4.0 and lifecycle-process; MainActivity is a FragmentActivity for the
  unlock prompt.
- Automatic backups run as a WorkManager job that writes into `<backup location>/automatic/` and
  keeps `backup_slots` files; manual backups and other files are never touched.
- LNReader plugins can keep the web storage captured in the WebView for their own site, within fixed
  size limits; it is never logged or backed up.
- Library statistics queries in core/data and a new `:feature:more` module. The plugin store keeps a
  plugin's reader script as `reader.js`. `docs/references/m3-expressive-reference.md` is the design
  reference for UI work.
- Merged sources use four new queries in `Library.sq` (including `updateWorkDateAdded`); no DB
  schema or backup format change.
- The novel reader draws chapter formatting with Coil 3 for images. The reader content loader now
  returns chapter HTML with its base URL, and the reader cache counts it in its memory budget. Saved
  offsets stay in the old plain-text coordinates and are mapped to the formatted text.
- Each work in a batch migration is applied in its own transaction, so one failure does not stop the
  others. Split and cropped manga pages draw a region of the decoded bitmap instead of keeping a
  second full-size copy. Novel highlights use the existing highlight table; no schema change.
- Detekt analyzes the files of a module one at a time, because its parallel mode crashed once in CI
  on an unchanged file; Gradle still runs modules in parallel.
- Shizuku 13.1.5 and its AIDL user service in `:core:extension`; in Default mode an extension that
  has a private copy is updated privately, as in J2K. The novel reader saves its position as a text
  offset and keeps at most four chapters in memory in the continuous mode.
- A work's reader viewer flags are saved with one new update query; no schema change. The manga
  reader loads pages off the main thread and keeps only the nearby pages in memory.
- Two new update queries for bulk status and tag overrides and for resetting viewer flags; works
  browsed from a source are stored as rows outside the library so details can open them. No schema
  change.
- `:core:domain` ports J2K's chapter flags, filters, sort and scanlator rules; two new update
  queries for a work's chapter flags and scanlators, and one that marks a chapter read or unread
  (unread starts again at page 1). No schema change.
- New `:feature:downloads` module. `DownloadManager` can reorder the queue, cancel all and delete a
  work's folders, and `DownloadUsageScanner` measures each download folder.
- `:source-local` reads through `LocalFile` so the picked folders (storage access trees) and
  `files/local` share one code path; zips stream from the tree. The app caches each tree's listing.
- `:core:extension` reads and stores extension source preferences and LNReader plugin settings under
  the same keys the sources use. The `local_source_folders` preference stores picked folders.
- New `:feature:browse` module, and `DownloadManager.deleteChapter` deletes one downloaded chapter
  that is no longer queued. The extension loader reads J2K's `show_nsfw_source` key.
- `SourceChapterSync` writes a source's chapter list in one transaction per work: new chapters get
  staggered fetch dates, changed ones keep their reading state, and missing ones are deleted with
  their history. `LibraryUpdater` picks works with J2K's category and skip rules and, when
  cancelled, returns only the works that finished. New read-only update queries; no schema change.
- `:core:domain` holds the library update contracts (source reads, chapter sync, request, progress
  and report), so the sync, the update engine and the worker can be built and tested apart.
- The Compose stability check treats `LibrarySorting` as stable, since it holds only an enum and two
  booleans; the library sort sheet failed the CI check without it.
- `LibraryEditingRepository.custom` edits a work's overrides and custom cover in one transaction.
  Values equal to the source fall back to it, a cover over 4 MiB is refused before any write, and a
  row left empty is deleted. No schema change; the library stream also watches the custom tables.
- Bulk read marks run as one `setWorkChaptersRead` update per work inside one transaction, and keep
  each changed chapter's old state so Undo restores it. No schema change.
- The library's bulk edits moved to `LibraryEditingRepository.bulk`. Setting categories for many
  works runs in one transaction and keeps each changed work's old categories and positions for Undo.
- Removing many works from the library runs in one transaction and keeps their categories, so Undo
  puts them back in the library where they were.
- `LibraryDownloads` is the library's port into the download queue; the app implements it with
  `DownloadCoordinator`, skipping local works and filtered-out chapters.
- Deleting a category returns it whole (id, order, settings, works and their positions), so Undo
  restores it with the same id and the preferences that name it keep working. New categories record
  when they were added, and renames record when they changed. Two new queries, no schema change.
- Category names are unique per tab ignoring case, as in J2K: "reading" can't be created next to
  "Reading", while a category can still change the case of its own name.
- `CoverImage` skips the crossfade in previews and screenshot tests, so covers are captured fully
  drawn instead of halfway through the fade.
- `RecentsRepository` reads the J2K Recents data: the reading history with custom titles and
  chapters the source no longer lists, the chapters library updates fetched, the next unread chapter
  of each work, library works by the date they were added, and removing all of a work's history. The
  queries only read and delete, so the schema stays at version 4.
- The Recents state follows J2K's mix of activity: the chapter to continue after the last one read,
  the first chapter of the newest update and the first unread chapter of a new addition, newest
  first. Grouped, it keeps J2K's 25 newest with 4 new chapters, up to 9 rows with reading and 4
  additions; the flat list and searches page through all of them.
- New `:feature:recents` module (replaces the empty `feature/history` and `feature/updates`
  folders). Its History state groups the reading history as J2K does: by day, by rolling week ending
  today, by series or not at all, offers the next unread chapter in place of a read one, and filters
  by the Manga/Novel chip and the search.
- App navigation tests seed a novel for the novels tab and give each library entry its own
  ViewModel, as the app graph does.
- The release APK budget rises from 17408 KiB to 19456 KiB. The universal APK reached 17431 KiB once
  the library moved to the Material 3 Expressive grid; `docs/references/performance.md` records the
  measurement.
- App navigation tests find library entries by the description that TalkBack reads, since grid items
  no longer expose their title as text. The library route sets its media kind in a keyed side effect
  instead of a coroutine.
- The library state keeps only its sections. The flat row list that the old screen drew is gone, so
  a library update builds one list instead of two.
- The CI secret scan reads only the history of the checked-out commit. It used to scan every fetched
  branch, including the old J2K `master` history, and failed on every run of `next`.
- The product spec and the task plan are now versioned in the repository (today
  `docs/product-specs/`, indexed by `docs/product-specs/spec-index.md`, and
  `docs/exec-plans/active/2026-12-18-pr1-parity.md`), and the spec adds an onboarding section for a
  new agent on another machine with repository and branch URLs, reference J2K commits, build
  environment, workflow rules and verification commands; private agent notes remain ignored in
  `.agents/docs/`.
- A handoff note (today part of `docs/exec-plans/active/2026-12-18-pr1-parity.md`) records the
  handoff after the 2026-12-16 interruption of the B2b, B4 and C1 subagents: published commits and
  gate results in `next`, the uncommitted local worktrees and what each one left unfinished, C1
  public APIs and risks, divergence ID ranges and the next tasks.
- SQLDelight schema v4 and repository APIs (`:core:database`, `:core:data`, `:app`): `Library.sq`
  adds the v4 `work` and `chapter` columns, `category.update_last_run`, the `merged_member`,
  `highlight`, `novel_plugin_storage` and `search_metadata` tables and the `merged_member`,
  `highlight`, `search_metadata`, `history(last_read DESC)` and `tracking(work_id)` indexes; `3.sqm`
  migrates v3 to v4 and the production `AndroidSqliteDriver` enables foreign keys. `:core:data`
  extends the work, category, chapter, history, tracking, highlight, merged-member and snapshot
  records and adds transactional repository APIs for categories, chapters, history (recent history
  applies its limit in SQL), tracking, merges, highlights, plugin storage (key/value limits, 4096
  active keys per plugin, reserved-key filtering and `expires > 0` expiry semantics matching
  `NovelPluginStorage`), search metadata and statistics. `LibraryRepository.fullSnapshot` and
  `restore` in `:core:data` cover the new columns, highlights and merged members; restore records
  missing chapters, missing merged members and self-merges as ignored issues, and keeps the local v4
  fields of an existing work until A4 extends the `.tachibk` codec. The legacy `.tachibk` encoder
  and decoder still do not carry the v4 fields, highlights or merged members (A4). Tests: 34 net new
  JUnit tests (36 in the new or expanded test files) cover migration from v1/v2/v3 with foreign keys
  enabled, the new repositories, indexes, composite foreign-key cascades, plugin storage limits and
  expiry, restore idempotency and rollback on failed statements; `verifyMainTachiDatabaseMigration`
  passed on 2026-12-16 and the full gate passed on 2026-12-16 (log
  `/tmp/opencode/a1-minor-gate-final.log`).
- Backend review follow-ups (`:app`, `:feature:reader:shared`, `:core:download`, `:source-local`):
  `AppReaderContentLoader` is the single owner of novel-text caching; its NETWORK prefetch delegates
  to `networkNovelText`, which reads/writes the origin-keyed cache and dispatches local id 0 or
  remote, while a DOWNLOADED prefetch reads `offline.novelText` to verify the artifact and caches
  only a ready result; `RemoteReaderContent.loadText` only fetches and parses.
  `NextChapterPreloader` logs failures only for the current request generation. `CbzArchive.decode`
  shares one 8 KiB buffer across entries and pre-sizes retained output from the declared size
  bounded by `minOf(limits.maxEntryBytes, 64 KiB)`; `EpubArchive` KDoc states streams are raw and
  callers apply bounds. Tests: `CbzArchiveTest` (16, backslash basenames/counting, empty/1-byte
  archives and a truncated archive failing in ZIP parsing), `OfflineChapterReaderTest` (17, direct
  `readMangaPage(expectedPageCount)` mismatch/match for directory and archive),
  `AppReaderContentLoaderTest` (20, including a local-source EPUB `prefetchNovelChapter(NETWORK)`
  test that deletes the EPUB after prefetch and asserts cached `novelText`) and
  `OfflineReaderContentTest` (13) with one shared `UnconfinedTestDispatcher`. Full gate passed on
  2026-12-16 (BUILD SUCCESSFUL in 19s, log `/tmp/opencode/gate-local-novel-prefetch-final.log`; 1108
  tests, 0 failures, 1 pre-existing skipped). On a Moto G53 (`moto_g53_5G`) on 2026-12-16 the
  rebuilt debug APK opened `Offline CBZ` from `Page 1 of 2` to `Page 2 of 2`, and the real LNReader
  plugin `eternalune` 2.5.0 opened Chapter 59 of `To the Lover Who Will Betray Me` with real text
  and Next chapter opened Chapter 60 with real text, without a fatal exception.
- Device measurements on a Motorola moto g53 5G (Android 14, debug `ecc4b480c`) with synthetic local
  fixtures: migration `MOVE` median plan/apply was 240.929/47.004 ms for 197 chapters and
  519.779/240.657 ms for 1315 chapters. Warm reader open median was 254.878 ms (manga) and 229.800
  ms (novel); chapter switch median was 174.970 ms (manga) and 156.000 ms (novel). Timing logs were
  temporary debug instrumentation, removed before the commit; results and method are in
  `docs/references/performance.md`.
- CI and build hardening from `grafana-android`: Gradle resolves Maven Central artifacts from
  Google's mirror first and keeps Central as fallback, and retries 429/5xx answers with a longer
  exponential backoff; `checkComposeStability` now depends on every Kotlin compilation and CI passes
  `-Ptachi.composeReports=true`; the new shell job runs ShellCheck, shfmt and bats on the CI scripts
  and hooks; `.github/scripts` uses strict bash style with tests, `decode-keystore.sh --optional`
  lets nightly fall back to the debug key, and nightly cancels an older run on a new push. APK size
  budget is unchanged.
- Schema 3 migration (`2.sqm`, v2 to v3) adds `work_custom_info` and `work_custom_genre`;
  `LibraryMigrationTest` migrates v1 to v3 and v2 to v3, and `verifyMainTachiDatabaseMigration`
  passes. Backup restore writes both tables and keeps the 4 MiB cover cap enforced by the schema
  check.
- Manual WebView screen in `:feature:webview` (`WebViewScreen`, `WebViewContent`,
  `WebViewViewModel`): JavaScript and DOM storage enabled, shared app cookies, loading indicator,
  title from the page, load-failure message and Close action. A debug-only `DebugWebViewActivity`
  opens it for a URL; source login and challenge retry hooks are not connected yet. On a Samsung
  SM-A546E (Android 16) on 2026-12-15 the debug activity loaded `https://example.com/` (title
  "Example Domain", rendered page) and an unreachable host showed the load-failure message.
- Device measurements on a Samsung SM-A546E (Android 16) on 2026-12-15 with the debug build
  `2ff3cc4e4`: startup median 1293.5 ms cold and 49.5 ms warm; PSS 134 MiB on the start screen, 194
  MiB on the library, 149–187 MiB in the readers; frame P99 34 ms scrolling the library, 11 ms
  scrolling the novel reader and 13 ms swiping manga pages. See `docs/references/performance.md`.
- Module `:core:testing` holds the JUnit Jupiter `MainDispatcherExtension` used by ViewModel
  coroutine tests; it depends on the JUnit BOM shared with the Android modules.
- Debug `FETCH` receiver action fetches a URL with the app client and logs the status, length, title
  and whether a `cf_clearance` cookie exists.
- Debug builds include `:source-novel-plugins` and a `QUICKJS` receiver action (`DebugNovelProbe`).
  On a Samsung SM-A546E (Android 16, arm64) on 2026-12-14 it loaded `libquickjs.so`, the bundled
  `runtime.js`, ran a plugin that parsed HTML with Cheerio and fetched `https://example.com/` over
  HTTPS (title "Example Domain", 577 chars).
- `AndroidNovelWebviewFetcher` in `:source-novel-plugins`: hidden WebView page loader for LNReader
  plugins, same origin only, optional wait selector, settle delay and timeout, one page at a time.
  On a Samsung SM-A546E (Android 16) on 2026-12-15 the debug `QUICKJS` probe called
  `fetchViaWebview("https://example.com/")` through it and returned the rendered page (title
  "Example Domain", 1974 chars of outer HTML). `AndroidNovelWebviewFetcherTest` covers origin
  checks. The app does not open the manual WebView screen yet.
- `RealLegacyBackupTest` restores a backup that the J2K debug app wrote on a Samsung SM-A546E (set
  `TACHI_J2K_BACKUP`; skipped without it). Result on 2026-12-14: 33 entries, 1 category, 3419
  chapters, 27 history rows and 34 tracks restored with 0 ignored items, and an export followed by
  an import gave the same counts. The file is not in the repository.
- Module `:core:download` registered with `tachi.kotlin.jvm` and no external dependencies; stores
  files behind `DownloadStorage` with a `java.io.File` implementation.
- Shared library core: SQLDelight schema for works and chapters, `LibraryRepository`, and import and
  export of the J2K backup envelope. Manga and novel positions are separate types over one table.
  Schema 2 migration (`1.sqm`, v1 snapshot `1.db`) adds work metadata, genres, categories,
  memberships, history and tracking; `LibraryMigrationTest` restores a v1 database. Roundtrip,
  validation, idempotency and injected Nth-write failure tests cover the restore; 11 JVM tests. A
  real J2K backup is covered by `RealLegacyBackupTest` and the Library screen import.
- Modules `:source-api`, `:core:network` and `:source-novel-plugins` registered, with the OkHttp,
  jsoup, Injekt, RxJava 1, androidx.preference and quickjs-kt dependencies the extension ABI needs.
  Injekt resolves from JitPack, limited to `com.github.mihonapp`.
- detekt skips generated sources under `build/generated`.
- `:source-api`: host side of the extension ABI, from the J2K sources plus the tachiyomix 1.7
  additions. `ExtensionAbiContractTest` checks 237 member references taken from 15 real Keiyoushi
  APKs. Not run against a real extension on a device.
- Extension host classpath and release keep rules: `:source-api` now provides
  kotlinx-serialization-json-okio and okio directly, and `source-api/consumer-rules.pro` with
  `app/proguard-rules.pro` keeps the host API and the libraries all 15 sampled Keiyoushi APKs
  resolve from the host (Kotlin stdlib, coroutines, serialization, OkHttp/Brotli/Zstd, Okio, jsoup,
  RxJava, androidx.preference, Injekt, quickjs). `ExtensionClasspathContractTest` fails when one of
  those libraries leaves the host classpath. Not run on a device.
- `:core:network`: OkHttp client with DNS-over-HTTPS (8 providers), a cookie jar, Cloudflare
  handling through a `ChallengeSolver` interface, an optional FlareSolverr interceptor and rate
  limiting, ported from J2K. Verified with MockWebServer and Robolectric; no real DNS, Cloudflare,
  FlareSolverr or device run.
- `:core:extension`: extension loader (ext-lib 1.3 to 1.7), trust check that needs every signer
  trusted, private install, and a source registry that serves APK extensions and LNReader plugins
  through one `Source` interface. Verified with unit tests and Robolectric; no dex load, install or
  run on a device. A harness run on a Samsung SM-A546E (Android 16) read the signatures of 15 real
  Keiyoushi APKs and loaded 10 of them with their sources; the other 5 need `Application` and
  `NetworkHelper` in Injekt, and the network run was not possible outside an app process.
- `:core:extension`: parser for the three repository index formats (legacy JSON, `repo.json`
  pointer, protobuf, with optional gzip capped at 32 MiB), newest-copy and update/obsolete rules. A
  real Keiyoushi `index.pb` gave 1728 extensions in a one-off run; the fetch, install and package
  receiver are not written yet. An empty repository list yields no statuses, so a failed fetch no
  longer marks installed extensions obsolete.
- `:core:extension`: `ExtensionRepoClient` fetches the repository indexes at the same time, retries
  a bare base URL at `/repo.json`, follows `repo.json` and legacy pointers (at most 4 in a row) and
  caps each body at 32 MiB. A failing repository is reported and does not stop the others. Verified
  against MockWebServer; not run against a real repository from a device.
- `:core:extension`: APK installer (OkHttp download with size cap, APK verification, system
  `PackageInstaller` and private install), `ExtensionManager` state flows with a package change
  receiver, library compatibility classes, update notification rules and load-failure recovery. Unit
  tests only: the system installer and the receiver have no test and no device run, and nothing is
  wired into the app yet.
- Extension recovery closed: `ExtensionManager` applies `ExtensionLoadRecovery` and calls
  `PrivateExtensionStore.rollback` after a failed private update; a rollback interrupted between its
  two moves restores `.prev` on the next load. `ExtensionStartup` logs any exception from extension
  loading without swallowing cancellation. `LibCompatFeature.AppInfo` records the ext-lib 1.3
  `AppInfo` API from the official stub. Verified by JVM tests; no device run.
- Extensions wired into `:app`: Metro bindings, repository list and trust decisions in
  SharedPreferences (default repository: Keiyoushi), package change receiver and background load at
  start, WorkManager check every 12 h with a notification once per package and version. Private
  installs keep the previous copy for rollback, and the installer reloads the package after trust.
  Manifest adds `REQUEST_INSTALL_PACKAGES`, `UPDATE_PACKAGES_WITHOUT_USER_ACTION` and
  `POST_NOTIFICATIONS`. Verified by JVM tests and `assembleDebug`; not run on a device. No runtime
  prompt for the notification permission yet, so Android 13 and later shows none.
- Install confirmation: when the app is in the background, `SystemExtensionInstaller` posts a
  notification that opens the system confirmation, and an install that nobody confirms ends after 5
  minutes (`ConfirmationTimeout`). A blocked unknown-sources install maps to
  `UnknownSourcesNotAllowed`. Checked on a Samsung SM-A546E (Android 16) with a real Keiyoushi
  extension: confirmation from the notification, install and reload worked. The app has no screen
  yet that sends the user to the unknown-sources setting.
- Debug builds ship `DebugExtensionReceiver`, driven by `adb shell am broadcast`, to run refresh,
  trust, install and a popular-titles call without a UI. On the same device the Keiyoushi index
  (1728 extensions) loaded, MangaDex (62 sources) loaded and returned 20 popular titles.
- `:source-local`: local source for folders, CBZ, ZIP and EPUB with path, size and XML limits. RAR
  and CBR read through junrar 8.0.0, as in J2K. Verified with generated fixtures and an `unrar`
  check of the RAR fixture; no device or SAF run.
- `:source-novel-plugins`: LNReader plugin runtime ported from J2K, with per-plugin cookies, a
  public-only network policy and size and time limits on the JS bridge. Verified offline with 13
  recorded plugin fixtures; not run in a WebView or on a device.
- Custom ktlint ruleset `tachi` in `:tools:ktlint-rules`. `ktlintFormat` now inserts the blank lines
  from AGENTS.md "Readability" rules 1 to 3. `ktlintCheck` also reports class members out of order
  and overloads that are not adjacent. Verified by 13 rule tests and a probe file in `:core:domain`.
- New project on an orphan `next` branch: Kotlin 2.5, AGP 9.5, Gradle 9.9, minSdk 29, targetSdk 37.
- Convention plugins in `build-logic` and a version catalog. Metro for dependency injection, without
  KSP or kapt.
- ktlint, strict detekt with compose-rules, Android Lint with compose lint checks, and dprint.
- JVM tests: JUnit Jupiter, Robolectric Compose UI tests and Roborazzi screenshot tests.
- Performance layers: Compose stability check and APK size budget in CI, kotlinx-benchmark
  microbenchmarks, Macrobenchmark startup and frame tests, baseline profile generation.
- Placeholder folders for the manga and novel readers, entry details, extensions, downloads,
  tracking, backup, migration, WebView, local source and LNReader novel plugins.
- Anti-slop policy in AGENTS.md. Comments that only restated the code were removed, and detekt no
  longer requires KDoc on every public class and function.
- `quality` runs detekt with type resolution, so the coroutines rules (`InjectDispatcher`,
  `SuspendFunSwallowedCancellation`) run. The plain `detekt` task skipped them.
- Agent skills for Kotlin style, coroutines, architecture, Compose performance, testing and
  benchmarking, written from the Kotlin and Android guides.
- Git hooks through prek, GitHub Actions CI, and nightly and release workflows that stay disabled
  until Tachi has its own repository.
