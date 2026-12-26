# Changelog

All notable changes to Tachi are recorded here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## Unreleased

One line per change that a user would notice.

### Added

- A new app on the `next` branch, rebuilt with Compose and Material 3 Expressive, that follows
  TachiyomiJ2K in behavior and layout and restores its backups.
- Novels: LNReader plugins, a novel reader with its own themes, fonts, search, highlights and text
  to speech, and EPUB, HTML and text files from the local source.
- Library: J2K's layouts, badges, filters, dynamic groups and search terms, with separate series
  types and a sheet of display options.
- Recents: grouped view, history, updates and an Upcoming calendar of predicted releases.
- Browse: Tachiyomi extensions and novel plugins from repositories, source categories, saved
  searches and a global search across manga and novels.
- Details: J2K's cover-colored page, merged sources, suggestions, notes, and an editor that fills in
  details and volume covers from trackers.
- Manga reader: paged, vertical and long strip modes, double and split pages, smart backgrounds,
  color filters and a sheet with per-series settings.
- Downloads: a queue that can be reordered, automatic downloads and EPUB export.
- Trackers: J2K's services plus MangaBaka, with progress in both directions.
- Migration, single and in batch, with an online search and a pre-migration step.
- Chapter numbers read from the chapter names when a source sends none, so merged sources and
  trackers match them.
- Settings by topic, with a search, themes that switch between light and dark by themselves, a
  density control and app lock.
- Automatic backups, statistics, widgets, launcher shortcuts and an updater inside the app.
- Tablets and foldables: two panes that keep clear of the hinge.

### Changed

- Pages and sheets open and close with J2K's own motion, and every animation follows the animation
  speed setting.
- Browse: extensions, repositories and migration are tabs of the screen instead of a sheet.
- Details: J2K's proportions, and more room between the covers of the library grid.
- The font of the app reaches the crash screen, and novels until another font is picked for them.
- Rows, gaps and headers follow the density setting, with J2K's sizes by default.
- Tracking: a compact sheet in the cover's colors changes every value in place and offers the
  trackers you are not logged in to.
- Details: picked chapters are handled in one bar at the bottom, in the cover's colors, over a more
  compact chapter list; the description and tags unfold without a jump.
- Details: the full cover shows the trackers' covers under it, and a tap on one replaces the cover.
- Details: the button that continues reading can be dragged to either side or the center, and the
  list ends at the last chapter.
- Readers: a chapter that fails can be left for the next one, and a broken page offers a retry
  without closing the chapter.
- Readers: an error of the source shows what the source said and offers its page in the WebView.
- Readers: manga and novels share the same bars, menu, chapter list with bookmarks and settings
  sheet; novels show the page or percent read and go on to the next chapter with a swipe.
- Merged entries: pick several results at once, drag the sources into order, see how many chapters
  each gives, and unmerge back to every entry with what was read.
- Settings: the icon of each section has the same room on its four sides.
- Extensions, stores, sources, downloads and migration: shorter rows, so more fit on the screen.
- Every screen uses the same section titles, margins, cards, choice dialogs, marked rows and sheet
  headers, the download queue included, and rows of chips fade at the edge.

### Removed

- The chapter search of Details.
- FlareSolverr, vertical writing for novels and Firebase telemetry.

### Fixed

- Details: series of newer extensions, which failed with "must not be called concurrently", load
  their description, tags and chapters.
- What you read goes into the history, statistics and Continue reading again.
- Chapters of MangaDex download again.
- Covers are fetched as their source asks for them, so those that refuse a plain request show again.
- Downloads limited to Wi-Fi say when there is none.
- Manga reader: a tall narrow page is centered in the paged modes instead of stuck to the right.
- The page behind the reader no longer jumps as the system bars come and go.
- Manga reader: no white screen between chapters in a dark theme.
- Downloaded chapters that name a translation group open without internet and move with a migration.
- Browse shows the icons of the installed sources at once, also offline.
- Library: a search with no results no longer blames filters that are off.
- Details: the message of a failed refresh leaves after a few seconds.
- Screens open, close and scroll with fewer dropped frames.
- Without a connection, Details, sources and the global search say so instead of a raw server error.
- No pale strip under the bottom bar with three-button navigation, and the system's icons follow the
  app's theme.
- Library and sources: the covers of a row have one size and their titles line up.
- Restoring a backup in Settings no longer crashes the app when it ends.
- Extensions: the list no longer crashes when an extension is installed or trusted while it is open.
- Trackers: a slow answer no longer crashes the app.
- Browse: a large font no longer cuts the names of the sheet's tabs.
- Browse: closing the extensions sheet brings the bottom bar back, and nothing shows behind the
  system's buttons.
- Downloads: long chapters saved as CBZ no longer run out of memory, and one group's chapter is no
  longer taken for another's.
- Downloads: a folder you picked also stops when the phone is short of space.
- Updating from J2K or restoring a backup keeps the categories you chose to update and download,
  instead of pointing at others.
- Library: a category keeps its own layout when you rename, move or sort it.
- Downloads: a missing folder or a full disk is explained in plain words.
- Merged titles: the cover and its color load right away after a restart.
- Downloads: after choosing another folder, a button restarts the app to use it.
- Downloads: a missing folder is said once for each source, with a button to choose another.
- History: novels show how much was read instead of pages left.
- Details: chapters already on the phone no longer look as if they had just been downloaded.
- The tabs of the bottom bar no longer swap icons when the Novels tab appears.
- Browse: the sheet shows its whole tabs with a large font.
- Library: badges no longer hang in the air while a cover flies back to its place.
- Descriptions: names written between angle brackets are no longer lost.
- Browse: rotating the phone or changing the theme with the sheet open no longer closes the app, and
  a tap on Browse closes the sheet.
- Page changes: no gray shadow is left where a floating button or search bar was.
- Readers: nearly blank pages, very thin pages and dates in chapter titles no longer crash them.
- A link or file with no app to open it says so instead of crashing the app.
- Local EPUB: a book that cannot be read keeps its chapters and history.
- Library: the category selector no longer stops halfway behind the three-button navigation.
- The cover follows the back gesture instead of landing ahead of it.
- A downloads folder the app lost access to no longer closes the app: chapters are read from the
  source.
- The open Browse sheet follows the back gesture.
- The manga reader no longer closes the app on a page too large for Android to draw.
- Merged sources: a change shows on the page without a refresh, and its web page and share link open
  the source the details come from.
- Backups: large libraries are backed up, categories keep their entries, and an automatic backup
  that is interrupted no longer pushes a good one out.
- Trackers: logging in and searching Kitsu no longer crash the app on Android 10 to 12.
- Extensions: one with broken code no longer crashes the app or keeps the others from loading.
- Novels: chapters with only a picture, such as a cover, open, and old EPUB files keep their
  accents.
- The app opens and works on a phone whose WebView is missing or being updated, and no longer closes
  when Android ends a web page.
- Restoring a backup keeps the number of a chapter 0.
- Manga reader: the text between chapters of a long strip is no longer black on black.
