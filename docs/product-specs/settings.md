---
id: settings
type: spec
status: active
scope: feature/settings
updated: 2026-12-22
---

# Configurações e telas de debug/avançado

Cobre o antigo §4.9 (Configurações, `:feature:settings`) e o §4.15 (Telas de debug/avançado). As
chaves e o armazenamento das preferências estão em [preferences.md](preferences.md) (§9.2).

## Behavior

### Configurações (§4.9)

Referência: `master:ui/setting/*` e `feat/novel-support:ui/setting/*` (Reader com abas Mangá/Novel).

As seções são as do owner, agrupadas pelo que o usuário procura junto, e não pela ordem do J2K
(D-270). Nenhuma preferência muda de chave nem de padrão.

- **Shell:** tela principal com as seções em quatro cartões (Aparência, Biblioteca, Leitura; Fontes
  e downloads, Rastreamento; Backup e armazenamento, Segurança; Avançado, Sobre) e ícones opcionais
  (`ui_settings_icons`), busca indexando título, resumo e valor atual de todas as linhas, com as de
  Rastreamento (D-322), indicação de preferência alterada (`*`) e botão de restaurar padrão como no
  J2K. Um resultado da busca abre a seção, a aba ou a parte recolhida que tem a linha, rola até ela
  e a destaca. Preferências são lidas/gravadas via `:core:preferences`, nunca direto no composable.
- **Linhas:** 48 dp com título e 56 dp com resumo de uma linha, como as do J2K; área de toque de
  pelo menos 48 dp.
- **Aparência:** nesta ordem:
  - **Tema do aplicativo:** um carrossel de temas do enum `Themes`, cada cartão metade claro e
    metade escuro. Escolher um tema grava `light_theme` e `dark_theme` juntos e não muda
    `night_mode` (D-271). Automático/Claro/Escuro grava `night_mode` (-1, 1, 2; padrão automático).
    Quem tem temas claro e escuro diferentes vê o cartão "Atual" com os dois até escolher outro.
    AMOLED (`pref_theme_dark_amoled_key`).
  - **Tamanho e movimento:** `ui_app_font`, `ui_display_scale`, `ui_animation_speed`,
    `ui_reduce_motion`.
  - **Navegação:** tela inicial (`starting_tab`: 0 última usada Biblioteca/Recentes, -1 Biblioteca,
    -2 Recentes, -3 Navegar; padrão Biblioteca quando a chave não existe), `back_to_start`, aba
    Novel (`novels_tab` 0/1/2, §2.2), `ui_nav_labels`, `ui_floating_nav_bar`,
    `hide_bottom_nav_on_scroll`, `side_nav_mode`, `side_nav_expanded`,
    `pref_side_nav_icon_alignment`.
  - **Atalhos do app:** `show_series_shortcuts`, `show_sources_shortcuts`, `open_chapter_shortcuts`.
  - **Idioma e data:** `app_language` (Seguir sistema, English, Português (Brasil); locales por app
    com recriação da Activity; valores restaurados fora de en/pt-BR caem em Seguir sistema) e
    `app_date_format`.
  - **Aparência avançada**, recolhida: `ui_color_contrast`, `ui_palette_style`, `ui_color_spec`,
    `ui_corner_style`, `ui_density`, `use_large_toolbar`, `ui_settings_icons` (D-272). O cabeçalho
    leva o `*` quando uma delas foi alterada.
- **Biblioteca:** categorias (`default_category`, `include_subcategory_manga`), organização
  (`remove_articles`, `show_library_search_suggestions`, encontrar duplicatas), capítulos
  (`chapter_name_format`, `auto_reread`, `smart_scanlator_merge`,
  `mark_duplicate_read_chapter_read`), atualizações globais (`pref_library_update_interval_key`,
  restrições Wi-Fi/carregando/bateria, `refresh_covers_too`, webhook), página de detalhes
  (`theme_manga_details`, `render_description_images`, `show_chapter_missing_warnings`) e sugestões
  (`manga_suggestions`, `manga_suggestions_source`, `precache_cover_choices`, `manga_relations`).
  Layout, grade, capas, badges, ordenação e filtros ficam na folha de exibição da própria
  biblioteca.
- **Leitura:** abas **Mangá | Novel** como `SettingsReaderController` do J2K, com todos os grupos e
  chaves `pref_*`/`reader_*` do mangá (modo, orientação, escala/zoom, dupla página/split, cutout,
  brilho/filtro/cor/contraste/LUT/nitidez/HDR, transições/flash, barras/botões, volume,
  auto-scroll/auto-flip/duração, `preload_size`, margens/gap) e todas as chaves `novel_*` da branch
  (modo contínuo/capítulo/paginado com `novel_page_animation` só no paginado,
  `novel_keep_screen_on`, volume, tema/fundo/texto custom e temas salvos, fontes do
  sistema/serifada/monoespaçada/Nunito/importadas com importar e remover,
  tamanho/entrelinha/espaçamento/parágrafo/recuo/margens/alinhamento/hifenização/biônico,
  auto-scroll e demais chaves `novel_*` com defaults do J2K). Escrita vertical segue o
  `writing-mode` do conteúdo, não é preferência.
- **Fontes e downloads:** duas abas, como a página de leitura (D-273).
  - **Fontes:** extensões (`automatic_ext_updates`, `auto_update_extensions`, repositórios,
    `extension_installer`, revogar confiança), `show_nsfw_source`, navegação nas fontes
    (`browse_hide_in_library_items`, `browse_show_duplicate_in_library_items`),
    `only_search_pinned`, histórico de pesquisa (`show_browse_search_history`, limpar) e migração
    (`skip_pre_migration`, usar fontes fixadas/ativadas).
  - **Downloads:** `pref_download_only_over_wifi_key`, `save_chapter_as_cbz`, `split_tall_images`,
    `concurrent_source_downloads`, `concurrent_page_downloads`,
    `pref_remove_after_marked_as_read_key`, `remove_after_read_slots`, `download_new` + categorias,
    `auto_download_while_reading`, `delete_removed_chapters`.
- **Rastreamento:** lista dos nove serviços com login/logout, ícone/status; seção de serviços
  aprimorados (Komga, Kavita, Suwayomi) quando a fonte correspondente está instalada;
  `pref_auto_update_manga_sync_key`, `pref_auto_sync_progress_from_trackers_key`,
  `track_marked_as_read`, `pref_tracking_for_online`; tela de detalhes do tracker e opções de
  metadados conforme `SettingsTrackerDetailsController`/`TrackPreferences` do J2K.
- **Backup e armazenamento:** criar backup (escolher inclusão de categorias, capítulos, histórico,
  tracking, preferências, repositórios, source prefs, itens privados), restaurar (seletor SAF, flags
  de restauração, progresso, relatório de itens ignorados/erros), backup automático (frequência,
  número de slots, pasta SAF), aviso de dados sensíveis, lembrete de cópia externa; usa backend A4.
  O grupo Armazenamento tem a pasta de downloads (`download_directory` via SAF), o uso por fonte, a
  atualização do cache de downloads (`force_download_cache_refresh`, D-323), a limpeza de capítulos
  baixados (`clean_downloaded_chapters`) e a dos caches de capítulos e de capas.
- **Segurança:** `use_biometrics` + `lock_after` (BiometricPrompt com `BIOMETRIC_WEAK` ou
  `DEVICE_CREDENTIAL`), `secure_screen_v2` (`Values.SecureScreenMode`: ALWAYS/INCOGNITO/NEVER) e o
  grupo Notificações: `pref_manage_notifications` (abre as configurações do sistema) e
  `hide_notification_content`. A seção Firebase do J2K não entra (Analytics/Crashlytics excluídos).
- **Avançado:** segundo plano/bateria (`disable_batt_opt`, `pref_dont_kill_my_app`), dados
  (histórico de itens fora da biblioteca `clear_database`, `refresh_lib_covers`, `refresh_lib_meta`,
  `refresh_teacking_meta`, dados do WebView), rede (`clear_cookies`, `doh_provider`,
  `default_user_agent`; sem FlareSolverr), importar banco J2K (`LegacyImportDialog` manual), telas
  de debug (informações, workers, schema de backup) e `dump_crash_logs`.
- **Sobre:** versão/build, verificar atualizações, atualização do app (`should_auto_update`,
  `check_for_nightly`, `check_for_betas`, D-274), links do fork, traduções/ajuda, licenças open
  source, créditos.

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

- `starting_tab` ausente: padrão Biblioteca (Aparência, acima).
- `app_language` restaurado com valor fora de en/pt-BR cai em Seguir sistema (Aparência, acima).
- Estado de navegação salvo com uma seção que não existe mais (Geral, Navegar, Downloads) abre a
  tela principal de Configurações.
- Escrita vertical não é preferência; segue o `writing-mode` do conteúdo (Leitura, acima).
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

- A seção Firebase do J2K não entra (Analytics/Crashlytics excluídos) (Segurança, acima).
- As ações de debug do J2K são adaptadas para Metro, sem service locator em classes de UI (§4.15,
  acima).
- Seções, seletor de tema, aparência avançada e linhas movidas: D-270 a D-274.
- Demais divergências: `docs/references/j2k-divergences.md`.
