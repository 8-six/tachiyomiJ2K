---
id: design-system
type: spec
status: active
scope: core/designsystem
updated: 2026-12-18
---

# Design system, convenções de tela, acessibilidade e textos

Cobre o antigo §3 (Design system: §3.1 a §3.5), o parágrafo introdutório do §4 (Telas) e o §10.2
(Acessibilidade e conteúdo).

## Behavior

### Tema e cor (§3.1)

- `TachiTheme` continua em `:core:designsystem`. Porta o enum `Themes` do J2K (`MONET`, `DEFAULT`,
  `SPRING_AND_DUSK`, `STRAWBERRIES`, `TEAL_AND_SAPPHIRE`, `LAVENDER`, `TOKYO_NIGHT`, `TAKO`,
  `YIN_AND_YANG`, `LIME`, `YOTSUBA`) como esquemas M3 completos de claro/escuro com contraste AA,
  persistidos em `light_theme`/`dark_theme` (nome do enum, como no J2K) e `night_mode` (seguir
  sistema/claro/escuro). `pref_theme_dark_amoled_key` usa preto puro no escuro; dynamic color
  (`MONET`) é o padrão onde o aparelho suporta, como no J2K sem preset salvo. Extras de Aparência do
  J2K: `ui_color_contrast`, `ui_corner_style`, `ui_app_font`, `use_large_toolbar`, `ui_density`,
  `ui_reduce_motion`, `ui_settings_icons`, `ui_nav_labels`. Extras próprios, pedidos pelo dono:
  `ui_animation_speed` (50 a 200%, só o movimento dos componentes), `ui_display_scale` (80 a 120% da
  densidade do sistema, só neste app), `ui_floating_nav_bar` (barra inferior em pílula),
  `ui_palette_style` e `ui_color_spec` (paleta gerada a partir da cor do tema, ADR 0014).
- Cores derivadas da capa (`CoverPalette` em `:core:ui`) usam AndroidX Palette e geram
  `ColorScheme`/scrim do cabeçalho de detalhes e do leitor de mangá quando `theme_manga_details`
  estiver ativo. Cores de capa são apenas tokens calculados no tema; composables não têm literais de
  cor.
- Temas do leitor novel (claro, sépia, escuro, preto, customizado e temas salvos) são tokens de
  leitura separados, persistidos nas preferências `novel_theme`, `novel_custom_background`,
  `novel_custom_text`, `novel_saved_themes`.

### Tipografia, forma e espaçamento (§3.2)

- Tipografia base M3 de `:core:designsystem/theme/Type.kt`; títulos de tela usam `LargeTopAppBar`
  quando o J2K usa barra grande. Leitores novel usam a tipografia de leitura própria (fonte,
  tamanho, entrelinha, espaçamento e margens das preferências `novel_*`).
- Formas M3 do tema existente; cartões de obra, capas, sheets e diálogos usam `Medium`/`Large`.
- Espaçamento em grade de 4 dp; alvos de toque de 48 dp no mínimo; margens de lista seguem o J2K (16
  dp laterais, 8 dp entre itens de grade quando o layout permitir).

### Ícones e imagens (§3.4)

- Ícones são vetores Material Symbols/Material Icons; ícones específicos do J2K são copiados como
  vetores para o módulo dono ou `:core:designsystem` (`ic_novels_filled_24dp`,
  `ic_novels_outline_24dp`, `ic_novels_selector_24dp`, `ic_auto_scroll_24dp`,
  `ic_format_size_24dp`). Todo botão de ícone tem `contentDescription` ou `null` se decorativo.
- Capas e imagens usam Coil 3 (`coil-compose`, `coil-network-okhttp`) com placeholders de tema,
  recorte e crossfade curto quando o J2K usa. Imagens de capítulos baixados usam o
  `OfflineChapterReader` existente, sem rede.
- Selos de obra (não lido, download, idioma, novel) são `LibraryBadge` em `:core:ui` e seguem
  `LibraryBadges` do domínio.

### Movimento e háptica (§3.5)

| Id                 | Gatilho                   | Especificação                                                                               | Fallback de redução de movimento |
| ------------------ | ------------------------- | ------------------------------------------------------------------------------------------- | -------------------------------- |
| `M-THEME`          | Troca de tema             | `animateColorAsState` 200 ms                                                                | troca imediata                   |
| `M-NAV`            | Troca de aba/rota         | J2K: shared axis X 30 dp (abrir/voltar), fade through (abas), predictive back com escala    | corte seco                       |
| `M-SHEET`          | Abrir/fechar sheet        | padrão M3 `ModalBottomSheet`                                                                | corte seco                       |
| `M-READER-PAGE`    | Página manga paged        | transição do J2K (`pref_enable_transitions_key`, `pager_cutout_behavior`) adaptada ao pager | corte seco                       |
| `M-READER-CHAPTER` | Fim/início de capítulo    | transição de capítulo do J2K (`always_show_chapter_transition`)                             | corte seco                       |
| `M-FLASH`          | Troca de página com flash | flash configurável de `flash_*`                                                             | desligado                        |

- Háptica padrão do Android; sem vibração adicional fora do feedback do sistema. A regra de redução
  de animação está em Edge cases.

### Convenções de tela (§4)

Cada tela tem `XScreen` (stateful, coleta ViewModel) e `XContent` (stateless, com `@Preview`),
estado imutável `@Immutable`, eventos selados e reducer puro, como manda `AGENTS.md`. Todas as telas
têm estados de carregamento, vazio, erro e offline quando aplicável. Textos existentes são os do J2K
nas chaves copiadas; textos novos estão explicitados ou têm chave criada em inglês + pt-BR.

## Edge cases

### Redução de movimento (§3.5)

- Se `Settings.Global.ANIMATOR_DURATION_SCALE` for 0, nenhuma animação decorativa roda. Cada
  movimento da tabela acima usa a coluna "Fallback de redução de movimento".

### Textos e erros (§10.2)

- Textos: copiar strings do J2K para `values/strings.xml` e `values-pt-rBR/strings.xml`; novas
  strings seguem o tom direto do J2K, sem "Something went wrong". Tabela de erros principais:

| Condição                      | Chave/texto J2K (EN/PT-BR)                              | Ação                              |
| ----------------------------- | ------------------------------------------------------- | --------------------------------- |
| Biblioteca vazia              | `library_is_empty_add_from_browse` / equivalente pt-BR  | Abrir Navegar                     |
| Sem extensões/fontes          | strings de extensões/repositórios do J2K                | Abrir Navegar/Repos               |
| Download falhou               | `download_error`/`could_not_download_unexpected_error`  | Tentar novamente/remover          |
| Capítulo novel vazio/inválido | `novel_chapter_empty`, `novel_chapter_invalid`          | Recarregar/trocar fonte           |
| Login/Cloudflare novel        | `novel_chapter_login_required`, `novel_chapter_blocked` | Abrir WebView/verificar           |
| Backup falhou                 | `backup_failed`/`backup_restore_invalid_uri`            | Escolher outro arquivo            |
| Importação legada falhou      | texto novo §4.1                                         | Ver motivo/continuar sem importar |
| Tracker falhou                | mensagens de erro do serviço J2K                        | Tentar novamente/logout           |

- Diagramas/estados de UI usam textos concretos, sem exclamação, emoji ou filler.

## Acceptance criteria

### Acessibilidade (§10.2)

- Todo controle interativo tem papel semântico (`Role.Button`, `selectable`, `toggleable`), rótulo e
  estado; imagens decorativas têm `contentDescription = null`; ícones de ação sempre descritos;
  listas usam headings/agrupamentos para TalkBack; foco é restaurado após diálogos/sheets; contraste
  segue M3 e não é reduzido.
- Alvos de toque ≥48 dp; textos suportam font scale 1,3 e 2,0 sem corte/sobreposição em retrato,
  paisagem e tablet; leitores têm controles acessíveis por TalkBack (incluindo seleção/destaques
  novel usando o modelo nativo acessível da branch).

Os testes de acessibilidade (TalkBack, font scale, temas, rotação) estão em
[quality-and-closing.md](quality-and-closing.md) (§10.3).

## Differences from J2K

### Componentes e mapeamento J2K → M3 (§3.3)

| J2K (XML/View)                                      | Componente do `next`                                                                                                                                     |
| --------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `CoordinatorLayout` + `Toolbar`/`CollapsingToolbar` | `Scaffold` + `LargeTopAppBar`/`TopAppBar`                                                                                                                |
| `BottomNavigationView` / `NavigationView`           | `NavigationBar`, `NavigationRail`, `ModalNavigationDrawer`                                                                                               |
| `RecyclerView` grid/lista                           | `LazyVerticalGrid` / `LazyColumn` com `key` estável                                                                                                      |
| `FlexibleAdapter` + headers                         | itens selados (`LibraryRow`, `SectionHeader`) na lista                                                                                                   |
| `BottomSheetDialog` / `MaterialMenuSheet`           | `ModalBottomSheet`                                                                                                                                       |
| `AlertDialog`/`DialogFragment`                      | `AlertDialog` / `BasicAlertDialog` M3                                                                                                                    |
| `PreferenceScreen` XML                              | composables `PreferenceRow`, `PreferenceCategory`, `PreferenceSwitch`, `PreferenceChoice`, `PreferenceSlider`, `PreferenceAction` em `:feature:settings` |
| `TabLayout`                                         | `PrimaryTabRow`/`SecondaryTabRow`                                                                                                                        |
| `ChipGroup`                                         | `FilterChip`/`InputChip`/`SegmentedButton`                                                                                                               |
| `PullRefresh`                                       | `PullToRefreshBox`                                                                                                                                       |
| `SwipeRefreshLayout`/swipe ações                    | `SwipeToDismissBox` / gesto customizado com confirmação                                                                                                  |
| `RecyclerView` de páginas do leitor                 | pager Compose ou `AndroidView` para o visualizador/zoom custom                                                                                           |

- Demais divergências: `docs/references/j2k-divergences.md`.
