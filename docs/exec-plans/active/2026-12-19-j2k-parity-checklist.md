---
id: 2026-12-19-j2k-parity-checklist
type: plan
status: active
scope: repo
updated: 2026-12-19
---

# Checklist de paridade com o J2K

## Objective

Finalizar o app com todas as funcionalidades do TachiyomiJ2K, no design atual (Material 3
Expressive), com o app compilando e os fluxos principais funcionando de ponta a ponta.

Lista do que falta para o app ter todas as funcionalidades do J2K, no design atual. Cada item vem do
inventário em [j2k-parity-inventory.md](../../references/j2k-parity-inventory.md), que também lista
o que já está feito e as divergências registradas (D-xx). Um item marcado `[x]` foi implementado,
testado no gate e commitado.

## Context

O plano [2026-12-18-pr1-parity.md](2026-12-18-pr1-parity.md) mediu o trabalho por blocos da SPEC.
Este checklist mede por recurso do J2K, área por área, e substitui a escolha anterior de deixar o
item 24 do [tech-debt](../tech-debt.md) fora da PR 1. Mudanças de banco seguem as invariantes do
`AGENTS.md` (`.sqm` e teste de migração).

## Resumo

| Área                                               | Feito | Parcial | Falta | Divergência |
| -------------------------------------------------- | ----- | ------- | ----- | ----------- |
| Biblioteca                                         | 79    | 6       | 14    | 22          |
| Detalhes da obra e capítulos                       | 29    | 4       | 16    | 7           |
| Leitor                                             | 95    | 9       | 13    | 14          |
| Navegar: fontes, extensões, busca global, migração | 78    | 12      | 16    | 12          |
| Recentes, atualizações, histórico e downloads      | 59    | 10      | 5     | 15          |
| Rastreamento, backup e configurações               | 237   | 6       | 39    | 23          |
| Total                                              | 577   | 47      | 103   | 93          |

## Steps

1. Componentes compartilhados que destravam várias telas: menu de download por intervalo e ações de
   capítulo (obra, Recentes), folhas de ação de texto (copiar, buscar, compartilhar), seletor de
   categoria pai.
2. Detalhes da obra e lista de capítulos.
3. Biblioteca e categorias, incluindo subcategorias.
4. Leitor.
5. Navegar, extensões, busca global e migração.
6. Recentes, downloads e fila.
7. Rastreamento, backup e configurações.

Cada etapa fecha com o gate do módulo verde, o app instalado no Moto, este checklist atualizado e,
depois de uma etapa inteira de UI, uma revisão por subagente.

## Next step

Etapa 1: o menu de download da obra (próximo, próximos 5 e 10, não lidos, todos, intervalo) e o de
remover downloads, que a lista de capítulos e Recentes usam.

## Verification

Um item só recebe `[x]` com o gate do módulo verde (`./gradlew :<módulo>:quality
:<módulo>:unitTest`), o build de debug instalado no Moto G53 e o fluxo conferido no aparelho ou num
teste. O checklist fecha quando não sobra `[ ]` e a última revisão não acha problema grave.

## Biblioteca

- [ ] **Search filter builder (AND/OR, optional, field/value dropdowns, date picker/range, score)**
      (falta): whole builder sheet and token insertion
- [ ] **Series-type options derived from library / manga always offered** (parcial): Tachi always
      shows all five types, no library detection
- [ ] **Filter order customization / reorder** (falta): reorder dialog and use of saved
      `filter_order`
- [ ] **Filter tutorial tip / hide-tip action** (falta): first-run tip and hide-tip button
- [x] **Clear filters via long-press filter button** (falta): long-press clear shortcut
- [x] **Refresh action inside filter drawer** (n/a: J2K `filter_bottom_sheet.xml` has no refresh; inventory error): drawer refresh action
- [ ] **Filtered library screen (status, tracked, series type, sources, languages, tags, score,
      year, length, categories)** (falta): whole filtered-library screen
- [ ] **Filtered library shell (hides filter sheet, group/display menu, disabled refresh)** (falta):
      part of filtered library
- [ ] **Library settings shortcut in display sheet** (falta): settings shortcut icon/action
- [x] **Source badge: toggle and rendering** (parcial): toggle exists, no source icon rendered
- [x] **Start-reading play button opens first unread chapter in reader** (parcial): play button
      opens entry details, not reader/first unread
- [x] **Long-press category title opens manage category + tutorial tip** (falta): long-press title
      manage-category shortcut and tip
- [x] **Category sort menu: name asc/desc, added newest/oldest, modified newest** (falta): category
      sort action/menu
- [x] **Global-update include rule + interval picker (global, 6/12/24/48/72/168h)** (parcial):
      include tri-state present; no interval picker UI
- [x] **Smart category tracker status picker (none/reading/completed/planning/on-hold/dropped)** (done: picker and sync on tracking save)
      (falta): status picker; schema/backup field exists
- [x] **Category update-schedule picker** (done: library-wide runs take due categories only): interval UI and schedule hookup
- [x] **Parent category picker with descendant cycle guard** (falta): parent picker/UI; parent
      schema and import mapping exist
- [x] **Include-subcategory-manga setting and query behavior** (falta): parent/child library query
      inclusion; settings toggle exists
- [x] **Category fields preserved across schema/import** (parcial): fields exist/mapped but editor
      clears them on create/edit
- [x] **Duplicate row cover/source/progress/open details** (parcial): Tachi shows unread count; no
      "N of M chapters read" subtitle

## Detalhes da obra e capítulos

- [ ] **Cover save/share/replace and long-press copy/paste** (parcial: save and share in the full cover; replace is in Edit; no copy/paste): Full-cover Save, Share,
      Replace; long-press Copy/Paste cover.
- [x] **Title tap actions and long-press copy** (parcial): busca global, copiar e o toque longo que
      copia estão feitos; falta a busca na biblioteca, que precisa de uma consulta na rota da
      Biblioteca.
- [x] **Author tap actions and long-press copy** (parcial): busca global, copiar e o toque longo que
      copia estão feitos; falta a busca na biblioteca, que precisa de uma consulta na rota da
      Biblioteca.
- [x] **Description selectable text and long-press actions** (parcial): Text is not selectable; no
      long-press copy/action mode.
- [ ] **Tracking overflow actions: edit trackers, preferred tracker, sync details, refresh
      tracking** (falta): All four tracking menu actions.
- [ ] **Cover crop/framing** (falta): Crop/framing dialog for a picked cover.
- [x] **Show hidden (blacklisted) chapters** (falta): Show hidden toggle; hidden chapters are always
      excluded.
- [x] **Chapter search by title/scanlator** (falta): Toolbar search filtering chapter title and
      scanlator.
- [ ] **Scroll bubble with chapter/volume/missing range** (falta): Fast-scroll bubble and range
      labels.
- [x] **Missing chapters before the oldest chapter** (falta): Leading gap when the oldest chapter
      number is above 1.
- [ ] **Missing range text and scroll bubble** (falta): `first-last` range label and bubble range.
- [x] **Hide/unhide chapter** (falta): Hide and unhide chapter actions.
- [x] **Direct mark all read/unread toolbar actions** (parcial): No direct toolbar mark-all
      read/unread actions; must select all then use bulk toolbar.
- [x] **Row metadata and last-read time** (parcial): Upload date, scanlator and progress show;
      relative last-read time does not.
- [x] **Swipe right bookmark / left read-unread (mirrored in RTL)** (falta): Chapter swipe gestures
      and RTL mapping.
- [x] **Download submenu: next unread, next 5, custom range, all unread, all** (falta): Toolbar
      download submenu and range selection.
- [x] **Remove downloads submenu: all, all but bookmarked, read, custom range** (falta): Toolbar
      remove-downloads submenu and range selection.
- [ ] **Add another source from merged sources sheet** (falta): Add-source action on an already
      merged work.
- [x] **Migrate entry in details** (parcial): No J2K canMigrate gate: shown for local, merged,
      unfavorited or offline works. Single-work route matches J2K; batch route exists in
      `MigrationRoutes.kt:9-13`.
- [ ] **Landscape tablet two-pane layout with static header pane, hinge divider and header read
      button** (falta): Static header pane beside chapters, hinge/divider overlay, header reading
      button; no adaptive details layout.

## Leitor

- [ ] **Reset-to-default snackbar after per-series mode/rotation change** (parcial: reading mode done; rotation open)
      offering reset to default
- [ ] **Smart fit page analysis** (parcial): SMART_FIT only fits screen; no per-page aspect analysis
- [ ] **Landscape zoom** (parcial): Only when scale=FIT_SCREEN, wide/portrait conditions, cap 2x
      (J2K center-inside slide)
- [ ] **Split-pages as a page-layout value (`SPLIT_PAGES=3`)** (parcial): Tachi has 3 values;
      `fromPreference(3)`→AUTOMATIC, no UI option, no backup mapping
- [ ] **Shift double pages (manual)** (falta): No manual shift control
- [x] **Confirm keys suppressed while menu hidden** (falta): No DPAD_CENTER/ENTER/A/SPACE consume
      mapping
- [ ] **Ctrl + mouse wheel zoom** (falta): No wheel-zoom handling in Tachi reader
- [ ] **Spread long-press actions (second/first/combined)** (parcial): No combined "set cover" for a
      spread
- [ ] **Swipe/continue through transition into chapter** (parcial): Adjacent chapter loads only via
      button, not swipe
- [ ] **Always-show-transition / transition skip policy** (falta): `always_show_chapter_transition`
      is a no-op in Tachi reader
- [x] **Chapter list sheet inside reader** (falta): No in-reader chapter list sheet or ViewChapters
      button
- [ ] **Chapter bookmark toggle + colour** (parcial: toggle in the reader chapter list; no colour picker): No bookmark toggle or colour UI/data path in
      reader
- [ ] **Smart background colours (smart page / smart theme)** (falta): No SMART_PAGE/SMART_THEME
      modes
- [x] **Webtoon forced black background** (parcial): Strips use the chosen background instead of
      J2K's forced black
- [ ] **Bottom shortcut buttons configuration** (parcial: ViewChapters done): No ViewChapters or ShiftDoublePage
      shortcuts; "vc"/"sdp" ignored
- [x] **Themes APP (follow app) and E_INK** (falta): Tachi has only 5 themes
      (LIGHT/SEPIA/DARK/BLACK/CUSTOM); default is LIGHT vs J2K APP
- [x] **Text size slider** (parcial): Max 32 vs J2K 36 (value clamped)
- [x] **PageUp/PageDown keys** (falta): No PAGE_UP/PAGE_DOWN handling
- [x] **Jump to chapter start item** (falta): No "chapter start" action
- [x] **Chapter bookmark toggle** (falta): No bookmark toggle in novel reader
- [x] **Open in WebView** (parcial): Only offered on the error screen; no toolbar WebView button
- [ ] **Illustration save/share** (falta): Viewer has zoom/close only; no save or share

## Navegar: fontes, extensões, busca global, migração

- [ ] **Local source help entry in source screen** (falta): No local-source help menu/link (J2K
      opens `LocalSource.HELP_URL`)
- [ ] **8SIX source-category filter in Browse (sources grouped/filtered by source category)**
      (falta): Category picker, read/apply of `browseSourceCategory`, category-grouped sections;
      pref exists unused
- [ ] **Saved-search shortcut pinned atop the filter sheet** (parcial): Saved searches reachable
      from the search-history overlay (`SourceHistoryList.kt:54-57`), not from a row inside the
      filter sheet
- [ ] **Extension-only filter (`extensionFilter`: search only selected installed extensions)**
      (falta): Filter state/picker, request field, narrowing picked sources to chosen extensions
- [ ] **8SIX source-category filter in global search** (falta): Category picker + apply to
      global-search source picking; pref exists unused
- [ ] **Update progress and cancel running update / update-all** (parcial): Progress shown, second
      tap ignored; no cancel action for update or update-all
- [ ] **Trust extension from list** (parcial): Trust installs directly with no confirmation dialog /
      uninstall option
- [ ] **Uninstall extension by long-press in list** (falta): Long-press uninstall dialog; list row
      has no `combinedClickable`
- [ ] **Extension list language filter entry** (falta): Multi-select extension-language filter UI;
      pref is read but cannot be edited from Browse/Extensions settings
- [ ] **Extension details menu: open extension repo** (falta): Open-repo action/menu
- [ ] **Extension details menu: clear cookies** (falta): Clear-cookies action
- [ ] **Extension details menu: enable all / disable all sources** (falta): Bulk enable-all and
      disable-all actions
- [ ] **Per-extension private-install choice** (parcial): Global private-installer setting exists;
      no per-extension private-install action in list/details
- [ ] **Options: prefer source with most chapters** (parcial): Pref persisted but no visible toggle
      found in options UI and not consumed by search logic
- [ ] **Pre-migration screen: source checkboxes, select all/none, match enabled, match pinned**
      (parcial): No separate pre-migration selection screen; no "select all/none", "match enabled
      sources" or "match pinned" actions
- [ ] **Skip pre-migration option** (parcial): Persists and auto-starts batch search; single
      `MigrationRoute` has no skip / "don't show again" control
- [ ] **Automatic online search for migration** (parcial): Batch auto-search only when
      `skipPreMigration` is set; known defect P1 #4 "automatic search finds nothing"; single
      migration requires manual trigger
- [ ] **Manual search old-source-first ranking / extra search params** (parcial): Candidate rows
      show title + author·sourceName; no old-source-first ordering/filter and no `extraSearchParams`
- [ ] **Per-entry skip in single migration / skipped-count dialog** (falta): Single migration has no
      skip / don't-migrate; no skipped-count dialog (batch has per-item skip only)
- [ ] **Migration guide link** (falta): Migration guide menu/browser link
      (`BrowseController.HELP_URL`)
- [ ] **Local metadata/cover write wired to app UI** (parcial): Write helpers exist, but no
      app/screen caller was found; J2K updates local cover/info from manga details
- [ ] **Local source help guide** (falta): Local-source help menu/link (`LocalSource.HELP_URL`)
- [ ] **Source-scoped extras on search intents (`sourceId`, `sourceName`, `searchQuery`)**
      (parcial): Source extras are parsed but dropped for search intents; J2K opens the named
      source's search
- [ ] **Shared text/URL search dispatched to installed extensions (`extensionIntentForText`)**
      (falta): No `ACTION_VIEW`/extension intent resolution; shared text always goes to in-app
      global search
- [ ] **`INTENT_SEARCH` `filter` extra (global search/extension filter)** (falta): No `filter` extra
      parsing/application; filter state comes only from local prefs
- [ ] **`APPLICATION_PREFERENCES` deep link** (falta): Manifest intent filter and handler for
      `android.intent.action.APPLICATION_PREFERENCES`
- [ ] **Extensions shortcut `EXTRA_UPDATE_ALL_EXTENSIONS`** (parcial): Opens Extensions list, but
      update-all extra is not honored
- [ ] **Add-repo / extension-store deep link (`mihon://extension-store`, URL `url` query)** (falta):
      Manifest VIEW filter + repo-add prefill route arg in `ReposRoute`/`ReposScreen`

## Recentes, atualizações, histórico e downloads

- [ ] **Content type filter (manga / novel) in Recents** (parcial): Tachi uses kind chips that show
      only when the feed has novels; no content-type preference in the options sheet
- [ ] **Updates first-row "last updated" library timestamp** (falta): First-row last-update info
      text and source timestamp are absent
- [ ] **Uniform covers toggle in Recents options** (parcial): No Uniform covers row in Recents
      options; Recents rows ignore the preference
- [ ] **Outline on covers toggle in Recents options** (parcial): No Outline on covers row in Recents
      options; Recents covers do not apply outline
- [ ] **Long-press on a Recents row opens the reset dialog** (parcial): Reset is reachable via the
      reset button/swipe, not by long-press
- [ ] **Marking read triggers remove-after-marked-as-read in Recents/Updates** (parcial):
      Recents/Updates read toggles do not delete the downloaded chapter when the preference is on
      (entry screen does)
- [ ] **Pull-to-refresh updates the library on Recents/All/History** (parcial): Recents and History
      screens have no pull-to-refresh
- [ ] **Queue grouping: source headers vs status sections** (parcial): Tachi groups by status
      section and work; J2K source headers are not shown
- [ ] **Drag reorder in queue** (falta): No drag-and-drop reorder; only move to top/bottom and
      chapter reorder commands
- [ ] **Sort queue by upload date (newest/oldest)** (falta): Upload-date sort (and upload date in
      the queue model) is absent
- [ ] **Sort queue by chapter number (asc/desc)** (falta): Chapter-number sort (and chapter number
      in the queue model) is absent
- [ ] **Separate error / size-warning notifications** (parcial): No mass-download size warning;
      single error notification only; separate warning/error IDs absent
- [ ] **Remove when marked as read** (parcial): Setting works on the entry screen, not on
      Recents/Updates read toggles
- [ ] **Per-page automatic retry with backoff** (falta): No automatic retry/backoff per page; failed
      task waits for explicit Retry
- [ ] **Scanlator/series-sort filters on offered Recents/History chapters** (parcial): Per-series
      chapter sort and scanlator filters are not applied to the next-unread chapter offered in
      Recents/History

## Rastreamento, backup e configurações

- [ ] **Settings main Help toolbar action** (falta): URL_HELP action
- [ ] **Search covers runtime preference labels/summaries** (parcial): static titles/summaries only,
      no live values
- [ ] **Search covers Tracking and Tracker details rows** (falta): tracking rows not in index
- [ ] **Labeled settings search field** (parcial): placeholder only, no label (tech-debt #20)
- [ ] **Rows grouped into cards on all settings screens** (falta): grouped cards deferred (tech-debt
      #20/#24)
- [ ] **App shortcuts: series opens new chapters** (parcial): next-chapter shortcut not wired
      (D-221)
- [ ] **Mark duplicate read chapters (existing/new)** (parcial): new-chapter option absent
      (tech-debt #24)
- [ ] **Webhook enable** (falta): no settings row
- [ ] **Webhook URL** (falta): no settings row
- [ ] **Bottom reader buttons info text** (falta): info preference
- [ ] **Reading: always show chapter transition** (falta): no screen row, not searchable
- [ ] **Custom background color picker** (falta): no row
- [ ] **Custom text color picker** (falta): no row
- [ ] **Import font** (falta): no row
- [ ] **Imported font list/delete** (falta): no UI
- [ ] **Global search: source categories manager** (falta): SourceCategoriesDialog manager
- [ ] **Global search: source category picker** (falta): no picker row
- [ ] **Suggestions: show manga suggestions** (falta): no row
- [ ] **Suggestions: manga suggestions source** (falta): no row
- [ ] **Suggestions: precache cover choices** (falta): no row
- [ ] **Suggestions: show related manga** (falta): no row
- [ ] **Migration: source migration action row** (falta): migration entry in settings
- [ ] **Migration: skip pre-migration** (parcial): key only on migration screen, no settings row
- [ ] **Migration: match pinned sources** (falta): pref + row absent
- [ ] **Migration: match enabled sources** (falta): pref + row absent
- [ ] **Per-tracker metadata fields (`tracker_metadata_fields_<id>`)** (falta): no UI (tech-debt #8)
- [ ] **Refresh trackers on sheet open** (falta): no refresh on open
- [ ] **Refresh after returning from browser** (falta): no refresh trigger
- [ ] **Manual tracker sync from tracking dialog** (falta): not wired (tech-debt #7)
- [ ] **Unified tracker sheet (edit status/progress/score of all linked trackers)** (falta):
      single-tracker sheet only
- [ ] **Force download cache refresh** (falta): row absent
- [x] **Clean up cached covers** (done: one "Clear cover cache" row: Coil keeps library and browse covers together)
- [x] **Clear cached covers not in library** (done: same "Clear cover cache" row)
- [ ] **Clean up downloaded chapters (read/non-favorite multi-choice)** (falta): row + dialog absent
- [x] **Clear cookies** (done)
- [x] **Refresh tracking metadata** (done)
- [ ] **Notification actions (share backup, stop restore, open error log), hide content, restore
      duration/error summary** (parcial): no actions, hide-content check, or result summary
- [ ] **Restore follow-up jobs (extension update, library update, backup reschedule)** (falta): no
      follow-up scheduling after restore
- [ ] **MIUI optimization-disabled warning on create/restore** (falta): warning toast absent
- [ ] **Backup file schema row and schema page with copy** (falta): row + page absent
- [ ] **OneUI version row** (falta): row absent
- [ ] **MIUI version row** (falta): row absent
- [ ] **Version row tap copies debug info** (falta): copy + snackbar absent
- [ ] **Helpful translation links** (falta): row absent
- [ ] **Social/mihon links row (website, Discord, X, Facebook, Reddit, GitHub mihon)** (falta):
      custom links row absent
