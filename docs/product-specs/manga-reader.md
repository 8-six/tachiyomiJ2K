---
id: manga-reader
type: spec
status: active
scope: feature/reader/manga
updated: 2026-12-18
---

# Leitor de mangá

Cobre o antigo §4.5 (Leitores) na parte §4.5.1 (Leitor de mangá, `:feature:reader:manga`). As regras
de sessão de leitura comuns aos dois leitores estão em [reading-session.md](reading-session.md)
(§6.2); o leitor de novel está em [novel-reader.md](novel-reader.md) (§4.5.2).

## Behavior

### Leitor de mangá (§4.5.1)

Referência: `master:ui/reader/*`, `master:ui/reader/loader/*`,
`master:data/preference/PreferencesHelper.kt`.

- Preserva o backend entregue de leitura remota/local/offline, cache por origem, prefetch da página
  seguinte, cancelamento de carga e pré-carregamento do próximo capítulo (D-64, D-65, D-69, D-70).
  Sobre ele implementa a experiência do J2K:
  - **Modos:** paged, webtoon/rolagem vertical e contínuo (`pref_default_reading_mode_key`,
    `reader_navigation_mode_pager`, `reader_navigation_mode_webtoon`, `reader_tapping_inverted*`);
    direção LTR/RTL/vertical; página dupla com split automático e inversão (`page_layout`,
    `automatic_splits_page`, `invert_double_pages` e equivalentes webtoon); margens e cortes
    (`crop_borders*`, `webtoon_side_padding`, `webtoon_page_gap`, `webtoon_*zoom*`), scale type,
    zoom inicial, brilho customizado (`pref_custom_brightness_key`/`custom_brightness_value`),
    filtro de cor/valor/modo (`pref_color_filter_key`, `color_filter_value`, `color_filter_mode`),
    presets/contraste/cinza/inversão (`pref_reader_color_preset`, `pref_reader_contrast`,
    `pref_grayscale`, `pref_inverted_colors`), nitidez GPU (`pref_reader_sharpen`), LUT `.cube`
    (`pref_reader_lut_enabled`/`pref_reader_lut_name`, seletor do sistema valida uma LUT 3D e copia
    o texto para `files/reader_lut.cube`; arquivo inválido mostra `reader_color_lut_invalid` e
    mantém a LUT anterior) e HDR em página Ultra HDR com ganho quando o aparelho suportar Android
    14+ (`reader_hdr`, default `false`). Nitidez/LUT/HDR só ativam com a preferência ligada e
    suporte do aparelho; sem suporte valem os fallbacks do J2K.
  - **Chrome:** barra superior com título/capítulo, botões de capítulo/lista, configurações, salvar
    página, compartilhar, auto-scroll; barra inferior com slider e indicador de página
    (`pref_show_page_number_key`), botões de navegação configuráveis (`reader_bottom_buttons`),
    seekbar vertical (`reader_vertical_seekbar_*`); barras somem por toque/scroll conforme
    `reader_hide_threshold` (`ReaderHideThreshold`); overlay de navegação por toque/volume/teclas;
    `pref_keep_screen_on_key`; `fullscreen`; orientação (`pref_default_orientation_type_key`);
    cutout (`pager_cutout_behavior`, `landscape_cutout_behavior`); `navigate_pan`/`landscape_zoom`.
  - **Capítulos:** transição entre capítulos (`pref_enable_transitions_key`,
    `always_show_chapter_transition`), ações de fim de capítulo (próximo/anterior),
    `skipRead`/`skipFiltered`, marcar lido ao terminar (respeitando regras de sessão e incógnito),
    barra de capítulo existente com `navigationBarsPadding()`; posições preservadas por modo e
    rotação.

As preferências do leitor de mangá em Configurações (aba Mangá) estão em [settings.md](settings.md)
(§4.9).

## Edge cases

### Ações e estados (§4.5.1)

- **Ações e estados:** página carregando/erro rede/fonte/imagem grande/arquivo ausente com mensagens
  do J2K/`ReaderError`; salvar página na galeria; compartilhar página; abrir capítulo por
  intent/deep link. Auto-scroll/auto-flip com `pref_reader_auto_scroll_speed`,
  `pref_reader_auto_flip_interval`, `pref_reader_automation_duration`, botão de iniciar/parar,
  configurações e pausa por toque/tecla; flash de troca (`pref_reader_flash*`);
  `pref_double_tap_anim_speed`, `reader_long_tap`, `reader_volume_keys*`.
- LUT inválida e aparelho sem suporte a nitidez/LUT/HDR: ver Modos acima (mensagem
  `reader_color_lut_invalid`, LUT anterior mantida, fallbacks do J2K).

## Acceptance criteria

### Desempenho (§4.5.1)

- **Desempenho:** pré-carregar páginas conforme `preload_size`, cancelar cargas antigas, limitar
  memória do cache existente; HDR/LUT/nitidez só aplicam quando a preferência e o aparelho permitem.

O critério de saída da Fase C (leitor mangá com todos os modos/ferramentas) está em
[quality-and-closing.md](quality-and-closing.md) (§11).

## Differences from J2K

- Nitidez GPU e LUT `.cube` não existem no J2K (D-234); sem suporte do aparelho a nitidez, LUT ou
  HDR, valem os fallbacks do J2K (Modos, acima).
- Demais divergências: `docs/references/j2k-divergences.md`.
