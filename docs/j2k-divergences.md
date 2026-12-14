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

| ID   | Module               | Summary                                                                           | Kind        |
| ---- | -------------------- | --------------------------------------------------------------------------------- | ----------- |
| D-01 | core:extension       | A user trust decision counts only when every signer is known or trusted           | security    |
| D-02 | core:extension       | A multi-signer package teaches no signer                                          | security    |
| D-03 | core:extension       | A private update that changes the number of signers is rejected                   | security    |
| D-04 | core:extension       | Private installs run one at a time                                                | correctness |
| D-05 | core:extension       | A NaN lib version is rejected                                                     | correctness |
| D-06 | core:extension       | Content warning level 2 marks an extension NSFW                                   | feature     |
| D-07 | core:extension       | Any exception from a source class is a load failure, not a crash                  | correctness |
| D-08 | core:extension       | The source language is read inside the load guard                                 | correctness |
| D-09 | core:extension       | The source registry looks up by id in constant time                               | performance |
| D-10 | core:extension       | Novel plugin page count is capped at 1000                                         | security    |
| D-11 | core:extension       | Novel plugin covers load only over http, https or data                            | security    |
| D-12 | source-novel-plugins | A timeout cancels the plugin's HTTP calls                                         | correctness |
| D-13 | source-novel-plugins | The network policy also applies to WebView requests                               | security    |
| D-14 | source-novel-plugins | Bytecode cache cleanup matches whole plugin ids                                   | correctness |
| D-15 | core:network         | A response cannot store a cookie for another domain, or a secure cookie over http | security    |
| D-16 | core:network         | Invalid characters in a user agent are replaced                                   | correctness |
| D-17 | core:network         | A FlareSolverr user agent with invalid characters is ignored                      | correctness |
| D-18 | source-local         | EPUB comic pages marked non-linear are included                                   | parity fix  |
| D-19 | source-local         | A `#` in a file name or a section path resolves correctly                         | correctness |
| D-20 | source-local         | Title de-duplication runs after the filter                                        | correctness |
| D-21 | source-local         | EPUB dates outside the epoch millisecond range are dropped                        | correctness |
| D-22 | source-local         | Percent decoding accepts ASCII hex digits only                                    | correctness |
| D-23 | core:extension       | An empty index body is an error                                                   | correctness |
| D-24 | core:extension       | A failed repository fetch marks nothing obsolete                                  | correctness |
| D-25 | core:extension       | An extension that returns to a repository is no longer obsolete                   | correctness |
| D-26 | core:extension       | A malformed lib version skips one index entry                                     | robustness  |
| D-27 | core:extension       | The index parser accepts string source ids and caps gzip output                   | robustness  |
| D-28 | all                  | minSdk 29 and ext-lib 1.7                                                         | platform    |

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
- **Evidence**: `80aab2631`, `NovelPluginSecurityTest`, `NovelRuntimeTest`.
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
  `rollback` restores it. Nothing calls `rollback` yet. `PrivateExtensionStoreTest`.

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

Not wired to a UI: the notification permission prompt, the settings to turn the check off. Not wired
yet: the Metro bindings, the `App` registration of the receiver, WorkManager, notifications and
storage of the notified set. `LibCompatibility` has no 1.3 or 1.5 entries because the 1.7.0-pr1
stubs carry no `@since` for them.

## Platform

### D-28 minSdk 29 and ext-lib 1.7

- **J2K**: minSdk 26 (`AGENTS.md` of the J2K fork), ext-lib 1.3 to 1.6.
- **Tachi**: minSdk 29, ext-lib 1.3 to 1.7. The 1.7 additions come from the `tachiyomix` API.
  `:source-api` is checked against 237 member references taken from 15 real Keiyoushi APKs
  (`3656f65bf`, `ExtensionAbiContractTest`).
- **Risk**: devices on Android 8 and 9 cannot run Tachi.

## Checked and kept equal

- DNS-over-HTTPS provider numbers 1 to 8 stay the J2K integers, because they are persisted
  preferences.
- RAR and CBR read through `com.github.junrar:junrar:8.0.0`, the J2K version. Encrypted entries are
  skipped.
- Natural chapter order in `source-local` matches J2K (`2d1053b66`).
