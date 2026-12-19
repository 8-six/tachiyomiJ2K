---
id: preferences
type: spec
status: active
scope: core/preferences
updated: 2026-12-18
---

# Preferências

Cobre o antigo §9.2 (Preferências) e o primeiro item do §6.5 (Preferências e backup), sobre
`:core:preferences`. O restante do §6.5 (backup) está em [backup-restore.md](backup-restore.md). A
tela de Configurações está em [settings.md](settings.md) (§4.9).

## Behavior

### Preferências tipadas (§6.5)

- `:core:preferences` expõe preferências tipadas (`Boolean/Int/Long/Float/String/StringSet`) com
  leitura síncrona, escrita atômica via `SharedPreferences`/equivalente e `Flow` de mudanças;
  chaves/defaults copiados de `PreferenceKeys.kt`/`PreferencesHelper.kt` (master + novel-support),
  incluindo chaves privadas `__PRIVATE_` e chaves de fonte/plugin
  `sourcePreferences(preferenceKey())`.

### Preferências (§9.2)

- `:core:preferences` usa as chaves exatas de `PreferenceKeys.kt`/`PreferencesHelper.kt` (master +
  novel-support) e `SharedPreferences` do pacote do app
  (`PreferenceManager.getDefaultSharedPreferences`) + arquivos de fonte
  `getSharedPreferences(preferenceKey(), MODE_PRIVATE)` (plugins LNReader usam o próprio
  storage/`pluginSettings`). Prefs enum guardam o nome do enum como String (como
  `PreferenceStore.getEnum` do J2K); preferências privadas usam o prefixo `__PRIVATE_` e ficam fora
  do backup salvo o flag privado. Idioma do app usa a chave `app_language` (não `language`).
- Chaves do J2K de novel (`novels_tab`, `recents_content_type`, `novel_plugin_repos`,
  `novel_reading_mode`, `novel_reading_mode_<seriesKey>`, `novel_alignment`, `novel_font`,
  `novel_text_size_sp`, `novel_line_height_tenths`, `novel_letter_spacing`,
  `novel_paragraph_spacing_tenths`, `novel_paragraph_indent_tenths`, `novel_margin_horizontal`,
  `novel_margin_vertical`, `novel_justify`, `novel_hyphenation`, `novel_theme`,
  `novel_custom_background`, `novel_custom_text`, `novel_saved_themes`, `novel_volume_keys`,
  `novel_volume_keys_inverted`, `novel_keep_screen_on`, `novel_page_animation`,
  `novel_bionic_reading`, `novel_auto_scroll_speed`, etc.) e as demais chaves da branch são copiadas
  integralmente; defaults são os do J2K. Escrita vertical não tem preferência. Fontes importadas
  ficam em `files/fonts` e não entram no backup; a preferência `novel_font` é restaurada e uma fonte
  ausente cai no fallback padrão.
- Chaves de aparência (`light_theme`, `dark_theme`, `night_mode`, `pref_theme_dark_amoled_key`,
  `ui_*`, `use_large_toolbar`), leitura mangá (`pref_*`/`reader_*` de `PreferenceKeys`),
  biblioteca/navegação, rede (`doh_provider`, `default_user_agent`) e privadas usam os
  nomes/defaults do J2K; as listas completas são os arquivos de referência. A lista de idiomas em
  Geral usa o widget transitório `language` (`isPersistent = false`); o valor persistido é
  `app_language`, lido por `PreferencesHelper.appLanguage()`.

## Edge cases

- `novel_font` restaurada apontando para uma fonte importada ausente cai no fallback padrão, porque
  as fontes em `files/fonts` não entram no backup (acima).
- Preferências privadas (`__PRIVATE_`) só entram no backup com o flag privado (acima).

## Acceptance criteria

- As chaves e os defaults são idênticos aos do J2K (princípio 4 de §1.2, em
  [overview.md](overview.md)); o critério de saída da Fase A (preferências J2K completas) está em
  [quality-and-closing.md](quality-and-closing.md) (§11).

## Differences from J2K

- A chave `language` do J2K é só o widget transitório da lista de idiomas; o valor persistido é
  `app_language` (acima).
- Demais divergências: `docs/references/j2k-divergences.md`.
