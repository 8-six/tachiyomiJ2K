---
id: j2k-divergences
type: reference
status: active
scope: repo
updated: 2026-12-23
---

# Divergences from J2K

Tachi keeps parity with TachiyomiJ2K (`Jays2Kings/tachiyomiJ2K`, local copy
`tachiyomiJ2K/app/src/main/java/eu/kanade/tachiyomi`). This file lists every place where Tachi
behaves differently on purpose, or does something J2K does not. Plugins and extensions that work in
J2K must keep working. A change that removes a J2K ability is not allowed.

Add an entry in the same commit as the change. Each entry has the same fields:

- **J2K**: what J2K does, with a file reference. "Not re-checked" means the claim was not compared
  with the J2K source.
- **Tachi**: what Tachi does.
- **Why**: the defect, risk or constraint.
- **Evidence**: the commit and the test. A test is not a device run unless the entry says so.
- **Risk**: what a user or an extension author can notice.

| ID    | Module               | Summary                                                                                      | Kind        |
| ----- | -------------------- | -------------------------------------------------------------------------------------------- | ----------- |
| D-01  | core:extension       | A user trust decision counts only when every signer is known or trusted                      | security    |
| D-02  | core:extension       | A multi-signer package teaches no signer                                                     | security    |
| D-03  | core:extension       | A private update that changes the number of signers is rejected                              | security    |
| D-04  | core:extension       | Private installs run one at a time                                                           | correctness |
| D-05  | core:extension       | A NaN lib version is rejected                                                                | correctness |
| D-06  | core:extension       | Content warning level 2 marks an extension NSFW                                              | feature     |
| D-07  | core:extension       | Any exception from a source class is a load failure, not a crash                             | correctness |
| D-08  | core:extension       | The source language is read inside the load guard                                            | correctness |
| D-09  | core:extension       | The source registry looks up by id in constant time                                          | performance |
| D-10  | core:extension       | Novel plugin page count is capped at 1000                                                    | security    |
| D-11  | core:extension       | Novel plugin covers load only over http, https or data                                       | security    |
| D-12  | source-novel-plugins | A timeout cancels the plugin's HTTP calls                                                    | correctness |
| D-13  | source-novel-plugins | The network policy also applies to WebView requests                                          | security    |
| D-14  | source-novel-plugins | Bytecode cache cleanup matches whole plugin ids                                              | correctness |
| D-15  | core:network         | A response cannot store a cookie for another domain, or a secure cookie over http            | security    |
| D-16  | core:network         | Invalid characters in a user agent are replaced                                              | correctness |
| D-17  | core:network         | A FlareSolverr user agent with invalid characters is ignored                                 | correctness |
| D-18  | source-local         | EPUB comic pages marked non-linear are included                                              | parity fix  |
| D-19  | source-local         | A `#` in a file name or a section path resolves correctly                                    | correctness |
| D-20  | source-local         | Title de-duplication runs after the filter                                                   | correctness |
| D-21  | source-local         | EPUB dates outside the epoch millisecond range are dropped                                   | correctness |
| D-22  | source-local         | Percent decoding accepts ASCII hex digits only                                               | correctness |
| D-23  | core:extension       | An empty index body is an error                                                              | correctness |
| D-24  | core:extension       | A failed repository fetch marks nothing obsolete                                             | correctness |
| D-25  | core:extension       | An extension that returns to a repository is no longer obsolete                              | correctness |
| D-26  | core:extension       | A malformed lib version skips one index entry                                                | robustness  |
| D-27  | core:extension       | The index parser accepts string source ids and caps gzip output                              | robustness  |
| D-68  | core:extension       | LNReader plugins are installed and loaded through a bounded store and manager                | feature     |
| D-71  | core:preferences     | Beta build type default differs; object prefs stay raw JSON strings                          | correctness |
| D-72  | core:designsystem    | Theme presets are contrast-tested Kotlin color schemes                                       | correctness |
| D-73  | core:ui              | CoverPalette derives HSL schemes from AndroidX Palette swatches                              | correctness |
| D-74  | core:backup          | Backup preferences use typed batched stores, J2K conversions and privacy gates               | correctness |
| D-75  | core:backup          | Merged members and highlights restore against stored chapters with reports                   | correctness |
| D-76  | core:data            | Legacy import maps manual order and reports gaps outside tachiyomi.db                        | limitation  |
| D-77  | core:data            | Legacy import omits novel_plugin_storage entries                                             | limitation  |
| D-78  | app                  | App language uses platform locale APIs and manual recreation below API 33                    | platform    |
| D-79  | app                  | Compose shell uses Navigation 3 and a shared nested-scroll bar controller                    | feature     |
| D-80  | app                  | Legacy import prompt dismissal is stored in a Tachi-only preference key                      | feature     |
| D-81  | app                  | Legacy import dialog is localized with typed errors and a manual event                       | feature     |
| D-82  | core:data            | Library sorts add author, artist, source and random criteria beyond J2K                      | feature     |
| D-84  | core:data            | Per-category manual order is stored in work_category.position                                | feature     |
| D-85  | core:data            | zh-Hans and zh-Hant tags classify as manhua despite J2K case mismatch                        | correctness |
| D-96  | feature:library      | Library sort persistence adds Tachi codes 8-11 and remove articles                           | correctness |
| D-97  | feature:library      | Tags, source, language and tracker library filters stay session-only                         | limitation  |
| D-98  | feature:library      | Search suggestion persists but search history is session-only                                | limitation  |
| D-99  | feature:library      | Publication and tracking collapse keys use stable enum names                                 | correctness |
| D-100 | feature:library      | Active filters and search can hide empty categories and reset selection to All               | feature     |
| D-101 | feature:library      | Library badge has no flag for five languages                                                 | limitation  |
| D-102 | feature:library      | Library filters open in a modal sheet with wrapped groups and an always-shown tracked filter | feature     |
| D-103 | feature:library      | The group-by sheet always offers tracking status and replaces the filter sheet               | feature     |
| D-105 | feature:library      | The header sort sheet has four more sorts                                                    | correctness |
| D-106 | feature:library      | Library search shows recent searches and avoids J2K tag-pair hint hang                       | feature     |
| D-107 | feature:library      | Library drag reorders real categories only; default category keeps its sort                  | feature     |
| D-108 | feature:recents      | History swipe removes the read date with Undo instead of marking the chapter read            | feature     |
| D-109 | feature:recents      | Recents swipe removes history on reading rows and marks other rows read                      | feature     |
| D-86  | core:download        | Download queue persists task snapshots and schedules by source and page limits               | reliability |
| D-87  | core:download        | A corrupt queue file is logged and left untouched instead of dropped                         | reliability |
| D-88  | core:download        | Removal and cleanup only touch paths recorded in DownloadIndex                               | safety      |
| D-89  | app                  | Download storage uses a granted SAF tree or the internal files/downloads folder              | correctness |
| D-90  | app                  | Real chapter sources bridge suspend APIs, localize novel images and cap file bytes           | correctness |
| D-91  | app                  | Downloads run through a unique WorkManager worker with network guard and basic notifications | reliability |
| D-92  | app                  | Tall image splitting serializes full-bitmap splits and keeps the original on failure         | robustness  |
| D-28  | all                  | minSdk 29 and ext-lib 1.7                                                                    | platform    |
| D-260 | core:extension       | A removed repo.json or legacy index falls back to index.pb                                   | correctness |
| D-261 | feature:browse       | The Browse sheet has a Repositories tab                                                      | feature     |
| D-262 | core:designsystem    | A compact scale under Material's own sizes                                                   | feature     |
| D-270 | feature:settings     | Settings sections follow what belongs together, not the J2K order                            | feature     |
| D-271 | feature:settings     | One theme picker sets the light and the dark theme together                                  | feature     |
| D-272 | feature:settings     | Contrast, palette, corners and density are folded under Advanced appearance                  | feature     |
| D-273 | feature:settings     | Downloads and storage each have their own settings page                                      | feature     |
| D-274 | feature:settings     | App update settings are on the About page                                                    | feature     |
| D-275 | feature:recents      | Recents has a calendar of predicted releases                                                 | feature     |
| D-276 | feature:recents      | The Recents modes share one page and cross-fade their lists                                  | feature     |
| D-320 | core:ui              | The novel color dialog shows the page and warns about low contrast                           | feature     |
| D-321 | feature:settings     | Imported novel fonts are listed and deleted in Settings too                                  | feature     |
| D-300 | feature:browse       | A limited global search says so, and a search intent can name a source                       | feature     |
| D-301 | source-local         | An edit of a local title is kept in the database and copied to its files                     | feature     |
| D-322 | feature:settings     | Settings search leaves out the webhook address and the download size                         | security    |
| D-323 | core:download        | Refreshing the download cache reports a result and keeps an unreachable index                | correctness |
| D-290 | feature:tracking     | Trackers are read again when their sheet opens                                               | feature     |
| D-291 | feature:tracking     | The editor of all trackers opens from the tracking sheet                                     | feature     |
| D-292 | app                  | A stopped restore keeps nothing                                                              | safety      |
| D-293 | app                  | The MIUI warning shows when the file is picked                                               | feature     |
| D-310 | feature:downloads    | The queue groups by source inside its status sections                                        | feature     |
| D-311 | feature:library      | The filtered library splits manga and novels and shows works without a value                 | correctness |
| D-312 | feature:library      | The search builder is a bottom sheet with a labeled Optional chip                            | feature     |
| D-330 | feature:manga        | The two-pane details color the bar                                                           | ui          |
| D-340 | feature:library      | The open filter drawer shows every filter; there is no second filter sheet                   | ui          |
| D-342 | core:data            | Deleting a parent category clears its subcategories' parent                                  | correctness |
| D-343 | core:ui              | The search card is lighter than the background on pure black                                 | ui          |
| D-344 | feature:library      | The header actions stay in the search card                                                   | ui          |
| D-345 | app                  | Safe Browsing stays on for pages opened in the app                                           | limitation  |
| D-346 | core:ui              | "New category" in the category dialogs asks only for a name                                  | ui          |
| D-347 | core:data            | Subcategories are listed right after their parent                                            | ui          |
| D-348 | feature:library      | The grid size text only counts the columns of the screen as it is                            | ui          |
| D-350 | feature:reader:manga | A spread's two pages keep clear of a fold                                                    | ui          |
| D-351 | feature:manga        | The details page shows the chapters before the details arrive                                | ui          |
| D-360 | app                  | The notification permission is asked from the app shell, with a toast on refusal             | feature     |
| D-361 | app                  | cubari.moe links are opened by the Cubari extension                                          | limitation  |
| D-362 | core:ui              | Every empty state shows an icon, and every confirmation dialog a title and a verb            | ui          |
| D-363 | core:ui              | Library and chapter selection share one rounded bar                                          | ui          |
| D-364 | core:ui              | Every bottom sheet opens with a title or a tab row                                           | ui          |
| D-365 | core:designsystem    | Component motion uses the Material standard scheme                                           | ui          |
| D-370 | feature:reader:manga | The reader sheet leaves the tap zones to Settings                                            | ui          |
| D-371 | feature:manga        | A tag chip in Edit details is one target; Remove is in its menu                              | ui          |
| D-372 | feature:manga        | The suggestions row keeps its room, also when nothing is found                               | ui          |
| D-373 | feature:tracking     | With no tracker signed in, the tracking sheet offers each one's login                        | feature     |
| D-374 | feature:manga        | Genre tags travel between the folded row and the unfolded flow                               | ui          |
| D-375 | feature:manga        | A folded description keeps its line breaks                                                   | ui          |
| D-376 | core:ui              | A tapped cover moves into the details header and back                                        | ui          |
| D-377 | feature:manga        | The scroll bubble names one ten of chapters                                                  | ui          |
| D-378 | app                  | Updates install compiled                                                                     | feature     |
| D-379 | core:extension       | An extension that fails to load stays listed as installed                                    | feature     |
| D-380 | feature:reader:manga | No white before a page is read                                                               | ui          |

## core:extension

### D-01 A user trust decision counts only when every signer is known or trusted

- **J2K**: `ExtensionLoader.kt:353` marks a package untrusted only when `!isTrusted(pkgInfo,
  signatures) && signatures.any { !trustSignatures.contains(it) }`. `isTrusted` (`:485-488`,
  `TrustExtension.kt:12-18`) looks up `package:versionCode:lastSignatureHash`. So a package whose
  user-trusted key is its last signature loads even when its other signatures are unknown.
- **Tachi**: `ExtensionTrust` keeps the full signer list. A package is trusted only when the user
  trusted exactly that signer set, or every signer is already a trusted single signer.
- **Why**: a package signed by a trusted key and a second unknown key must not load as the trusted
  publisher.
- **Evidence**: `c62cfc884`, `ExtensionTrustTest`.
- **Risk**: an extension that is re-signed with an extra signer asks for trust again. Keiyoushi
  extensions have one signer.

### D-02 A multi-signer package teaches no signer

- **J2K**: `ExtensionLoader.kt:350-351` adds `signatures.last()` of an app-installed package to the
  known signers, so one signer of a multi-signer package becomes trusted alone.
- **Tachi**: trusting or installing a package with several signers trusts that set and adds none of
  its signers to the known single signers.
- **Why**: otherwise trusting one package signed by A and B would also trust any other package
  signed by B alone.
- **Evidence**: `02f402cec`, `ExtensionTrustTest`.
- **Risk**: none for single-signer packages.

### D-03 A private update that changes the number of signers is rejected

- **J2K**: `ExtensionLoader.kt:84` accepts a candidate when its signatures contain all signatures of
  the installed package, so extra signers pass.
- **Tachi**: `PrivateExtensionStore` also rejects the candidate when the signer count differs
  (`PrivateInstallRejection.SignerMismatch`).
- **Why**: Android refuses an update that changes the number of signers. The private store must not
  be weaker than the system installer.
- **Evidence**: `02f402cec`, `PrivateExtensionStoreTest`.
- **Risk**: an extension author who adds a signer must publish a new package name.

### D-04 Private installs run one at a time

- **J2K**: not re-checked.
- **Tachi**: the version check and the file move of a private install are one synchronized step.
- **Why**: without it, a slower install of an older version could replace a newer one after the
  check passed.
- **Evidence**: `02f402cec`, `PrivateExtensionStoreTest`.
- **Risk**: none.

### D-05 A NaN lib version is rejected

- **J2K**: not re-checked. The usual bounds test `v < MIN || v > MAX` is false for NaN.
- **Tachi**: `libVersion !in LIB_VERSION_MIN..LIB_VERSION_MAX`.
- **Why**: a manifest value of NaN would pass as a supported version.
- **Evidence**: `02f402cec`, `ExtensionLoaderTest`.
- **Risk**: none.

### D-06 Content warning level 2 marks an extension NSFW

- **J2K**: the ext-lib 1.7 key `tachiyomix.contentWarning` does not exist in J2K (lib range 1.3 to
  1.6). Not re-checked.
- **Tachi**: `tachiyomi.extension.nsfw == 1` or `tachiyomix.contentWarning == 2` sets `isNsfw`. Any
  level above 0 sets `hasContentWarning`.
- **Why**: lib 1.7 extensions mark NSFW with the new key. Level 1 means mixed content.
- **Evidence**: `02f402cec`, `ExtensionLoaderTest`.
- **Risk**: none.

### D-07 Any exception from a source class is a load failure

- **J2K**: not re-checked.
- **Tachi**: the loader catches `Exception` around the constructor and the factory, and unwraps
  reflection errors.
- **Why**: Kotlin has no checked exceptions, so a factory can throw an `IOException` that no
  signature declares. It must not crash the app.
- **Evidence**: `02f402cec`, `ExtensionLoaderTest`.
- **Risk**: none.

### D-08 The source language is read inside the load guard

- **J2K**: not re-checked.
- **Tachi**: `CatalogueSource.lang` is read in the same guard as the constructor.
- **Why**: the getter is extension code and can throw.
- **Evidence**: `02f402cec`, `ExtensionLoaderTest`.
- **Risk**: none.

### D-09 The source registry looks up by id in constant time

- **J2K**: `ExtensionManager.getPackageName` scanned every source per call. J2K 8-six fork already
  added an index (`ExtensionManager.kt:75-85`).
- **Tachi**: `SourceRegistry` builds one immutable snapshot per change, with a map by id. The first
  source for an id wins.
- **Why**: a lookup runs for every library entry, a change only on install.
- **Evidence**: `02f402cec`, `SourceRegistryTest`.
- **Risk**: none.

### D-10 Novel plugin page count is capped at 1000

- **J2K**: `NovelPluginManager` follows the `totalPages` value that the plugin reports. Not
  re-checked for a cap.
- **Tachi**: `NovelPluginSource.extraPageNumbers` stops at 1000 pages.
- **Why**: a plugin must not queue billions of calls.
- **Evidence**: `02f402cec`, `NovelPluginSourceTest`.
- **Risk**: a novel with more than 1000 pages of chapters lists the first 1000 pages only.

### D-11 Novel plugin covers load only over http, https or data

- **J2K**: the cover value from the plugin is used as is after a join with the site.
- **Tachi**: `NovelPluginSource.coverUrl` accepts http, https and data URLs. `//x` becomes
  `https://x`. `file://`, `content://` and any other scheme give no cover.
- **Why**: the plugin controls the value. A `file://` or `content://` cover would make the image
  loader read local files or the providers of other apps.
- **Evidence**: `254110cd7`, `NovelPluginSourceTest`.
- **Risk**: a plugin that returns a local cover shows none.

## source-novel-plugins

### D-12 A timeout cancels the plugin's HTTP calls

- **J2K**: not re-checked. `withTimeout` cannot end a call that blocks its thread in a socket read.
- **Tachi**: on timeout or close, `NovelPluginHttp.cancelInFlight` cancels every running call. A
  watcher on an unconfined dispatcher does this.
- **Why**: otherwise a slow server holds a runtime thread after the timeout.
- **Evidence**: `80aab2631`, `NovelPluginSecurityTest`, `NovelRuntimeTest`. On a Samsung SM-A546E
  (Android 16) on 2026-12-15 the debug `QUICKJS` probe on commit `2ff3cc4e4` loaded `libquickjs.so`
  and `runtime.js`, ran a synthetic plugin that parsed HTML with Cheerio and fetched
  `https://example.com/` over HTTPS (title "Example Domain", 577 chars), and on commit on 2026-12-15
  called `fetchViaWebview` through `AndroidNovelWebviewFetcher` (title "Example Domain", 1974 chars
  of outer HTML). The 12 recorded real LNReader plugins pass in JVM tests; no real plugin was run on
  the device.
- **Risk**: none.

### D-13 The network policy also applies to WebView requests

- **J2K**: not re-checked.
- **Tachi**: `NovelJsHost` checks the WebView target against the public-only policy, like fetches.
- **Why**: a plugin must not reach a private address through the WebView bridge.
- **Evidence**: `80aab2631`, `NovelPluginSecurityTest`.
- **Risk**: none.

### D-14 Bytecode cache cleanup matches whole plugin ids

- **J2K**: not re-checked.
- **Tachi**: `NovelBytecodeCache.isCacheFileOf` matches the id, a dash and a fixed-length hex key.
  The runtime key is computed once per version.
- **Why**: a prefix test also deleted the files of a plugin whose id starts with this id plus a
  dash. Hashing a 600 KB runtime on every call cost more than reading the cache.
- **Evidence**: `80aab2631`, `NovelRuntimeTest`.
- **Risk**: none.

## core:network

### D-15 A response cannot store a cookie for another domain, or a secure cookie over http

- **J2K**: `AndroidCookieJar.kt:11-18` passes every cookie of a response to
  `CookieManager.setCookie` with no check.
- **Tachi**: `AndroidCookieJar.isAcceptedFrom` accepts a cookie only when it is not secure over
  plain http, and its domain is the request host or a parent of it (a host-only cookie must match
  the host exactly). The path is not checked, because a response may set a cookie for another path
  of its own host.
- **Why**: the WebView store is shared by every site and by the login WebView. A source must not
  plant a cookie for another site.
- **Evidence**: `05afcba7e`, `806afae51`, `AndroidCookieJarTest`.
- **Risk**: a source that relied on setting a cookie for a sibling domain loses it. Known gap, same
  as J2K: `remove` may not clear a `cf_clearance` with `Path=/` for URLs in a subdirectory.

### D-16 Invalid characters in a user agent are replaced

- **J2K**: `NetworkHelper.kt:93-96` replaces `\n` with a space and trims.
- **Tachi**: `HeaderValue.kt` replaces every character that OkHttp rejects (anything outside tab and
  `' '..'~'`) with a space.
- **Why**: OkHttp throws `IllegalArgumentException` for any other character, which would fail every
  request.
- **Evidence**: `806afae51`, `AndroidNetworkHelperTest`.
- **Risk**: a user agent with non-ASCII text changes.

### D-17 A FlareSolverr user agent with invalid characters is ignored

- **J2K**: `FlareSolverrInterceptor.kt:195` takes the value of the response as is.
- **Tachi**: the value must be non-blank and made of valid header characters, or it is dropped.
- **Why**: the value comes from another process and is placed in a header of later requests.
- **Evidence**: `806afae51`, `FlareSolverrInterceptorTest`.
- **Risk**: none.

## source-local

Items D-18 to D-22 are fixes found in review. J2K behavior for D-19 to D-22 was not re-checked.

### D-18 EPUB comic pages marked non-linear are included

- **J2K**: the comic reader includes them (often the cover). This entry is a parity fix, not a
  divergence.
- **Tachi**: `EpubBook` skips `linear="no"` only for text, and includes it for images.
- **Evidence**: `2d1053b66`, `EpubBookTest`.

### D-19 A `#` in a file name or a section path resolves correctly

- **Tachi**: `LocalRoots.resolveSection` tries each `#` as the split, leftmost first, and accepts
  only an EPUB as the book.
- **Why**: both a file name and a section path can hold a `#`.
- **Evidence**: `2d1053b66`, `LocalPathsTest`.

### D-20 Title de-duplication runs after the filter

- **Tachi**: `LocalSource` filters the titles first and removes duplicate names after. A later root
  can then hold the recent copy of a title.
- **Evidence**: `2d1053b66`, `LocalSourceTest`.

### D-21 EPUB dates outside the epoch millisecond range are dropped

- **Tachi**: `EpubDates` returns null on `ArithmeticException`, for a parsable year such as
  `+999999999`.
- **Evidence**: `2d1053b66`, `EpubDatesTest`.

### D-22 Percent decoding accepts ASCII hex digits only

- **Tachi**: `hexValue` replaces `toIntOrNull(16)`, which also accepts a sign and non-ASCII digits.
- **Evidence**: `2d1053b66`, `LocalFormatTest`.

## Repository index (core:extension)

Reference: `extension/api/ExtensionApi.kt` and `extension/ExtensionManager.kt` in J2K. Evidence for
D-23 to D-27: `b00216824`, `ExtensionIndexParserTest`, `ExtensionStatusTest`. The parser read a real
Keiyoushi `index.pb` (1728 extensions, lib 1.6) in a one-off run on 2026-12-14.

### D-23 An empty index body is an error

- **J2K**: an empty body falls to the protobuf branch (`ExtensionApi.kt` `else ->`) and decodes as
  an empty store.
- **Tachi**: `ExtensionIndexException`.
- **Why**: an HTTP 200 with no body is a failed fetch, not an empty repository.

### D-24 A failed repository fetch marks nothing obsolete

- **J2K**: `updatedInstalledExtensionsStatuses` returns early on an empty list
  (`ExtensionManager.kt`), but `findExtensions` throws on an empty result and the caller shows a
  toast.
- **Tachi**: `statusesOf` returns no statuses for an empty available list.
- **Why**: the same outcome, made a property of the function, so a new caller cannot break it.

### D-25 An extension that returns to a repository is no longer obsolete

- **J2K**: `ExtensionManager.kt` line `if (availableExt == null != installedExt.isObsolete)` also
  sets `isObsolete = true` when the extension is available and was obsolete.
- **Tachi**: `isObsolete = offered == null`.
- **Why**: the J2K expression keeps a returned extension obsolete.

### D-26 A malformed lib version skips one index entry

- **J2K**: `extractLibVersion` uses `toDouble()`, so one bad entry fails the whole index (the
  repository is skipped).
- **Tachi**: `toDoubleOrNull()`, and the entry is skipped.

### D-27 The index parser accepts string source ids and caps gzip output

- **J2K**: a non-lenient `Json` (`AppModule.kt:83`); the real legacy index writes ids as strings.
  Not re-checked whether J2K decodes them.
- **Tachi**: lenient JSON. Gzip output is capped at 32 MiB, read through a bounded loop because
  `InputStream.readNBytes` needs API 33.
- **Why**: a decompression bomb must not fill memory.

### D-29 Repository pointers are followed at most 4 times

- **J2K**: follows `repo.json` pointers without a limit. Not re-checked in the source.
- **Tachi**: `ExtensionRepoClient` stops after 4 pointers in a row with `ExtensionIndexException`.
- **Why**: two files that point at each other never end.
- **Evidence**: `ExtensionRepoClientTest`.

### D-30 An index body is capped at 32 MiB

- **J2K**: reads the whole body. Not re-checked.
- **Tachi**: the download stops above 32 MiB; gzip output has the same cap (D-27).
- **Why**: a hostile repository must not fill memory. Real indexes are about 130 KiB.
- **Evidence**: `ExtensionRepoClientTest`.

### D-31 A failing repository is reported and the others still load

- **J2K**: not re-checked in detail; a failure shows a toast.
- **Tachi**: `RepoFetchResult.failures` lists each failed repository; the others return their
  extensions. Cancellation is never swallowed.
- **Evidence**: `ExtensionRepoClientTest`.

## Install, manager state and update check (core:extension)

Evidence for D-32 to D-39: unit tests of the same module. J2K comparisons marked "not re-checked"
were not read in the J2K source. `SystemExtensionInstaller` and `PackageChangeReceiver` have no test
and no device run.

### D-32 APK downloads have a size cap and a validated file name

- **J2K**: the system `DownloadManager` downloads the APK. Not re-checked.
- **Tachi**: OkHttp download, 200 MiB cap (header and stream), file name `<pkg>.apk` only when the
  package name matches a dotted identifier, partial file removed on any exit.
  `InstallerDownloaderTest`.
- **Why**: a repository index must not choose a path or fill the disk.
- **Risk**: an APK above 200 MiB fails.

### D-33 A downloaded APK is verified against the announced package and version

- **J2K**: not re-checked.
- **Tachi**: package name must equal the announced one, the APK must be signed, versionCode must be
  at least the announced. `InstallerApkVerifierTest`.
- **Why**: a repository must not deliver another package or an older build.
- **Risk**: a repository whose index lists a higher versionCode than its APK fails to install.

### D-34 Signers join the trust set only after a successful install

- **Tachi**: `ExtensionTrust.isTrusted(isInstalledByApp = true)` runs after the installer reports
  success. `ExtensionInstallCoordinatorTest`.
- **Why**: a failed install must not teach signers.

### D-35 A package removal reloads the package, so a private copy stays

- **J2K**: a removal drops the extension from the list.
- **Tachi**: `ExtensionManager.onPackageRemoved` re-reads the package; `find` picks the newer of the
  shared and private copy. `ExtensionManagerTest`.

### D-36 A package whose reload fails leaves state and registry

- **J2K**: not re-checked.
- **Tachi**: an unsupported or untrusted replacement removes the old runnable version from
  `installed` and `SourceRegistry`.
- **Why**: no code of an older version runs under a package that no longer passes the checks.

### D-37 A failed repository keeps its previous entries

- **J2K**: a failed fetch throws and shows a toast (see D-24).
- **Tachi**: entries from a failed repository stay, matched by index URL or legacy base URL. When
  all fail, the list stays. `ExtensionManagerTest`.

### D-38 An update is notified once per package and version code

- **J2K**: `ExtensionUpdateJob` notifies on every run for pending updates.
- **Tachi**: `ExtensionUpdateCheck` keeps the notified keys; a new version code notifies again.
  `ExtensionUpdateCheckTest`.

### D-39 Updates for untrusted packages or unloadable lib versions are not offered

- **J2K**: `checkForUpdates` only skips packages missing from the index.
- **Tachi**: also skips untrusted packages and offers whose lib version is outside 1.3 to 1.7 or NaN
  (see D-05).

### D-40 A private install keeps the previous copy for rollback

- **J2K**: keeps one copy, no rollback.
- **Tachi**: `PrivateExtensionStore` copies the current file to `<pkg>.prev` before it replaces it;
  `rollback` restores it, and `ExtensionManager` calls it when a failed private update maps to
  `KeepPreviousVersion` (D-45). `PrivateExtensionStoreTest`.

### D-41 Extension trust decisions are excluded from backup

- **J2K**: not re-checked.
- **Tachi**: `trusted_extensions.xml` is excluded from backup and device transfer rules.
- **Why**: a restored trust decision would apply to an extension that the new device never reviewed.

### D-42 The update worker retries three times at most

- **J2K**: no limit, not re-checked. **Tachi**: exponential backoff from 30 minutes, 3 retries, then
  the next period.

### D-43 An unconfirmed install ends after 5 minutes and shows a notification

- **J2K**: not re-checked.
- **Tachi**: `SystemExtensionInstaller` posts a notification with the confirmation intent and
  abandons the session after 5 minutes (`ConfirmationTimeout`). Device run, 2026-12-14: with the app
  in the background no dialog opened and the install stayed at Installing; with the notification the
  install finished.
- **Why**: Android blocks activity starts from the background.

### D-44 The host provides kotlinx-serialization-json-okio and Okio

- **J2K**: `app/build.gradle.kts` lists `kotlinx-serialization-json-okio` and `okio`. Tachi lacked
  them: MangaDex failed on a device with `NoClassDefFoundError:
  kotlinx/serialization/json/okio/OkioStreamsKt`. This is a parity fix.
- **Evidence**: device run after the fix, MangaDex returned 20 popular titles. A dex scan of the 15
  real APKs found 0 external classes missing in the debug and nightly APKs (423 classes).

### D-45 A failed private update rolls back, and a crash during rollback recovers on the next load

- **J2K**: keeps one copy of a private extension; no rollback (D-40).
- **Tachi**: `ExtensionManager` asks `ExtensionLoadRecovery` on a failed load and calls
  `PrivateExtensionStore.rollback` for `KeepPreviousVersion`, then loads the restored copy once. If
  the process dies between moving the failed file to `.failed` and moving `.prev` to `.ext`, the
  next `reloadInstalled` or package reload restores `.prev` when `.ext` is missing. Uninstall
  deletes `.prev` and `.failed` before the installed file, so a crash cannot resurrect a removed
  package.
- **Why**: a bad private update must not leave the extension unloaded, and a crash inside rollback
  must not leave no installed file.
- **Evidence**: `ExtensionManagerRecoveryTest`, `PrivateExtensionStoreTest`; no device run.
- **Risk**: a restored copy that also fails stays an error without another rollback loop.

### D-46 The update worker and scheduler honor the extension update setting

- **J2K**: `ExtensionUpdateJob.setupTask` reads `automaticExtUpdates` (default true,
  `PreferencesHelper.kt:396`) and cancels the periodic work when off; `doWork` does not read the
  setting.
- **Tachi**: `ExtensionUpdateSettings` in `:core:extension` is read through
  `PreferencesExtensionUpdateSettings` with the same `automatic_ext_updates` key in the default
  preferences. `scheduleExtensionUpdateCheck` cancels the work when off, and `ExtensionUpdateWorker`
  returns success without loading when off.
- **Why**: a periodic request that was already queued can still start after the user turns checks
  off; it must not fetch.
- **Evidence**: `PreferencesExtensionUpdateSettingsTest`, `ExtensionUpdateWorkerTest`. The settings
  screen to flip it does not exist yet.
- **Risk**: none.

### D-47 The compatibility matrix lists AppInfo from ext-lib 1.3

- **J2K**: not a matrix. The official extensions-lib 1.7.0-pr1 stub marks `AppInfo.getVersionCode`
  and `AppInfo.getVersionName` with `@since extension-lib 1.3`.
- **Tachi**: `LibCompatFeature.AppInfo` has `since = 1.3`, so `LibCompatibility.featuresOf(1.3)` is
  not empty. No 1.5 feature exists because the stubs carry no `@since` 1.5 marker.
- **Why**: the matrix must reflect the official API versions, not guess.
- **Evidence**: extensions-lib `library/src/main/java/eu/kanade/tachiyomi/AppInfo.kt:11,19`;
  `LibCompatibilityTest`.
- **Risk**: none.

### D-48 Startup logs any exception from extension loading, except cancellation

- **J2K**: not re-checked.
- **Tachi**: `ExtensionStartup` rethrows `CancellationException` and logs any other `Exception` from
  the background load instead of crashing the app or stopping at only IO and security errors.
- **Why**: package reads and extension code can fail with runtime exceptions as well; cancellation
  must still propagate.
- **Evidence**: code only; no JVM test for `ExtensionStartup` and no device run.
- **Risk**: none.

### D-56 Library entries, preferences and edits live in a JVM-only data layer

- **J2K**: library state is built in `LibraryPresenter` from storio queries; preferences are
  SharedPreferences.
- **Tachi**: `LibraryEntryReader` gives one `LibraryEntry` per work-category link; preferences use a
  file key-value store with atomic writes; edits are SQLDelight transactions that roll back on
  failure. Fields the schema lacks (source, series type, update timestamps, downloads) use defaults.
- **Evidence**: a real J2K backup (33 entries, 3419 chapters) restored with 0 ignored items; 33 JVM
  tests in `:core:data`, including a failure injected at every write. Not run on a device.

### D-57 Reading session rules are shared by manga and novel and never regress progress

- **J2K**: progress rules sit in `ReaderViewModel`, `NovelProgress` and `NovelPositionStore`.
- **Tachi**: one pure `domain.session` package; a read chapter freezes, a saved position never moves
  back, a downloaded chapter is preferred over the network without automatic fallback.
- **Evidence**: 112 JVM tests, manga and novel parameterized. On a Samsung SM-A546E (Android 16) on
  2026-12-15, a synthetic EPUB novel reopened at the same visible line (offset 3814), moved chapters
  and showed the empty-chapter error, and a 3-page CBZ manga swiped to page 2, saved progress and
  reopened on page 2 of 3. Device frame and memory measurements are in
  `docs/references/performance.md`.

### D-58 Migration is a plan value applied in one transaction

- **J2K**: `MigrationPresenter` copies data step by step; matching uses `SmartSearchEngine`.
- **Tachi**: `MigrationPlanner` returns a plan with chapters, conflicts and unmatched items;
  `MigrationRepository.apply` writes it in one transaction, merges (OR for read and bookmark,
  maximum for progress) and refuses a different media kind. Downloaded files are reassociated after
  the transaction by `DownloadRelocator` when `MigrationDownloadRelocator` is bound (D-63).
- **Evidence**: 24 domain tests and 6 data tests with injected failure. Not compared with J2K on a
  device.

### D-59 SAF storage without UniFile, and strict names

- **J2K**: downloads go through `com.github.tachiyomiorg:unifile` (`UniFile`), which accepts the
  name the provider returns.
- **Tachi**: `SafDownloadStorage` calls `DocumentsContract` directly. When the provider stores a
  different name ("name (1)", an added extension), it deletes the new document and fails, because
  the download index and layout match exact names. `availableBytes` returns null, so the free-space
  check is skipped on SAF.
- **Evidence**: `DebugSafActivity` on a Samsung SM-A546E, 2026-12-14: write, overwrite, rename, move
  across folders, list and delete passed. Not compared with J2K on a device.

The notification permission prompt is D-360; the `automatic_ext_updates` preference is stored and
enforced by the scheduler and worker. Metro bindings, the receiver, WorkManager, notifications and
the notified set are wired.

## core:download

### D-49 Download chapters finalize atomically and clean temporary files on failure

- **J2K**: `Downloader` writes pages through `.tmp` then renames them and leaves the chapter's
  `_tmp` directory on disk when a page fails so a later attempt can resume from the files already
  written (`Downloader.kt:428,560-600,771-821`).
- **Tachi**: each file in `_tmp` is written through `AtomicFileWriter` (`<name>.tmp` then `move`),
  and the chapter is renamed or archived only after every file succeeds. Any `IOException` (load,
  write, full disk, final move) deletes the chapter `_tmp` directory and `.cbz_tmp` archive, creates
  no final artifact, leaves the index unchanged and marks the task `ERROR`. Pausing mid-download
  also discards the temporary files and returns the task to `QUEUED`.
- **Why**: a partial failure must never appear as a downloaded chapter, and a failed move must leave
  no temporary files behind.
- **Evidence**: `DownloaderTest` (partial failure, disk full, final move failure, pause/resume),
  `AtomicFileWriterTest`, `CbzArchiveTest`; no device run.
- **Risk**: a paused or failed chapter restarts from its first page; J2K could resume pages from
  `_tmp`.

### D-50 The download queue keeps finished and failed tasks until removed or retried

- **J2K**: `Downloader.completeDownload` removes a `DOWNLOADED` chapter from the queue
  (`Downloader.kt:884-894`), `start` returns every non-downloaded task (including `ERROR`) to
  `QUEUE`, and `DownloadStore` persists active tasks across restarts (`DownloadStore.kt`). Downloads
  run per source up to a concurrency preference.
- **Tachi**: `DownloadQueue` is a pure ordered list of `DownloadTask` keeping `QUEUED`,
  `DOWNLOADING`, `DOWNLOADED` and `ERROR` tasks until `remove`/`clear`; `resume` does not requeue
  `ERROR`, `retry(key)` does it explicitly. `Downloader` keeps the synchronous one-chapter path and
  exposes its queue; `DownloadManager` (D-86) persists the queue and schedules parallel chapters and
  pages while notifications stay in the app layer.
- **Why**: deterministic JVM state machine with explicit status transitions and no Android
  scheduler.
- **Evidence**: `DownloadQueueTest`, `DownloaderTest`, `DownloadManagerTest`; no device run.
- **Risk**: the future app layer must add notifications and drive the manager from the UI.

### D-51 Storage is Android-free and source directories, novel documents and CBZ reading are broader

- **J2K**: `DownloadProvider` uses `Context`, `UniFile` and SAF preferences; the source directory is
  `source.toString()` unsanitized while work and chapter names use `DiskUtil.buildValidFilename`
  (`DownloadProvider.kt:50-223`). Novel chapters store `content.html` and images; manga page listing
  reads a directory (`DownloadManager.kt:213-238`, `NovelChapterFiles.kt:1-143`).
- **Tachi**: `DownloadStorage` is a synchronous interface with `FileDownloadStorage` built on
  `java.io.File`/`java.nio.file` (`ATOMIC_MOVE` with `REPLACE_EXISTING`, fallback move).
  `DownloadLayout` sanitizes all three segments with `validFilename`, renames `_tmp` and `.cbz_tmp`
  like J2K, and `OfflineChapterReader` reads manga pages from directories or `.cbz` archives (with
  optional expected page count) and novel documents named `content.html`, `content.txt` or
  `content.epub` plus resources. `CbzArchive` rejects non-zip input.
- **Why**: the core must be testable on the JVM without SAF and must expose one contract for manga
  and novel offline reading, including text/EPUB novel files.
- **Evidence**: `DownloadLayoutTest`, `ValidFilenameTest`, `DownloadPathTest`,
  `FileDownloadStorageTest`, `OfflineChapterReaderTest`; no device run.
- **Risk**: a source name with forbidden characters lands in a different folder than J2K; existing
  downloads under an unsanitized source directory would not be found. Normal source names are
  unchanged.

### D-52 The download index is a versioned text snapshot, not a protobuf cache file

- **J2K**: `DownloadCache` keeps a lowercase name set per manga, scans the tree in a background
  scope, refreshes after one hour, and persists a `DiskCacheSnapshot` protobuf in
  `context.cacheDir/dl_index_cache` (`DownloadCache.kt:60-285`).
- **Tachi**: `DownloadIndex` holds the same lowercase name set keyed by `DownloadWorkKey(sourceId,
  workPath)`; `refresh(works, storage, layout)` scans on demand and sets `isInitialized`;
  `snapshot`/`restore` use `DownloadIndexCodec` (versioned Base64 URL text, deterministic order,
  malformed lines skipped) and `FileDownloadIndexPersistence` writes it atomically. There is no
  timer or background renewal.
- **Why**: no Android cache directory or serialization dependency in the JVM module; a corrupt line
  loses only that entry.
- **Evidence**: `DownloadIndexTest`, `DownloadIndexCodecTest`, `FileDownloadIndexPersistenceTest`;
  no device run.
- **Risk**: callers must call `refresh` after external file changes; invalid snapshot lines are
  ignored until the next scan.

### D-86 The download queue persists task snapshots and schedules by source and page limits

- **J2K**: `DownloadStore` writes one JSON object per active download (`mangaId`, `chapterId`,
  `order`) to `active_downloads` SharedPreferences, clears the store on restore
  (`DownloadStore.kt:101`) and keeps only entries whose manga, chapter and source still exist
  (`DownloadStore.kt:79-103`). `DownloadManager` runs up to `concurrent_source_downloads` sources
  (default 5, range 1..10) with one chapter per source and requests `concurrent_page_downloads`
  pages at a time (default 5, range 1..15) (`Downloader.kt:245-296,488`).
- **Tachi**: `DownloadManager` in `:core:download` persists every task in a versioned text file
  through `FileDownloadQueuePersistence` (atomic write via `FileDownloadIndexPersistence`): status,
  error, progress, pause flag, target and original order. The app binds it to
  `filesDir/download-queue` and shares one `DownloadIndexStore` backed by `filesDir/download-index`
  with the library and migration code. On restore it preserves order, pause and `ERROR`, turns
  `DOWNLOADING` back into `QUEUED` and exposes a read-only `StateFlow`. Scheduling uses the current
  `DownloadConcurrency` defaults and ranges, starts at most one chapter per source and runs on the
  injected dispatcher; pause and cancellation discard partial `_tmp` artifacts and
  `CancellationException` propagates. `refreshNetworkPolicy` publishes and persists only when the
  queue snapshot changes.
- **Why**: restore the full user-visible queue after process death without dropping errors or the
  pause state, bound real concurrent source and page work in the JVM module, and avoid rewriting the
  queue on every network poll.
- **Evidence**: `DownloadManagerTest`, `DownloadQueueCodecTest`, `FileDownloadQueuePersistenceTest`,
  `DownloaderConcurrentTest`, `DownloadConcurrencyTest`, `DownloadManagerNetworkPolicyTest`; no
  device run.
- **Risk**: the queue file names (`download-queue`, `download-index`) are Tachi-specific, so a J2K
  `active_downloads` queue is not imported; changing concurrency or CBZ options applies to chapters
  enqueued afterward, not to a chapter already downloading.

### D-87 A corrupt queue file is logged and left untouched instead of dropped

- **J2K**: `DownloadStore.restore` deserializes each preference value through `deserialize`, whose
  `catch` returns null for a malformed object, then clears the store unconditionally
  (`DownloadStore.kt:101,120-125`), so corrupt entries and the stored queue disappear without a user
  error.
- **Tachi**: `DownloadQueueCodec.decode` validates the header, pause flag, field count, Base64
  fields, numbers, status and duplicate keys. On corruption `DownloadManager` reports the reason
  through its error callback, keeps the queue empty in memory, and does not rewrite the file during
  restore. The corrupt file is preserved unchanged until the next queue action saves over it; no
  copy is kept.
- **Why**: a damaged file must not crash or silently erase the queue before the user acts.
- **Evidence**: `DownloadQueueCodecTest`, `DownloadManagerRegressionTest` corrupt-file restore; no
  device run.
- **Risk**: one malformed row rejects the rest of the file all at once, and the queue stays empty
  until a new action writes over the preserved file; the logged reason names the failed validation.

### D-88 Removal and cleanup only touch paths recorded in DownloadIndex

- **J2K**: `DownloadManager.deleteChapters`, `cleanupChapters` and `deleteManga` delete chapter or
  manga directories found on disk by `DownloadProvider`, including unmatched folders in cleanup, and
  remove them from `DownloadCache` (`DownloadManager.kt:270-309,323-364,372-381`).
- **Tachi**: `DownloadManager.remove`, `removeWork` and `cleanDownloadedChapters` use
  `IndexedDownloadFiles`: a storage entry is deleted only when its lowercased name matches an entry
  recorded in `DownloadIndex` for that work or chapter (directory or `.cbz`), the work directory is
  removed only when empty, and the index snapshot is updated and persisted. Cleanup still follows
  the J2K read and non-favorite policies and removes indexed orphan entries, while foreign files in
  the same folders stay.
- **Why**: SPEC §6.3 requires never deleting a folder or file outside the download index.
- **Evidence**: `DownloadManagerTest` removal, `removeWork`, `remove` unindexed artifact and cleanup
  tests; no device run.
- **Risk**: files written outside the app or left after a lost index snapshot are not deleted by
  removal or cleanup until a `refresh` records them.

### D-89 Download storage uses a granted SAF tree or the internal files/downloads folder

- **J2K**: the downloads directory is the `download_directory` preference, by default
  `file:///storage/emulated/0/TachiyomiJ2K/downloads`, and `UniFile` writes there with legacy
  storage access (`SettingsDownloadController`, `DownloadStorageDialog`).
- **Tachi**: `DownloadStorageSelector` canonicalizes the tree URI (lowercased authority, decoded
  path segments, no trailing slash) and uses `SafDownloadStorage` only when `downloadsDirectory()`
  is a `content://` tree URI (`DocumentsContract.isTreeUri`) with a persisted read and write grant;
  every other value, including the J2K default external path, selects
  `FileDownloadStorage(File(application.filesDir, "downloads"))`. The selected store is app-scoped
  and shared by downloads, offline reading and the migration relocator. The SAF picker stays in E5.
- **Why**: scoped storage on Android 10+ does not let the app write the J2K external folder path
  without the SAF picker, and using an ungranted URI would fail every download.
- **Evidence**: `DownloadStorageSelectorTest` (default, ungranted tree, granted tree, trailing slash
  and encoded URI, non-tree URI) and `AppChapterDownloadSourceTest` (manga and novel chapters
  written through the selected `SafDownloadStorage` using a fake `DocumentsProvider`); no device
  run.
- **Risk**: a user with files in the old external J2K folder must pick that folder through SAF (E5)
  to keep it as the target; until then Tachi stores downloads in its private files directory. The
  storage is chosen once when the app graph builds, so changing `download_directory` or its grant
  takes effect only after an app restart until E5 adds reselection.

### D-90 Real chapter sources bridge suspend APIs, localize novel images and cap file bytes

- **J2K**: `Downloader` calls source page lists and image requests directly and saves novel HTML
  with `NovelChapterFiles.localizeImages`, keeping failed images online (`NovelChapterFiles.kt`).
- **Tachi**: `core.download.ChapterDownloadSource` has default suspend `resolveContent` and
  `loadContent` methods so C6a synchronous sources keep working while `Downloader.download` calls
  the suspend path. `AppChapterDownloadSource` resolves `HttpSource` page lists through
  `getPageList`, uses `page.imageUrl ?: page.url` and falls back to `getImageUrl`; an unresolvable
  or blank page throws `IOException` with the chapter and page number instead of being dropped.
  Pages are named with zero-padded digits and an extension from MIME, or from a URL suffix only when
  it is a known offline image extension, otherwise `.jpg`; `/page.php` never becomes an extension.
  Pages load through the source client and headers with `awaitSuccess`; HTTP/IO/parse errors become
  `IOException`. `NovelTextSource` HTML is parsed with Jsoup, lazy image attributes are removed,
  downloaded images are named `image_%03d.<ext>` and marked `data-novel-local`, and missing or
  failed images (including client/header/fetch runtime errors) stay online without failing the
  chapter. Cancellation is checked for each image and rethrown. Prefetch folders use a stable
  SHA-256 name of source, work and chapter path, and are removed on failure or cancellation. HTML,
  each page and each image are capped at 16 MiB. A missing or unsupported source returns null, which
  the downloader reports as `Failed("No content source")`.
- **Why**: extension sources expose suspend APIs and future cancellation must reach OkHttp without
  blocking the main thread; downloads also need the same bounded-memory and novel-local-image
  behavior as J2K, and a partial page list must not finalize a broken chapter.
- **Evidence**: `DownloaderSuspendSourceTest`, `DownloadManagerNetworkPolicyTest`,
  `AppChapterDownloadSourceTest` with `MockWebServer` (headers, names, `.php` URL with JPEG MIME,
  HTTP 500, parse failure, invalid and `getImageUrl` fallback pages, 16 MiB limits for page, image
  and HTML, missing and unsupported sources, CBZ, plain text novel, novel HTML with local/failed/
  throwing images, prefetch cleanup and hash-collision isolation, internal and SAF storage); no
  device run.
- **Risk**: a plain `NovelTextSource` that is not an `HttpSource` and returns relative image URLs
  has no base URL, so relative images stay online and only absolute URLs are localized.

### D-91 Downloads run through a unique WorkManager worker with network guard and basic notifications

- **J2K**: downloads run in a foreground service with progress/error notifications and pause when
  the network policy disallows the connection (`DownloadService`, `DownloadNotifier`).
- **Tachi**: `DownloadWorker` is a `CoroutineWorker` created by `DownloadWorkerFactory` through
  `AppWorkerFactory`, registered beside `ExtensionUpdateWorkerFactory` in `App`. One unique
  `OneTimeWorkRequest` (`download_queue`) uses `UNMETERED` when `download_only_over_wifi` is true
  and `CONNECTED` otherwise, with exponential backoff. `DownloadCoordinator` starts on app startup
  canceling stale progress notifications, schedules or replaces work on enqueue/resume/preference
  changes, cancels on pause/empty queue and observes connectivity plus the Wi-Fi-only preference.
  During active work a blocked network requeues `DOWNLOADING` chapters through
  `DownloadManager.refreshNetworkPolicy()` without setting the user pause flag; the worker returns
  retry and resumes when allowed. The worker calls the policy refresh only on an allowed/blocked
  transition, and the coordinator ignores repeated network callbacks with the same permission, so an
  unchanged queue is not republished or persisted. Notifications use the `downloads` channel, show
  work and chapter with file progress unless `hideNotificationContent` is true, show a generic error
  only for newly seen `ERROR` tasks (tracked per task and error value), respect POST_NOTIFICATIONS
  and notification-enabled state, and cancel progress on finish. Strings exist in EN and pt-BR. This
  is a regular background notification, not a foreground service.
- **Why**: C6b needs a persistent app-scoped queue and user-visible progress without a foreground
  service; WorkManager constraints and the explicit network guard keep metered or offline sessions
  from downloading.
- **Evidence**: `DownloadWorkerTest` (finish, error, blocked retry then resume),
  `DownloadWorkSchedulerTest` (UNMETERED/CONNECTED, unique work, cancel, backoff, replace),
  `DownloadCoordinatorTest`, `AppWorkerFactoryTest`, `AndroidDownloadNotifierTest` (progress, hidden
  content, new and repeated error, changed error, cleanup, disabled notifications),
  `DownloadBindingsTest` (concurrency clamp and options), `DownloadManagerNetworkPolicyTest`; no
  device run.
- **Risk**: without a foreground service Android can stop the worker when the app is in the
  background, and the notification is not a foreground-service notification; downloads resume when
  WorkManager runs the queue again. A blocked active download is requeued rather than left partial.
  The error notification tracking is in memory, so a process restart can show an existing `ERROR`
  task once more when the queue finishes.

### D-92 Tall image splitting decodes the whole bitmap and keeps the original on failure

- **J2K**: `ImageUtil.splitTallImage` uses `BitmapRegionDecoder`, writes JPEG parts
  `<base>__001.jpg` at quality 100 and deletes the original only after all parts are written
  (`ImageUtil.kt:636-680`).
- **Tachi**: `ChapterWriter` invokes the optional `TallImageSplitter` after writing each numbered
  manga page, in both synchronous and concurrent paths; `DownloadOptions.tallImageSplitter` keeps
  the C6a API compatible. One app-scoped `AndroidTallImageSplitter` checks `TallImageSplitPolicy`
  and GIF/animated WebP, splits into JPEG parts at quality 100 with the last part taking the
  remainder, deletes the original only when every part is written, and removes written parts on any
  non-cancellation `Exception` while keeping the original. Decoding and encoding are serialized by a
  lock so concurrent chapter workers hold at most one full-page bitmap. It uses `BitmapFactory`
  rather than `BitmapRegionDecoder` in this slice; the lock is the memory bound.
- **Why**: `split_tall_images` is a J2K download option; the optional splitter keeps core tests
  independent of Android graphics, and serialization prevents parallel full-page decodes from
  exhausting memory.
- **Evidence**: `DownloadOptionsSplitterTest` (sync/concurrent splitter calls, dynamic format and
  non-page skip), `AndroidTallImageSplitterTest` (split, disabled, short page, write failure keeping
  the original and cleaning parts); no device run. Full-device memory behavior and real tall-page
  quality were not measured.
- **Risk**: a very large page still allocates its full decoded bitmap (one page at a time, not per
  worker), and split parts are re-encoded JPEG with the `.jpg` extension.

## core:backup

### D-53 Backup restore validates first, writes in one transaction and reports skipped items

- **J2K**: `BackupRestorer.performRestore` decodes the file and restores categories, then imports
  manga in batches of 100, each in its own transaction (`BackupRestorer.kt:75-147`). A bad entry
  fails or is logged after earlier batches and categories are already committed; no separate list of
  skipped items is returned.
- **Tachi**: the whole gzip or raw protobuf payload is capped at 32 MiB, decoded and every item
  validated in memory before any database write; a structural error leaves the database untouched.
  All library writes run in one SQLDelight transaction and any exception rolls it back. Items that
  can be isolated (empty url, unknown content type, duplicate work/category/chapter/tracking/merged
  member, invalid highlight range, negative progress, unknown category order, broken history) are
  skipped and returned in `BackupRestoreReport.ignored` with location and reason. Accepted
  preferences are applied before the database transaction after capturing each key's previous value
  and absence (type included); a failing preference store rolls back earlier stores, and a database
  failure rolls back every preference back to its previous value and removes keys that were absent
  through `BackupPreferenceStore.removeAll`. Runtime and Android/desktop SQLite failures return
  `Result.failure`; coroutine cancellation is rethrown after rollback. Input is capped at 32 MiB for
  both raw and decompressed gzip streams.
- **Why**: the exit criterion requires no loss on partial failure: a failed restore must leave the
  previous library and preferences identical and invalid entries must not discard valid ones.
- **Evidence**: `LibraryBackupAtomicityTest` (fails every write of the sample restore and checks an
  empty or seeded database stays unchanged; a runtime driver failure rolls back the database and
  seeded app, extension-repo and source preferences including absent keys; corrupt payload writes
  zero times), `LibraryBackupInputTest` (raw protobuf accepted, corrupt/oversized raw and gzip
  rejected before writes), `LibraryBackupValidationTest`, `LibraryBackupPreferencesTest` (a runtime
  failure in a later source store rolls back earlier app preferences and leaves the database
  unchanged; a runtime store read failure during write returns failure). JVM only; no device run.
- **Risk**: a payload with a single invalid entry now succeeds partially and shows the skipped list,
  where J2K might have failed the batch; backup size above 32 MiB is rejected. If a preference store
  also fails during compensation, its error is attached as a suppressed exception to the original
  failure and the store may remain changed.

### D-54 Repeating a restore keeps local metadata and progress and applies J2K content-type locks

- **J2K**: `restoreChapters` keeps a read chapter page only when the stored chapter is read and the
  backup is not, otherwise a non-zero backup page replaces the stored one; it keeps local bookmark
  and bookmark color. `restoreCategories(manga, ...)` deletes all of the manga's categories and
  re-inserts only those in the backup when at least one resolves (`BackupRestorer.kt:354-444`). A
  manga found by source and url copies local non-null fields through `manga.copyFrom(dbManga)` and
  keeps the stored kind when it is locked or the backup is an unlocked manga.
- **Tachi**: chapter progress is `max(stored, backup)`, read/bookmark/blacklisted are OR and a
  non-zero local bookmark color wins; local chapter title, order, scanlator, dates, number, pages
  left and memo are preserved. Existing works keep a non-blank title, non-null local author/artist/
  description/thumbnail, non-empty local genres, status, update strategy, memo, initialized, last
  update and hidden title; backup favorite, date added, chapter flags, viewer flags and filtered
  scanlators are applied or merged. The local kind and lock win when the work is locked or the
  backup is an unlocked manga; otherwise the backup `contentType` and `contentTypeLocked` win.
  Categories are matched by `(name, kind)`: existing rows keep their local metadata, missing rows
  are inserted, `parentName` links to a category of the same kind, and memberships are replaced only
  when the backup resolves a non-empty category list and `RESTORE_CATEGORY` is on. Repeating the
  same backup leaves the snapshot unchanged.
- **Why**: a restore must never move the reader backwards or overwrite local edits; compressing
  membership replacement avoids clearing local categories when a backup omitted them, and the
  type-lock rules keep J2K's manga/novel protection.
- **Evidence**: `LibraryBackupRoundTripTest` (idempotent repeat keeps newer local progress),
  `LibraryBackupTest`, `LibraryBackupValidationTest` (unlocked manga keeps an existing novel),
  `LibraryRestoreTest` (local metadata preserved, locked/unlocked contentType cases, parent names),
  `LibraryBackupFlagsTest` (category memberships with RESTORE_CATEGORY on/off). JVM only; no device
  run.
- **Risk**: local metadata and progress always win over the backup; to rewind progress or replace
  edited metadata the user clears it before restoring. Backup memberships replace local memberships
  for that work when the backup lists categories.

### D-55 Backup covers the full J2K wire format and preference set

- **J2K**: the envelope carries works, categories, sources, broken sources, app preferences and
  source preferences; each work carries custom metadata, highlights, merged members, memo, scanlator
  filters and priority, smart merge mode, preferred tracker, update strategy and chapter extras
  (scanlator, dates, number, memo, pages left, bookmark color, blacklisted); category hierarchy is
  restored from `parentName` and backups include preference values typed by subtype
  (`BackupCreator.kt`, `BackupRestorer.kt:149-197,254-285,532-562`, `data/backup/models/*`).
- **Tachi**: `:core:backup` models every J2K `@ProtoNumber` listed in SPEC §6.5, including
  `customCover = 1000` and `customGenresOverridden = 1001` as Tachi-only work fields. Export writes
  gzip `.tachibk` with sources from `BackupSourceNameProvider`, categories, works, chapters,
  history, tracking, custom metadata and cover, highlights, merged members, preferences and source
  preferences; import accepts `.tachibk`/`.proto.gz` or raw protobuf. `Backup.schema` and
  `BackupDebugInfo` expose format, version, flags, last report and generated schema;
  `Backup.getBackupFilename()` and `Backup.filenameRegex` match the J2K naming rules. Unknown fields
  decode to defaults; source metadata is informational (absent source metadata does not reject
  works). `LegacyBrokenFieldRemapper` scans the raw payload before ProtoBuf decoding and rewrites
  legacy field-0 tags in nested `brokenSources` (100) and `brokenHistory` (102) to positive internal
  model fields, accepting the legacy J2K numbering (and field-1 strings); non-empty broken histories
  restore or report skipped entries, while broken source metadata is decoded but not restored.
  Preferences use the J2K sealed subtype wrapper names and exact `library_sorting_mode`, Mihon
  Long→Int and `extension_installer` conversions (D-74); all backup/restore flags and the report
  fields are supported.
- **Why**: a backup written in J2K must round-trip through Tachi without losing preferences,
  metadata, highlights or merge links, and a Tachi backup must open in J2K.
- **Evidence**: `BackupFormatTest` (positive model `ProtoNumber` annotations, raw wire fields,
  non-empty broken sources/history round trip, raw legacy field-0 broken payload decode and restore
  with skipped history reported, Tachi 1000/1001, schema, filename, debug info, raw J2K preference
  wrapper decoding), `LibraryBackupRoundTripTest`, `LibraryBackupFlagsTest`,
  `LibraryBackupPreferencesTest`, `LibraryBackupCustomInfoTest`, `LibraryBackupValidationTest` and
  `RealLegacyBackupTest` (real J2K file when `TACHI_J2K_BACKUP` is set). JVM only; no device run.
- **Risk**: J2K ignores the two Tachi-only work fields when it imports and re-exports a Tachi
  backup, so custom covers/genre overrides do not survive a J2K round trip. Legacy broken lists
  decode from field 0/1/2 payloads through the remapper, but Tachi exports leave those legacy lists
  empty because current J2K backups use `history` and `sources`.

### D-60 Readers read local content directly and save merged progress

- **J2K**: readers load source pages and novel documents through source/extension APIs and the
  downloader; manga chapter order uses `ChapterSort.sortComparator(ignoreAsc = true)`.
- **Tachi**: `orderedChapters` mirrors J2K order (source order descending, path ascending on ties).
  `ReaderContentLoader` is implemented by `AppReaderContentLoader`, which keeps local files for
  source id 0 and loads installed sources through `SourceRegistry` as described in D-64. Manga pages
  load one bitmap at a time after the page settles. Novel text is laid out as one `Text`, and resume
  stores the UTF-16 offset of the first visible line; position offset inside that line is lost.
  Progress saves merge in one transaction with the maximum position and `isRead` OR, and exit saves
  run in the application scope.
- **Why**: objectives 06 and 07 need the reader flow on the real database before source and download
  integration; starting at the visible line is closer to J2K than paragraph start.
- **Evidence**: `:core:domain:test`, `:core:data:test`, `:feature:reader:shared`,
  `:feature:reader:manga`, `:feature:reader:novel`, `:feature:manga` tests and `quality`,
  `unitTest`, `:app:assembleDebug` passed on 2026-12-15; screenshots recorded and reviewed. On a
  Samsung SM-A546E (Android 16) on 2026-12-15, a synthetic EPUB novel reopened at the same visible
  line (saved offset 3814), moved chapters and showed the empty-chapter error; a 3-page CBZ manga
  swiped from page 1 to page 2, saved progress, reopened on page 2 of 3 and showed the malformed CBZ
  error. The run found the chapter bar under the system navigation bar; it now applies navigation
  bar insets and taps on both chapter buttons work. On 2026-12-15 a paused novel chapter saved
  position 929 and reopened near the same paragraph after `am kill`; a CBZ with 2400×3600 JPEG pages
  swiped through pages 1 to 3 without a crash (memory in `docs/references/performance.md`).
- **Risk**: SAF local folders and offline downloads remain disconnected (D-64 covers remote
  extensions and plugins, and D-65 covers prefetch and load cancellation); a swipe can show a blank
  target page until it settles; a process killed without pause can cut a pending exit save; novel
  resume can start a few characters earlier on the same line.

### D-61 Migration UI ranks local works and previews the merge before applying

- **J2K**: migration opens a source search, fetches candidates from online sources and shows a
  before/after chapter mapping (MigrateSourceScreen and migration screens in the manga UI).
- **Tachi**: `:feature:migration` lists same-kind works already in the local library ranked by
  `MigrationCandidateRanker`, previews chapter/history/category/tracking counts and conflict rows,
  lets the user choose Move or Copy, applies through `MigrationRepository` in one transaction and
  shows the result and offers online search of the installed sources (D-62) and download
  reassociation (D-63). Enhanced tracking and custom cover/info are not connected yet.
- **Why**: objectives 06 and 07 bring the migration flow to the real database before source and
  download integration.
- **Evidence**: `MigrationUiStateTest`, `MigrationViewModelTest`, `MigrationContentTest`,
  `MigrationRepositoryTest`, `:core:domain` migration tests; `ktlintFormat quality unitTest
  :app:assembleDebug` passed on 2026-12-15; Roborazzi screenshots recorded and reviewed. On a
  Samsung SM-A546E (Android 16) on 2026-12-15, Migrate from `Final Reader Check` listed `Final
  Reader Check Copy`, Move previewed 2 chapters and 2 history entries with 2 unmatched source
  chapters and no conflicts, applied, removed the source from the library, wrote positions 54 and
  3814, kept Short chapter read and both history entries, and the destination entry showed the
  updated state.
- **Risk**: a destination that no installed source offers cannot be chosen; enhanced tracking and
  custom cover/info are not connected yet.

### D-62 A manual migration search is parallel and imports the destination first

- **J2K**: `MigrationListController.kt:164-270` fills the migration list through
  `SmartSearchEngine.normalSearch`, which searches one source per candidate (up to three sources in
  the "source with more chapters" mode) and picks with `NormalizedLevenshtein` at a 0.4 threshold.
  Selecting a result copies the details of the source entry, and the found manga is inserted by
  `networkToLocalManga`.
- **Tachi**: the automatic search follows J2K: the picked sources one at a time, or three at a time
  for "most chapters" (`MigrationAutoMatcher`). A manual search asks every picked source at the same
  time under one `supervisorScope`, with 15 s per source; a failing or timed-out source is counted
  in `failedSources` and does not fail the search, and novels are searched through
  `NovelPluginSource`. `MigrationRepository` orders the manual results with
  `MigrationCandidateRanker` (title 0.8, author 0.2), the work's own source first, and caps the list
  at 30. Selecting a row calls `MigrationOnlineSource.fetch`, which runs `getMangaUpdate` once with
  a 30 s limit, and `MigrationDestinationImporter` writes work, genres and missing chapters in one
  transaction with `favorite = false`; existing chapters are not overwritten. A failed fetch shows
  `DESTINATION_FETCH_FAILED` and builds no plan.
- **Why**: every installed source of the kind is already known locally, and a slow or broken
  extension must not hide the results of the others; a destination found online must exist in the
  library before the plan refers to it.
- **Evidence**: `ExtensionMigrationSourceTest`, `MigrationOnlineTest`, and the reducer, ViewModel
  and Compose cases in `:feature:migration`. On a Moto G53 (`moto_g53_5G`) on 2026-12-15, with the
  MangaDex extension installed and trusted, Migrate on `Infinite Mage` from an imported real backup
  listed `The Infinite Mage` (MangaDex) as the only candidate with no failed-source note, the plan
  showed 1 chapter and 2 tracking entries with 196 unmatched source chapters, and Move set the
  source favorite to 0, the destination to 1, wrote tracking rows for sync ids 11 and 12 and marked
  the merged chapter read. On the Moto G53 on 2026-12-16, with the real LNReader plugin `eternalune`
  2.5.0 installed and a seeded source-id-0 novel `To the Lover Who Will Betray Me`, Migrate listed
  the Eternalune candidate with no failed-source note, the plan showed 60 chapters and no conflicts,
  and Move wrote 60 chapters, unfavorited the source and favorited the destination; the destination
  then opened Chapter 59 with real plugin text and Next chapter opened Chapter 60.
- **Risk**: a search over many sources can be slow even with the per-source limit, and rows after
  the 30th ranked candidate are not offered. An online destination enters the library unfavorited,
  so a failed migration leaves it there unfavorited.

### D-63 Migration reassociates downloaded chapter files

- **J2K**: migration copies chapter rows, history, categories and tracking, and has no step that
  moves the downloaded folder of the source or updates `DownloadCache`; the files stay under the old
  work folder.
- **Tachi**: `DownloadRelocator` in `:core:download` reads which source chapters have a directory or
  CBZ artifact on disk, then moves each artifact into the destination work folder (MOVE) or copies
  it and keeps the source artifact (COPY), keeps an existing destination artifact, updates
  `DownloadIndex` (dropping source entries only on MOVE) and reports reassociated, existing, missing
  and failed counts without throwing on disk errors. `MigrationRepository.plan` fills
  `downloadedChapterPaths` through `MigrationDownloadRelocator`, and `apply` relocates after the
  database transaction. `AppMigrationDownloadRelocator` in `:app` uses an app-private
  `FileDownloadStorage` under `filesDir/downloads`, `DownloadLayout`, `DownloadIndex` and a text
  snapshot at `filesDir/download-index`; source names come from `SourceRegistry`, with "Local
  source" for source id 0.
- **Why**: a migrated work should keep its offline chapters without downloading them again, and a
  file or index failure must not undo the database merge or crash the screen.
- **Evidence**: `DownloadRelocatorTest` (11 cases), `MigrationDownloadTest` (3 cases),
  `AppMigrationDownloadRelocatorTest` (3 cases) and the Compose/ViewModel cases in
  `:feature:migration`. On a Moto G53 (`moto_g53_5G`) on 2026-12-15 the plan showed 1 downloaded
  chapter to reassociate, Move moved `files/downloads/Local source/Moto Download Test/Chapter
  1/01.jpg` to `files/downloads/MangaDex/Moto Download Test 2/Chapter 1/01.jpg` with the same bytes,
  saved `files/download-index` with the destination key and `chapter 1`, and the result showed 1
  downloaded chapter linked to the destination.
- **Risk**: a source that is no longer installed has no directory name, so its downloads are not
  found; an existing destination artifact is kept and the source copy is deleted only on MOVE.

### D-64 Remote chapters load through installed sources with bounded memory

- **J2K**: `HttpPageLoader` loads page lists with `HttpSource.getPageList`, resolves a missing
  `imageUrl` through `getImageUrl`, downloads pages with `getImage`, queues and preloads pages, and
  stores page lists and images in the disk `ChapterCache`.
- **Tachi**: `AppReaderContentLoader` keeps local folder, CBZ, ZIP and EPUB loading for source id 0
  through `LocalReaderContent`, and resolves other sources in `SourceRegistry`. Manga chapters use
  `HttpSource.getPageList`, resolve a blank `imageUrl` with `getImageUrl`, fetch each page with
  `getImage` (source client and headers) and decode with `BitmapFactory`; novel chapters call
  `NovelTextSource.getChapterText` and turn HTML into paragraphs with Jsoup. `RemoteReaderContent`
  caps a chapter at 1000 pages and a page at 16 MiB; `ReaderCache` keeps at most 4 chapter page
  lists, 4 novel texts, 12 page byte arrays and 32 MiB of page bytes. Failures map to typed
  `ChapterContentFailure` and `ReaderError` cases for a missing source, a missing page, network
  errors and oversized content; the reader shows the message.
- **Why**: a reader must not download an unbounded page or keep every chapter image in memory, and a
  missing extension or failed request must explain what failed instead of showing an empty page.
- **Evidence**: `AppReaderContentLoaderTest` (8 MockWebServer cases: source resolution, headers,
  cache reuse, page limits and error mapping), `ReaderCacheTest` (2 cases) and `ReaderErrorTest`;
  `ktlintFormat quality unitTest :app:assembleDebug` passed on 2026-12-15 (app 59, shared 2, manga
  11, novel 10, 0 failures). On a Moto G53 (`moto_g53_5G`) on 2026-12-15, with the MangaDex
  extension trusted and a seeded `The Infinite Mage` entry, Chapter 1 showed `Page 1 of 63` with the
  real page image and a swipe moved to `Page 2 of 63` without a crash.
- **Risk**: the cache is in-memory only and clears when the app process dies; prefetch and load
  cancellation are connected (D-65) and offline downloads in D-69, while SAF local folders are not.
  Remote novel text with a real LNReader plugin was validated on the Moto G53 on 2026-12-16: after
  migrating `To the Lover Who Will Betray Me` to `eternalune` 2.5.0, Chapter 59 loaded real text and
  Next chapter opened Chapter 60 with real text.

### D-65 Reader session control cancels stale loads, prefetches the next page and protects unread resets

- **J2K**: `HttpPageLoader` queues and preloads pages; the reader cancels chapter loads through
  coroutine jobs and marks chapters read/unread in the database.
- **Tachi**: `ReaderContentLoader.prefetchMangaPage` warms the next page's byte array in
  `ReaderCache` without decoding; the remote loader fetches it with the source client and headers
  and the local loader does nothing. The manga pager emits `PagePrefetchRequested` from
  `pagerState.targetPage` while a swipe starts, and `MangaReaderViewModel` prefetches the page after
  the shown one, joins an in-flight prefetch for the same target and cancels the previous page load
  or prefetch when the page or chapter changes. `NovelReaderViewModel` cancels the previous chapter
  load. Results for a stale chapter or page are dropped before they touch state.
  `LibraryRepository.setChapterRead` zeroes the position when marking unread and keeps it when
  marking read; `saveReaderProgress` accepts the session's previous snapshot and returns the stored
  chapter without writing when the stored position is ahead of it or the chapter was marked unread;
  `ReadingProgressRecorder` reloads a chapter snapshot that was read so an open session is not
  frozen on `ALREADY_READ`.
- **Why**: a fast swipe or chapter change must not be overwritten by an older page, and a delayed
  reader save must not revive a chapter the user just marked unread.
- **Evidence**: `MangaReaderViewModelTest` (5), `NovelReaderViewModelTest` (2),
  `LibraryChapterReadTest` (2), `ReadingProgressRecorderTest` (4),
  `ApplicationReaderExitProgressTest` (2) and `AppReaderContentLoaderTest` (9); `ktlintFormat
  quality unitTest :app:assembleDebug` passed on 2026-12-15 (app 61, core:data 56, reader manga 16,
  novel 12, shared 2, 0 failures). On a Moto G53 (`moto_g53_5G`) on 2026-12-15 with the trusted
  MangaDex extension and seeded `The Infinite Mage`, Chapter 1 swiped from `Page 1 of 63` to `Page 2
  of 63` and two quick swipes reached `Page 4 of 63` without a crash.
- **Risk**: prefetch is best-effort and only keeps bytes in the in-memory cache, so a process death
  loses it; offline downloads, SAF local folders and a real LNReader plugin on a device remain
  disconnected. Prefetch speed was not measured on the device.

### D-66 FlareSolverr preferences persist under J2K keys and cleartext local requests are allowed

- **J2K**: `PreferencesHelper` reads `flaresolverr_enabled`, `flaresolverr_url` and
  `flaresolverr_timeout` on each request, `NetworkHelper` enables the interceptor when the flag is
  on and the URL is not blank, and the manifest allows cleartext traffic.
- **Tachi**: `PreferencesNetworkConfig` implements `NetworkConfig` over the default shared
  preferences with the same keys and defaults; `NetworkBindings` provides it to the app. A
  non-positive timeout falls back to the 60 s default, and `AndroidNetworkHelper` requires a
  non-blank URL to enable the interceptor. `app/src/main/res/xml/network_security_config.xml` sets
  `cleartextTrafficPermitted="true"` for the base config: FlareSolverr commonly runs on
  `http://localhost:8191` or a LAN address and extension sources may use HTTP, as in J2K.
- **Why**: the default FlareSolverr endpoint is cleartext HTTP, and the app previously had no
  network security config, so Android rejected the request with `UnknownServiceException` before it
  reached the interceptor.
- **Evidence**: `PreferencesNetworkConfigTest` (3 cases), added cases in `AndroidNetworkHelperTest`
  (10 total); `ktlintFormat quality unitTest :app:assembleDebug` passed on 2026-12-15 (app 64,
  core:network 38, 0 failures). On a Moto G53 (`moto_g53_5G`) on 2026-12-15 with the debug build,
  seeded preferences pointing to a local FlareSolverr-compatible server, and a challenge endpoint,
  the debug `FETCH` probe logged a 200 response titled `Flare Device OK`; the server log showed one
  `POST /v1` with `maxTimeout` 30000 and a retry carrying `cf_clearance` and the solved user agent.
- **Risk**: cleartext is allowed for every host, as in J2K; a user who needs TLS pinning cannot
  enable it. The device test used a protocol-compatible local server over reverse tunnels, not a
  real FlareSolverr instance or a real Cloudflare challenge.

### D-67 Migration supports enhanced tracking and custom work metadata

- **J2K**: `EnhancedTrackService` exposes `isTrackFrom` (`tracking_url` equals the work URL and the
  service accepts the source) and `migrateTrack`, which returns `track.copy(tracking_url =
  newManga.url)` only when the service accepts the new source, so `MigrationProcessAdapter` uses
  `mapNotNull` and drops an unsupported destination track. Custom metadata lives in
  `CustomMangaManager` as `edits.json` keyed by work id (title, author, artist, description, genre,
  status -1 for no override), with the custom cover as a separate cache file. Backup carries fields
  602 (status), 800 (title), 801 (artist), 802 (author), 804 (description) and 805 (genre), and
  migration copies the custom info and cover file when the custom-info flag is on while the original
  metadata stays in the database.
- **Tachi**: `MigrationPlanner` takes a list of `MigrationEnhancedTracker` instances (a `fun
  interface` over `WorkKey`) and applies the same rule: a track bound to the source path is
  rewritten to the destination path when one tracker accepts both keys, dropped when the tracker
  accepts the source but not the destination, and left unchanged otherwise; a destination track with
  the same `syncId` keeps its own identity and only takes the higher `lastChapterRead`. Tachi has no
  tracker services yet, so `MigrationRepository` accepts an injectable list and the app passes an
  empty list; the rule is covered in JVM tests. Custom metadata is stored in SQLite tables
  `work_custom_info` (nullable text fields, status, genres-overridden flag, cover BLOB capped at 4
  MiB) and `work_custom_genre` (ordered names) via schema 3 (`2.sqm`), instead of an external JSON
  file and cache file. `WorkCustomInfo`/`WorkCustomCover` replace the J2K file keyed by database id,
  so a restored or imported work keeps its overrides with its WorkKey. Migration copies custom
  metadata, genres and cover bytes to the destination row in the same transaction; when the source
  has only a cover, destination metadata stays. Backups read and write the J2K field numbers above;
  an absent cover keeps an existing cover on restore, and J2K no-override markers (blank title,
  status 0 or -1) become null. Tachi adds field 1000 for cover bytes and field 1001 for the
  genres-overridden flag, because protobuf cannot distinguish an absent repeated field from an empty
  genre override; J2K ignores unknown fields. An oversized cover is ignored with a report entry
  instead of failing the restore.
- **Why**: the migration plan needs the same tracking behavior and the custom metadata must survive
  backup and migration for both manga and novel works without reading all cover blobs when only the
  presence is needed.
- **Evidence**: `MigrationPlannerTest` (11), `MigrationCustomInfoTest` (3),
  `LibraryBackupCustomInfoTest` (5), `LibraryMigrationTest` (2); the full gate passed on 2026-12-15
  (BUILD SUCCESSFUL in 1m; app 64, core:domain 218, core:data 59, core:backup 16 with 1 pre-existing
  skipped test, core:database 2, 0 failures). On a Moto G53 (`moto_g53_5G`) on 2026-12-15 with the
  debug build and a seeded library, Migrate -> Move on `Moto Custom Source` copied title, artist,
  author, description, status, two genres and hex `0102030405` cover bytes to `Moto Custom Source
  Dest` and unfavorited the source.
- **Risk**: no tracker service is implemented in the app, so enhanced tracking has no real-service
  validation; custom metadata has no editing or display UI yet, and a real SAF backup roundtrip of
  custom fields was not run on a device.

### D-68 LNReader plugins are installed and loaded through a bounded store and manager

- **J2K**: `NovelPluginManager` and `NovelPluginStore` in
  `app/src/main/java/eu/kanade/tachiyomi/novel/plugin/` fetch an LNReader repository index, download
  plugin code and an optional icon, validate `meta.id` against the entry, store
  `<dir>/<sanitized-id>/plugin.js`, `entry.json`, `meta.json` and `icon.png` with atomic per-file
  writes and `entry.json` last, register sources from installed plugins and fetch optional reader
  CSS/JS assets from the plugin download origin.
- **Tachi**: `NovelPluginManager` in `:core:extension/novel` implements `fetchIndex`, `install`,
  `install(entry, code)`, `uninstall`, `reloadInstalled`, `installed: StateFlow` and lazy QuickJS
  contexts through one `NovelRuntimePool`. It validates `meta.id`, caches bytecode, registers each
  plugin as a `NovelPluginSource` in `SourceRegistry` under `lnreader:<id>` and removes its source,
  pool context, session storage, bytecode and storage on uninstall. Installs and reloads share a
  mutex. Index and code downloads cap at 8 MiB, reject URL credentials, and icons are limited to 1
  MiB on a no-redirect client that follows `NovelNetworkPolicy.PublicOnly`; icon failures are logged
  and skipped. `NovelPluginStore` uses hashed folder names (`pluginFileName`) so arbitrary or long
  repository ids cannot collide or escape the plugin directory, caps code at 8 MiB raw / 4 Mi
  characters and icons at 1 MiB, writes `entry.json` last and ignores incomplete or corrupt folders.
  `FileNovelPluginStorage` adds per-plugin JSON storage with expiry, reserved web-storage key
  rejection, key/value counts and caps, atomic writes and corrupt-file recovery. The app wires it in
  `NovelPluginBindings` and reloads installed plugins separately at startup in `ExtensionStartup`.
  Debug builds expose broadcast actions for index, install, uninstall, browse and dump.
  `:source-novel-plugins` ships a consumer rule keeping `kotlin.UByteArray` fields so R8 does not
  rename `storage`, which the QuickJS JNI bridge reads by name.
- **Why**: LNReader repositories are user-supplied content. Unsafe ids need safe on-disk names,
  downloads and storage need bounds, and an unloadable plugin must not crash extension loading or
  the process; the QuickJS JNI field is package-private, so the generic Kotlin keep rules do not
  protect it under R8.
- **Evidence**: `NovelPluginEntryTest` (4), `NovelPluginStoreTest` (4), `FileNovelPluginStorageTest`
  (4) and `NovelPluginManagerTest` (6, including the recorded real Riwyat plugin), 24 tests in the
  `extension.novel` package including the existing `NovelPluginSourceTest` (6); full gate passed on
  2026-12-15 (BUILD SUCCESSFUL in 1m4s, local log, not kept; app 64, core:extension 218,
  source-novel-plugins 44, 0 failures). On a Moto G53 (`moto_g53_5G`) on 2026-12-15 with the debug
  build, the real `plugins.min.json` returned 394 entries, `eternalune` 2.5.0 installed with its
  1743-byte icon and registered, browse returned 12 popular titles, details for `To the Lover Who
  Will Betray Me` with 50 chapters and Chapter 1 with 16696 characters, uninstall removed it and a
  force-stop plus relaunch reloaded it from disk. On the signed nightly R8 build (arm64), before the
  consumer rule browse aborted with `JNI DETECTED ERROR ... fid == null` in
  `QuickJs.invokeJsFunction` because `kotlin.UByteArray.storage` was renamed; after the rule the
  same index, install and browse succeeded on 2026-12-15.
- **Risk**: there is no plugin management UI, automatic plugin update check or repository list yet;
  reader CSS/JS assets are not downloaded or stored until the novel reader uses them. Some real
  sites reject requests with Cloudflare/captcha or reach the device with a broken certificate chain
  (observed with `libread` and `1stkissnovel`), which is plugin/site behavior rather than a manager
  failure. The temporary nightly validation receiver was removed before the commit.

### D-69 Downloaded chapters are read before local or remote sources

- **J2K**: the reader resolves local files or the extension source; the download manager and
  download cache are separate from the reader content loader.
- **Tachi**: `AppReaderContentLoader` asks `OfflineReaderContent` first. `OfflineReaderContent`
  resolves the work/chapter metadata with the narrow `chapterDownloadInfo` query and the source
  directory name from the local source or the `SourceRegistry`, reads the downloaded artifact
  through `OfflineChapterReader` (manga directory/CBZ pages, novel HTML/TEXT/EPUB) and never falls
  back when an existing artifact is corrupt, incomplete or unreadable. Missing artifacts, missing
  library rows or unresolvable source directory names fall back to the existing local/remote path.
  `OfflineChapterReader.readMangaPage` returns page metadata and bytes from one lookup/archive
  decode; `OfflineReadFailure.PageMissing` maps to `PAGE_MISSING`. `EpubBook.open(bytes: ByteArray)`
  and `BytesArchive` parse a downloaded `content.epub` in memory without inflating entries while
  indexing, reject ZIP64, multi-disk, encrypted and unsupported entries and more than 50,000
  entries, and bound every entry read; novel EPUB text also caps the aggregate at 16 MiB.
  `CbzArchive.decode` streams CBZ entries and rejects more than 64 MiB per entry, 256 MiB total
  inflated bytes or 50,000 entries with `IOException` (mapped to `Incomplete`/`UNREADABLE`),
  counting directory, invalid-name and duplicate entries toward the limits.
- **Why**: downloaded chapters must work without the network, and downloaded EPUB bytes are
  untrusted input that must not trigger unbounded ZIP inflation or memory growth.
- **Evidence**: `OfflineReaderContentTest` (13), `AppReaderContentLoaderTest` (9),
  `LibraryDownloadInfoTest` (1), `OfflineChapterReaderTest` (15), `EpubBookTest` (26) and
  `CbzArchiveTest` (14); full gate passed on 2026-12-15 (BUILD SUCCESSFUL in 17s, local log, not
  kept; 1052 tests, 0 failures, 1 pre-existing skipped). Follow-up on 2026-12-16:
  `CbzArchive.decode` reuses one buffer and pre-sizes bounded output; `CbzArchiveTest` (16) and
  `OfflineChapterReaderTest` (17) add backslash, short-archive, truncated-archive and direct
  `readMangaPage(expectedPageCount)` coverage; gate `BUILD SUCCESSFUL in 1m 1s`, local log, not kept
  (1107 tests, 0 failures, 1 pre-existing skipped); the Moto G53 debug APK re-opened `Offline CBZ`
  from `Page 1 of 2` to `Page 2 of 2`. On a Moto G53 (`moto_g53_5G`) on 2026-12-15 with the debug
  build and seeded source-id-0 works, no local-source folders and downloaded artifacts in
  `files/downloads/Local source`, four works opened: `Offline Manga` (Page 1 of 2 to Page 2 of 2),
  `Offline CBZ` (Page 1 of 2 to Page 2 of 2), `Offline Novel` (`content.html` paragraphs) and
  `Offline Epub` (`content.epub` paragraphs), with no fatal exception in logcat.
- **Risk**: resolving the download directory still requires the source directory name from an
  installed source/plugin, matching the migration relocator limitation; the download management UI
  is still pending.

### D-70 Next-chapter preload uses `PreloadPolicy` with origin-isolated content loading

- **J2K**: `ReaderViewModel` triggers chapter preload from the viewer near the end or on page
  transitions, keeps the load state in `ReaderChapter`, and switches the chapter loader to download
  when a chapter becomes downloaded during the session. Page caching lives in the HTTP and download
  loaders.
- **Tachi**: `NextChapterPreloader` in `:feature:reader:shared` wraps the pure `PreloadPolicy` for
  one reader session. The manga reader triggers it from `PageShown`/`PageLoaded` at 80% or on the
  last page, and the novel reader from `OffsetShown` at 80%, `EndReached`, and `ContentFitsViewport`
  (emitted once per chapter text by `NovelReaderScreen` when the text fits the viewport, without
  recording progress or marking the chapter read). The preloader runs one request at a time, cancels
  and resets on chapter change, and cancels in-flight work when the ViewModel scope ends; it checks
  the request generation before applying a result, chooses origin from `isChapterDownloaded` and
  `isNetworkAvailable`, clears both cached source facts after `NO_AVAILABLE_SOURCE` or a failed
  prefetch so a later trigger can pick up a download or network change, and retries a failed target
  only after leaving and re-entering the transition or advancing 5% of the content length.
  `NovelReaderScreen` keys `NovelText` on the chapter text so a text change resets scroll, layout,
  restore, and viewport-fit state before a new `ContentFitsViewport` can be emitted.
  `ReaderContentLoader` adds `isChapterDownloaded`, `isNetworkAvailable`, `prefetchMangaChapter` and
  `prefetchNovelChapter`. `AppReaderContentLoader` caches page names and novel text keyed by source
  id, chapter path and `ContentOrigin`; a DOWNLOADED prefetch reads only the downloaded artifact and
  never falls back to the network, while a NETWORK prefetch reads only the local source for source
  id 0 or the remote source (warming the page names and first page bytes for manga). `ReaderCache`
  keeps 4 chapter entries per list, 32 MiB of page bytes and 32 MiB of novel text (estimated at 2
  bytes per UTF-16 char, evicting least recently used entries). `AndroidReaderNetworkStatus` checks
  `NET_CAPABILITY_INTERNET` on the active network and the manifest adds `ACCESS_NETWORK_STATE`.
- **Why**: preloading the next chapter should hide the source round trip without loading a chapter
  twice, should not retry every recomposition or page event after a failure, should not show a
  corrupt download as healthy by falling back to the network, and must keep memory bounded for large
  novels and many pages.
- **Evidence**: `AppReaderContentLoaderTest` (19), `ReaderCacheTest` (4),
  `AndroidReaderNetworkStatusTest` (3), `MangaReaderViewModelTest` (18), `NovelReaderViewModelTest`
  (18), `NovelReaderContentTest` (11), `PreloadPolicyTest` (26); full gate passed on 2026-12-16
  (BUILD SUCCESSFUL in 1m 34s, local log, not kept; 1100 tests, 0 failures, 1 pre-existing skipped).
  Follow-up on 2026-12-16: `AppReaderContentLoader` owns the novel-text cache (`networkNovelText`
  checks/writes it; the NETWORK prefetch delegates to it, while DOWNLOADED verifies the artifact;
  `RemoteReaderContent.loadText` only fetches and parses) and `NextChapterPreloader` logs only
  current-request failures; gate `BUILD SUCCESSFUL in 1m 1s`, local log, not kept (1107 tests, 0
  failures, 1 pre-existing skipped); the rebuilt Moto G53 debug APK with real LNReader plugin
  `eternalune` 2.5.0 opened Chapter 59 of `To the Lover Who Will Betray Me` with real text and Next
  chapter opened Chapter 60 with real text. Test follow-up on 2026-12-16:
  `AppReaderContentLoaderTest` (20) adds a local-source EPUB `prefetchNovelChapter(NETWORK)` test
  that deletes the EPUB after prefetch and asserts cached `novelText`; full gate `BUILD SUCCESSFUL
  in 19s`, local log, not kept (1108 tests, 0 failures, 1 pre-existing skipped). On a Moto G53
  (`moto_g53_5G`) on 2026-12-16, after the review fixes, with the rebuilt debug build and seeded
  source-id-0 works whose chapters 1 and 2 were downloaded, `Preload Manga` opened Chapter 1 at
  `Page 1 of 2`, swiped to `Page 2 of 2`, and Next chapter opened Chapter 2 at `Page 1 of 2`;
  `Preload Novel` opened Chapter 1 (both paragraphs; the chapter stayed unread in `tachi.db` after
  `ContentFitsViewport`) and Next chapter opened Chapter 2 (both paragraphs); logcat had no fatal
  exception and the app/seed were removed.
- **Risk**: network prefetch (remote manga and novel) is covered by JVM tests with `MockWebServer`
  and a fake `NovelTextSource`; remote novel opening and Next chapter were validated on the Moto G53
  with a real LNReader plugin, but whether the preload fetched before the tap and the prefetch speed
  were not observed, and remote manga network prefetch remains JVM-only; the download management UI
  is still pending.

### D-74 Backup preferences use typed batched stores, J2K conversions and privacy gates

- **J2K**: `BackupCreator.toBackupPreferences` copies raw `SharedPreferences` values with
  `library_sorting_mode` serialized to a String and filters `__PRIVATE_` keys unless
  `BACKUP_PRIVATE_PREFS` is set; extension repository keys have their own flag. `BackupRestorer`
  writes each preference one by one with the three fork conversions and writes source preferences
  directly to `AndroidPreferenceStore(sourcePreferences(sourceKey))` (`BackupCreator.kt:296-356`,
  `BackupRestorer.kt:532-657`).
- **Tachi**: `:core:backup` depends only on neutral `BackupPreferenceStore`, `BackupPreferenceValue`
  (including `Unsupported`) and `BackupSourcePreferenceProvider` interfaces; `:app` adapts
  `AndroidPreferenceStore` and `sourcePreferenceStore`. Backup omits `__PRIVATE_` keys unless
  `BACKUP_PRIVATE_PREFS` is set, excludes `extension_repos`/`extension_repo_metadata` from app
  preferences and exports them only with `BACKUP_EXTENSION_REPOS`; restore handles app,
  extension-repo and source flags independently. Accepted values are written in one `writeAll` batch
  per store; previous values and absent keys are captured first, and a failed later store or
  database restore rolls them back through `writeAll`/`removeAll` (D-53). Existing values with an
  incompatible stored type, duplicate preference/source keys and invalid or unknown source keys are
  reported in `BackupRestoreReport.ignored` and skipped instead of overwriting raw storage. The
  conversions are exactly `library_sorting_mode` Int↔String (`LibrarySort`), the five Mihon Long→Int
  keys and `extension_installer` String→Int (`SHIZUKU=1`, `PRIVATE=2`, otherwise 0). `:app`
  enumerates installed `ConfigurableSource` stores and accepts only `source_<digits>` keys for
  restore. `novel_plugin_storage`, WebView sessions and cookies never enter the snapshot or backup.
- **Why**: the core must stay JVM-only and testable, writes must be atomic per store, and restoring
  a foreign or damaged backup must not corrupt typed storage, leak private preferences or touch
  plugin/session secrets.
- **Evidence**: `LibraryBackupPreferencesTest` (all types, conversions, privacy, app vs repo vs
  source flags, source key isolation, mismatches/duplicates, batch writes, runtime failure rollback,
  runtime write failure), `BackupFormatTest` (J2K sealed preference wrapper wire format),
  `LibraryBackupAtomicityTest` (database failure restores app/repo/source preferences), and
  `AndroidBackupPreferenceStoreTest`/`AndroidBackupSourcePreferenceProviderTest` (Robolectric). JVM
  only; no device run.
- **Risk**: a preference whose stored type conflicts with the backup value is left unchanged and
  reported, where J2K might overwrite through a raw getter; a backup with an invalid source key
  cannot write outside the `source_<digits>` preference files, and extension plugins must keep
  private data in `novel_plugin_storage` rather than source preferences to keep it out of backups.

### D-75 Merged members and highlights restore against stored chapters with reports

- **J2K**: `BackupCreator.backupManga` exports `mergedMembers` only when the work source is 6969 and
  exports highlights when chapters are included; `BackupRestorer` restores merged members only for
  source 6969, creates missing member works hidden/non-favorite, inserts highlights inside
  `runCatching` and only logs failures (`BackupCreator.kt:204-250`, `BackupRestorer.kt:254-285`).
- **Tachi**: exports `mergedMembers` for every work record that has them, inserts missing members as
  hidden/non-favorite works with member title/thumbnail and the parent kind, updates existing member
  references in place and reports self, duplicate and missing members. Highlights require a stored
  chapter after chapters are restored; invalid ranges or missing chapters are reported and skipped,
  and duplicate/equal highlights are deduplicated by `(chapterPath, start, end)` so repeat restores
  are idempotent. Custom metadata and cover (Tachi fields 1000/1001, 4 MiB cover cap) restore only
  when custom info is valid; missing category memberships/orders are reported.
- **Why**: merged and highlight data in J2K backups can reference works or chapters that are not
  present; restoring what resolves and reporting the rest prevents dangling foreign keys and hidden
  data loss without aborting valid works.
- **Evidence**: `LibraryBackupFlagsTest` (highlights, merged member restore for a non-6969 work,
  self/duplicate/missing reports, idempotent repeat), `LibraryBackupCustomInfoTest`,
  `LibraryBackupValidationTest`, `LibraryRestoreTest`. JVM only; no device run.
- **Risk**: J2K ignores the Tachi-only custom cover and overridden-genres fields when importing a
  Tachi backup; restoring merged members on a non-6969 work is a Tachi extension of the J2K layout.
  A highlight whose chapter is absent is skipped rather than forcing a chapter insert.

## core:preferences

### D-71 Beta build type default differs and preference values stay raw

- **J2K**: `app/build.gradle.kts:45` sets the `BuildConfig.BETA` default to false, and the separate
  `beta` build type sets it to true (`app/build.gradle.kts:119-123`). The nightly workflow builds
  `assembleStandardRelease` with `BUILD_CHANNEL=nightly` (`.github/workflows/nightly.yml:52`), so
  nightly also uses `BuildConfig.BETA=false`. `PreferencesHelper.kt:635` reads `check_for_betas`
  with that default. `PreferencesHelper.kt:134-138` picks `light_theme` and `dark_theme` from
  `Themes` using `DynamicColors.isDynamicColorAvailable()` from Material 1.14.0.
  `PreferencesHelper.kt:482-534` stores `extension_repo_metadata`, `browse_search_history` and
  `saved_searches` through JSON serializers for maps and lists; other enum preferences store enum
  names as strings through `getEnum`.
- **Tachi**: `:core:preferences` has no `BuildConfig` and no `beta` build type, so `checkForBetas()`
  defaults to `false` in every Tachi build. `lightTheme()` and `darkTheme()` return
  `Preference<String>` with the same enum names (`MONET`, or `DEFAULT` when dynamic color is
  unavailable) because `Themes` belongs to `:core:designsystem`; `DynamicColorSupport` reproduces
  Material 1.14.0's `DynamicColors.isDynamicColorAvailable()` from its cached bytecode (API < 31
  false, API >= 33 true, API 31-32 manufacturer/brand allowlist with Samsung gated on One UI >=
  4.1), without adding Material or AppCompat. The three object preferences return the raw JSON
  strings with the same serialized defaults (`"{}"` for the metadata map, `"[]"` for both search
  lists); callers decode and validate them. Backup and download directory defaults use the fixed J2K
  app folder `TachiyomiJ2K` (`R.string.app_name`), not the Tachi build label. String-backed enums
  (`FlashColor`, `TappingInvertMode`, `ReaderHideThreshold`, `SecureScreenMode`, `ShowRecentsDls`,
  `GroupType`) persist names through `getEnum` and fall back to their default on an invalid name.
  Int-backed `InstalledExtensionsOrder` and `MigrationSourceOrder` keep the J2K integer values and
  their `fromValue` fallback.
- **Why**: the module cannot depend on app `BuildConfig`, `:core:designsystem` or feature-owned
  serialized models, and raw JSON keeps the stored bytes identical for backup and restore. Tachi has
  no beta build type, so the default stays false; the Material allowlist is reproduced so API 31-32
  devices get the same theme defaults as J2K.
- **Evidence**: working tree tests `PreferenceParityTest` (all 283 keys, literal defaults, enum
  names and invalid fallback), `DynamicColorSupportTest` (API 30, 31, 32 and 33, allowlists and
  Samsung One UI thresholds), `PreferencesDefaultsTest` (theme defaults, J2K-named directories
  independent of the app label and `check_for_betas=false`), `PreferenceSnapshotTest` (typed capture
  and restore) and `PreferenceFlowTest`. No device run.
- **Risk**: a J2K `beta` build type install with no stored `check_for_betas` defaults to true in
  J2K, while Tachi defaults to false until the user enables beta checks; J2K release and nightly
  installs both default to false and are unaffected. Consumers must decode the raw JSON strings and
  ignore malformed values; persisted preferences remain compatible with J2K.

## core:designsystem

### D-72 Theme presets are contrast-tested Kotlin color schemes

- **J2K**: theme presets are Android XML `ThemeOverlay` resources
  (`app/src/main/res/values/themes.xml` and related files); `Context.toComposeColorScheme` reads the
  current XML attributes into Material 3, `AppearanceStyle` applies corner, contrast and font
  overlays, and `Themes` carries `styleRes` and AppCompat night-mode constants. AMOLED and dynamic
  color come from XML overlays and the active Android theme; `Theme.Base` disables
  `elevationOverlayEnabled`.
- **Tachi**: `:core:designsystem` stores the eleven `Themes` as complete light and dark
  `ColorScheme` tables, including the 12 `*Fixed` roles (`primaryFixed`, `primaryFixedDim`,
  `onPrimaryFixed`, `onPrimaryFixedVariant` and the `secondary`/`tertiary` equivalents), derived per
  palette and identical between each theme's light and dark schemes. J2K theme overlays contain
  palette pairs below WCAG AA; for example, J2K Sapphire Dusk light maps `colorSecondary` to
  `#12524B` (`values/colors.xml:136`) with `colorOnSecondary` black (`values/themes.xml:176-177`,
  `values/colors.xml:78`), 2.33:1, and J2K dark `colorSecondary` `#CCE5FF`
  (`values-night/colors.xml:43`) pairs with white `colorOnSecondary` (`values/themes.xml:26`) at
  about 1.3:1. Tachi adjusts the affected roles until every text pair reaches 4.5:1 and
  `outline`/`surface` reaches 3:1 for every theme; these examples are not an exhaustive list of J2K
  failures. Error roles copy the J2K `colorError` attributes (`values/themes.xml:42-45`, matching
  `values/colors.xml:23-26` and `values-night/colors.xml:22-25`); `inversePrimary` comes from each
  palette (`colorPrimaryInverse`), and only `inverseSurface`/`inverseOnSurface` keep the M3 baseline
  because J2K's theme XML does not map them (the `tachiyomi_inverse*` color resources are
  unreferenced by the themes and `toComposeColorScheme` does not copy them). AMOLED sets
  `background`, `surface`, `surfaceVariant`, `surfaceContainer`, `surfaceContainerLow`,
  `surfaceContainerLowest` and `surfaceDim` to pure black, uses `#0D0D0D` and `#1A1A1A` for the high
  containers, and disables tonal elevation with `LocalTonalElevationEnabled provides false` so
  elevated surfaces stay black as in J2K. Contrast `MEDIUM` maps `outlineVariant` to `outline`;
  `HIGH` maps `onSurfaceVariant`, `outline` and `outlineVariant` to `onSurface`. `TachiTheme`
  accepts `theme`, `nightMode`, `amoled`, `contrast`, `corners`, `font`, `density` and
  `reduceMotion`; `Themes.MONET` uses dynamic color on API 31+ only when `dynamicColor` is true and
  otherwise falls back to its static palette, preserving existing `dynamicColor = false` previews
  and baselines. `YOTSUBA` never follows the system dark setting. Density scales `TachiSpacing`
  tokens rather than changing Android density; reduce motion combines the preference with
  `Settings.Global.ANIMATOR_DURATION_SCALE == 0` observed through a `ContentObserver`. The rounded
  font is the copied J2K Nunito variable font, with its OFL license at
  `core/designsystem/src/main/assets/licenses/nunito-OFL.txt`, and copied vectors drop XML `?attr`
  tints and are tinted in Compose.
- **Why**: Compose needs complete M3 schemes for every preset, the existing Tachi previews must keep
  their colors, and accessibility requires AA contrast for every theme and contrast level.
- **Evidence**: `ThemesTest`, `ThemeContrastTest` (all themes in light, dark, dark AMOLED and every
  AMOLED × contrast-level combination, including fixed-role contrast pairs and checks that fixed
  roles follow each theme and differ from the M3 baseline), `TachiMotionTest`, `TachiThemeTest`
  (including an AMOLED `Surface(tonalElevation = 3.dp)` pixel check), `ThemesResourceTest` (28 tests
  in `:core:designsystem:unitTest`) and the seven `ComponentShowcaseTest` Roborazzi baselines in
  `:core:ui`; gate `ktlintFormat quality unitTest --build-cache --max-workers=2` passed on
  2026-12-16 (BUILD SUCCESSFUL in 22s, local log, not kept; 1173 tests, 0 failures, 7 skipped).
- **Risk**: theme colors for the adjusted presets differ slightly from J2K on screen, and
  `TachiAppearance` exposes tokens rather than Android theme attributes; feature screens must read
  colors and spacing from `MaterialTheme`/`LocalTachiSpacing` instead of XML resources.

## core:ui

### D-73 CoverPalette derives HSL schemes from AndroidX Palette swatches

- **J2K**: `CoverScheme` uses Material color utilities (`SchemeTonalSpot` and `Hct`) from one accent
  integer and wraps XML views through Android 11 `ColorResourcesOverride`; Compose reads the
  generated `DynamicScheme`.
- **Tachi**: `CoverPalette` runs AndroidX Palette on a bitmap (`fromPalette`, choosing the first
  available vibrant, dark vibrant, light vibrant, muted, dark muted, light muted or dominant swatch)
  or accepts a swatch list (`fromSwatches`, choosing the swatch with the largest `population`). The
  chosen swatch derives a deterministic HSL Material-3-like light or dark `ColorScheme` with
  hue-shifted secondary/tertiary roles, black-or-white `on*` colors, `onSurfaceVariant` and
  `inversePrimary` checked by `ensureContrast` at 4.5:1, and `outline` checked by `ensureContrast`
  at 3:1 against `surface`; `outlineVariant` remains an unchecked decorative tonal role. An empty or
  missing swatch returns the caller's fallback scheme; the returned `CoverColors` also carries a
  light (0.48) or dark (0.72) black scrim. `CoverImage` uses Coil 3 with a themed loading/error
  placeholder, configurable crop, crossfade and shape, and image semantics only when a description
  is supplied. Copied core-ui badge icons use static black fills and are tinted by Compose instead
  of XML theme attributes.
- **Why**: `androidx.palette` is the selected dependency and does not expose Material color
  utilities; deterministic contrast checks keep cover-derived text readable for any swatch and tests
  need a synthetic bitmap path without network access.
- **Evidence**: `CoverPaletteTest`, `CoverImageTest`, `LibraryBadgeTest`, `StatesTest`,
  `SearchFieldTest`, `TabsAndChipsTest`, `ButtonsAndTargetsTest`, `DialogSheetTest` and
  `ComponentShowcaseTest` (37 tests in `:core:ui:unitTest`); gate passed on 2026-12-16 (BUILD
  SUCCESSFUL in 22s, local log, not kept; 1173 tests, 0 failures, 7 skipped).
- **Risk**: cover-derived hues and tonal steps are close to, but not identical to, J2K's
  `SchemeTonalSpot`; features that need the J2K color role values must use the tokens returned by
  `CoverPalette` instead of recomputing them.

## core:data

### D-76 Legacy import maps manual order and reports gaps outside tachiyomi.db

- **J2K**: `CategoryTypeMapping.kt:95-106` parses `categories.manga_order` as a sort letter or a `/`
  separated manga id list, and `LibraryPresenter.kt:1653` (`rearrangeCategory`) stores the dragged
  order there; `LibraryPresenter.kt:764` keeps the last occurrence when an id repeats;
  `LibraryPresenter.kt:1672` (`moveMangaToCategory`) appends moved ids. `CustomMangaManager.kt:15`
  stores edited title, author, artist, description, genres and status in `edits.json` under
  `Context.getExternalFilesDir(null)` and loads it at startup; `CoverCache.kt:157` stores custom
  covers in a cache directory keyed by `DiskUtil.hashKeyForDisk(manga.id.toString())`, outside the
  SQLite database. The Default category keeps its manual order in the `default_manga_order`
  preference as `/` separated legacy manga ids.
- **Tachi**: v29 and v30 import maps numeric `manga_order` lists to `work_category.position` after
  translating legacy manga ids, uses the last occurrence index of repeated ids and then compacts the
  accepted positions, ignores unknown or outside-category ids without failing, and no longer reports
  a manual-order issue for imported lists. `WorkRecord.categoryPositions` exposes positions when
  category associations are read. `CategoryRepository.rearrangeCategory` rewrites a category's order
  transactionally and clears `manga_sort`; `saveCategory` with a non-null `manga_sort` clears all
  positions in the same transaction, so switching back to manual order does not revive the old
  order. Restore keeps imported positions for categories it creates; for an existing manual category
  (`manga_sort` null) it appends new associations after existing ones using a per-category base of
  `MAX(position) + 1` calculated once before insertion (0 when there are no positions); for an
  existing sorted category it leaves new associations without positions so the destination sort
  wins. Positions of associations that already exist never change. J2K's backup format has no field
  for this per-category order, so Tachi keeps the format unchanged and backup/restore does not carry
  positions. `LegacyDatabaseImport` reads only `tachiyomi.db` and never reads, imports or deletes
  `edits.json`, the custom cover cache or the `default_manga_order` preference; v29 and v30 imports
  always report `LegacyImportLimitation.CUSTOM_INFO_AND_COVERS`. Custom info and covers that already
  exist in Tachi's own database stay covered by backup and restore.
- **Why**: database order lists translate to imported work rows and remain useful on migration;
  these edits and preferences live in external files or preference keys keyed by J2K manga ids, not
  in `tachiyomi.db`, so importing them during the legacy database import would go beyond the
  database contract and could attach data to the wrong work when only source and URL are preserved.
  Changing the backup format would break parity with J2K backups. Appending restored works after
  existing manual positions avoids colliding with the destination's order without rewriting
  associations that already exist.
- **Evidence**: `LegacyDatabaseImportTest`, `LegacyDatabaseImportIgnoredTest`,
  `LegacyDatabaseImportOrderTest`, `LegacyDatabaseImportErrorsTest`, `LibraryMigrationTest`,
  `CategoryRepositoryTest`, `LibraryMembershipOperationsTest` and `LibraryRestoreTest`; targeted
  tests for `:core:database`, `:core:data` and `:core:backup` plus
  `:core:database:verifyMainTachiDatabaseMigration` passed on 2026-12-16.
  `AndroidLegacyDatabaseSourceTest` was not rerun; no device run.
- **Risk**: after importing only `tachiyomi.db`, custom titles, descriptions, genres, status and
  custom covers from J2K are missing until the user edits them again or restores a backup; the
  Default category manual order is not imported, and positions for works not yet in Tachi's database
  are absent after restoring a J2K backup. A work added later to a manual category has no position
  and appears last in Tachi, while in J2K it appears first when added through the category selector
  and last when dragged.

### D-77 Legacy import omits novel_plugin_storage entries

- **J2K**: v30 (`DbOpenCallback.kt:62,212`) creates `novel_plugin_storage(plugin_id, key, value,
  expires)` for LNReader `@libs/storage`; values are JSON and `expires` is epoch millis or 0
  (`NovelPluginStorageTable.kt`).
- **Tachi**: v30 schema validation requires the table, `LegacyDatabaseImport` counts its rows,
  reports `omittedPluginStorageEntries` and adds `LegacyImportLimitation.NOVEL_PLUGIN_STORAGE` plus
  one aggregate ignored issue when the count is non-zero; the rows are not copied into Tachi's
  `novel_plugin_storage` table. Unknown legacy tables are likewise reported with their row count.
- **Why**: plugin storage holds LNReader plugin session and cache data and is excluded from backups
  like WebView storage and cookies; copying it could carry plugin credentials or stale state under
  plugin ids that differ in Tachi.
- **Evidence**: `LegacyDatabaseImportTest` (v30 fixture with two `novel_plugin_storage` rows) and
  `AndroidLegacyDatabaseSourceTest`; targeted `:core:data:unitTest` (109 tests, BUILD SUCCESSFUL in
  3s) and `:app:unitTest` (100 tests, BUILD SUCCESSFUL in 19s) passed on 2026-12-16 (local logs, not
  kept). No device run.
- **Risk**: after legacy import, LNReader plugins start with empty `@libs/storage`; users may need
  to sign in again or re-enter plugin settings.

## app

### D-78 App language uses platform locale APIs and manual recreation below API 33

- **J2K**: `SettingsGeneralController.kt:268-275` calls
  `AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(value))`, clears or
  stores `app_language` only below API 33 and lets AppCompat apply the locale; its language list
  comes from the device locales.
- **Tachi**: `AppLocale` stores `app_language` (`""`, `"en"`, `"pt-BR"`; unsupported values fall
  back to system) and a Tachi-only `app_language_last_synced` key outside J2K parity; absence of
  that key means no language was ever synchronized. On API 33+ `AppLocale.syncPlatformLocale` reads
  the stored preference (not ViewModel state) and reconciles three inputs through pure
  `resolveLanguageSync(preference, platform, lastSynced)`: on first sync an explicit supported
  platform locale wins, otherwise the stored preference; if the preference differs from the
  last-synchronized value the app changed its choice and preference wins; otherwise if the platform
  differs from the last-synchronized value Android changed its locale and the platform wins (an
  empty platform list is Follow system); otherwise nothing changes. Synchronization writes only the
  preference, platform locale or last-synchronized key that differs, always in the order preference
  -> platform -> last-synchronized, so an interruption after any write converges to the same result
  on the next sync and a second sync performs no writes. An unsupported platform language (a locale
  tag the app does not support) is ignored and left untouched: it neither overwrites the stored
  preference nor is overwritten by sync, repeated syncs perform no writes, and an explicit in-app
  language change still replaces it with the supported choice. Sync runs on initial composition,
  when `app_language` changes in the app or through a backup restore, and on resume when the app
  returns to the foreground; API 33+ keeps no previous or last-applied language state in Compose. On
  API 29-32 behavior is unchanged: `MainActivity` wraps `attachBaseContext` with the stored locale
  and `AppLocale.apply` recreates the Activity on change. `res/xml/locales_config.xml` declares `en`
  and `pt-BR`, the manifest sets `android:localeConfig`, and `SettingsLanguageRows` shows the
  language restart hint only below API 33.
- **Why**: AppCompat is not part of the Tachi stack and the app supports only English and pt-BR; the
  platform APIs cover both API ranges without adding AppCompat. Android 13's per-app language
  selector changes `applicationLocales` without updating `app_language`, while in-app and restored
  preferences write `app_language`; comparing both against the last synchronized value identifies
  which side changed without in-memory previous-language state, avoids overwriting a user choice,
  and the unsupported-platform rule prevents cycles while preserving the stored choice.
- **Evidence**: `AppLocaleTest`, `LanguageSyncTest` (complete reconciliation table and interruption
  after every write point), `AppLanguageTest`, `MainViewModelTest`, `SettingsViewModelTest`,
  `SettingsScreenTest` and `MainContentTest` (Portuguese strings) cover reconciliation, write order,
  unsupported platform handling, backup restore and the API 29-32 configuration override.
  Robolectric/JVM verification only; the Moto G53 session on 2026-12-16 confirmed storing and
  recreating the Activity with `Português (Brasil)` and restoring the language; evidence in local
  device reports, not kept.
- **Risk**: on API 29-32 changing the language recreates the Activity; unsupported stored locale
  strings become system default, unlike J2K's full device locale list, and an unsupported platform
  locale stays in place on API 33+ until the app changes language or Android selects a supported or
  system locale.

### D-79 Compose shell uses Navigation 3 and a shared nested-scroll bar controller

- **J2K**: `MainActivity` attaches a Conductor `Router` (`MainActivity.kt:571`), shows XML
  `NavigationView`/`BottomNavigationView` menus, updates the Novel tab in `updateNovelsTab()` from
  `lifecycleScope` and `hasNovels()` (`MainActivity.kt:1174-1197`) and hides the bottom bar from
  `LibraryController`'s `SwipeRefreshLayout` listener and `hideBottomNavOnScroll` preference
  (`LibraryController.kt:347,479`).
- **Tachi**: `MainActivity` hosts `MainScreen` -> `TachiNavDisplay` with one Navigation 3
  `NavBackStack` owned by `rememberNavBackStack`; the configured `starting_tab` builds the start
  route only when no saved stack exists. `TachiNavDisplay` derives the shown destination from
  `destinationOf(backStack.lastOrNull())` and passes it to `MainContent`, the bottom bar and the
  side rail; `MainUiState` stores no current destination or navigation version. Top-level tab taps
  and system Back mutate the stack directly: a tab tap is a no-op when that destination is already
  shown, otherwise it replaces the root route and removes child routes; Back pops a child route or
  honors `back_to_start` by returning to the start destination or exiting. `MainViewModel` receives
  `DestinationShown` only to track the last used `starting_tab` and re-show the bottom bar, never to
  mutate navigation. `PreferenceBindings`, not `MainViewModel`, owns and provides
  `NovelAvailability`: a tri-state `Flow<Boolean?>` from `novelAvailabilityFlow` combining
  `LibraryRepository.favoriteNovelAvailability()` and
  `NovelPluginManager.installedPluginAvailability()`. The Novels tab is visible only for `ALWAYS` or
  `AUTO` with available novels, and definitively hidden only for `NEVER` or `AUTO` with unavailable
  novels. Hidden-Novel fallback is idempotent stack reconciliation in `TachiNavDisplay`: when the
  Novel tab is definitively hidden and the stack is only the Novel root, the root is replaced with
  the manga Library route; if a child route is open over the Novel root the child stays until Back
  returns to the Novel root, then the root is replaced; unknown availability keeps a restored Novel
  root intact. `MainContent` renders a custom M3-styled bottom bar with two-line auto-sized labels
  and an expandable/collapsible side rail (96dp collapsed, 280dp expanded and only from 1200dp of
  width, 48dp minimum touch targets for collapsed and expanded items) whose toggle and Appearance
  switch persist `side_nav_expanded`, and applies one `BottomNavScrollConnection` through
  `Modifier.nestedScroll` around screen content, so any scrollable screen hides and restores the
  bottom bar without each screen owning the behavior. `MainViewModel` observes preferences and the
  `NovelAvailability` flow, normalizes ineligible stored dark themes to Monet (the Appearance dark
  theme list excludes `YOTSUBA`), and Appearance reuses the design-system font and reduce-motion
  summary strings. Placeholder Recents/History/Updates/Browse screens and Settings use the same
  shell. Entry, Manga/Novel reader and Migration routes keep their existing screens.
- **Why**: the Compose stack has no Conductor or XML navigation menus, and a shell-level nested
  scroll connection keeps the hide-on-scroll behavior reusable across screens instead of duplicating
  it in Library.
- **Evidence**: `MainNavigationTest`, `MainViewModelTest`, `NovelAvailabilityTest`,
  `MainContentTest`, `MainSideRailTest` (collapsed touch-target bounds), `TachiNavDisplayTest` (tab
  selection, Back behavior, `StateRestorationTester` coverage of restored Browse/Settings/Entry
  stacks, hidden Novel roots, unknown availability, open child routes and retained ViewModel
  recreation), `MainContentScreenshotTest` (including Portuguese and font-scale baselines) and
  `SettingsScreenTest` cover tri-state visibility, stack ownership and restoration. The Moto G53
  sessions on 2026-12-16 covered the navigation shell, themes/AMOLED, `starting_tab`, Novel tab
  visibility, bottom bar hidden in Settings, `back_to_start` ON/OFF and navigation back to the start
  tab; evidence in local device reports, not kept.
- **Risk**: Navigation 3 single-root replacement differs from J2K's router stack for top-level tabs
  and Settings; placeholder Recents/History/Updates/Browse screens do not yet host their final
  content or search/toolbar actions.

### D-80 Legacy import prompt dismissal is stored in a Tachi-only preference key

- **J2K**: J2K opens `tachiyomi.db` as its own database (`DbOpenCallback.kt:27`), so it has no
  first-open import prompt; not re-checked for an equivalent dismissal preference.
- **Tachi**: `MainScreen` hosts `LegacyImportDialog` once inside `TachiTheme`, above every
  destination. `AppGraph` exposes `LegacyImportViewModel`, created through the Activity
  `ViewModelStore` like `MainViewModel`, so the first-open check runs once when that ViewModel is
  created; rotation or Activity recreation with the retained ViewModel neither repeats the check nor
  interrupts an import in progress, which stays in `Importing`. The automatic check keeps the
  initial state dismissed and only moves to `Available` or `Failed` when the legacy database check
  runs; it stays dismissed without calling `check()` when `legacy_import_prompt_dismissed` is `true`
  (`PreferenceStore.getBoolean`), when `LibraryRepository.hasFavoriteWorks()` is `true`, or when
  reading the preference or favorites fails (the exception is logged with its stack trace). When
  `check()` reports that `tachiyomi.db` is absent, the automatic state also stays dismissed.
  `Checking` is shown only for the manual `OpenManually` event. "Not now" and a successful import
  persist `legacy_import_prompt_dismissed=true`; closing `Available` with Back/outside tap, closing
  `Failed`, or failing to import leaves it unset. After a successful import, `MainScreen` signals
  the Library entry, which sends `LibraryEvent.Resumed`, so the Library shows the imported works
  without restarting the app. The key is a local constant in `LegacyImportViewModel`, outside
  `PreferenceKeys` and J2K preference parity.
- **Why**: Tachi needs to remember a prompt that J2K never had without changing J2K's preference
  schema or parity tables, and startup must not crash or flash a dialog for users who dismissed it,
  have favorites, lack the legacy file or hit unreadable storage. Retaining the import ViewModel
  keeps one in-progress import and one automatic check across configuration changes, and signalling
  the Library entry refreshes it while the dialog overlays an active screen.
- **Evidence**: `LegacyImportViewModelTest` (initial dismissed state, silent automatic states,
  favorite/stored dismissal/absent, log captures, manual paths and races), `MainScreenTest` (first
  open over the Library, silent states, "Not now" and manual entry, recreation while importing,
  Settings → Advanced path, Library refresh after import) and the existing `PreferenceParityTest`
  table. The Moto G53 session on 2026-12-16 confirmed first-open Available, `Agora não` persisting
  across relaunch and the manual Advanced path; evidence in a local device report, not kept.
- **Risk**: a J2K backup does not carry this Tachi-only dismissal, so a fresh Tachi install with the
  legacy database present and no favorites asks once.

### D-81 Legacy import dialog is localized with typed errors and a manual event

- **J2K**: not re-checked; J2K has no legacy import dialog or typed legacy import errors because it
  owns `tachiyomi.db` directly.
- **Tachi**: `LegacyImportDialog`/`LegacyImportDialogContent` show a Material 3 `AlertDialog` with
  EN and pt-BR strings for title, body, actions, indeterminate checking/importing progress, success,
  failure, manual not-found message and every typed `LegacyImportError` (`Locked`, `Corrupt`,
  `UnsupportedVersion(version)`, `MissingSchema`, `Io`, `InvalidData`); counted nouns use Android
  plurals for works, categories, chapters and ignored items, so English plural sentences match SPEC
  and pt-BR success reads `Importação concluída: %1$s, %2$s e %3$s.`. Generic safe messages avoid
  showing paths or raw `reason`/`message` fields. `Importing` hides actions and blocks back/outside
  dismissal. `OpenManually` re-runs the check ignoring dismissal and favorites, shows `Checking`,
  enters `NotFound` with a short localized message and Close when the legacy database is absent (the
  automatic check still dismisses silently), and does not persist dismissal. Unexpected check/import
  exceptions are logged before mapping to `Io`, and cancellation rethrows. Settings → Advanced has
  one "Import from TachiyomiJ2K" item whose `onImportLegacy` callback rises through `SettingsScreen`
  and `TachiNavDisplay` to `MainScreen`, which sends `OpenManually`; `:feature:settings` does not
  depend on `:core:data`.
- **Why**: legacy database failures are local user-facing states and must be translatable and safe;
  the manual path must remain reachable after "Not now" and must not be blocked by favorites, and a
  manual open without an old library must give visible feedback instead of doing nothing.
- **Evidence**: `LegacyImportUiStateTest`, `LegacyImportViewModelTest`,
  `LegacyImportDialogContentTest`, `LegacyImportDialogContentScreenshotTest`,
  `SettingsAdvancedContentTest`, `SettingsAdvancedContentScreenshotTest` (EN and pt-BR, light, dark,
  font scale 2.0) and `MainScreenTest` cover the manual path and not-found message. The Moto G53
  sessions on 2026-12-16 covered Available, Done, corrupt, v29/v30 and not-found in EN/pt-BR,
  preserving the legacy file hash and leaving no legacy sidecars; evidence in local device reports,
  not kept.
- **Risk**: the not-found message is not persisted, so repeating the manual command shows it again.
  Untranslated locales fall back to English.

### D-82 Library sorts add author, artist, source and random criteria beyond J2K

- **J2K**: `LibrarySort.kt` has `Title`, `LastRead`, `LatestChapter`, `Unread`, `TotalChapters`,
  `DateAdded`, `DateFetched` and `DragAndDrop` only, and encodes category sort chars `a`-`n` plus
  `D` for drag-and-drop (`categoryValue`/`categoryValueDescending`); author, artist, source and
  random sorting do not exist there.
- **Tachi**: `LibrarySort` adds `AUTHOR`, `ARTIST` and `SOURCE` (natural-order comparison of
  credits/source name, missing values last in ascending order, and the direction also reverses where
  missing values go; title tie-break). It adds `RANDOM` using an injectable `Random`
  (`LibrarySorting.sorted(..., random: Random = Random.Default)`): production shuffles randomly and
  only tests inject a seeded `Random` for a deterministic order. It extends category encoding with
  `o`/`p`, `q`/`r`, `s`/`t` and `u`/`v`. `LibraryCategory.sorting` still falls back to the global
  `LibrarySorting` for null/unknown chars, and `LibraryEntrySorting` applies ascending or descending
  direction to every criterion.
- **Why**: SPEC §4.2 and §6.1 require sorting by author, artist and source in Tachi even though J2K
  lacks those menu entries; the extra category chars are needed for per-category sorting.
- **Evidence**: `LibrarySortExtendedTest`, `LibraryCategorySortingTest`; unit tests and quality
  checks passed on 2026-12-16. No device run.
- **Risk**: J2K or another reader that does not know the extra category chars falls back to its
  default sort for a Tachi category using author/artist/source/random sort; J2K has no direct
  author/artist/source sort control.

### D-84 Per-category manual library order is stored in work_category.position

- **J2K**: `Category.manga_order` (`CategoryTable.kt:14`) stores the drag-and-drop manga id order;
  `LibraryPresenter.rearrangeCategory` sets `manga_sort = null` and writes the order to the database
  (or `default_manga_order` for the default category).
- **Tachi**: schema v4 stores `work_category.position` (`3.sqm`, task A9);
  `WorkRecord.categoryPositions: Map<CategoryKey, Int>` exposes it and
  `CategoryRepository.rearrangeCategory(key, orderedWorkKeys)` writes the order and clears
  `manga_sort`. `LibraryCategory` carries only `mangaSort`, and `LibraryQuery.arrange` accepts
  `categoryManualOrder: Map<Long, Map<WorkKey, Int>>` from the caller; a non-empty order is used
  when `mangaSort` is `null` or `'D'`, otherwise the category falls back to its own/global sort.
  Legacy v29/v30 import translates `manga_order`; J2K backup does not carry the order (D-76). The UI
  caller still has to pass persisted positions into `arrange` (B2).
- **Why**: SPEC §4.2 and §6.1 require manual order and drag inside a category, and J2K stores the
  order as legacy manga ids that do not exist in Tachi's work key model.
- **Evidence**: `LibraryCategorySortingTest`, `CategoryRepositoryTest`,
  `LegacyDatabaseImportOrderTest`, `LibraryQuery.arrange`; unit tests of `:core:domain`,
  `:core:data` and `:core:database` and quality checks passed on 2026-12-16. No device run.
- **Risk**: see D-76 for backup and default-category limits; a work added later to a manual category
  has no position and sorts last in Tachi.

### D-85 zh-Hans and zh-Hant tags classify as manhua despite J2K case mismatch

- **J2K**: `Manga.kt:166,244` lowercases tags with `Locale.US` before `isManhuaTag`, while
  `isManhuaTag` lists `"zh-Hans"` and `"zh-Hant"` with uppercase letters; tags that lowercase to
  `zh-hans`/`zh-hant` therefore do not match those entries and fall through to manga unless another
  manhua tag or source name applies.
- **Tachi**: `SeriesTypeClassifier` lowercases tags with `Locale.ROOT` and lists `"zh-hans"` and
  `"zh-hant"` in `isManhuaTag`, so `zh-Hans`, `zh-Hant` and lowercase variants classify as
  `SeriesType.MANHUA`.
- **Why**: J2K's tag list intends Simplified and Traditional Chinese tags to classify as manhua;
  Tachi keeps that intended behavior instead of reproducing the case mismatch.
- **Evidence**: `SeriesTypeClassifierTest`; `:core:domain:unitTest` and quality checks passed on
  2026-12-16. No device run.
- **Risk**: a work tagged `zh-Hans` or `zh-Hant` shows as manhua in Tachi while J2K falls through to
  its default manga classification.

### D-96 Library sort persistence adds Tachi codes 8-11 and remove articles

- **J2K**: `LibrarySort.kt` assigns `mainValue` 0 to 7 to `Title`, `LastRead`, `LatestChapter`,
  `Unread`, `TotalChapters`, `DateAdded`, `DateFetched` and `DragAndDrop`. `LibraryPresenter.kt`
  stores that value in `library_sorting_mode` and the direction in `library_sorting_ascending`;
  title articles use the existing `remove_articles` preference.
- **Tachi**: `LibraryPreferencesAdapter` keeps codes 0 to 7 compatible and adds 8 `RANDOM`, 9
  `AUTHOR`, 10 `ARTIST` and 11 `SOURCE` (D-82). `setSorting` also writes `isTitleArticlesRemoved` to
  `remove_articles`, and unknown stored codes fall back to `TITLE`.
- **Why**: all `LibrarySort` entries need to round-trip through the J2K preference keys without
  dropping directions or the article setting.
- **Evidence**: `LibraryPreferencesAdapterTest` covers every sort, both directions and both article
  values; `LibraryViewModelLibraryTest` covers preference observation and state updates. Unit tests
  and quality checks passed on 2026-12-16. No device run.
- **Risk**: a J2K build that reads a Tachi backup containing codes 8 to 11 does not recognize those
  sort modes and falls back to its own default sort.

### D-97 Tags, source, language and tracker library filters stay session-only

- **J2K**: `FilteredLibraryController.kt` keeps `filterSources`, `filterLanguages`, `filterTags` and
  `filterTrackerName` in controller memory, while the standard filters (unread, downloaded,
  completed, tracked, bookmarked and series type) use `PreferencesHelper` keys.
- **Tachi**: the standard filters round-trip through the J2K preference keys. `LibraryFilter.tags`,
  `sourceId`, `languageTag` and `trackerId` are session-only: `FilterReset` and ViewModel recreation
  return them to defaults, and preference reloads preserve only the persisted fields.
- **Why**: J2K has no preference keys for these custom filters; persisting them in new keys would
  diverge from J2K backup and restore.
- **Evidence**: `LibraryViewModelLibraryTest` checks that custom filters apply, reset and disappear
  on recreation; `LibraryPreferencesAdapterTest` covers the persisted filter fields. Unit tests and
  quality checks passed on 2026-12-16. No device run.
- **Risk**: custom tag, source, language and tracker filters are lost when the Library ViewModel is
  recreated or the process dies.

### D-98 Search suggestion persists but search history is session-only

- **J2K**: `LibraryPresenter.setSearchSuggestion` periodically writes a random Library suggestion
  (based on a source, title, tag or chapter, seeded by the current hour) to
  `library_search_suggestion`, and `LibraryController.kt` shows it as the search hint. It is not the
  last Library search. Library search history is not a preference; only Browse has separate saved
  search history.
- **Tachi**: `SearchSuggestionChanged` writes or clears `library_search_suggestion` through
  `LibraryPreferencesAdapter` as a caller-provided suggestion, not as the last search query.
  `SearchSubmitted` keeps at most 10 recent unique queries in `LibraryUiState.searchHistory`.
  `SearchHistoryCleared` empties that list and ViewModel recreation starts with an empty history.
- **Why**: suggestions need J2K restore compatibility; library search history is ephemeral UI state
  and should not add a new persisted schema key.
- **Evidence**: `LibraryPreferencesAdapterTest` checks suggestion round-trip and clearing;
  `LibraryViewModelLibraryTest` checks persistence across recreation and the 10-entry history limit;
  `LibraryUiStateTest` checks deduplication and `SearchHistoryCleared`. Unit tests and quality
  checks passed on 2026-12-16. No device run.
- **Risk**: search history appears only for the current ViewModel lifetime, while the last
  suggestion survives recreation and backup.

### D-99 Publication and tracking collapse keys use stable enum names

- **J2K**: `LibraryPresenter.kt` builds dynamic collapse keys as `groupType.toString()`, the
  `▄╪\t▄╪\t▄` splitter and a display name from the category. Publication keys use the translated
  status label, and tracking keys use the tracker service status string.
- **Tachi**: `dynamicCollapseKey` uses `groupingToStored(grouping)` plus the same splitter and the
  enum name (`PublicationStatus.name` from `LibraryGroupKey.Publication.status`, tracking status
  name when present) so keys stay stable across locales and ViewModel recreation.
- **Why**: collapse state must survive preference reloads and recreations without depending on
  localized text or a specific tracker service.
- **Evidence**: `LibraryViewModelLibraryTest` checks stable publication and tracking keys,
  persistence in `collapsed_dynamic_categories` and collapse restoration after recreation. Unit
  tests and quality checks passed on 2026-12-16. No device run.
- **Risk**: J2K backup restore does not map collapse entries for publication or tracking groups
  because J2K stores localized/display names instead of Tachi's enum names; those groups expand
  after restore.

### D-100 Active filters and search can hide empty categories and reset selection to All

- **J2K**: `LibraryPresenter.kt` filters library items before arranging sections, uses
  `show_empty_categories_filtering` to add blank items for categories without matches, and selects a
  category from `last_used_category` with a fallback to category `0` (`?: 0`). `LibraryHeaderHolder`
  shows total-chapter badges from the category sort override when present.
- **Tachi**: `buildLibraryUiState` applies smart merge, filter and search before deriving tab counts
  and sections. Empty categories are hidden when `show_empty_categories_filtering` is off and kept
  as empty sections when it is on. A selected category that disappears from the visible tabs falls
  back to All (`null`). `SearchCleared` clears the query and leaves a category reset to All by the
  search at All; `FilterReset` writes the default filter preferences, which triggers
  `PreferencesChanged` and `reloadPreferences` and restores the category persisted in
  `last_used_category`. `last_used_category` default `0` resolves a category with order 0 when it
  exists and otherwise falls back to All; with one category shown, that fallback is the default
  category, else the first, as J2K, and the shown category is never folded. Effective category
  sorting, including manual order, controls the chapter badges.
- **Why**: tab counts and sections must match the active query, and the screen must not remain on a
  category hidden by that query.
- **Evidence**: `LibraryViewModelLibraryTest` covers filter and search counts, empty-category flag
  on and off, selected-category fallback, the default order-0 category cases and category-sort badge
  overrides. Unit tests and quality checks passed on 2026-12-16. No device run.
- **Risk**: applying a filter or search can switch the selected category to All; `SearchCleared`
  does not restore it, while `FilterReset` restores the persisted `last_used_category` category.

### D-101 Library badge has no flag for five languages

- **J2K**: `unread_download_badge.xml` and `LibraryBadge.kt` draw one card with a flag picture for
  the source language, the downloaded count on `colorTertiary` and the unread count on
  `colorPrimary`.
- **Tachi**: `LibraryCoverBadge` draws the same flag pictures, copied from J2K's `ic_flag_*.xml`
  (`languageFlagRes` finds them by tag, then by language, as J2K does). `es` and `fa` are redrawn as
  plain stripes, and `all`, `sh` and `es_419` have no picture, so the flag part is left out there.
- **Why**: those five J2K files weigh 656 KB of 756 KB, with coats of arms.
- **Evidence**: `LibraryItemsTest` screenshots (light, dark, font scale 2.0). No device run with a
  source language.
- **Risk**: the license of the flag artwork in J2K's files is not checked. A user of an `all`, `sh`
  or `es_419` source sees a badge without a flag.

### D-102 Library filters sit in a drawer row with an always-shown tracked filter

> Superseded in part: the filter row is a persistent drawer under the grid, and D-250 opens the
> display options as a sheet again.

- **J2K**: `FilterBottomSheet` is a persistent sheet under the library. Its peek height shows one
  row of `FilterTagGroup` pills that scrolls sideways, and dragging it up shows `Group library by`,
  `Expand all categories` and `Display options`. The tracked group appears only when a tracker is
  signed in.
- **Tachi**: the filter button beside the search card opens a Material 3 modal sheet. The same six
  groups, in J2K's order, wrap onto as many lines as they need as Expressive connected toggle
  buttons; picking one hides its other choice as J2K does. `Expand all categories` or `Collapse all
  categories` and `Clear filters` follow below. The tracked group is always shown.
- **Why**: a modal sheet does not cover the grid while the user scrolls, and wrapped groups show
  every filter without a sideways scroll. Tracker sign-in is not part of the library state yet.
- **Evidence**: `LibraryFilterSheetTest` (picking, clearing, expand button, light and dark
  screenshots), `LibraryFilterGroupTest` and `LibraryContentTest`. No device run.
- **Risk**: users who open the J2K sheet by dragging find no peeking sheet, and a user with no
  tracker sees a tracked filter that matches nothing.

### D-103 The group-by sheet always offers tracking status and replaces the filter sheet

- **J2K**: `showGroupOptions` opens a `MaterialMenuSheet` over the filter sheet. Tracking status is
  listed only when a tracker is signed in, and `Ungrouped` only when there is more than one
  category; with one category the default grouping is labelled `Ungrouped`.
- **Tachi**: `Group library by…` in the filter sheet closes it and opens a Material 3 modal sheet
  with the same groupings, icons and order. The picked row is a filled Expressive pill with a check
  mark. The ungrouped rules match J2K; tracking status is always listed.
- **Why**: Compose shows one modal sheet at a time cleanly, and tracker sign-in is not part of the
  library state yet (as in D-102).
- **Evidence**: `LibraryGroupingSheetTest` (order, ungrouped label, picking, light and dark
  screenshots), `LibraryFilterSheetTest` and `LibraryContentTest`. No device run.
- **Risk**: closing the grouping sheet does not bring the filter sheet back, and a user with no
  tracker can group by tracking status and see every entry under `Not tracked`.

### D-105 The header sort sheet has four more sorts

- **J2K**: the sort label on a category header opens `Sort by` and saves the choice in the
  category's `mangaSort`. The default category (id 0) saves it in its own `defaultMangaOrder`
  preference; dynamic groups and `All` change the library sort. Picking the current sort flips its
  direction, other sorts start ascending, and drag and drop reads `Category` in dynamic groups.
- **Tachi**: the same label, arrow and sheet, with the four added sorts (author, artist, source,
  random, D-82) at the end. A real category saves on its row, which also clears its manual positions
  as before; the default category saves in `default_manga_order`, as J2K does, and dynamic groups
  and `All` change the library sort.
- **Why**: the added sorts are the owner's (D-82).
- **Evidence**: `LibrarySortChoiceTest`, `LibrarySortSheetTest` (order, direction, dynamic label,
  two screenshots), `LibrarySectionHeaderTest`, `LibraryContentTest`, and
  `LibraryViewModelLibraryTest` (the saved sort reorders only its section). No device run.
- **Risk**: the manga and novel libraries share `default_manga_order`, as in J2K; a sort picked in
  one applies to the other's default category.

### D-106 Library search shows recent searches and avoids J2K tag-pair hint hang

- **J2K**: with library search suggestions on, the library picks a new hint at most every two hours,
  seeded by the hour: a random source, a random title, one of the eight tags read most, or a pair of
  short tags (the second sometimes negated). The search title reads `Search "hint"` and a long press
  on the search action searches it. The library keeps no list of past searches. With seven distinct
  tags the pair draw has one choice and loops forever.
- **Tachi**: the same hint, timing, seed and long press; tags come from the 50 works read last. A
  pair needs two choices or more, otherwise a popular tag is used, and the second pick never repeats
  the first. Opening the empty search card shows this session's recent searches (D-98) as chips with
  `Clear history`.
- **Why**: the recent searches give the spec's library search history a place without saving
  queries; the pair rule removes a hang on small libraries.
- **Evidence**: `LibrarySearchSuggestionTest` (each kind, word cut, pair rule, hour seed, two-hour
  rule) and `LibraryContentTest` (hint, long press, history chips, clear, screenshot). No device
  run.
- **Risk**: the hint changes at the same rate as J2K's, so it may still repeat on very small
  libraries.

### D-107 Library drag reorders real categories only; default category keeps its sort

- **J2K**: with the library grouped by category and no filter or search, a long press on an entry
  starts an `ItemTouchHelper` drag (`LibraryController.canDrag`). Letting go inside the same
  category calls `LibraryPresenter.rearrangeCategory`, which sets `manga_sort = null` and saves the
  order; the Default category keeps its order in the `default_manga_order` preference. Letting go in
  another category moves the manga there with an undo snackbar.
- **Tachi**: the same long press and rules lift the entry (5% larger, shadow, haptic tick), the
  other entries slide aside, and the grid scrolls near its edges, in the list, grid and staggered
  layouts. Letting go saves the order with `CategoryRepository.rearrangeCategory` (D-84), which also
  switches the category to drag and drop. The Default category has no category row to hold an order,
  so its entries do not drag. Dragging onto an entry of another open category that does not hold the
  work yet moves it there with `LibraryEditingRepository.moveWork`, in the place it was dropped when
  that category is in manual order, and shows "Moved to …" with Undo, which puts it back in its old
  place. An empty or collapsed category shows no entry to drop on, so it cannot take a drag.
- **Why**: the order needs a stored home; adding one for the Default category would need a new
  preference keyed by work, which J2K backups cannot carry (D-76).
- **Evidence**: `LibraryReorderTest` (grid and list drag, long press without moving opens nothing,
  Default category and filtered library stay put, move into another category and its Undo,
  screenshot of a lifted entry) and `LibraryViewModelLibraryTest` (saved order shows, also when only
  positions change; a move lands in place and Undo restores both orders). No device run.
- **Risk**: a library with no categories cannot be reordered by hand; the drag has no TalkBack
  action yet; an empty category cannot take a dragged entry.

### D-108 History swipe removes the read date with Undo instead of marking the chapter read

- **J2K**: a swipe on a Recents row marks the chapter read or unread (`RecentsController`); the X
  button asks "Reset chapter?" and can reset every chapter of the series.
- **Tachi**: the History tab follows SPEC 4.3: a swipe from the end removes the chapter's read date,
  and the snackbar's Undo writes the same date and read time back. The X button keeps the J2K dialog
  and its "Reset all chapters for this series" box. Read rows are greyed and the first row of a
  series shows its next unread chapter, as in J2K.
- **Why**: the History tab is a reading log; a swipe that edits it, with Undo, is faster than the
  dialog and cannot lose the date by mistake.
- **Evidence**: `HistoryContentTest` (swipe and Undo events, the dialog for one chapter or the whole
  series, screenshots) and `HistoryViewModelTest`. No device run.
- **Risk**: people used to the J2K swipe may expect it to mark the chapter read.

### D-109 Recents swipe removes history on reading rows and marks other rows read

- **J2K**: every Recents row marks its chapter read or unread on a swipe.
- **Tachi**: a "Continue reading" row removes the read date with Undo, as in History (D-108); a "New
  chapters" or "Newly added" row marks the chapter read with Undo, as in Updates. Rows that show a
  chapter's history list are folded in Recents, and per series chapter sort or scanlator filters are
  not applied to the offered chapter yet.
- **Why**: SPEC 4.3 asks for the history swipe where a row is a reading entry; a row looks and acts
  the same in Recents as in the tab it comes from.
- **Evidence**: `RecentsContentTest` (swipe events on both row kinds, Undo, reset dialog,
  screenshots) and `RecentsEntriesBuilderTest`. No device run.
- **Risk**: one screen with two swipe results; the snackbar names what changed.

### D-110 Edit categories renames in a dialog and drags by the handle

- **J2K**: Edit categories edits a name in place on its row, saves on the keyboard's done key and
  starts a drag from the handle or a long press on the row.
- **Tachi**: the row's edit button (or a tap on the row) opens a name dialog that shows a taken or
  blank name before Save is enabled; only the handle drags, and screen readers get Move up and Move
  down. Delete asks first, then Undo in the snackbar brings the category back with its id, order,
  settings and works. Names are compared ignoring case, as J2K does.
- **Why**: an inline field in a reorderable list fights the drag gesture and the keyboard; a dialog
  keeps one editing state and is easier to reach with TalkBack.
- **Evidence**: `CategoriesContentTest` (create, rename, delete, Move down, screenshots),
  `CategoriesViewModelTest` and `LibraryCategoryOperationsTest`. No device run.
- **Risk**: one more tap to rename than J2K.

### D-111 Manage category writes only the boxes that changed

- **J2K**: saving Manage category writes both three-state boxes every time, and then sets Download
  new chapters to whether its include list names any category. Saving a new name while downloads are
  off can turn them on when an older include list still names other categories, and excluding a
  category from the global update while no category is included stops automatic updates.
- **Tachi**: the same boxes, shown under the same conditions, but a box is saved only when it
  changed. Including a category turns downloads on, and they turn off only when the last included
  category leaves the list; automatic updates stop only when the last included category leaves the
  update list.
- **Why**: renaming a category should not change download or update settings the user did not touch.
- **Evidence**: `CategoryRulesTest`, `CategoriesViewModelTest` (preference keys written) and
  `CategoriesContentTest`. No device run; the library update job that reads these lists is B5.
- **Risk**: none known; the stored keys and their string ids are J2K's.

### D-112 Edit entry covers the work's own fields only

- **J2K**: Edit manga also pulls fields and covers from a tracker, pastes a cover from the clipboard
  and resets the reading mode, and copies the picked cover into the cover cache folder.
- **Tachi**: the dialog edits title, author, artist, description, status, genres and the cover. The
  cover is stored in the database up to 4 MiB, the read stops past 32 MiB (D-287), and a value equal
  to the source's is not stored, so later source updates still show.
- **Why**: the tracker metadata sync and clipboard paste need their own data paths and stay as
  follow-ups; a bounded cover in the database keeps backups and the library query in step.

### D-113 Selection Migrate takes one work for now

- **J2K**: Migrate shows while any picked work is online and sends every online pick to the batch
  migration screen.
- **Tachi**: Migrate shows only while one online work is picked and opens migration for it.
- **Why**: batch migration arrives with D6; until then a single pick reuses the existing migration
  screen instead of silently dropping the other picks.

### D-114 Re-uploaded chapters keep only their read mark

- **J2K**: a chapter removed and added back under a new path with the same number keeps its read
  mark and fetch date, and is not announced as new.
- **Tachi**: the same, and its bookmark and history do not follow; an empty genre list from the
  source keeps the stored genres, and a blank cover URL counts as none sent.
- **Why**: the contract has no way to say "no genres"; chapter title cleaning, number recognition,
  "mark duplicate chapters read" and renaming downloads arrive with their own tasks.

### D-115 A picked update skips the restrictions and reports missing sources

- **J2K**: chapter updates of picked works still pass the skip rules, and works whose source is gone
  are left out silently.
- **Tachi**: picked works are updated whatever the rules, and a work whose source is not installed
  is listed among the update errors.
- **Why**: a pick is an explicit ask, and an error the user can see explains why a work never gets
  new chapters.

### D-116 Details refresh right after each work's chapters

- **J2K**: details of works that got new chapters are refreshed in a pass at the end; a failure is
  only logged.
- **Tachi**: each work's details are refreshed after its own chapter sync; a failure shows among the
  update errors while its new chapters stay.
- **Why**: the work is written once while its source is already open, and nothing waits for a second
  pass.

### D-117 Update errors are a notification, not a log file

- **J2K**: errors are written to a log file the notification opens; there is also a skipped-works
  notification and a warning for very large queues.
- **Tachi**: one notification lists the error count and reasons; there are no skipped or queue
  warnings, cover icons, or mark-as-read and download actions yet.
- **Why**: a file nobody opens adds storage access for little gain; the actions come with the
  notification work in F2.

### D-118 A running update takes no extra works

- **J2K**: works added while an update runs join it.
- **Tachi**: a manual request while one runs is queued after it, and an identical one is dropped;
  stopping an automatic run moves it one interval later.
- **Why**: WorkManager runs each request as its own work, which keeps cancellation and restarts
  simple.

### D-119 Library and Updates refresh never wait on the run

- **J2K**: a pull while an update runs is ignored, a category pull says "Updating library", and the
  refresh spinner follows the job.
- **Tachi**: a pull while one runs queues or reports it as queued, a category pull names the
  category, the spinner hides at once, and the whole-library pull also updates novels. The Default
  category updates by its works. Updates gets a Refresh button beside the pull, for TalkBack.
- **Why**: the starter has no running-state stream yet, and updating category 0 by id would take the
  other media kind's uncategorized works too.

### D-120 Recents download buttons show on every listed chapter

- **J2K**: the button shows a static icon while queued, the option is a dropdown, and only the main
  chapter of a row has one.
- **Tachi**: a queued chapter shows a spinning ring, the option is a list of radio rows, and the
  extra chapters in History and Updates rows get a button too (grouped Recents keeps one per row).
- **Why**: M3 progress indicators and sheets; each listed chapter can be acted on directly.

## core:novel

### D-121 Novel source failures use a typed exception instead of the plugin exception

- **J2K**: `HtmlDocumentSource.classify` reads `NovelPluginException` from the JavaScript plugin
  runtime and matches challenge status codes.
- **Tachi**: `NovelSourceException` carries a `Reason` (challenge, authentication, not found, other)
  and an optional HTTP status. Classification maps them to the same `ChapterFailureKind` values.
- **Why**: `:core:novel` is pure JVM and has no plugin runtime; any novel source can report a typed
  failure.
- **Evidence**: `NovelDocumentSourceTest` covers challenge, authentication, removed, rate-limited
  and unavailable failures.
- **Risk**: none known; plugin sources map their errors when they are ported.

### D-122 Local EPUB content type is not persisted by the parser

- **J2K**: `LocalEpubBooks.typeFor` stores NOVEL or MANGA in the database and honours
  `content_type_locked`.
- **Tachi**: `LocalEpubBooks.isNovel` only detects the type; storing it and respecting the lock
  belong to the data layer that calls it.
- **Why**: the module stays free of database and Android types.
- **Evidence**: `NovelEpubTest` covers detection of novel and image books.
- **Risk**: the caller must persist the result; until it does, the type is detected on each scan.

### D-123 Novel highlights use the shared highlight repository

- **J2K**: `NovelHighlightRepository` wraps its own queries and the protobuf backup of highlights.
- **Tachi**: `NovelHighlight` and `NovelHighlightColor` are plain models; storage goes through
  `:core:data` `HighlightRepository` and backup through `:core:backup`. Colors have no string
  resources in this module.
- **Why**: one repository and one backup path for highlights.
- **Evidence**: `NovelHighlightMarkdownTest` covers Markdown export grouped by chapter.
- **Risk**: color names come from the reader UI when it is ported.

### D-124 Novel image requests and auto-scroll wait for the reader

- **J2K**: `NovelImageRequests` and `NovelAutoScroll` live next to the parser.
- **Tachi**: both are deferred to the novel reader task, which owns the network and UI they need.
- **Why**: they depend on OkHttp image loading and Compose timing that `:core:novel` does not have.
- **Evidence**: no test in this module; the reader task brings them with its tests.
- **Risk**: none until the reader exists.

## core:track

### D-141 Trackers are a pure JVM module with immutable tracks

- **J2K**: `TrackService` reads Injekt, `DatabaseHelper` and Android resources, and mutates the
  `Track` it is given; `updateNewTrackInfo` reads chapters and history inside `add`.
- **Tachi**: `:core:track` takes a `TrackStore`, an `OkHttpClient` and base URLs in its
  constructors. `Track` is immutable and every call returns the updated copy. The caller applies
  `withNewTrackInfo` before `add`, so `add` keeps a completed or planned status and only falls back
  to the tracker's default otherwise. Status names are `TrackStatusLabel` values that the UI maps to
  its strings.
- **Why**: the clients are testable on the JVM against MockWebServer and share no mutable state
  between coroutines.
- **Evidence**: `TrackServiceTest` and each tracker's add tests.
- **Risk**: the app wiring must apply `withNewTrackInfo` before `add`, as J2K did inside it.

### D-142 Tracker client secrets come from the build

- **J2K**: Kitsu, Shikimori and Bangumi keep their client id and secret as source constants.
- **Tachi**: they take an `OAuthClient` from the app, which reads it from the build secrets. Without
  one, login throws `TrackerException.NotConfigured` and sends nothing. Public client ids without a
  secret (AniList, MyAnimeList) stay in the source.
- **Why**: no secret in the repository, and the secret scan stays clean.
- **Evidence**: each tracker's `NotConfigured` test; `gitleaks dir core/track` finds nothing.
- **Risk**: a build without the secrets cannot log in to those trackers.

### D-143 OAuth logins check the redirect and its state

- **J2K**: the login activity takes `code` or `access_token` from any redirect to the scheme.
- **Tachi**: each login creates an `OAuthRequest` (random `state`, PKCE verifier). The redirect must
  match the tracker's redirect address and carry that `state`, and an `error` fails the login.
  MyAnimeList keeps J2K's plain PKCE, which is all it supports; its `login(username, password)` path
  is refused because no verifier exists without the request.
- **Why**: a forged or replayed redirect cannot log the user in to another account.
- **Evidence**: `OAuthRedirectTest` and each OAuth tracker's state-mismatch test.
- **Risk**: none known.

### D-144 Tracker failures are typed and never carry credentials

- **J2K**: failures are plain `Exception`s, some thrown inside OkHttp interceptors, and `!!` on
  missing JSON fields; responses are sometimes left open.
- **Tachi**: `TrackerException` (unauthorized, HTTP status, invalid response, not found, OAuth, not
  configured) names the tracker and the status only. Calls are cancellable, every response is
  closed, bodies are capped at 8 MiB, decoding errors drop the decoder message that quotes the body,
  and token classes redact `toString`. Token refresh runs under a lock.
- **Why**: stability (no crash on OkHttp threads, no leaked connections) and no token in logs.
- **Evidence**: 401, timeout, cancellation, malformed JSON and redaction tests for every tracker.
- **Risk**: callers that matched J2K's message text must match the type instead.

### D-145 AniList token expiry is read in milliseconds

- **J2K**: the interceptor multiplied the stored `expires` by 1000, so tokens never expired on the
  client, and login always assumed one year.
- **Tachi**: `expires` is read as epoch milliseconds, one minute early; login uses `expires_in` from
  the redirect, with one year as the fallback. An expired token logs out and fails as unauthorized,
  as J2K's expired path does.
- **Why**: J2K's arithmetic bug.
- **Evidence**: `AnilistLoginTest`.
- **Risk**: users with a year-old token log in again.

### D-146 MyAnimeList drops the unreachable reread count and labels status 7

- **J2K**: `update` counted a finished reread, but the branch could not run; status 7 (rereading,
  set by the parser) had no label or library status. Search results lost `start_date`.
- **Tachi**: the dead branch is gone, status 7 maps to rereading in labels and library status (the
  picker is unchanged), and the start date is passed through.
- **Why**: dead code and two J2K bugs.
- **Evidence**: `MyAnimeListTest` and `MyAnimeListStatusTest`.
- **Risk**: none known.

### D-147 Kitsu encodes the search query and parses dates thread-safely

- **J2K**: the Algolia query was not URL-encoded, so a title with `&` was cut short, and one
  `SimpleDateFormat` was shared across threads.
- **Tachi**: the query is encoded (filters unchanged) and dates use `java.time` in the device zone.
- **Why**: J2K bugs.
- **Evidence**: `KitsuTest`, `KitsuMappingTest`.
- **Risk**: none known.

### D-148 OAuth-only trackers refuse a password login

- **J2K**: Shikimori, Bangumi, Hikka, MangaBaka and ComicK reuse `login(username, password)` to pass
  the authorization code from the login activity.
- **Tachi**: they log in only through `authorizationUrl` and `completeLogin`, which check the
  redirect (D-143). `login(username, password)` throws `TrackerException.OAuthFailed` and sends
  nothing. A redirect that fails the check leaves the current login alone; a failed token exchange
  logs out, as in J2K.
- **Why**: no code reaches a token endpoint without its request's `state`, and a forged redirect
  cannot sign the user out.
- **Evidence**: each tracker's login tests (state mismatch, refused, codeless or misdirected
  redirect, failed exchange).
- **Risk**: the login screen must use the OAuth pair, not the password dialog.

### D-149 Hikka accepts a redirect without state

- **J2K**: Hikka's consent page takes a client reference and scope, with no `state`.
- **Tachi**: the authorization address adds a `state`. Since Hikka is not known to send it back, a
  redirect without one is accepted, but a redirect with a different `state` fails
  (`OAuthRedirect.parse(stateOptional = true)`).
- **Why**: protection against a replayed redirect where Hikka allows it, without breaking real
  logins where it doesn't.
- **Evidence**: `HikkaLoginTest` and `OAuthRedirectTest`.
- **Risk**: a stateless forged redirect can still log in to another Hikka account, as in J2K.

### D-150 Shikimori and Hikka keep the progress and ids they are given

- **J2K**: Shikimori put the list entry id in `media_id`, where nothing read it; Hikka's `bind`
  copied the empty remote progress over the track and rebuilt it from the library in `add`.
- **Tachi**: Shikimori keeps the work's media id and stores the entry id as `libraryId`. Hikka's
  `bind` keeps the progress of the track it is given, which the caller already filled with
  `withNewTrackInfo` (D-141).
- **Why**: correct ids for later updates and one place that reads the library.
- **Evidence**: `ShikimoriTest` and `HikkaTest` bind tests.
- **Risk**: none known; J2K never read the overwritten field.

### D-151 MangaUpdates and Bangumi drop Android dependencies

- **J2K**: MangaUpdates turned titles and descriptions to text with Android's `Html`; Bangumi built
  its User-Agent from `BuildConfig`. MangaUpdates wrote `"null"` for a record without type or year.
- **Tachi**: MangaUpdates uses a small JVM HTML-to-text converter and leaves a missing type or year
  out. Bangumi takes the app's version name and application id as parameters for the same
  User-Agent. Logout also forgets the session token held by the interceptor.
- **Why**: a pure JVM module (D-141), and a logout that really ends the session.
- **Evidence**: `MangaUpdatesTextTest`, `MangaUpdatesTest` and `BangumiTest`.
- **Risk**: rare HTML entities may render differently from Android's `Html`.

### D-152 MangaBaka stores the score, not its index

- **J2K**: `indexToScore` returned the index itself, so any score step above 1 was saved wrong, and
  `get10PointScore` scaled it again.
- **Tachi**: `indexToScore` returns the value at that index of `scoreList`, and the 10-point score
  is that value scaled once.
- **Why**: J2K's bug sent wrong scores to MangaBaka.
- **Evidence**: `MangaBakaMappingTest` score tests.
- **Risk**: scores saved by J2K with the old bug keep their wrong values until edited.

### D-153 ComicK refreshes one at a time and fails typed

- **J2K**: the interceptor refreshed the token on whichever request found it expired and threw from
  inside OkHttp when the refresh failed.
- **Tachi**: one refresh runs at a time under a lock and the waiting requests reuse its token, since
  ComicK replaces the refresh token when it is used. A refused refresh, or an expired token without
  a refresh token, logs out and fails as `TrackerException.Unauthorized`; a server error on refresh
  keeps the session. Login requires the offline access and library write scopes J2K asks for.
- **Why**: stability with parallel syncs and no crash on OkHttp threads.
- **Evidence**: `ComicKLoginTest` refresh tests.
- **Risk**: the one-at-a-time refresh has no concurrency test yet.

### D-154 Enhanced trackers take the source by class name and its settings from the app

- **J2K**: Komga, Kavita and Suwayomi check the `Source` object, read the source's preferences
  through Android and `SourceManager`, build their own client with `Dns.SYSTEM`, and throw `TODO()`
  from `search`.
- **Tachi**: `EnhancedTrackService` takes the source's class name and work URL. Kavita and Suwayomi
  read the server address and keys through `EnhancedSourceSettings`, with J2K's source ids and keys.
  The app passes a client without DNS over HTTPS. `search` returns an empty list, and `match`
  returns null only for network, tracker or URL failures, so cancellation is never swallowed.
- **Why**: a pure JVM module (D-141) and no crash from a search the UI can reach.
- **Evidence**: `KomgaTest`, `KavitaTest`, `SuwayomiTest` and their mapping tests.
- **Risk**: the app must give these trackers a client that resolves local addresses.

### D-155 Enhanced trackers keep the local track ids after a sync

- **J2K**: Kavita and Suwayomi returned the bare remote entry from `add` and `update`, without the
  local ids, and the caller copied fields back.
- **Tachi**: the returned track carries the server's progress, status and totals with the ids of the
  track that was sent. An unset status becomes reading, as J2K's order inside `add` gave.
- **Why**: tracks are immutable (D-141), so the result must be complete.
- **Evidence**: the add and update tests of each enhanced tracker.
- **Risk**: none known.

### D-156 Kavita skips a broken server instead of failing all of them

- **J2K**: a 401 or 500 while fetching one instance's token threw and broke every Kavita request; a
  server without a token got `Bearer null`; a 401 on the latest chapter read as 0; ratings such as
  4.5 failed to parse; a missing cover became the text `null`; changed settings needed a restart.
- **Tachi**: an instance whose token fails is skipped, a server without a token gets no header, a
  401 is `Unauthorized`, ratings are decimals, a missing cover is empty, and login or logout reloads
  the settings. The token fetch can be cancelled and a cancelled fetch is not cached.
- **Why**: stability with several Kavita servers and J2K parse failures on real data.
- **Evidence**: `KavitaTest` and `KavitaMappingTest`.
- **Risk**: a misconfigured instance now fails quietly instead of loudly.

### D-157 Suwayomi reports a missing chapter instead of crashing

- **J2K**: `updateProgress` used `first { }` on the chapter list and crashed when no chapter had the
  last read number; the server settings were read once per process.
- **Tachi**: a missing chapter is `TrackerException.NotFound` and nothing is marked read; a server
  address that is empty or not a URL is `NotConfigured` before any request; settings are read on
  each call.
- **Why**: J2K's crash on a sync with no matching chapter.
- **Evidence**: `SuwayomiTest`.
- **Risk**: syncing with nothing read still fails unless the server has a chapter 0, as in J2K.

### D-158 Tracker metadata uses one model and names without the manga prefix

- **J2K**: `TrackMangaMetadata`, `getMangaMetadata` and `getRecommendations` on each tracker, with
  the publishing status taken from `SManga` constants; the option flags were plain booleans named
  after the old preferences.
- **Tachi**: `TrackWorkMetadata`, `TrackService.metadata(track)` and
  `TrackService.recommendations(track)`, with `WorkPublishingStatus` in `:core:track` and named
  `MetadataOptions`, because the module serves novels too and has no `source-api` dependency. A
  tracker without metadata says so through `supportsMetadata` and its `metadata` throws
  `UnsupportedOperationException`.
- **Why**: the module stays pure JVM and the names fit manga and novels.
- **Evidence**: `TrackServiceMetadataTest`, `TrackWorkMetadataTest`, `WorkPublishingStatusTest`.
- **Risk**: the app wiring (`TrackMetadataSync`) maps the new names back to the stored values.

### D-159 Cover size is measured from the first 64 KiB

- **J2K**: cover candidates were compared by the size the tracker reported, and a candidate with no
  size lost to any other.
- **Tachi**: `ImageDimensions.measure` asks for the first 64 KiB with a `Range` header and reads the
  size from the PNG, JPEG, GIF or WebP header, so a candidate without a reported size can still win.
  A failed or oversized read leaves the size unknown.
- **Why**: some trackers report no cover size, and the larger cover was dropped.
- **Evidence**: `ImageDimensionsTest`, `CoverChooserTest`.
- **Risk**: one small extra request per cover without a size.

### D-160 Descriptions decode entities once

- **J2K**: the description cleaner decoded `&amp;` before the other entities, so an escaped entity
  such as `&amp;lt;` became `<`.
- **Tachi**: `&amp;` is decoded last, so the text keeps `&lt;` as written by the tracker.
- **Why**: descriptions that quote markup showed the wrong characters.
- **Evidence**: `MetadataTextTest`.

### D-161 ComicK recommendations link to comick.dev and skip a bad vote total

- **J2K**: recommendation links pointed at `comick.io`, which the rest of the ComicK tracker had
  already left for `comick.dev`, and a `total` that was an object or an array threw while sorting.
- **Tachi**: links use `comick.dev`, and a `total` that is not a number sorts last instead of
  failing the whole list.
- **Why**: the old links redirect, and one malformed entry dropped every recommendation.
- **Evidence**: `TrackRecommendationsTest`.
- **Risk**: ComicK may move domains again; the base is one constant.

### D-162 MyAnimeList and MangaBaka recommendations build a real URL

- **J2K**: `MyAnimeListApi` built `"${'$'}baseApiUrl/manga"` and `MangaBakaApi.getSimilar` built
  `"${'$'}API_BASE_URL/v1/series/..."`, which are the literal text `$baseApiUrl` and
  `$API_BASE_URL`, so both recommendation lists always failed.
- **Tachi**: MyAnimeList asks `/v2/manga/{id}?fields=recommendations` and MangaBaka asks
  `/v1/series/{id}/similar` on the API host.
- **Why**: recommendations never worked for these two trackers.
- **Evidence**: `MyAnimeListMetadataApiTest`, `MangaBakaMetadataTest`.

### D-163 Metadata calls let a cancellation through

- **J2K**: Shikimori's roles call and MangaBaka's genre labels caught every `Exception`, so a
  cancelled refresh went on as if the call had returned nothing.
- **Tachi**: only `IOException` is caught there; a cancellation stops the call.
- **Why**: a cancelled metadata refresh kept running.
- **Evidence**: `ShikimoriMetadataTest`, `MangaBakaMetadataTest`.

### D-164 Metadata names and types read cleanly

- **J2K**: AniList counted staff of translated editions, such as "Lettering (English)", as artists;
  Hikka turned `one_shot` into "one shot", which the series type did not recognise; MangaUpdates
  kept entities such as `&#039;` in titles, people, genres and categories; Shikimori used its
  "missing" placeholder as a cover; Bangumi kept `\r\n`, so blank lines were not folded.
- **Tachi**: roles ending in a language in parentheses are skipped, Hikka's own spelling sets the
  type, MangaUpdates names are decoded, a placeholder gives no cover, and Bangumi line endings are
  normalised first.
- **Why**: wrong credits, lost series types and visible entities after a metadata refresh.
- **Evidence**: `AniListMetadataTest`, `HikkaMetadataTest`, `MangaUpdatesMetadataTest`,
  `ShikimoriMetadataTest`, `BangumiMetadataTest`.

### D-165 Metadata failures are typed

- **J2K**: a missing AniList media, Kitsu manga relationship or MangaBaka series threw a plain
  `Exception`, and a ComicK media id with no HID threw `IllegalArgumentException`; an 8-character
  ComicK `hid` that is not base64url crashed the whole parse.
- **Tachi**: these are `TrackerException.NotFound`, with no request for the ComicK case, and a bad
  `hid` only leaves the remote id empty.
- **Why**: callers handle one error type, and one odd field no longer loses all metadata.
- **Evidence**: `AnilistMetadataApiTest`, `KitsuMetadataApiTest`, `MangaBakaMetadataTest`,
  `ComicKMetadataTest`.

### D-166 Metadata options come from the app, and public calls stay unsigned

- **J2K**: the trackers read `trackPreferences` while building metadata, AniList's public calls had
  no rate limit, MangaBaka kept its genre labels in a static cache and followed any
  `pagination.next` address.
- **Tachi**: each tracker takes a `metadataOptions` provider (MangaBaka has its own options with the
  J2K defaults), AniList's public calls share the signed calls' rate limiter, the genre cache lives
  in the API instance, and `pagination.next` is followed only on the API's own host. Public metadata
  calls never send the Authorization header, as in J2K.
- **Why**: the module has no preferences, AniList limits by address, and an answer cannot send
  requests elsewhere.
- **Evidence**: `AnilistMetadataApiTest`, `MangaBakaMetadataTest`, `MangaUpdatesMetadataTest`.
- **Risk**: the app wiring must pass the user's options, or the defaults apply.

### D-167 Browse hides NSFW sources in the list instead of not loading them

- **J2K**: with `show_nsfw_source` off, NSFW extensions were never loaded (`ExtensionLoader`).
- **Tachi**: the source list, the Last used row, the content-type count and the sources filter
  screen drop NSFW sources while the setting is off.
- **Why**: the setting changes the list at once, without reloading extensions.
- **Evidence**: `BrowseSourceListBuilderTest`, `SourcesFilterBuilderTest`.

### D-168 Browse filters sources by name and can group them by repository

- **J2K**: the Browse search opened global search, and sources were grouped by language only
  (`SourcePresenter`).
- **Tachi**: a name query, trimmed and case-insensitive, filters every section, Pinned and Last used
  included. An optional grouping puts sources under their extension or plugin repository, then an
  unknown repository section, then Local. Source categories limit the list as in J2K.
- **Why**: §4.6 asks for source search and grouping by repository.
- **Evidence**: `BrowseSourceListBuilderTest`.
- **Risk**: global search from Browse arrives with D3.

### D-169 A malformed last used entry no longer crashes opening a source

- **J2K**: `BrowseController.openCatalogue` read `last_used_sources` entries with `toLong()`, so an
  entry such as `5:abc` made opening any source crash.
- **Tachi**: malformed entries are dropped and at most two valid entries are kept; Local and
  incognito still record nothing.
- **Why**: one bad stored value blocked every source.
- **Evidence**: `BrowseSourcePreferencesTest`.

### D-170 The sources filter screen lists only matching sources

- **J2K**: `SettingsSourcesController` kept every row and hid the ones that did not match.
- **Tachi**: the screen model has only the matching rows, with a trimmed query; enable or disable
  all still acts only on enabled languages and on what matches.
- **Why**: the Compose list gets a smaller model to draw.
- **Evidence**: `SourcesFilterBuilderTest`.

### D-171 Local folders come from storage access trees

- **J2K**: the local source read only the `Tachiyomi/local` folder.
- **Tachi**: the user can add folders through the storage access picker; each folder is stored once,
  in order, and shows as lost when its permission is gone. `files/local` stays the fallback.
- **Why**: §4.6 asks for local folders without `MANAGE_EXTERNAL_STORAGE`.
- **Evidence**: `LocalFoldersTest`, `SafTreeLabelTest`, `LocalEntryKindTest`.
- **Risk**: reading those folders in the local source comes in a later slice of D1.

### D-172 Browse screen gaps until D1c and D2

- **J2K**: grouping is by language only, opening a source browses it, and the overflow menu reaches
  local folders.
- **Tachi**: grouping by repository is kept in memory only, opening a source shows a placeholder,
  and LNReader plugin sources always show Latest. Since D1c the overflow menu opens local folders
  and each row's menu opens the source's settings.
- **Why**: J2K has no repository grouping to store; browsing a source is D2.

### D-173 The download queue is a screen of its own

- **J2K**: the queue is a bottom sheet over Recents, with the same move, cancel and retry actions.
- **Tachi**: the Recents top bar opens a download queue screen, grouped by work in Downloading,
  Queued, Failed and Recently completed sections, with a storage screen beside it.
- **Why**: §4.8 asks for `DownloadsRoute` with sections and a storage screen; a full screen keeps
  long queues readable and works with predictive back.
- **Evidence**: `DownloadsScreenshotTest`, `DownloadsViewModelTest`, `AppDownloadsQueueTest`.

### D-174 Bulk edit keeps mixed values and offers Undo

- **J2K**: the bulk edit dialog labels a mixed value "Default", saves without Undo, and changing the
  series type sets the reading mode from its preference.
- **Tachi**: mixed values show as "Unchanged", the edit can be undone from a snackbar, and changing
  the series type resets the work's viewer flags to the default.
- **Why**: Undo matches the other bulk actions; the reader does not read per-work viewer flags yet,
  so the reset keeps them from pointing at an old mode.
- **Evidence**: `LibraryBulkEditTest`, `LibraryViewModelBulkEditTest`, `LibraryBulkEditDialogTest`.

### D-175 Details header gaps until tracking, global search and the cover cache

- **J2K**: the header has a tracking button, tappable genres that search, a full-screen cover with
  share and save, a WebView for the browser button, and stores the cover color.
- **Tachi**: the full-screen cover only shows it, the browser button opens an outside browser until
  D7, and the cover color is kept in memory.
- **Why**: those routes and stores come with later tasks.

### D-176 Browsing a source

- **J2K**: a later page's error shows a snackbar, search history items are removed by swiping, saved
  searches can be edited, and the WebView and local help actions are in the top bar.
- **Tachi**: a later page's error shows a retry row, history items have a delete button, saved
  searches can only be applied and deleted, and the WebView action waits for D7.
- **Why**: a retry row stays next to the failed page; a button is reachable without a gesture.
- **Evidence**: `SourceViewModelTest`, `SourceContentTest`, `SourceScreenshotTest`.

### D-177 Global search asks five sources at a time

- **J2K**: global search asks every chosen source at once and shows a source's row only after its
  first page loads.
- **Tachi**: at most five sources are asked at a time, every row shows its progress, error or empty
  state from the start, and each failed source has its own retry.
- **Why**: asking dozens of sources at once slows the phone and the network; a row per source shows
  what is still loading.
- **Evidence**: `GlobalSearchCoordinatorTest`, `GlobalSearchViewModelTest`,
  `GlobalSearchScreenshotTest`.

### D-178 Extensions open as a screen from the Browse menu

- **J2K**: the extension list is a bottom sheet under the Browse tab, which slides up over the
  sources.
- **Tachi**: the list opens as its own screen from Extensions in the Browse menu. It keeps J2K's
  groups, sort menu, Update all, Trust and Retry, and adds a type chip for LNReader plugins.
- **Why**: a screen keeps the source list's scrolling and search apart from the extension list's;
  the sheet can come back once the details and repository screens of D4 exist.
- **Evidence**: `ExtensionsContentTest`, `ExtensionsScreenshotTest`, `BrowseContentTest`.

### D-179 Extension details ask before uninstalling and link source settings

- **J2K**: Uninstall in the details header removes at once, and each source's preferences are
  inlined under its switch on the same screen.
- **Tachi**: Uninstall (Remove for a private copy or a plugin) asks first, since a private copy and
  a plugin go without Android's own dialog. A configurable source shows a settings button that opens
  the existing source settings screen. There is no per-extension untrust: trust is kept per signer,
  so it is revoked for all extensions at once.
- **Why**: a private removal has no system confirmation; one settings screen serves Browse and the
  details; revoking one package would leave its signer trusted for the others.
- **Evidence**: `ExtensionDetailsViewModelTest`, `ExtensionDetailsContentTest`,
  `ExtensionDetailsScreenshotTest`, `ExtensionDetailsMapperTest`, `ExtensionManagerRecoveryTest`.

### D-180 Extension stores edit in a dialog and manage plugin repositories too

- **J2K**: stores are edited in place in the list, with an edit button per row, and a removed store
  goes when its snackbar closes.
- **Tachi**: tapping a row opens a dialog that edits or deletes it; a delete happens at once and the
  snackbar offers Undo. A second tab manages LNReader plugin repositories, which cannot be switched
  off because no preference keeps that flag. The last read of a store is kept in memory only, for
  reads since the app started.
- **Why**: one dialog shows the URL check and its error in one place; plugin repositories had no
  screen at all.
- **Evidence**: `ReposViewModelTest`, `ReposContentTest`, `ReposScreenshotTest`.

### D-181 Bulk chapter selection is free and uses a floating toolbar

- **J2K**: a long press on a chapter opens a menu, and bulk work goes through a start-chapter and
  end-chapter range mode in the toolbar's action mode.
- **Tachi**: a long press starts a free selection; a second long press selects the range, and the
  top bar offers select all and invert. The actions sit on an M3 Expressive floating toolbar and
  show only when they would change something. Bulk download queues only chapters that are not
  downloaded; cancel and retry stay in the chapter menu.
- **Why**: free selection covers the range mode and single picks with one gesture set, and the
  floating toolbar keeps the list visible.
- **Evidence**: `EntryViewModelSelectionTest`, `EntrySelectionContentTest`.

### D-182 Novel reader stores and keys

- **J2K**: the novel reader of `feat/novel-support` keeps its own keys for theme and mode.
- **Tachi**: `novel_theme` is stored as LIGHT 0, SEPIA 1, DARK 2, BLACK 3, CUSTOM 4 (SPEC), the
  per-series mode key is `${sourceId}_${path}`, letter spacing is kept in hundredths of an em, and
  scrolling past a chapter in the continuous mode marks it read.
- **Why**: these follow SPEC §4.5.2; a J2K backup restores them through the preference mapping.
- **Evidence**: `NovelReaderSettingsTest`, `NovelReaderViewModelTest`.

### D-183 Shizuku falls back to the system installer

- **J2K**: with Shizuku chosen and unavailable, the install does not start; Sui is never
  initialized; the user service keeps a queue.
- **Tachi**: the system installer takes over and a message says why, `Sui.init` runs so Sui is
  found, and each install binds and removes the user service, one at a time.
- **Why**: an install the user asked for should not silently stop; one bound service per install
  leaves nothing running between installs.
- **Evidence**: `PreferredExtensionInstallerTest`, `ShizukuExtensionInstallerTest`.

### D-184 Batch migration carries works by source and path

- **J2K**: batch migration takes library ids and keeps local works in the list.
- **Tachi**: the route carries each work's source id and path, so it survives process death, and
  local works are dropped before the screen opens; "Migrate" shows while any picked work is online.
- **Why**: Navigation 3 routes are saved, and a local work has no source to migrate to.
- **Evidence**: `BatchMigrationViewModelTest`, `BatchMigrationContentTest`, `MigrationRoutesTest`.

### D-185 Manga reader spreads and border crop

- **J2K**: double pages can be shifted by hand and the first page goes through a confidence check;
  the page number shows "2-3" for a spread.
- **Tachi**: the cover is always alone and there is no manual shift; border crop compares against
  the top-left pixel, sampling 64 pixels per line, and is skipped when it would remove more than
  half the page; a pan at the page edge hands the swipe to the pager; the number shows the first
  page of a spread.
- **Why**: the simpler rules cover the usual cases without decoding pages twice; the manual shift
  and the "2-3" label can come back with the remaining reader block.
- **Evidence**: `PageLayoutPlannerTest`, `ContentBoundsTest`, `PageZoomStateTest`.

### D-186 Novel reader text tools in the top bar

- **J2K**: search, contents and highlights sit in the reader's overflow menu, and the contents list
  headings inside a chapter.
- **Tachi**: the three open from top-bar buttons; the contents list chapters only until the block
  structure arrives; Save in the note editor always saves the note, even when empty.
- **Why**: the tools are used often while reading; headings need the block rendering of a later
  block.
- **Evidence**: `NovelTextToolsReducerTest`, `NovelTextToolsViewModelTest`.

## Platform

### D-28 minSdk 29 and ext-lib 1.7

- **J2K**: minSdk 26 (`AGENTS.md` of the J2K fork), ext-lib 1.3 to 1.6.
- **Tachi**: minSdk 29, ext-lib 1.3 to 1.7. The 1.7 additions come from the `tachiyomix` API.
  `:source-api` is checked against 237 member references taken from 15 real Keiyoushi APKs
  (`3656f65bf`, `ExtensionAbiContractTest`).
- **Risk**: devices on Android 8 and 9 cannot run Tachi.

### D-187 Suggestions row placement and errors

- **J2K**: suggestions sit in the details header, hide on error and keep a three-day disk cache.
- **Tachi**: the row sits between the chapter count and the chapters, shows the error with Retry and
  caches in memory only; at most 3 searches and 30 works per open.
- **Risk**: one more source search per session for each opened work.

### D-188 Manga reader colour filter lists all blend modes

- **J2K**: the colour filter sheet offers three blend modes, in a separate filter tab.
- **Tachi**: all six blend modes are listed, the filter is the reader sheet's last tab, and the page
  number is drawn above the overlay.
- **Risk**: none known; the stored values are the same.

### D-189 Tracker details relevance steps

- **J2K**: one shared tracker details screen with a relevance slider.
- **Tachi**: the same shared screen; relevance is a list of 10% steps.
- **Risk**: none; the stored value keeps J2K's range.

### D-190 Manga reader auto-scroll controls

- **J2K**: any touch stops auto-scroll, its settings open in a dialog from the menu, and the end of
  a long strip moves through the viewer.
- **Tachi**: only a touch on the page stops it, the settings are on the reader sheet's General tab,
  the end of a long strip opens the next chapter after the flip interval, and a message shows only
  when it stops by itself.
- **Risk**: low; the end-of-strip step is not checked on a device yet.

### D-191 Novel reader rich blocks

- **J2K**: draws images at their size, gives large images a page, and lays out vertical text.
- **Tachi**: images use a fixed 1:1.4 shape, vertical writing falls back to horizontal, ruby sits in
  the line gap, tables are tab-separated text, and anchors to chapters not loaded are ignored.
- **Risk**: vertical Japanese and Chinese books read horizontally until R5c.

### D-192 Library settings rows

- **J2K**: Library settings have Display options and Find duplicates rows, webhooks, and ask for
  notification permission when updates turn on.
- **Tachi**: the rows are there, and Display options opens the library's own sheet. Manga and novel
  categories share one list with a "(Novels)" suffix. The permission prompt is D-360.
- **Risk**: none beyond D-360.

### D-193 Novel progress keeps flat-text offsets

- **J2K**: reads and stores offsets against its own chapter text.
- **Tachi**: stored progress and highlights stay in the old plain-text coordinates and are mapped to
  the formatted text when shown; highlights are found by their quote first.
- **Risk**: a position inside text whose spacing changed lands near the old spot, not exactly on it.

### D-194 Long-strip split and slider

- **J2K**: a split wide page is one stacked bitmap with a 15 dp gap, cropped after stacking.
- **Tachi**: the halves are two strip items with the normal page gap, cropped before splitting; the
  slider has one stop per spread and is not reversed in right-to-left mode.
- **Risk**: low; spacing differs slightly.

### D-195 Reader settings page

- **J2K**: a Reader page with Manga and Novel tabs, sliders for numbers, no auto-scroll group.
- **Tachi**: one manga page for now (Novel comes with S4), list dialogs with the same steps, an
  auto-scroll group on the same keys as the reader sheet; bottom buttons, vertical seekbar, HDR, LUT
  and separate page saving are not listed yet.
- **Risk**: low; the stored values are the same.

### D-196 Merged source cleanup

- **J2K**: merged chapters of a removed member go away on the next refresh, the last member can't be
  removed, and hidden member works stay after unmerging.
- **Tachi**: they are deleted at once with their history; removing the last member is allowed in the
  data layer (the N3 screen must block it); deleting a merge also deletes members that are only
  hidden.
- **Risk**: low; read state lives on the merged work.

### D-197 Novel images copied to the cache

- **J2K**: has no novel reader.
- **Tachi**: images of downloaded chapters and local EPUBs are copied to the app cache (8 chapters,
  500 images per chapter, 32 MB per image) so the reader can load them as files.
- **Risk**: some extra cache space.

### D-198 Novel reader settings tab

- **J2K**: sliders for sizes and margins in the novel branch.
- **Tachi**: list rows with the reader sheet's ranges; paragraph spacing 0 to 3 em and auto-scroll
  speed 1 to 10 are our ranges; some saved rows (hyphenation, bionic, spacing, auto-scroll, volume
  keys) take effect only once R6 reads them.
- **Risk**: those rows change nothing until R6.

### D-199 Novel reader auto-scroll speed

- **J2K**: has no novel reader to compare.
- **Tachi**: 6 dp per second for each speed step in the scroll modes; the paged mode turns a page
  every 120 seconds divided by the speed.
- **Risk**: the speed may feel wrong; it is one constant to tune.

### D-200 Merging and unmerging

- **J2K**: a long press on a search result opens its details first, unmerge keeps the other members
  stored, and read progress is imported across members.
- **Tachi**: a tap merges at once, unmerge deletes members that are not in the library, the edited
  title is not carried over, and read progress is not imported yet (block N2b).
- **Risk**: an accidental tap merges; read state of removed members is lost.

### D-201 Downloads and Browse settings

- **J2K**: download location opens a folder dialog; auto-update extensions shows only when the app
  can install by itself.
- **Tachi**: the location row opens the download storage page; auto-update shows whenever update
  checks are on; storage usage, concurrent downloads and some browse rows are not listed yet.
- **Risk**: some saved rows have no effect until S5b.

### D-202 Statistics totals and scores

- **J2K**: converts tracker scores to a 10-point mean and shows downloaded and logged-in counts.
- **Tachi**: each tracker shows its raw mean in its own scale, and the downloaded count is missing
  until block X1b.
- **Risk**: a 100-point mean next to a 10-point one can be misread.

### D-203 Typed reader errors

- **J2K**: shows the raw exception message; LNReader runs a plugin's reader script inside its
  WebView.
- **Tachi**: shows a typed message with Retry; the script runs once on the chapter HTML without a
  DOM.
- **Risk**: less detail for odd plugin errors; scripts that need DOM events do nothing.

### D-204 Unmerge carries progress and removes downloads

- **J2K**: unmerge carries no progress back and leaves the merged download folder; the merged folder
  name follows the app language.
- **Tachi**: read state, last page and bookmarks go back to the restored entry, the merged downloads
  are deleted, and the folder is always "Merged source".
- **Risk**: a user who expected to keep merged downloads loses them.

### D-205 Local EPUB kind decided per item

- **J2K**: the local source reads an EPUB as a book or a comic when opened.
- **Tachi**: the catalog gives each local EPUB the novel kind when it has text and no images, so it
  opens in the novel reader; works already saved as manga keep that kind.
- **Risk**: older library entries still open in the comic reader until they are re-added.

### D-206 Backup file name and restore dialogs

- **J2K**: the name uses the build's application id; restore checks missing sources and trackers
  first, then shows counted progress.
- **Tachi**: the name always starts with `eu.kanade.tachiyomi_`; one dialog holds the warning and
  the options, and skipped items are listed afterwards.
- **Risk**: debug backups are not labelled; less warning before a restore with missing sources.

### D-207 No database export

- **J2K fork**: can export the database file.
- **Tachi**: not offered; a consistent copy needs `VACUUM INTO`, which minSdk 29 lacks.
- **Risk**: low; the backup covers the same data.

### D-208 Security page shows only what the app enforces

- **J2K**: app lock, secure screen and incognito rows.
- **Tachi**: only "Hide notification content" until S7 applies the rest.
- **Risk**: users look for the lock and do not find it yet.

### D-209 Library overflow as a dropdown

- **J2K**: the overflow opens as a top sheet card; Browse and Recents open the same menu.
- **Tachi**: a Material 3 dropdown, full only in the Library; Browse keeps Settings.
- **Risk**: small look and reach difference.

### D-210 Collapsed Library header keeps the search card

- **J2K**: when collapsed, the card hides and a small centered "Library" title shows.
- **Tachi**: the search card stays pinned and floats alone, with no small title.
- **Risk**: visual difference only.

### D-211 WebView menu and data clearing

- **J2K**: the overflow has Share and open in app; clearing data is app-wide in Advanced.
- **Tachi**: Copy link instead of Share; clearing is per site from the WebView menu. Open in app is
  there as in J2K.
- **Risk**: no global clear yet (block N4b).

### D-212 Details button label

- **J2K**: the button reads WebView.
- **Tachi**: renamed from Browser to WebView, as in J2K.
- **Risk**: none.

### D-213 Local EPUB works converted at start

- **J2K**: a local EPUB's reader follows the file each time it opens.
- **Tachi**: works saved as manga that are text books become novels at every app start, with their
  categories moved to novel categories of the same name; locked and merged works are left alone.
- **Risk**: the library shows the old kind for a moment after the first start.

### D-214 Migration as a Browse menu entry

- **J2K**: Migration is the second tab of the Extensions sheet, with source icons and obsolete
  extensions marked.
- **Tachi**: a Browse menu entry after Extensions, no icons or covers, "Obsolete" means uninstalled.
- **Risk**: small reach and look difference.

### D-215 Revoke trust asks first; duplicates split by kind

- **J2K**: revokes at once with a restart toast; duplicates mix kinds.
- **Tachi**: asks first and says loaded extensions keep working until restart; manga and novels
  never group together.
- **Risk**: none.

### D-216 Lock when idle counts from leaving the app

- **J2K**: counts from the last unlock, so it relocks at once after a long session; secure screen in
  incognito also follows per-extension incognito.
- **Tachi**: counts from when the app left the screen; secure screen follows global incognito only;
  a lock screen with an Unlock button replaces the blank activity.
- **Risk**: an extension in incognito alone does not hide the screen.

### D-217 Cloudflare header and 401 as log-in

- **J2K**: detects Cloudflare by the `Server` header only.
- **Tachi**: also by `cf-mitigated: challenge`; a 401 shows as a log-in error with Open in WebView.
- **Risk**: a 401 that is not a log-in shows the WebView action needlessly.

### D-218 Read as book or comic for every Local work

- **J2K**: offers the switch only for EPUBs.
- **Tachi**: offers it for any Local work and locks the choice; merged works cannot switch.
- **Risk**: a comic folder set to book opens empty in the novel reader.

### D-219 Duplicate badge and global search hiding

- **J2K**: a small colored dot, lowercased titles of any kind; global search always shows library
  works.
- **Tachi**: a labeled badge with a TalkBack label, the find-duplicates title rule with the same
  kind; Hide entries already in library also hides them in global search.
- **Risk**: users who used global search to find library works no longer see them there.

### D-220 Clear WebView data asks first

- **J2K**: clears at once and also deletes the `app_webview` folder.
- **Tachi**: asks first and clears cookies and web storage only.
- **Risk**: cached WebView files stay.

### D-221 Shortcuts by key and refresh on open

- **J2K**: work shortcuts use the database id, show covers and source icons, refresh after updates,
  and can open the next chapter.
- **Tachi**: keyed by source and path, refreshed when the app opens. A series shortcut opens the
  next unread chapter, as in J2K.
- **Risk**: shortcuts can be stale until the app opens.

### D-222 Overflow and build time

- **J2K**: the store count covers extension stores only; every build shows a build time.
- **Tachi**: the count includes novel plugin stores; debug builds show no build time.
- **Risk**: none.

### D-223 Updater checks

- **J2K**: downloads the first ABI's APK with no check.
- **Tachi**: tries every supported ABI, verifies against SHA256SUMS when the release has it, and
  caps response sizes.
- **Risk**: none.

### D-224 Unlock prompt for lock settings

- **J2K**: asks only before changing "Require unlock" and shows a toast when the prompt fails.
- **Tachi**: also asks before "Lock when idle" and both restore marks, and shows nothing on failure.
- **Risk**: a failed prompt gives no message.

### D-225 Clear database counts

- **J2K**: counts merged members it never deletes; "read" means `last_page_read != 0`.
- **Tachi**: counts only what it deletes; "read" means a read chapter or a history row with a read
  time.
- **Risk**: none.

### D-226 Restore check and progress

- **J2K**: lists missing sources from the backup's source list and updates progress for every work.
- **Tachi**: takes missing sources from the works themselves, never counts Local or merged, and
  updates progress about four times a second.
- **Risk**: none.

### D-227 Battery optimization row

- **J2K**: asks to ignore battery optimization for the app directly.
- **Tachi**: opens the system's battery optimization list, since the direct request needs a
  permission the manifest does not hold. When optimization is already off, the row only says so, as
  in J2K.
- **Risk**: one more tap.

### D-228 Version row on About

- **J2K**: debug builds show the commit count and commit.
- **Tachi**: shows the version, the build type and the short commit.
- **Risk**: none.

### D-229 Series shortcut when everything is read

- **J2K**: J2K opens the next chapter.
- **Tachi**: Opens Details when every chapter is read, and back returns to Details.
- **Risk**: None.

### D-230 Database export

- **J2K**: exports the raw file.
- **Tachi**: Copies the database without the novel plugin storage and without `VACUUM INTO`.
- **Risk**: None for users.

### D-231 Crash logs

- **J2K**: writes logs to a file.
- **Tachi**: Redacts personal data and hands the log to the share sheet.
- **Risk**: None.

### D-232 Orphaned sources in migration

- **J2K**: marks missing sources.
- **Tachi**: Never marks novel plugins as orphaned.
- **Risk**: None.

### D-233 Webtoon zoom

- **J2K**: has double-tap quick scale.
- **Tachi**: Has pinch and double-tap zoom, no quick scale.
- **Risk**: One gesture fewer.

### D-234 Sharpen and LUT

- **J2K**: not present.
- **Tachi**: Sharpen and LUT need Android 13 (AGSL); the LUT is imported from the reader sheet.
- **Risk**: Older phones do not show them.

### D-235 Set page as cover

- **J2K**: replaces the cover file.
- **Tachi**: Always saves a custom cover; saved pages go to Pictures/Tachi with a snackbar.
- **Risk**: None.

### D-236 Extension auto-update

- **J2K**: notifies after updating.
- **Tachi**: Installs without a notification.
- **Risk**: One notification fewer.

### D-237 Overlapping novel highlights

- **J2K**: edits the last stored highlight.
- **Tachi**: A tap edits the innermost, then the newest highlight, so every one stays reachable.
- **Risk**: None.

### D-238 FlareSolverr

- **J2K**: supports a FlareSolverr server.
- **Tachi**: Removed at the owner's request, with its settings and keys; old backup values are
  ignored. Do not bring it back.
- **Risk**: Sources behind Cloudflare rely on the WebView solver.

### D-239 Images in the novel paged mode

- **J2K**: gives every image a page of its own.
- **Tachi**: An image stays on the current page when it fits below the text and moves to the next
  page otherwise; an image taller than a page is scaled down to one page.
- **Risk**: Fewer near-empty pages; a page can mix text and an image.

### D-240 Tables in the novel paged mode

- **J2K**: lays tables out as text and cuts them at any line.
- **Tachi**: Draws tables as grids. A table that fits moves whole to the next page when it does not
  fit the space left; a taller table is cut between rows.
- **Risk**: More blank space at the end of a page before a table.

### D-241 Statistics details

- **J2K**: sorts every stat, lists the chart's rows by label colors fixed per stat, and opens the
  filtered library from a row.
- **Tachi**: Read duration lists one work per row with no sort. A row of any other group opens the
  filtered library (D-311). Percentages count the rows shown, so a search changes them.
- **Risk**: None.

### D-242 Open source licenses

- **J2K**: Google's `oss-licenses` plugin and `OssLicensesMenuActivity`.
- **Tachi**: AboutLibraries in the app theme
  ([ADR 0012](../adr/0012-use-aboutlibraries-for-licenses.md)), because the Google activity is
  deprecated and its task disables the configuration cache.
- **Risk**: None.

### D-243 Compact grid text sits 8 dp from the cover edge

- **J2K**: `manga_grid_item.xml` gives the title and author over the cover a 4 dp margin.
- **Tachi**: `LibraryGridItem` uses 8 dp on the start, end and bottom of the compact overlay.
- **Why**: the owner asked for more room, and 8 dp keeps the first glyph clear of the 12 dp corner.
- **Risk**: one line less of title fits in a narrow cover.

### D-244 Display options are one sheet, not tabs

- **J2K**: `TabbedLibraryDisplaySheet` shows Display, Badges and Categories as three tabs.
- **Tachi**: one sheet with the three groups in turn, capped at the window height less 72 dp. The
  layout is picked from previews, the long press action opens in place, and the choices keep one
  line.
- **Why**: the owner asked for one organized sheet, and tabs hid the options.
- **Risk**: a longer scroll than one tab.

### D-245 Category refresh button is hidden by default

- **J2K**: every category header shows a refresh button.
- **Tachi**: the button is off by default, with a switch in the display options
  (`hide_category_update_button`, a Tachi-only key).
- **Why**: the owner asked for it.
- **Risk**: none, the pull to refresh and the section menu still update.

### D-248 The big title folds in any window that is short

- **J2K**: the big title folds only when the window is short and narrow.
- **Tachi**: it folds whenever the window is under the short height, so a phone in landscape keeps
  the search card alone instead of spending most of its height on the title.
- **Why**: at 360 dp tall the title and the card took most of the screen (audit F2).
- **Risk**: none.

### D-249 The default density is Comfortable, and the sheets follow it

- **J2K**: `ui_density` defaults to 0, the roomiest step, and the Library sheets ignore it.
- **Tachi**: it defaults to 1, the middle step. The steps are named Material, Comfortable and
  Compact. The sort, group and display sheets size their rows from the density.
- **Why**: the sort and group sheets spent too much height on each row.
- **Risk**: a backup without the key restores Comfortable, not the roomiest step.

### D-250 The display options open as a bottom sheet (superseded)

- **J2K**: the display options are a separate sheet that replaces the drawer.
- **Tachi**: the same, a Material 3 bottom sheet like Sort by and Group by. For a while they were
  the drawer's last stage; the owner asked for the sheet back on 2026-12-19.
- **Why**: consistency with the other sheets.
- **Risk**: none.

### D-251 Settings screens are grouped cards with inline choices

- **J2K**: flat preference lists, and every single choice opens a dialog.
- **Tachi**: Settings, Tracking, More and About group their rows on Material 3 Expressive cards
  under a large title. A choice of two or three options of up to 12 characters is a connected button
  group on the card; longer ones keep the dialog.
- **Why**: the owner gave an M3 Expressive settings reference on 2026-12-22.
- **Risk**: a choice can be inline in one language and a dialog in another, when a label is longer.

### D-252: Smart reader background is one colour per page

- **J2K**: smart page and smart theme can draw a gradient from the page's colour into white.
- **Tachi**: the page gets one colour, from its corners and margins, or the plain background.
- **Why**: the gradient heuristic is long and only changes the margins of some scans.
- **Risk**: a scan with one dark end shows a solid margin where J2K fades.

### D-253 Page motion is drawn with layer properties alone

- **J2K**: shared axis X of 30 dp for a push or pop, fade through between tabs, pages moved by
  `Animator`.
- **Tachi**: the same times (90 ms out, 210 ms in, 30 dp) with alpha, translation and scale on one
  layer per page. The back gesture shrinks and rounds the page on top over the one under it. The
  Recents modes are one page that cross-fades its list (D-276). No cover grows from the grid into
  the details: that container transform drew the cover over the chapter list on the way back.
- **Why**: transitions were off for jank on a Moto G53 (full-screen offscreen layers).
- **Risk**: not measured on that phone again; `ModulateAlpha` can show overlap inside a fading page.

### D-254 One top space on the main tabs, and compact search and bottom bar

- **J2K**: the big title starts 52 dp under the toolbar row; the search box shows no helpers.
- **Tachi**: the big title starts 40 dp from the top on Library, Recents and Browse alike, beside
  the 48 dp toolbar row. The search card is 48 dp and the bottom bar 60 dp. The library search shows
  only recent searches: the field prefixes and "Jump to a category" are gone (the syntax still
  works).
- **Why**: the owner found the titles misaligned and the app too big.
- **Risk**: the Library title sits 52 dp higher than in J2K.

### D-285 Chapter options sit in the selection bar

- **J2K**: a chapter row has a download button; its other actions come from swipes and selection.
- **Tachi**: the same, and one picked chapter adds a menu to the selection bar with the entries a
  row menu had (mark previous, bookmark colour, hide, share, open in browser).
- **Why**: the rows match J2K and no action is lost.
- **Risk**: the menu takes a long press to reach.

### D-286 The editor is laid out as the details page

- **J2K**: `EditMangaSheet` stacks a cover card, a card of outlined fields and a tags card, with the
  actions as icons and each cover captioned with its language, size and service.
- **Tachi**: the cover sits beside the title, author and artist. A tap on it offers a picture, the
  clipboard or the source's cover. Fill in and Compare are named buttons. The services' covers are a
  strip of small pictures; "See all" opens J2K's grid with the captions and the order. The fields
  are rows of a card, without borders.
- **Why**: the owner asked for a shorter and calmer sheet in the app's own design. Nothing J2K edits
  is gone.
- **Risk**: pasting and resetting the cover take one more tap.

### D-280 A replaced or pasted cover goes through the editor

- **J2K**: Paste on the details' cover and Replace in the full cover save the picture at once.
- **Tachi**: both open the editor with the picture in it; Save keeps it and Cancel drops it.
- **Why**: one path saves edits, and a wrong paste is not lost work.
- **Evidence**: `EntryContentTest`, `EditWorkSheetTest`, `EntryViewModelLookupTest`. Not run on a
  device.
- **Risk**: one more tap.

### D-287 Framing a cover has buttons and covers a pasted picture too

- **J2K**: the crop dialog takes only a picture from the gallery, on black, by drag and pinch. It
  ignores the camera's rotation, so a photo can show on its side.
- **Tachi**: the same 2:3 frame and choices in the app's colors, for a pasted picture too. Six
  buttons move and zoom without a gesture, and a photo shows upright. A file over 32 MiB is refused.
  One over the 4 MiB a cover may store is written again as a JPEG that fits, also with "Use as is",
  which J2K stores as it is.
- **Why**: a drag or a pinch is no use to a switch or screen reader user, and a pasted picture has
  the wrong shape as often as a picked one.
- **Evidence**: `CoverFrameTest`, `CoverFrameDialogTest`, `CoverFileTest`,
  `EntryViewModelLookupTest`. The rotation and the pinch have no test. Not run on a device.
- **Risk**: one more tap for a pasted cover.

### D-281 The editor asks before it drops changes

- **J2K**: a swipe, back or Cancel closes the sheet and what was typed is gone.
- **Tachi**: with something changed, leaving asks "Discard changes?".
- **Why**: the sheet closes with a short swipe, over a long description.
- **Evidence**: `EditWorkSheetTest` for Cancel. The swipe and back were not run on a device.
- **Risk**: none.

### D-282 Saving does not wait for a service's cover

- **J2K**: Save waits until the picked cover has loaded.
- **Tachi**: Save keeps the fields and closes at once; the cover follows when its service answers,
  and a message says so when it does not. Leaving the page meanwhile keeps both; only the end of the
  app's process loses the cover. A later save with its own cover, or with the cover reset, drops the
  one still loading; a later save of the fields alone keeps it.
- **Why**: a slow or offline service must not hold the edits.
- **Evidence**: `EntryViewModelLookupTest`.
- **Risk**: the old cover shows for a moment after Save, and a cover that fails after the page was
  left goes unreported.

### D-283 Search and download stay in the details bar while there are no chapters

- **J2K**: the two actions show once chapters are loaded.
- **Tachi**: they keep their place, disabled until there are chapters. A local work has no download.
- **Why**: the buttons looked missing on a slow, empty or failed work.
- **Evidence**: `EntryContentTest.theTopBarKeepsItsButtonsInEveryState`.
- **Risk**: none.

## Checked and kept equal

- DNS-over-HTTPS provider numbers 1 to 8 stay the J2K integers, because they are persisted
  preferences.
- RAR and CBR read through `com.github.junrar:junrar:8.0.0`, the J2K version. Encrypted entries are
  skipped.
- Natural chapter order in `source-local` matches J2K (`2d1053b66`).
- Appearance adds three settings J2K does not have, asked for by the owner: animation speed, a
  display size for this app only and a floating bottom bar. Also a palette style and a color
  specification.

### D-260 A removed `repo.json` or legacy index falls back to `index.pb`

- **J2K**: reads the address the repository was added with. Keiyoushi removed `repo.json` and
  `index.min.json`, so a J2K repository list that names them gets a 404. Not re-checked on a device.
- **Tachi**: a 404 on either file name, or a bare base URL, is retried at the sibling `index.pb`,
  and the stored address is replaced. The default repository is the `index.pb` address.
- **Why**: the old default listed no extension at all.
- **Evidence**: `ExtensionRepoClientTest`.
- **Risk**: none for a repository that still serves its files.

### D-261 The Browse sheet has a Repositories tab

- **J2K**: the Browse sheet has Extensions and Migration tabs; repositories are a settings screen.
- **Tachi**: the sheet has Extensions, Repositories and Migration tabs, and the repositories screen
  stays for settings and repository links.
- **Why**: the owner asked for the repositories beside the extension list.
- **Evidence**: `BrowseContentTest`, `ExtensionsScreenshotTest`. Not run on a device.
- **Risk**: none.

### D-262 A compact scale under Material's own sizes

- **J2K**: XML layouts with 48 to 56 dp rows and 14 to 16 sp row titles.
- **Tachi**: rows, chips, buttons and the search field are smaller than the Material 3 defaults and
  follow the density setting. The type scale is J2K's (see [j2k-typography](j2k-typography.md)).
  `TachiListItem` replaces Material's `ListItem`, whose height is fixed. A control can be drawn
  under 48 dp; its touch area stays 48 dp.
- **Why**: the owner found the Material sizes too tall and asked for J2K's proportions.
- **Evidence**: `ButtonsAndTargetsTest`, `SearchFieldTest` and the baselines of every module. Not
  run on a device.
- **Risk**: touch areas of neighbouring small controls can meet; the nearer one takes the touch.

### D-270 Settings sections follow what belongs together

- **J2K**: General, Appearance, Library, Reader, Downloads, Browse, Tracking, Backup and restore,
  Security and privacy, Advanced, About.
- **Tachi**: Appearance, Library, Reading, Sources, Downloads, Tracking, Backup, Storage, Security,
  Advanced, About. General is gone: start screen, shortcuts, language and date format are in
  Appearance, notifications in Security. Details page options and suggestions are in Library, and
  the download folder, its usage and the cache cleanups are in Storage. In Reading, the group J2K
  calls General is named after its rows: "Reading mode and buttons" for manga, "Reading mode and
  screen" for novels.
- **Why**: the owner asked for groups by subject.
- **Evidence**: `SettingsReachTest` checks that every earlier row is still indexed and that its
  section shows it. Not run on a device.
- **Risk**: a J2K user looks for a row in its old place; search finds it.

### D-271 One theme picker sets the light and the dark theme together

- **J2K**: a light and a dark theme row, and picking a theme switches to its mode unless the app
  follows the system.
- **Tachi**: one row of cards, each half light and half dark, plus Auto, Light and Dark. A pick
  writes `light_theme` and `dark_theme` and leaves `night_mode` alone. Yotsuba has no dark half, so
  it stores the default theme as the dark one. Two themes picked apart, or restored from a J2K
  backup, stay in use as a "Current" card until another theme is picked.
- **Why**: the owner asked for one picker that follows the system by default.
- **Evidence**: `SettingsViewModelTest`, `SettingsScreenTest`, `SettingsSectionsScreenshotTest`.
- **Risk**: a new mix of two different themes can no longer be made in the app.

### D-272 Contrast, palette, corners and density are folded away

- **J2K**: contrast, corners, density, the expanded toolbar and settings icons are plain rows.
- **Tachi**: they sit under "Advanced appearance", folded until it is tapped or a search opens one
  of them. The header is marked while one of them differs from its default.
- **Why**: the owner found the page crowded with rows that few people change.
- **Evidence**: `SettingsScreenTest`, `SettingsReachTest`.
- **Risk**: none; no key or default changes.

### D-273 Downloads and storage each have their own page

- **J2K**: Browse and Downloads are two sections. The download folder is in Downloads, the storage
  usage and the cache cleanups in Advanced.
- **Tachi**: Sources, Downloads, Backup and Storage are four sections. Storage has the download
  folder, the space used, the cache refresh and the cleanups.
- **Why**: the owner asked for one page per subject.
- **Evidence**: `SettingsBrowsePageTest`, `SettingsDownloadsPageTest`, `SettingsStorageContentTest`,
  `SettingsReachTest`.
- **Risk**: none.

### D-274 App update settings are on the About page

- **J2K**: automatic updates, nightly and beta are in General.
- **Tachi**: they are on the About page, under the update check. The page opened from the overflow
  menu has them too.
- **Why**: they belong with the version and the update check.
- **Evidence**: `SettingsAppUpdateSectionTest`, `SettingsReachTest`, `AppAboutPageTest`.
- **Risk**: none.

### D-275 Recents has a calendar of predicted releases

- **J2K**: has no release calendar and no predicted date. Not re-checked beyond the Recents views.
- **Tachi**: an Upcoming chip, and side rail item, opens a month grid with a list by day. The dates
  come from the chapter dates in the library, by the rule in
  [recents.md](../product-specs/recents.md).
- **Why**: the owner asked for it.
- **Evidence**: `ReleasePredictorTest`, `RecentsRepositoryTest`, `UpcomingViewModelTest`,
  `UpcomingContentTest`. Not run on a device.
- **Risk**: a prediction can be wrong; every row says "Estimated". A source that sends the fetch
  time as the upload date gives a rhythm of library updates, not of releases.

### D-276 The Recents modes share one page and cross-fade their lists

- **J2K**: one screen for the four views, so its header never reloads. Not re-checked.
- **Tachi**: the modes stay separate routes, for the side rail and the back stack, but show one page
  with a ViewModel per mode. The list before stays up to 400 ms until the next one is ready. Every
  mode has the same buttons: the refresh button of Updates became an entry of the overflow menu.
- **Why**: the list, the type chips and the buttons came and went on every mode change (audit 5.4).
- **Evidence**: `RecentsScreenTest`, `RecentsPageTest`, `RecentsHeaderTest`, `TachiNavDisplayTest`.
  Not run on a device.
- **Risk**: up to four ViewModels follow the database while Recents is open. The heaviest, Upcoming,
  reads only while it shows.

### D-320 The novel color dialog shows the page and warns about low contrast

- **J2K**: `NovelColorDialog` has swatches and a hex field; it says nothing about a pair that cannot
  be read, and offers 15 swatches for each color.
- **Tachi**: the same dialog also draws a sample of the page and warns when the contrast is under
  4.5:1 (WCAG AA). The color can still be picked. It offers the reader sheet's 8 backgrounds and 6
  text colors; any other one is a hex code.
- **Why**: a wrong pair leaves a blank looking page, and the setting is far from the text it
  changes.
- **Evidence**: `NovelColorDialogTest`, `NovelPaperTest`, `SettingsNovelReaderContentTest`. Not run
  on a device.
- **Risk**: none; keys and stored values are J2K's.

### D-321 Imported novel fonts are listed and deleted in Settings too

- **J2K**: Settings imports a font; only a long press on its chip in the reader sheet deletes it.
- **Tachi**: Settings also has an "Imported fonts" row that lists them and deletes one after asking.
  The reader sheet has a "Remove font" button for the chosen one instead of the long press.
- **Why**: a long press is hard to find.
- **Evidence**: `SettingsNovelReaderViewModelTest`, `SettingsNovelReaderContentTest`,
  `NovelFontStoreTest`. Not run on a device.
- **Risk**: none.

### D-300 A limited global search says so, and a search intent can name a source

- **J2K**: `GlobalSearchPresenter` applies the `filter` extra without showing it, and
  `SearchActivity` ignores `sourceId`, `sourceName` and `searchQuery` on `INTENT_SEARCH`. The source
  category picker has no way to the category manager once a category exists.
- **Tachi**: a search limited to one extension shows an "Only ..." chip that clears the limit; an
  `INTENT_SEARCH` with the id of an installed source runs in it; the picker leads to the manager.
- **Why**: a hidden limit looks like a search that finds little, and the manager should be one tap
  from the picker. Settings has J2K's two rows as well.
- **Evidence**: `GlobalSearchViewModelTest`, `GlobalSearchContentTest`, `DeepLinksTest`,
  `SourceCategoryDialogsTest`, `SourceCategorySettingsViewModelTest`. Not run on a device.
- **Risk**: none.

### D-301 An edit of a local title is kept in the database and copied to its files

- **J2K**: `MangaDetailsPresenter.updateManga` writes a local title's edit to its details file and
  to the work itself, with no way back to the old values.
- **Tachi**: the edit stays an override in the database, as for any source, and the details file and
  `cover.jpg` get a copy. A failed write is logged and the edit stays. Removing the custom cover
  leaves `cover.jpg` as it is, as J2K does.
- **Why**: backup, reset per field and undo work the same for every work.
- **Evidence**: `LocalWorkFilesTest`, `WorkCustomEditingTest`. Not run on a device.
- **Risk**: a details file changed by hand after an edit in the app does not show until the edited
  field is reset.

### D-322 Settings search leaves out the webhook address and the download size

- **J2K**: `SettingsSearchHelper` indexes the summary of every row, the webhook address and the
  storage usage included. A hit on a tracking row scrolls to it and flashes it.
- **Tachi**: every value is indexed except the webhook address and, until the storage page sized it,
  the size of the downloads. A hit on a tracking row opens its page without scrolling to the row.
- **Why**: the address can hold a token, and sizing the downloads walks the whole folder. The
  tracking pages take no row to highlight yet.
- **Evidence**: `SettingsLiveValuesTest`, `TrackingSearchEntriesTest`, `AppAboutPageTest`. Not run
  on a device.
- **Risk**: on a small screen the row of a tracking hit can be below the fold.

### D-323 Refreshing the download cache reports a result and keeps an unreachable index

- **J2K**: `DownloadCache.forceRenewCache` runs in the background, and the row only shows "Finding
  downloads". The row is in Advanced.
- **Tachi**: the row is in Storage, beside the other download rows. It also says how many chapters
  it found. When the folder is gone or cannot be read, it says so and the known downloads stay
  listed. An archive still being written is not counted.
- **Why**: a revoked folder permission would otherwise look like a library without downloads.
- **Evidence**: `DownloadManagerRefreshTest`, `AppDownloadIndexRefresherTest`,
  `SettingsAdvancedViewModelTest`, `SettingsStorageContentTest`. Not run on a device.
- **Risk**: library badges follow at the next library change or opening.

### D-290 Trackers are read again when their sheet opens

- **J2K**: `MangaDetailsPresenter.refreshTracking` reads every linked tracker when the details page
  opens; the details menu has "Refresh tracking".
- **Tachi**: the tracking sheet reads them when it opens and has the refresh button too. Offline,
  only the button says so. A failed tracker shows its title in the error color.
- **Why**: a details page opened only to read sends no tracker request.
- **Evidence**: `TrackingSheetRefreshTest`, `TrackSyncerTest`. Not run against a real tracker.
- **Risk**: progress made on another device shows after the sheet opens, not on the details page.

### D-291 The editor of all trackers opens from the tracking sheet

- **J2K**: "Edit trackers" in the details menu opens `UnifiedTrackerSheet`; status and score are
  dropdowns and every tap on plus or minus sends an update.
- **Tachi**: the pencil of the tracking sheet turns it into the same list. Status and score open the
  sheet's own pickers, the chapter number can also be typed, and quick taps send only the last one.
- **Why**: one sheet for tracking, and fewer requests to services that limit them.
- **Evidence**: `TrackingSheetRefreshTest`, `TrackingSheetContentTest`, `TrackingScreenshotTest`.
- **Risk**: one more tap than from the details menu.

### D-292 A stopped restore keeps nothing

- **J2K**: Stop cancels the restore job; the batches of 100 works already saved stay, and so do the
  settings.
- **Tachi**: the restore is one transaction, so Stop undoes the library and the settings. The result
  counts the restored entries beside the duration and the skipped items. Share and Open log open the
  system chooser directly.
- **Why**: a half restored library is hard to tell from a whole one, and Android 12 stops a receiver
  from opening an activity for a notification.
- **Evidence**: `AppBackupRunnerTest`, `BackupNotifierTest`, `RestoreErrorLogTest`. Not run on a
  device.
- **Risk**: stopping near the end discards the whole restore.

### D-293 The MIUI warning shows when the file is picked

- **J2K**: the toast shows on the tap of Create backup or Restore backup.
- **Tachi**: it shows once the file is chosen, just before the backup is written or read.
- **Why**: the check sits in the backup runner, which the settings screen does not need to know.
- **Evidence**: `MiuiBackupWarningTest`, with fake system properties. Not run on a MIUI device.
- **Risk**: none.

### D-310 The queue groups by source inside its status sections

- **J2K**: `DownloadBottomPresenter.getItems` makes one header per source, with every chapter of the
  source under it whatever its state. Each row and each header has a drag handle.
- **Tachi**: the sections Downloading, Queued, Failed and Recently completed stay, and each one has
  J2K's source headers. Only the queued chapters and sources have a handle; a source has one when
  there is another to trade places with. Screen readers get "Move up" and "Move down" instead.
- **Why**: the queue keeps failed and completed chapters (D-50), which have no order to change.
- **Evidence**: `DownloadsContentTest`, `DownloadQueueOrderTest`, `DownloadsViewModelTest`. Not run
  on a device.
- **Risk**: a source shows up once in each section it has chapters in.

### D-311 The filtered library splits manga and novels and shows works without a value

- **J2K**: `FilteredLibraryController` lists every match in one library. "Unknown" language and "Not
  started" pass an empty filter and a year of -1, so `matchesCustomFilters` skips them and the page
  shows the whole library.
- **Tachi**: a switch between manga and novels, each with its count, shows when both match, because
  their categories are separate. A row without a value lists the works that lack it. Lengths count
  hidden chapters too, so the page holds as many works as its row says.
- **Why**: mixing the kinds would offer manga categories for novels; the empty filters are defects.
- **Evidence**: `LibraryScopeTest`, `LibraryScopeStateTest`, `LibraryViewModelScopeTest`,
  `FilteredLibraryContentTest`, `StatsScopeTest`, `FilteredLibraryRouteTest`. Not run on a device.
- **Risk**: a work in two categories shows in both sections, as in the library, and counts once in
  the switch.

### D-312 The search builder is a bottom sheet with a labeled Optional chip

- **J2K**: `LibrarySearchFilterSheet` opens in a dialog anchored to a button beside the open search.
  "Optional" is an icon with a tooltip, and each field has an icon.
- **Tachi**: the same button opens a bottom sheet; "Optional" is a chip with its name, and the
  fields show names only. The fields, menus, day pickers, joins and the backspace that drops a new
  term are J2K's. As there, the filter button and the overflow menu give way while the search is
  open.
- **Why**: the other library menus are bottom sheets, and an icon alone does not say "or".
- **Evidence**: `LibrarySearchInsertTest`, `LibrarySearchBuilderTest`, `LibraryContentTest`. The
  keyboard coming back after the sheet closes was not checked on a device.
- **Risk**: the filter drawer opens only after the search closes.

### D-330 The two-pane details color the bar

- **J2K**: `MangaDetailsController.setTabletMode` puts the header in a list of its own, 40 percent
  wide, on a tablet in landscape. The toolbar never takes a color or the title there, and the
  divider widens to the hinge that `WindowInfoTracker` reports.
- **Tachi**: the same panes, chosen by the window size instead of the device. The bar takes its
  color when either pane scrolls, and the title once the header leaves its pane. The chapters keep
  clear of the scroll handle. At a vertical separating hinge or half-opened fold the header ends
  where it starts and the chapters begin after it (ADR 0018).
- **Why**: one bar for both layouts, and buttons under the handle could not be tapped.
- **Evidence**: `EntryPanesTest`, with a fold the test provides. Not run on a device.
- **Risk**: a horizontal fold is ignored.

### D-340 The open filter drawer shows every filter; there is no second filter sheet

- **J2K**: the filter button at the start of the drawer's row opens `ExpandedFilterSheet`, a second
  sheet with every filter under its own heading, the trackers and the filter order editor.
- **Tachi**: the same button opens the drawer, whose chips then wrap so every filter is on screen.
  `Reorder filters` and the tracker chips are in the drawer itself.
- **Why**: one surface holds the filters and the actions, with nothing stacked over the drawer.
- **Evidence**: `LibraryFilterDrawerTest`. Not run on a device.
- **Risk**: chips carry no group heading, so a reader relies on their labels.

### D-360 The notification permission is asked from the app shell, with a toast on refusal

- **J2K**: `MainActivity.showNotificationPermissionPrompt` is called where a work is added, a
  library update or download starts, a new app version is found or an automatic job is turned on,
  and a refusal opens a dialog.
- **Tachi**: the activity asks once, as soon as the library has a work or a download is pending, and
  again when the library update or backup interval is turned on. A refusal shows the same text as a
  toast.
- **Why**: the screens that start these actions live in feature modules that do not know the
  activity; watching the data reaches the same moments from one place.
- **Evidence**: `NotificationPermissionTest`. The system prompt was not seen on a device.
- **Risk**: with an empty library the prompt waits for the first work, download or interval change.

### D-370 The reader sheet leaves the tap zones to Settings

- **J2K**: the reader sheet has General, viewer and Filter tabs, with the tap zone layout and its
  inversion on the viewer tab, and the cutout rows only on a phone that has a cutout.
- **Tachi**: the same three tabs. Tap zones and their inversion are chosen in Settings, under
  Reader. The cutout rows show whenever fullscreen is on.
- **Why**: the tap zones have their own block of work and a full page in Settings.
- **Evidence**: `MangaReaderImageSettingsTest`, `DisplaySettingChangeTest`. Not run on a device.
- **Risk**: a phone without a cutout shows two rows that change nothing.

### D-361 cubari.moe links are opened by the Cubari extension

- **J2K**: the reader opens a cubari.moe chapter link through its built-in Cubari source.
- **Tachi**: the link is handed to the installed extension that handles it, which opens a search of
  its source. Without one, the app just opens.
- **Why**: Tachi has no built-in copy of a source; the extension owns the site.
- **Evidence**: `DeepLinkRequestsTest`. Not run with the extension on a device.
- **Risk**: the series opens, not the exact chapter.

### D-342 Deleting a parent category clears its subcategories' parent

- **J2K**: the subcategory keeps the id of the deleted parent. It is listed at the top level, but a
  smart category with such a parent is never filled again.
- **Tachi**: the subcategory moves to the top level; Undo puts it back under the parent.
- **Why**: the parent is stored by name, so a later category with the same name would adopt it.
- **Risk**: none found.

### D-371 A tag chip in Edit details is one target; Remove is in its menu

- **J2K**: a tag chip opens a menu with the moves and Remove, and its cross removes the tag at once.
- **Tachi**: no cross; the chip is one target that opens the same menu.
- **Why**: in Compose the cross's 48 dp touch area covered the middle of a short chip, so a tap
  meant to open the menu removed the tag.
- **Evidence**: `EditWorkSheetTest`. Not run on a device.
- **Risk**: removing a tag takes two taps.

### D-372 The suggestions row keeps its room, also when nothing is found

- **J2K**: the row is added when suggestions arrive and is absent otherwise, so what is under it
  moves.
- **Tachi**: a row that will be searched for takes its height with the first chapters, and a search
  that finds nothing says so in that space. Offline with nothing cached there is no row.
- **Why**: the chapters moved by about 200 dp under the reader's finger.
- **Evidence**: `EntrySuggestionsViewModelTest`, `EntrySuggestionsRowTest`. Not run on a device.
- **Risk**: a work without suggestions shows an almost empty block.

### D-343 The search card is lighter than the background on pure black

- **J2K**: the AMOLED theme paints `colorSurfaceContainer` black, the search card's color, so the
  card has no edge on the black background.
- **Tachi**: on pure black the card of Library, Browse and Recents uses `surfaceContainerHighest`.
- **Why**: without a container the field reads as a caption (QA-04).
- **Risk**: none found.

### D-344 The header actions stay in the search card

- **J2K**: while the big title shows, the filter and overflow buttons sit on the toolbar row above
  it; they join the search card once the card floats alone.
- **Tachi**: they are in the card at every scroll position, on Library as on Browse and Recents.
- **Why**: one compact header on the three tabs (QA-05).
- **Risk**: less room for the search hint.

### D-345 Safe Browsing stays on for pages opened in the app

- **J2K**: its manifest turns WebView's Safe Browsing off.
- **Tachi**: it keeps the system's default, on, so a page known to be harmful shows a warning first.
- **Why**: sources open pages the user does not pick; the usage metrics are off, as in J2K.
- **Risk**: a source's site that Google lists as harmful shows the warning before it opens.

### D-346 "New category" in the category dialogs asks only for a name

- **J2K**: the category sheet's `New category` opens the whole `Manage category` dialog.
- **Tachi**: it asks for the name; parent, tracker status, schedule and the download and update
  boxes are set afterwards in Edit categories.
- **Why**: the dialog is shared by the library and the details page, which can't reach each other.
- **Risk**: a second visit to set the other options.

### D-347 Subcategories are listed right after their parent

- **J2K**: the library, its category sheet and Edit categories follow the saved order alone, so a
  subcategory can sit under another category that looks like its parent; only the sort button groups
  them.
- **Tachi**: every list puts subcategories right after their parent and keeps the order among
  siblings. Dragging moves a category with its subcategories, among its siblings only. The selector
  names a subcategory "Parent › Child", and the category dialogs indent it.
- **Why**: QA-32: the indent alone read as the wrong parent.
- **Risk**: a saved order that split a family is no longer shown that way. Nothing is rewritten
  until the user moves a category.

### D-348 The grid size text only counts the columns of the screen as it is

- **J2K**: shows this orientation's columns, and while the slider moves both orientations'.
- **Tachi**: always "N per row", counted from the grid's own width.
- **Why**: two formats that swap while dragging read as a fault, and the turned screen's count is a
  guess that can disagree with the grid after the turn.
- **Risk**: the other orientation is seen only by turning the device.

### D-350 A spread's two pages keep clear of a fold

- **J2K**: only the details screen reads the hinge; the pager draws two pages meeting at the middle.
- **Tachi**: at a vertical separating hinge or half-opened fold, the first page ends where it starts
  and the second begins after it (ADR 0018).
- **Why**: a hinge would hide the inner edge of both pages.
- **Evidence**: `MangaReaderContentTest`, with a fold the test provides. Not run on a device.
- **Risk**: single pages, long strips and a horizontal fold are drawn as before.

### D-362 Every empty state shows an icon, and every confirmation dialog a title and a verb

- **J2K**: empty views take a different drawable per screen. Mark as read, trust, clear database and
  job confirmations have no title, and clearing the database is confirmed with "OK".
- **Tachi**: one centred empty state with an icon (a search glass for searches, an information mark
  where the screen has none of its own). Those dialogs have a title that names the action, with the
  count where there is one, and the database is confirmed with "Clear".
- **Why**: QA-06 and QA-09: one form across the app, and a button that says what it does.
- **Evidence**: `LibrarySelectionModeTest`, `ClearDatabaseScreenTest`, the recorded screenshots.
- **Risk**: none beyond the wording.

### D-363 Library and chapter selection share one rounded bar

- **J2K**: both use the toolbar's action mode; chapters are picked as a start and end range only.
- **Tachi**: one inset rounded bar (`TachiSelectionBar`) for both, with close, the count and the
  actions. The chapter bulk actions stay on the floating toolbar of D-181.
- **Why**: QA-10: selection looked like two apps. Seven chapter actions do not fit the bar of a
  phone.
- **Evidence**: `LibrarySelectionModeTest`, `EntrySelectionContentTest`, the recorded screenshots.
- **Risk**: the two selections keep their actions in different places.

### D-364 Every bottom sheet opens with a title or a tab row

- **J2K**: the library display and chapter sheets open on tabs, the library and source filter sheets
  on their first control, and Sort by and Group by on a large title.
- **Tachi**: a sheet starts with `TachiSheetHeader` (small title, heading) or a tab row. The library
  filter sheet keeps none: it is only chips and buttons.
- **Why**: QA-13: single-page sheets opened on a section label that read as their title.
- **Evidence**: the recorded sheet screenshots.
- **Risk**: one more row in each of those sheets.

### D-351 The details page shows the chapters before the details arrive

- **J2K**: a first open or a refresh asks for details and chapters together and shows them once both
  are in; the suggestion searches start as the page opens.
- **Tachi**: the chapters are asked for first and stored as they arrive, with the details on the
  way. Suggestions and related works are searched once the chapters came or failed.
- **Why**: a source's rate limiter could leave a new work at "0 chapters" for over half a minute.
- **Evidence**: `EntryLoadOrderTest`, `EntryContentTest`, with a source answering on demand. Not run
  against a real source.
- **Risk**: when only the details fail, the new chapters are kept and the old details stay.

### D-365 Component motion uses the Material standard scheme

- **J2K**: View animations with fixed durations and Motion easings.
- **Tachi**: springs of `MotionScheme.standard()`, at the animation speed setting. Page, sheet and
  navigation bar moves keep J2K's easings and durations (D-253).
- **Why**: the compact style of the `material3-expressive` skill: quick and flat, without bounce.
- **Evidence**: `TachiMotionTest`.
- **Risk**: not seen on a device.

### D-373 With no tracker signed in, the tracking sheet offers each one's login

- **J2K**: the sheet lists the signed in trackers that fit the work; with none it has nothing to
  show and signing in happens in the settings.
- **Tachi**: the same list; with none signed in it lists every tracker that fits, and its log in
  button starts that tracker's login over the sheet: the browser page, or the password dialog.
- **Why**: a first link needs no trip to the settings and back.
- **Evidence**: `TrackingSheetViewModelTest`. Not run against a real tracker.
- **Risk**: a second tracker is signed in from the settings only, as in J2K.

### D-374 Genre tags travel between the folded row and the unfolded flow

- **J2K**: the description's fold swaps one chip group for the other.
- **Tachi**: each tag moves from its place in the one-line row to its place in the wrapped flow and
  back; tags off the row fade in. With reduce motion the swap is immediate.
- **Why**: the owner asked to follow the tags through the fold.
- **Evidence**: `EntryGenreTagsTest`. Seen on the emulator (QA, 2026-12-24).
- **Risk**: none for data; the motion is layout only.

### D-375 A folded description keeps its line breaks

- **J2K**: folded, every line break of the description becomes a space.
- **Tachi**: the first lines are drawn as when unfolded, blank lines included.
- **Why**: the owner asked for it; the spacing was lost.
- **Evidence**: `EntryHeaderTest`.
- **Risk**: a text with short paragraphs shows fewer words while folded.

### D-376 A tapped cover moves into the details header and back

- **J2K**: the details screen slides in over the list; the cover does not travel between them.
- **Tachi**: the tapped cover moves to its place in the header and back, also under the predictive
  back gesture. It takes `Modifier.sharedCover(work, origin)` on the tile; a tile without it, or no
  longer on screen, keeps the page motion alone. With reduce motion nothing is shared.
- **Why**: the owner asked for it.
- **Also**: the whole cover opens inside the page rather than in J2K's dialog, so the header's cover
  moves into it and back, following the back gesture.
- **Evidence**: `SharedCoverTest`, `EntryCoverHostTest`. Seen on the emulator (QA, 2026-12-24).
- **Risk**: the header is on a page that slides while the cover travels; watch the end of the push.

### D-377 The scroll bubble names one ten of chapters

- **J2K**: `get10sRange` names two tens, so chapter 95 of 100 reads "90-109".
- **Tachi**: it names the chapter's own ten, "90-99".
- **Why**: QA read the range past the last chapter as an error.
- **Evidence**: `EntryScrollBubbleTest`.
- **Risk**: none.

### D-378 Updates install compiled

- **J2K**: hands the installer the APK alone; Android compiles the app later, while the phone rests.
- **Tachi**: from Android 12 an update from the app also carries its baseline profile, so the first
  screens open without the cost of uncompiled code. Installing takes a few seconds longer.
- **Risk**: low. Without the profile, or after an install that failed with it, the APK goes alone.

### D-379 An extension that fails to load stays listed as installed

- **J2K**: drops it from the installed list, so the repository offers Install again with no word
  why.
- **Tachi**: it stays installed with a short reason (could not load, unsupported version, not
  signed), with Uninstall and, when a repository has a newer one, Update. One the NSFW setting keeps
  out stays unlisted, as before.
- **Why**: a silent drop hid a real defect from the owner.
- **Risk**: low. The cause stays in the log.

### D-380 No white before a page is read

- **J2K**: the smart page background, its default, is white until the page on screen has been read.
- **Tachi**: the theme's background shows while the page has no image or its pixels are being read,
  then the page's own colour. A page that gives no colour, and a chapter's transition, stay white as
  in J2K.
- **Why**: the white flash is harsh in the dark theme.
- **Evidence**: `PageBackdropTest`.
- **Risk**: low.
