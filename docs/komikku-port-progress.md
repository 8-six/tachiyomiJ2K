# Komikku port progress

Reference: `xkana-shii/komikku` (`features.md`, `AGENTS.md`, `FORK.md`). Komikku is a Compose / Metro /
SQLDelight codebase; this app is Conductor + XML with Injekt and storio. Features are re-implemented
natively, never copied as files. Status: `todo`, `wip`, `done`, `partial`, `skipped (reason)`.

## Foundation

| Item | Status | Notes |
|------|--------|-------|
| Anonymous commit identity | done | Repo-local git config; rule in `AGENTS.md` |
| Updater / About / tracker User-Agent point to 8-six | done | `GITHUB_REPO` already `8-six/tachiyomiJ2K`; About, issue templates and tracker User-Agents changed |
| Stable release signing | done | `fork` signing config from `keystore.properties`; Play Integrity cannot be satisfied by a sideloaded fork |
| Build environment | done | SDK in `~/Android/Sdk`, JDK 21, build cache on. Configuration cache is rejected by the oss-licenses plugin |

## Plan (batches, in order)

1. **Manga edit panel** (Komikku `ui/manga/EditMangaDialog.kt`): Compose Material 3 sheet replacing the
   XML dialog. Must keep: custom/original title, author, artist, description with hints and
   restore-original, status and series type, local-source language, cover change/paste/reset,
   tag add/remove/reset with custom-tag colors, tracker autofill. Komikku additions to evaluate: tag
   reordering, cover ratio switch, clearer header.
2. **Material 3 polish**: use Compose M3 components for new surfaces and align shapes, spacing, and
   containers with the existing cover-based theme.
3. Library/category features from `features.md` section 1 (nested categories, Smart Categories) - needs a
   DB migration and backup fields; assess against J2K's existing dynamic categories first.
4. Chapter features (colored bookmarks, chapter blacklist, scanlator priority) - DB migration plus backup.
5. Tracker and source-feed features (unified tracker editor, feeds) - assess against what J2K already has.
6. Reader automation (auto scroll / page flip).

Batches 3-6 are exploratory: each gets a gap analysis here before any code, and items that do not fit this
architecture are recorded as `skipped` with the reason.

## Done so far

| Item | Status | Notes |
|------|--------|-------|
| Manga edit panel (Compose M3 sheet) | partial | All previous behaviors kept, restore-original buttons added. Grouped cards, status/type chips, compare-and-apply tracker sync, removed source tags offered back (8SIX). Tags reorder via a tap menu (move earlier/later), not drag. Cover picker in search-page rows per tracker with sort (volume, language, tracker order) and resolution on every cover. Not done: cover ratio switch. Built (dev debug) but not tested on a device. |
| Material 3 polish | partial | Only the Compose pieces used by the edit panel; no app-wide restyle |
| Reader automation (auto-scroll / auto page flip, duration, keep awake) | partial | Not done: refresh-rate handling, webtoon pinch-zoom switch, gap preference. Built (dev debug) but not tested on a device. |
| Webhooks (s18.1) | done | New-chapter events from library updates; generic JSON or Discord embed; bounded queue; URL is a private pref. Built, not tested against a real endpoint. |
| Discord Rich Presence (s18.2) | skipped | Needs Discord account token handling and an RPC client; Komikku says its exact current behavior is unverified |
| Version bump workflow (s22) | done | Script tested locally (patch, rollover, failure); workflow untested on GitHub. Spotless/formatting checks not applicable (kotlinter fails on existing code) |
| Storage overview (s19.1) | partial | Per-source size list + delete in Downloads settings. No per-type categories; merged manga do not exist in J2K. Built, not device-tested (SAF folders unverified). |
| History distinct-manga count (s13.1) | partial | Shown in Recents Updates date headings; History view has no date headings. Continue-reading (library, recents, shortcuts, manga page) already resolves the next chapter from visibility-filtered chapters, so blacklisted and Smart-Merge-hidden chapters are skipped; re-fetch keeps read/bookmark/blacklist state. |
| Historical / removed items (s24, s25) | skipped | Verification-only lists (reverted or unverified fork experiments); nothing to port |
| Release interval prediction (s14.2) | removed (on request) | Per-title median-gap estimate on the manga page and in Upcoming (unit tested). Library update restriction "Not expected to release yet" (opt-in, like Mihon's outside-release-period) skips series still more than a day (or a quarter of their usual gap) before their predicted next chapter; late, irregular or near-daily series are always updated |
| Extension repo management (s12) | done | J2K already had repo enable/disable, metadata, icons, source prefs; added refresh of the extension list after repo changes. Built, not device-tested. |
| Source categories + scoped Global Search (s10.1, s10.2) | done (core) | Manage in Settings > Browse; picker in Global Search menu and Sources list menu. Filter-state isolation (s10.3) done via per-request filter snapshot; no debounce added (J2K search submits on enter). Built, not device-tested. |
| Webtoon disable pinch zoom | partial | Preference + switch; page gap slider in Settings > Reader; scale-type/refresh-rate options not ported |
| Tracker error indicator | partial | In-memory flag in tracker sheet; unified editor not ported |
| Per-manga preferred tracker | done | Overflow menu choice; DB v28, backup 813. Global order is a drag list with on/off switches ("Trackers used"), as are title style, MangaBaka title language and cover language (8SIX) |
| Colored chapter bookmarks | done | DB v22 + backup 801 + picker on chapter long-press and on the reader chapter sheet bookmark button (long-press). Fillermarks: Komikku replaced them with the chapter blacklist + colored bookmarks (features.md 4.2, 25), both present here; this fork never stored Fillermark data, so there is nothing to migrate |
| Auto Reread | done | Setting + prompt/automatic reset when starting a fully read series. Trackers with a rereading status (AniList, MyAnimeList, MangaBaka, Shikimori, Hikka) are set to it with progress 0; finishing the reread completes them again (AniList no longer stays stuck on Rereading) and counts one more reread on AniList and MyAnimeList. Trackers without a rereading status keep their completed entry. No category automation |
| Library bookmark-color filter | done | Search term `bookmark_color:<name>` plus a filter-sheet field; source language search (`lang:`) and grouping (BY_LANGUAGE) already existed |
| Related manga (sequel/prequel) | done | A "Related manga" row above the Suggestions row on the manga page: the sequels, prequels, side stories and spin-offs AniList and MangaBaka list (through the manga's tracks or a title match, both asked at once), each card labelled with how it relates; tapping one searches every source. Cached 3 days like suggestions; can be turned off in Browse settings |
| Nested categories | done | Parent assignment, "Parent › Child" labels, backup/restore, tree (indented) category manager, optional "show subcategory series in parents" (recursive query, counts include descendants). Not done: expand/collapse and bulk actions in the manager |
| Smart categories / update schedules | partial | reading/completed/plan-to-read buckets only; schedule applies to automatic updates only |
| Chapter blacklist | done (core) | DB v23 + backup 802; hide/reveal, reader/recents/next-unread/library counts aware; URL+scanlator identity fallback not needed (hidden by chapter row id) |
| Scanlator priority + Smart Merge | done (core) | DB v24/v25 + backup 811/812, scanlators sheet (drag priority, shown groups, coverage with chapter ranges; Hyoukan-style), on by default, unranked groups ordered by coverage, quick toggle in the Chapters menu, library counts; deep-link resolve to the merged representative not done |
| Backups / migrations review (s15/s16) | done (reviewed) | All new fields (chapter 801/802, manga 811/812, category 803-805, feeds + saved searches via app preferences) round-trip; SyncYomi not present in J2K, Fillermark migration N/A |
| Performance / bug-fix review (s21/s23) | reviewed | No new benchmarks claimed; library reload already supersedes pending loads and new count queries are batched |
| Source feeds | removed (on request) | Preference-backed feeds sheet (latest/popular/saved search, per-feed state and retry, reorder, refresh all). Per-source tabs (All + one per source with feeds) show one source's feeds on their own; refresh and reorder act on the shown tab |
| Unified tracker editor | done | "Edit all trackers" sheet from the manga overflow menu; reuses existing tracker calls, no schema change |
| Upcoming / release calendar (Mihon, Komikku) | removed (on request) | Recents section and full screen: month calendar, week groups (this week / next week / later), per-day headings, expected next chapter number (ReleasePrediction, 60-day horizon). Not tied to library update scheduling. Not device-tested |

## Native-fit review (fork commits)

| Item | Status | Notes |
|------|--------|-------|
| Suggestions network use | done | Presenter, max 3 sequential searches, memory + 3-day disk cache, Browse setting (never / Wi-Fi / always); optional tracker recommendations (MangaBaka similar, ComicK, AniList, MAL, MangaUpdates) |
| Compose sheets vs E2E sheets | done | App pill, rounded themed background, nav bar padding, bar appearance on attach |
| Compose theme | done | 8dp card corners; cover accent passed to manga-page sheets and suggestions row. Typography already matched (both Material 3 defaults) |
| Manga overflow menu | done | Chapters / Tracking submenus |
| Bookmark colors | done | Night-aware color resources, swatch picker; stored values unchanged |
| Settings dialogs | partial | Source category name field + delete confirmation; webhook moved to Library > Global updates. Storage usage stays a checkbox dialog (matches J2K's own cleanup dialogs) |
| Smart categories vs Group by tracking status | skipped | No functional conflict: grouping is a view, smart categories move manga between real categories. Kept both |
| Backup proto numbers 801/811+ | skipped | Changing them would break this fork's existing backups; other forks' numbers were not verified |
| Hidden chapters toggle | done | Persisted preference. Tracker error flag stays in-memory (it describes the last refresh of this session) |
| About version | done | Version + SHA |
| Related manga changelog | done | Contradiction fixed, dead helpers removed; the tracker relation APIs now feed the related manga row |

## Hyoukan features (PineappleTwilight/hyoukan, re-implemented natively)

| Feature | Status | Notes |
|---|---|---|
| Smart scanlator filter / dedup | done | Scanlators sheet: drag priority, shown groups, coverage + chapter ranges; on by default; unranked groups by coverage; split groups keep chapters; quick toggle |
| Find duplicates | done (partial) | Grouped by title, open each copy, migrate; side-by-side open skipped (single-stack Conductor UI) |
| Article-ignoring sort, staggered grid, language badges, subcategories, source categories in global search | already present | |
| Category sort (name, date added, date modified) driving tab order | done | DB v29, backup 806/807 |
| Custom cover crop with nudge/zoom | done | After picking a cover from the gallery, a full-screen 2:3 frame: drag to nudge, pinch to zoom (around the fingers, never leaving an empty edge), Crop or Use as is. Works for the manga page and Edit details. The crop math is unit tested; not device-tested |
| Source badges | done | Opt-in "Source icon" badge (Display › Badges): the extension icon in a small round plate at the cover's top end in grids and the cover's corner in lists, kept apart from the multi-part unread/download badge. One bitmap per source, made once per library load. Not device-tested |
| Sources page with icons (Komikku s10.1) | done | Sources list: every language heading shows its flag; source icons are set on bind from an id→package index (no per-row scan of all extensions, no post), and cleared when a source has none so recycled rows never show another source's icon. Icons and flags were already in library source/language groups |
| Hardened database | done | Daily checked VACUUM INTO snapshots (3), corrupt-file quarantine + auto restore, one-time notice, database export; restore was already batched |
| SQLCipher | skipped | By choice: ~7 MB native code, slower queries, risky one-way migration |
| Updater download progress | done | In-app progress dialog |
| New image decoder (Mihon) | done | `ca.mpreg:imagedecoder:18` with Mihon's page view; JPEG 2000 added; format sniffing in Kotlin. Not device-tested |
| Pages shown while downloading (Mihon) | done | Streaming decode into a preview under the progress ring, pager single pages + webtoon. Not device-tested |
| Page being read downloads first; load ahead only in the chapter being read (Mihon) | done | Native on the queue loader (no chunked parallel loading) |
| Pages never loading after jumping away and back (Mihon) | done | Pager holders restart loading on re-attach; the queue loader never cancelled downloads |
| Color filters on pages only (Mihon) | done | Per-page saveLayer in ReaderPageImageView.drawChild; whole viewer while GPU shaders are on. Not device-tested |
| Auto scroll (Mihon) | done | The fork already had auto scroll / auto flip (Reader automation); added Mihon's stop-on-touch (touch consumed) and stop-on-key |
| Ctrl + mouse wheel zoom (Mihon) | done | A zoom step per wheel notch, pager and webtoon |
| High quality renderer (Mihon) | skipped | By choice: the GPU shader path was optimized instead (one fused AGSL pass per effect combination, compiled once, uniforms updated in place) |
| WebGPU/Vulkan reader | partial | Stage 1 (GPU page shaders, Android 13+): contrast-adaptive sharpening and `.cube` 3D color LUTs as AGSL RuntimeShaders chained with the color filters in one RenderEffect on the viewer layer, so they run on the system renderer (Vulkan where the device uses it; the system handles GPU context loss). LUT parser unit tested; shaders compile on device only, and a failure falls back to the plain color filter. Earlier: HDR gain-map pages on Android 14+, capped decode tiles, cached texture limit, no offscreen layer without filters, color presets/dark pages/contrast. Not done: a native Vulkan renderer, animated page transitions, ArtCNN neural upscaling (needs NDK + model), HDR-preserving shader output (the effect layer is 8-bit) |
| Reader page transition styles, LUT files, dual-page height matching | not done | |

## Manga page batch 2 (Komikku look)

| Feature | Status | Notes |
|---|---|---|
| Floating start/continue reading button | done | Extended FAB on phones, shrinks on scroll, hidden while selecting and when all read; tablets keep the header button |
| Genre chips on one line when collapsed | done | Horizontal scrolling chip row under the collapsed description |
| Tracker details without login | done | Exact-title match on AniList, MangaUpdates, MAL, ComicK, MangaBaka; tracking setting, on by default |
| Density setting | done | Spacious (default) / Comfortable / Compact for chapter, extension, Recents/Upcoming, library and browse rows/grids |
| Tabbed sheets sized to the current tab | done | Animated height change on tab switch |

## Novel support

Plan and decisions: `docs/novel-support-plan.md`. LNReader plugins and Hyoukan's book reader are behavior
references; nothing is copied.

| Phase | Status | Notes |
|-------|--------|-------|
| 0. QuickJS compatibility layer | done | quickjs-kt 1.1.3 replaces the zhanghai quickjs-java; `app.cash.quickjs.QuickJs` shim keeps the extension API. JVM unit tests; Mangago (calls QuickJs directly) reads chapters on device |
| 1. Data model (DB 30, backup) | done | content types on entries and categories, highlights and plugin storage tables; backup fields; migration checked with sqlite3 and on device |
| 2. LNReader runtime | done | quickjs-kt contexts with limits, bytecode cache, pool; esbuild bundle with polyfills and `@libs/*`; OkHttp bridge, persistent storage, timers; 14 runtime tests + 13 real plugins on recorded responses (JVM). Not wired into the app until phase 3 |
| 3. Plugins as sources | done | LNReader repos in Extension stores; plugins in the extension list (install, update, uninstall, details, settings); sources with filters, paged chapter lists, `pluginSettings`, hidden-WebView `fetchViaWebview`; All/Manga/Novels row in Browse and global search. Checked on device with Central Novel (browse, filter, details, 2364 chapters). Context start 66–97 ms cached, 178 ms uncached. Reading needs phase 4 |
| 4. Native text engine (scroll) | done | Jsoup HTML → blocks with char offsets; StaticLayout drawn by custom views, LRU layout cache, background layout; continuous scroll across chapters; offset saved in `last_page_read`, read marking, trackers, history; text in ChapterCache. First frame 13–21 ms after parse on device. One-chapter mode is chosen in the reader menu since phase 5 |
| 5. Paged mode | done | `NovelPaginator` cuts StaticLayout lines into pages (JVM-tested); horizontal RecyclerView + PagerSnapHelper across chapters; edge taps, swipe, volume keys, optional animation; footer with chapter and page; repaging on rotation keeps the exact offset; reading-mode choice in the reader. 10–24 ms per chapter on device |
| 6. Appearance, fonts, settings tabs | done | Settings → Reader Manga/Novel tabs (main tab bar, `TabbedInterface`); themes app/light/sepia/dark/black/custom with WCAG auto text color; system/serif/mono + imported TTF/OTF fonts (`files/fonts`); size, line height, letter/paragraph spacing, indent, justify, hyphenation, margins, volume keys; in-reader text panel; live relayout keeps the offset. Tri-state "follow the book" comes with EPUB (phase 9) |
| 7. Novels tab, categories by type, badges | done | `NovelLibraryController` (LibraryController with `contentType`), Novels tab Automatic/Always/Never, categories by type everywhere they are listed or created, per-type last category and grouping, Recents book badge + Show filter, series page wording and "n% read". Other library display/filter/sort prefs stay shared |
| 8. Novel downloads, EPUB export | done | Common queue and folders; `content.html` + images (folder or CBZ); reader reads downloads offline; remove after read; EPUB 3 export (nav + NCX, cover, metadata) from the series menu. EPUB validated with xmllint only (no epubcheck) |
| 9. Local EPUB as a book | done | `NovelEpub` + `LocalEpubBooks`: sections as chapters (lazy), nav/NCX titles, metadata and declared cover, charsets, percent-encoded names, DRM refused, book/comic detection with a kept manual choice. Book CSS and embedded fonts move to phase 12 with ruby, tables and vertical writing |
| 10. Search, contents, auto scroll, bionic | done | Search ignores case and accents, with snippets and a temporary highlight; contents sheet of chapters; auto scroll (frame-driven in continuous modes, timed turns in paged mode, stops on touch); bionic reading as layout spans. Nested EPUB contents are shown flat |
| 11. Highlights and notes | done | Long-press and drag to select, 4 colors and notes, edit and delete by tap, per-series list in the reader with Markdown export, backup field 902. Not accessible to TalkBack yet |
| 12. Ruby, tables, vertical writing | done | Ruby, table grids, vertical writing in paged mode (horizontal in the scrolling modes), EPUB CSS subset and embedded fonts (IDPF and Adobe obfuscation) |
| 13. Trackers | done | AniList, MAL, Kitsu and MangaUpdates search novel entries for novels; other trackers hidden for novels. Not checked logged in on a device |
| Extensões LNReader 1 — Documento e posição | done | Fonte comum, EPUB preservado, cache validado e recuperação de posição. No telefone: troca de modo, restauração após morte do processo num capítulo lido, pré-carga após capítulo curto e capítulos só com imagem ou sem conteúdo. A comparação visual instrumentada não foi executada. |
| Extensões LNReader A — Catálogo e sessão | partial | Busca a primeira página ausente, reutiliza o navegador interno para login e verificação, e retenta o capítulo. Falta retomar pela página que falhou e validar plugins reais. |
| Extensões LNReader 3 e 6 — CSS e JS dos plugins | partial | Assets declarados no índice, CSS do perfil nativo existente e transformação Cheerio isolada. Faltam o perfil completo de caixas da seção 5 e o editor de código do usuário. |
| Extensões LNReader 4 — Links e recursos | partial | Links, âncoras, notas, capítulos da mesma obra e ilustrações com zoom, salvamento e compartilhamento. Faltam mídia restrita e o novo manifesto offline. |
| Extensões LNReader 5 — Navegação | partial | Modo por obra, marcador, início do capítulo, alinhamento, temas salvos, Nunito, E-Ink e teclas de página. Faltam zonas compartilhadas e barra vertical. |
| Extensões LNReader 7 — Acessibilidade | partial | Nós de texto por passagem e ações de link, seleção, cópia e destaque. Falta testar com TalkBack, teclado e fontes a 200% no aparelho. |
| Performance targets (plan §4) | measured | Plugin context 177 ms cold (target 300 ms); 30k-character chapter HTML to first frame 96–121 ms paged, about 64 ms continuous (target 150 ms); scrolling 0.23% janky frames, p99 7 ms at 60 Hz; layout cache bounded by bytes (8 MB); JS heap 48 MB per context, 4 contexts (configured, heap use not measured) |
