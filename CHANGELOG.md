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

### Removed

- FlareSolverr, vertical writing for novels and Firebase telemetry.

### Fixed

- Covers are fetched with their source's own client and headers, so sources that refuse a plain
  request show their covers again.
- Downloads limited to Wi-Fi say there is no Wi-Fi, on the queue and in the notification.
- A cover's placeholder title no longer shows through as a page fades, and a returning search cover
  comes back as dim as it was, with no pale slot under it.
- Details: the chapter rows, header and gaps follow the app's density setting.
- Migration: the gaps on its screens follow the app's density setting.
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
- Details: series of newer extensions, which failed with "must not be called concurrently", load
  their description, tags and chapters.
- What you read goes into the history, statistics and Continue reading again.
- Chapters of MangaDex download again.
- Downloads limited to Wi-Fi say when there is none.
- Manga reader: a tall narrow page is centered in the paged modes instead of stuck to the right.
