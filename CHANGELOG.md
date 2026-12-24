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
- Settings by topic, with a search, themes that switch between light and dark by themselves, a
  density control and app lock.
- Automatic backups, statistics, widgets, launcher shortcuts and an updater inside the app.
- Tablets and foldables: two panes that keep clear of the hinge.

### Changed

- Covers travel between the library, the details and the full cover, and every animation follows the
  animation speed setting.
- Rows, gaps and headers follow the density setting, with J2K's sizes by default.
- Tracking: a compact sheet in the cover's colors changes every value in place and offers the
  trackers you are not logged in to.
- Settings: the icon of each section has the same room on its four sides.
- Extensions, stores, sources, downloads and migration: shorter rows, so more fit on the screen.

### Removed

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
