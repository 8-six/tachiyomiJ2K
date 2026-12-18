---
id: settings
type: spec
status: active
scope: feature/settings
updated: 2026-12-18
---

# Configurações e telas de debug/avançado

Cobre o antigo §4.9 (Configurações, `:feature:settings`) e o §4.15 (Telas de debug/avançado). As
chaves e o armazenamento das preferências estão em [preferences.md](preferences.md) (§9.2).

## Behavior

### Configurações (§4.9)

Referência: `master:ui/setting/*` e `feat/novel-support:ui/setting/*` (Reader com abas Mangá/Novel).

- **Shell:** tela principal com grupos e ícones opcionais (`settingsIcons`), busca de configurações
  indexando título/resumo de todas as telas, navegação para subseções, indicação de preferência
  alterada (`*`/marcador) e botão de restaurar padrão como no J2K. Preferências são lidas/gravadas
  via `:core:preferences`, nunca direto no composable.
- **Geral:** tela inicial (`starting_tab`: 0 última usada Biblioteca/Recentes, -1 Biblioteca, -2
  Recentes, -3 Navegar; padrão Biblioteca quando a chave não existe), voltar ao início
  (`back_to_start`), notificações (`pref_manage_notifications` abre as configurações do sistema),
  formato de data (`app_date_format`), atualização do app (`should_auto_update`,
  `check_for_nightly`/`check_for_betas` do J2K, `INCLUDE_UPDATER`), atalhos
  (`show_series_shortcuts`, `show_sources_shortcuts`, `open_chapter_shortcuts`), idioma do app
  (`app_language`: Seguir sistema, English, Português (Brasil); locales por app com recriação da
  Activity; valores restaurados fora de en/pt-BR caem em Seguir sistema) e as demais chaves de
  General do J2K.
- **Aparência:** temas do enum `Themes`, `night_mode`, AMOLED (`pref_theme_dark_amoled_key`),
  `ui_color_contrast`, `ui_corner_style`, `ui_app_font`, `use_large_toolbar`, `ui_density`,
  `ui_reduce_motion`, `ui_settings_icons`, `ui_nav_labels`; página de detalhes
  (`theme_manga_details`, `render_description_images`, `show_chapter_missing_warnings`); navegação
  (`hide_bottom_nav_on_scroll`, `side_nav_mode`, `pref_side_nav_icon_alignment`,
  `side_nav_expanded`, aba Novel `novels_tab` 0/1/2 conforme §2.2).
- **Biblioteca:** layout/grade/capas/badges (`pref_display_library_layout`, `grid_size_float`,
  `uniform_grid`, `outline_on_covers`, `compact_grid_authors`, `cover_ratio`, `cover_colors`,
  `display_number_of_items`, `display_download_badge`, `display_language_badge`,
  `show_library_search_suggestions`), categorias (`default_category`, `include_subcategory_manga`),
  ordenação/filtros padrão (`filter_*`, `skip_read`, `skip_filtered`, `skip_dupe`,
  `hide_chapter_titles`, `chapters_desc_as_default`, `default_chapter_*`, `smart_scanlator_merge`,
  `auto_reread`), atualização (`pref_library_update_interval_key`, restrições
  Wi-Fi/carregando/bateria, `refresh_covers_too`) e preferências por tipo mangá/novel.
- **Leitor:** abas **Mangá | Novel** como `SettingsReaderController` do J2K, com todos os grupos e
  chaves `pref_*`/`reader_*` do mangá (modo, orientação, escala/zoom, dupla página/split, cutout,
  brilho/filtro/cor/contraste/LUT/nitidez/HDR, transições/flash, barras/botões, volume,
  auto-scroll/auto-flip/duração, `preload_size`, margens/gap) e todas as chaves `novel_*` da branch
  (modo contínuo/capítulo/paginado com `novel_page_animation` só no paginado,
  `novel_keep_screen_on`, volume, tema/fundo/texto custom e temas salvos, fontes do
  sistema/serifada/monoespaçada/Nunito/importadas com importar e remover,
  tamanho/entrelinha/espaçamento/parágrafo/recuo/margens/alinhamento/hifenização/biônico,
  auto-scroll e demais chaves `novel_*` com defaults do J2K). Escrita vertical segue o
  `writing-mode` do conteúdo, não é preferência.
- **Downloads:** armazenamento (`download_directory` via SAF, uso/tamanho, limpar), `download_new` +
  categorias (`download_new_categories`, `download_new_categories_exclude`),
  `pref_download_only_over_wifi_key`, `save_chapter_as_cbz`, `split_tall_images`,
  `auto_download_while_reading`, `remove_after_read_slots`, `delete_removed_chapters`,
  `pref_remove_after_marked_as_read_key`, `concurrent_source_downloads`,
  `concurrent_page_downloads`, notificações de download do J2K.
- **Navegar:** atualização automática de extensões (`automatic_ext_updates`,
  `auto_update_extensions` do J2K), `source_languages`, `show_nsfw_source`, `sources_sort`,
  `pref_display_catalogue_as_list`, `only_search_pinned`, `only_search_with_results`,
  `show_browse_search_history`/`browse_search_history`/`saved_searches`, opções de migração
  (`skip_pre_migration`, `migration_source_order`), repositórios (`extension_repos`,
  `disabled_repos`, `novel_plugin_repos`, `extension_repo_metadata`) e `installed_extensions_order`.
- **Tracking:** lista dos nove serviços com login/logout, ícone/status; seção de serviços
  aprimorados (Komga, Kavita, Suwayomi) quando a fonte correspondente está instalada;
  `pref_auto_update_manga_sync_key`, `pref_auto_sync_progress_from_trackers_key`,
  `track_marked_as_read`, `pref_tracking_for_online`; tela de detalhes do tracker e opções de
  metadados conforme `SettingsTrackerDetailsController`/`TrackPreferences` do J2K.
- **Backup e restauração:** criar backup (escolher inclusão de categorias, capítulos, histórico,
  tracking, preferências, repositórios, source prefs, itens privados), restaurar (seletor SAF, flags
  de restauração, progresso, relatório de itens ignorados/erros), backup automático (frequência,
  número de slots, pasta SAF), aviso de dados sensíveis, lembrete de cópia externa; usa backend A4.
- **Segurança e privacidade:** `use_biometrics` + `lock_after` (BiometricPrompt com `BIOMETRIC_WEAK`
  ou `DEVICE_CREDENTIAL`), `secure_screen_v2` (`Values.SecureScreenMode`: ALWAYS/INCOGNITO/NEVER),
  `hide_notification_content`, incógnito (`incognito_mode`, `incognito_extensions`) e limpeza de
  dados do WebView/cookies; a seção Firebase do J2K não entra (Analytics/Crashlytics excluídos).
- **Avançado:** segundo plano/bateria (`disable_batt_opt`, `pref_dont_kill_my_app`), dados (limpar
  cache de capítulos/capas/notificações/downloads, `clean_downloaded_chapters`, histórico de itens
  fora da biblioteca `clear_database`), rede (`clear_cookies`, `doh_provider`, `default_user_agent`;
  sem FlareSolverr), atualização de metadados da biblioteca/tracking (`refresh_lib_meta`,
  `refresh_teacking_meta` do J2K), importar banco J2K (`LegacyImportDialog` manual), telas de debug
  (informações, workers, schema de backup) e `dump_crash_logs`.
- **Sobre:** versão/build, verificar atualizações, links do fork, traduções/ajuda, licenças open
  source, créditos; na fase F.

### Telas de debug/avançado (§4.15)

- **Debug info:** versão, ABI, banco, contagens, fonte atual, últimos logs/arquivos; ações de debug
  do J2K adaptadas para Metro (sem service locator em classes de UI; ViewModel expõe comandos).
- **Worker info:** lista de workers agendados (extensões, biblioteca, backup, updater, downloads),
  estado/próxima execução e ação de executar/cancelar com confirmação.
- **Backup schema:** visualização/validação do schema e relatório de importação/exportação.
- **Limpar banco (`ClearDatabase`):** limpa somente histórico/progresso de obras fora da biblioteca;
  lista fontes com contagem de entradas não-biblioteca (`clear_database_source_item_count`), seleção
  múltipla (`select_all`/`select_inverse`), ordenação alfabética/maior contagem, seleção de fontes
  desinstaladas, confirmação `clear_database_confirmation` com checkbox `clear_db_exclude_read`
  (manter entradas com capítulos lidos), remove histórico órfão (`deleteHistoryNoLastRead`), estado
  vazio `database_clean` e `clear_database_completed`. Nunca apaga obras/capítulos da biblioteca,
  downloads, backup ou `tachiyomi.db`; executa em transação.

## Edge cases

- `starting_tab` ausente: padrão Biblioteca (Geral, acima).
- `app_language` restaurado com valor fora de en/pt-BR cai em Seguir sistema (Geral, acima).
- Escrita vertical não é preferência; segue o `writing-mode` do conteúdo (Leitor, acima).
- `ClearDatabase` nunca apaga obras/capítulos da biblioteca, downloads, backup ou `tachiyomi.db`, e
  executa em transação (§4.15, acima).

## Acceptance criteria

O critério de saída da Fase E (todas as telas de Configurações com busca/reset,
backup/restauração/automático, bloqueio/incógnito; aparelho cobre settings, backup real, lock) está
em [quality-and-closing.md](quality-and-closing.md) (§11).

## Differences from J2K

### FlareSolverr removido (§4.15)

- FlareSolverr foi retirado a pedido do owner (interceptor, ajustes e chaves `flaresolverr_*`); não
  volta (D-238).

O mesmo vale para a rede em [network.md](network.md). Decisão registrada em
`docs/adr/0002-remove-flaresolverr.md`.

### Outras diferenças

- A seção Firebase do J2K não entra (Analytics/Crashlytics excluídos) (Segurança e privacidade,
  acima).
- As ações de debug do J2K são adaptadas para Metro, sem service locator em classes de UI (§4.15,
  acima).
- Demais divergências: `docs/references/j2k-divergences.md`.
