# Especificação: migração completa da UI e dos recursos do TachiyomiJ2K para o Tachi

## 0. Cabeçalho

- **Status:** em execução. A Fase A foi publicada em `next`; o andamento e a ordem das fases estão
  em `TODO.md` (fonte de verdade do progresso).
- **Data:** 2026-12-16.
- **Owner:** dono do repositório `8-six/tachiyomiJ2K` (branch `next`, projeto Tachi).
- **Como usar:** este arquivo é prescritivo. Um implementador sem acesso à conversa constrói cada
  tarefa a partir deste texto, de `AGENTS.md`, de `TODO.md` e do código de referência do J2K.
  Atualize a especificação no mesmo commit que mudar um comportamento, um nome ou um critério de
  aceite. Registre decisões e medições no journal local
  `.agents/docs/journals/2026-12-16__ui-migration-spec.md` ou em um journal novo da mesma pasta
  (pasta privada, não versionada; veja §0.1).
- **Histórico concluído:** as specs, changelogs e divergências do backend 00–07 e o TODO antigo
  ficam nos artefatos locais não versionados em `.agents/docs/done/SPEC_DONE.md` e
  `.agents/docs/done/TODO_DONE.md`; se não existirem no clone, use o histórico do Git, este SPEC e
  `TODO.md`.
- **Divergências canônicas:** `docs/j2k-divergences.md`. A numeração continua a partir do maior
  `D-xx` existente; não reutilize IDs. Trabalhos em paralelo reservam faixas distintas e reconciliam
  os IDs no merge.
- **Fontes J2K de referência:** remoto `https://github.com/8-six/tachiyomiJ2K` (`git clone
  https://github.com/8-six/tachiyomiJ2K.git`; o Tachi vive no branch `next`).
  - `master` em `0378bb1e7` (2026-12-13): app J2K estável
    (https://github.com/8-six/tachiyomiJ2K/tree/master).
  - `feat/novel-support` em `b4069e6d2` (2026-12-14): 25 commits com novel, plugins LNReader, leitor
    de texto e extras (https://github.com/8-six/tachiyomiJ2K/tree/feat/novel-support).
  - `feat/reader-foundation` em `ca4febbae`: ancestral de `next`; o backend já cobre 43 commits
    dessa branch, sem código pendente.
  - Use somente leitura na referência (`git show <branch>:<path>`, clone separado ou worktree
    `--detach`). Não altere nem faça checkout no worktree de referência durante o trabalho do
    `next`.
  - Onde `master` e `feat/novel-support` divergem em comportamento de novel, `feat/novel-support`
    vence. Fora de novel, `master` é a referência.

## 0.1 Contexto para um agente novo em outra máquina

Esta seção permite retomar a migração sem o histórico de conversa do ambiente original.

- **Repositório e branch:** clone `https://github.com/8-six/tachiyomiJ2K.git` (HTTPS; use SSH se
  configurado) e trabalhe no branch `next`. O Tachi e o J2K de referência estão no mesmo remoto:
  `next` contém o projeto novo; `master` e `feat/novel-support` são a referência somente leitura
  (URLs e commits em §0). O `TODO.md` é a fonte de verdade do estado; não presuma que o `next`
  público já contenha as fatias ainda em andamento listadas nele.
- **Documentos e regras:** leia, nesta ordem, `AGENTS.md` (regras obrigatórias de arquitetura,
  estilo, subagents, commits, verificação e limites), este `SPEC.md`, `TODO.md`,
  `docs/continuation.md` (estado das frentes interrompidas e retomada), `docs/j2k-divergences.md` e
  as skills relevantes em `.agents/skills/`. `CHANGELOG.md` guarda o histórico curto de mudanças. A
  pasta `.agents/docs/` (journals, `done/` e notas privadas) é local, ignorada pelo Git e nunca deve
  ser commitada; no clone público ela pode não existir.
- **Ambiente de build:** JDK 21 (`JAVA_HOME`), Android SDK com compileSdk/targetSdk 37 e minSdk 29
  (`ANDROID_HOME` ou `local.properties` local, nunca commitado), Gradle wrapper do repositório e
  `GRADLE_USER_HOME`. Não use KSP/kapt, não inclua Firebase, não altere `RELEASES_ENABLED`, não
  porte Conductor/XML de layout/Injekt/Storio/RxJava e não use contas ou tokens reais. Todo segredo
  (keystore, propriedades de assinatura, tokens) fica fora do repositório.
- **Fluxo de trabalho:**
  1. Escolha uma tarefa de `TODO.md` respeitando `Needs`, status e prioridade por fase; crie um
     worktree/branch a partir de `origin/next` (`git worktree add ../tachi-next-<tarefa> -b
     <tipo>/<nome-curto> origin/next`). Um escritor por worktree; worktrees de outros agentes não
     são tocados.
  2. Leia as skills aplicáveis e implemente a fatia com testes direcionados. Para mudanças de
     código, um revisor de contexto limpo deve aprovar antes do commit; o orquestrador registra
     decisões, riscos e medições em `TODO.md`, `CHANGELOG.md`, `docs/j2k-divergences.md` e no
     journal local, se existir.
  3. Commits usam Conventional Commits (assunto imperativo, minúsculo, ≤72 caracteres, sem corpo),
     identidade `Mauricio Braz <165234226+8-six@users.noreply.github.com>`, sem `Co-authored-by`.
     Nunca commite `.agents/docs/`, `local.properties` ou segredos. Só faça push em `next` com o
     gate verde e autorização explícita do owner registrada em `TODO.md`/journal.
  4. Atualize `TODO.md` (status permitidos: `pendente`, `em execução`, `bloqueado`, `verificado`),
     `CHANGELOG.md` curto e `docs/j2k-divergences.md` (novo `D-xx`) na mesma entrega. Em paralelo,
     reserve faixas de IDs de divergência distintas e reconcilie-as no merge.
- **Comandos de verificação (raiz do repositório):**
  - Formatação e gate completo: `./gradlew ktlintFormat` e `./gradlew ktlintFormat quality unitTest`
    (use `--max-workers=3`; reduza se faltar memória).
  - Estabilidade Compose (comando separado, com relatórios habilitados): `./gradlew
    checkComposeStability -Ptachi.composeReports=true`.
  - APK debug: `./gradlew :app:assembleDebug`.
  - Testes/qualidade direcionados: `./gradlew :<módulo>:quality :<módulo>:unitTest`.
  - Baselines Roborazzi (quando houver mudança visual): `./gradlew :<módulo>:recordRoborazziDebug
    -Proborazzi.test.verify=false -Proborazzi.test.record=true` e depois rode `unitTest` com
    `roborazzi.test.verify=true`.
  - Markdown/config: `dprint check` (ou `dprint fmt`) e `./gradlew ktlintFormat`; hooks opcionais:
    `prek run --all-files`.
  - Validação em aparelho (tarefas de UI): siga o roteiro do `TODO.md`/journal no dispositivo
    designado; nunca use dados de conta real.
- **Estado nesta atualização (2026-12-16):** Fase A publicada em `next` (`d0e861f2c`); `next`
  recebeu a integração das fatias aprovadas B1/B2a (Biblioteca: domínio, estado e ViewModel) e
  C6a/C6b (motor/worker/notificações de Downloads), além da publicação de `SPEC.md`/`TODO.md` na
  raiz (`07fa143fa`). Os subagents de B2b (UI da Biblioteca), B4 (Recentes/Histórico/Atualizações) e
  C1 (`:core:novel`) foram interrompidos a pedido do owner em 2026-12-16; nenhum está ativo e as
  alterações não commitadas ficaram apenas nos worktrees locais da máquina original. Consulte
  `docs/continuation.md` para o estado exato, lacunas e próximos passos, e `TODO.md` para o estado
  atual e a próxima tarefa. O marco de cada fase só é publicado quando todas as tarefas com `Needs`
  e o `Done when` do marco estiverem verdes.

## 1. Produto

### 1.1 Usuário e objetivo

- **Usuário:** quem já usa o TachiyomiJ2K/Tachi para ler mangá e novel de extensões Tachiyomi,
  plugins LNReader, arquivos locais e capítulos baixados, em telefone ou tablet Android.
- **Objetivo:** entregar a paridade funcional completa com `master` mais o código já implementado em
  `feat/novel-support`, mantendo a identidade, a arquitetura e o toolchain do branch `next`. A UI
  reproduz as ideias, os fluxos e a organização do J2K com componentes Material 3 e Compose; o
  backend existente é reaproveitado e estendido onde necessário.
- **Escopo entregue ao final:** Biblioteca, Recentes/Atualizações/Histórico, Detalhes, leitores de
  mangá e novel, Navegar (fontes, busca global, extensões, plugins, pastas locais via SAF,
  repositórios), Downloads e exportação EPUB, Migração completa e merge de fontes, Configurações,
  backup/restauração total, nove trackers, segurança/bloqueio, WebView, Estatísticas, Mais/Sobre,
  widgets, atalhos, updater in-app e telas de debug/avançado.

### 1.2 Princípios testáveis

1. **Paridade de comportamento:** toda tela e todo fluxo listado em §4, §5, §6 e §7 existe, usa os
   textos migrados do J2K e cumpre o critério de aceite da fase. Diferenças de UI claras do J2K são
   corrigidas e registradas em `docs/j2k-divergences.md`.
2. **Arquitetura única do `next`:** código novo usa Compose, Material 3, Navigation 3, Metro,
   SQLDelight, coroutines e Flux/StateFlow. Não entra código novo com XML de layout, Conductor,
   Injekt, Storio ou RxJava. Views customizadas existem apenas atrás de `AndroidView`/Canvas em
   componentes Kotlin próprios quando a fidelidade ou o desempenho exigirem (§3.3).
3. **Dados preservados:** importar backup ou banco legado não altera nem apaga o arquivo de origem;
   a escrita no banco novo roda em transação; entradas inválidas geram relatório de itens ignorados,
   nunca falha silenciosa.
4. **Compatibilidade de chaves e backup:** as chaves de preferência e os números de campo protobuf
   do J2K são preservados. Um backup exportado pelo app novo restaura no app novo e no J2K; um
   backup do J2K restaura no app novo com relatório.
5. **Sem telemetria Firebase:** Analytics e Crashlytics ficam fora do app. Logs locais e telas de
   debug continuam.
6. **Validação em aparelho:** toda tarefa que altera UI ou comportamento de leitor é validada no
   Moto G53 antes do commit, com evidência no journal; nenhum teste usa conta, token ou dado real de
   usuário.

### 1.3 Ambiente suportado

- O mesmo do `AGENTS.md`: minSdk 29, compileSdk 37, targetSdk 37, Kotlin 2.5, JDK 21, Compose/M3,
  Navigation 3, Metro, SQLDelight. Builds: debug `eu.kanade.tachiyomi.debug`, nightly
  `eu.kanade.tachiyomi.nightly`, release `eu.kanade.tachiyomi`; assinatura e updater seguem o
  repositório do fork (§5.5). O nome visível continua **Tachi**.
- Idiomas: inglês em `values/strings.xml` e português do Brasil em `values-pt-rBR/strings.xml`. Os
  outros 73 locales do J2K não entram nesta migração. Strings existentes do J2K são copiadas com o
  texto original; strings novas entram em inglês e pt-BR.
- Formatos: telefone retrato/paisagem, tablet com trilho lateral, font scale 1,3 e 2,0, tema claro,
  escuro e AMOLED, barra de navegação do sistema. Leitores respeitam rotação e redução de animação
  do sistema.

### 1.4 Não-objetivos

- Firebase Analytics e Crashlytics (excluídos por decisão do owner).
- Fases futuras ainda não implementadas de `feat/novel-support:docs/novel-extensions-plan.md`
  (perfil CSS avançado de plugins, editor de CSS/JS/regras do usuário, recursos offline futuros e
  acessibilidade planejada) — ver §12.
- Traduções para os 73 locales além de inglês e pt-BR.
- Habilitar releases (`RELEASES_ENABLED`) ou publicar artefatos; o fluxo de CI e assinatura
  existente não muda.
- Portar mecanismos internos do J2K substituídos pelo `next`: Conductor, XML de layout, Storio,
  Injekt, RxJava, UniFile.

## 2. Estrutura e navegação

### 2.1 Destinos

O `MainActivity` hospeda um `NavDisplay` com a `backStack` principal. A tela inicial é escolhida
pela preferência `starting_tab` (padrão Biblioteca) e não existe mais `StartRoute`/`StartScreen`.
Rotas prescritas:

| Rota Navigation 3                                                               | Tela / parâmetros                          | Construída na fase     |
| ------------------------------------------------------------------------------- | ------------------------------------------ | ---------------------- |
| `LibraryRoute(kind = MediaKind.MANGA)` / `LibraryRoute(kind = MediaKind.NOVEL)` | Biblioteca por tipo                        | B                      |
| `RecentsRoute(mode = GroupedAll)`                                               | Recentes agrupados/sem agrupar             | B                      |
| `HistoryRoute`                                                                  | Histórico                                  | B                      |
| `UpdatesRoute`                                                                  | Atualizações                               | B                      |
| `EntryRoute(sourceId, path)`                                                    | Detalhes da obra                           | C (existente ampliado) |
| `MangaReaderRoute(sourceId, path, chapterPath)`                                 | Leitor mangá                               | C (existente ampliado) |
| `NovelReaderRoute(sourceId, path, chapterPath)`                                 | Leitor novel                               | C (existente ampliado) |
| `DownloadsRoute`                                                                | Fila/gerenciamento de downloads            | C                      |
| `BrowseRoute`                                                                   | Lista de fontes/extensões/plugins e locais | D                      |
| `SourceRoute(sourceId)`                                                         | Navegar numa fonte                         | D                      |
| `GlobalSearchRoute(query?)`                                                     | Busca global                               | D                      |
| `LocalFoldersRoute`                                                             | Pastas locais via SAF                      | D                      |
| `ExtensionsRoute`                                                               | Extensões e plugins instalados             | D                      |
| `ExtensionDetailsRoute(packageName)`                                            | Detalhes/atualização/remoção/confiança     | D                      |
| `ReposRoute(kind = ReposKind.EXTENSION)`                                        | Repositórios de extensão/plugin            | D                      |
| `MigrationRoute(sourceId, path)`                                                | Migração por obra (existente ampliada)     | D                      |
| `BatchMigrationRoute(workKeys?)`                                                | Migração em lote/pré-migração              | D                      |
| `MergeSearchRoute(sourceId, path)`                                              | Buscar obra para merge                     | D                      |
| `SettingsRoute(section = SettingsSection.Main)`                                 | Configurações e subseções                  | E                      |
| `TrackerLoginRoute(syncId, authUrl?)`                                           | Login OAuth/WebView de tracker             | E                      |
| `MoreRoute`                                                                     | Mais                                       | F                      |
| `AboutRoute`                                                                    | Sobre/atualizações                         | F                      |
| `StatsRoute` / `StatsDetailsRoute(workId?)`                                     | Estatísticas                               | F                      |
| `WebViewRoute(url, originSourceId?, pluginId?, flow)`                           | Login/Cloudflare/WebView manual            | D (existente ampliado) |

### 2.2 Shell principal

- **Telefone retrato:** `Scaffold` com barra superior específica da tela, `NavigationBar` inferior
  com Biblioteca, Novel (condicional), Recentes e Navegar; a barra inferior some ao rolar para baixo
  quando `hide_bottom_nav_on_scroll` estiver ligada e volta ao rolar para cima.
- **Tablet/paisagem e telas largas:** `NavigationRail`/trilho expansível no lado esquerdo, com os
  mesmos destinos e itens extras Recentes (Agrupado, Todos, Histórico, Atualizações), Navegar e
  Configurações. O modo e o alinhamento seguem `side_nav_mode` e `pref_side_nav_icon_alignment` do
  J2K.
- **Aba Novel:** `novels_tab` usa os valores do J2K (`PreferenceValues.NOVELS_TAB_*`): 0 =
  automático, 1 = sempre, 2 = nunca. No automático aparece quando existe obra favorita com `kind =
  NOVEL` ou plugin LNReader instalado (checagem `MainActivity.hasNovels()` do J2K); nunca no
  valor 2. Se a aba sumir e a tela atual for a raiz de Novel, volta para Biblioteca. A regra fica em
  `MainViewModel`.
- **Ação Voltar:** na raiz de uma aba, volta à aba definida por `starting_tab` (`0` = última usada
  Biblioteca/Recentes, `-1` = Biblioteca, `-2` = Recentes, `-3` = Navegar) quando `back_to_start`
  está ligada; na raiz inicial, sai do app. Em instalação nova sem a chave, o padrão é Biblioteca.
  Back do sistema fecha sheets/diálogos/teclado antes da navegação.
- **Barra de busca:** ícone de busca abre/busca na tela quando ela implementa busca (Biblioteca,
  Navegar, Configurações, Extensões); o estado expandido/recolhido segue o comportamento do
  `MainActivity` do J2K.
- **Primeira abertura:** se `tachi.db` não possui favoritos e existe `tachiyomi.db` legado, mostra
  `LegacyImportDialog` (§4.1). O diálogo não bloqueia o uso depois de "Agora não"; o mesmo comando
  aparece em Configurações → Avançado → Importar do TachiyomiJ2K.

### 2.3 Módulos e direção de dependência

Módulos existentes permanecem. Módulos novos só são criados com código, seguindo `AGENTS.md`.

| Módulo novo           | Conteúdo                                                                                                           | Depende de                                                                                         |
| --------------------- | ------------------------------------------------------------------------------------------------------------------ | -------------------------------------------------------------------------------------------------- |
| `:core:preferences`   | Preferências tipadas, chaves J2K, preferências por fonte/plugin, backup de preferências                            | Android/SharedPreferences; não depende de `:core:common`                                           |
| `:core:ui`            | Componentes Compose compartilhados, capa/Coil, paleta de capa, estados vazios/erro/carregando, sheets, busca, tabs | `:core:designsystem`, `:core:domain`                                                               |
| `:core:novel`         | Documento de capítulo novel, parser, EPUB/local, busca textual, destaque/notas, exportação EPUB, estilos/fontes    | `:core:domain`, `:core:download`                                                                   |
| `:core:track`         | Clientes e OAuth dos nove trackers, sincronização, metadados, recomendações                                        | `:core:domain`, `:core:network`, `:core:preferences`                                               |
| `:feature:recents`    | Recentes, Histórico e Atualizações                                                                                 | `:core:preferences`, `:core:ui`, `:core:data`                                                      |
| `:feature:browse`     | Navegar, fonte, busca global, pastas locais                                                                        | `:core:ui`, `:core:extension`, `:core:domain`, `:source-api`, `:source-local`                      |
| `:feature:extensions` | Extensões, plugins LNReader, repositórios, instalação/remoção                                                      | `:core:ui`, `:core:extension`, `:core:preferences`                                                 |
| `:feature:downloads`  | Fila e ações de download                                                                                           | `:core:ui`, `:core:download`, `:core:data`                                                         |
| `:feature:tracking`   | Login de tracker, sheets e tela de tracking                                                                        | `:core:ui`, `:core:track`, `:core:preferences`, `:feature:webview`                                 |
| `:feature:settings`   | Configurações e subseções                                                                                          | `:core:ui`, `:core:preferences`, `:core:backup`, `:core:novel`, `:core:track`, `:feature:tracking` |
| `:feature:more`       | Mais, Sobre, Estatísticas                                                                                          | `:core:ui`, `:core:data`, `:updater`                                                               |
| `:updater`            | Verificação e instalação de atualização do app                                                                     | `:core:network`, `:core:preferences`                                                               |

- `:feature:*` só depende de outra `:feature:*` para UI compartilhada: `:feature:manga` e
  `:feature:settings` dependem de `:feature:tracking`, que depende de `:feature:webview`; `:app`
  compõe rotas e bindings.
- Módulo novo só entra em `settings.gradle.kts` quando tem código; remova o `.gitkeep` e atualize a
  tabela de `AGENTS.md` no mesmo commit.
- `:app` contém `AppGraph`, `MainActivity`, `MainViewModel`, widgets Glance, deep links, receptor de
  instalação/atualização e bindings de todas as features.
- Widgets Glance ficam em `app/src/main/kotlin/eu/kanade/tachiyomi/appwidget/`; não criam módulo
  próprio.
- O layout de pastas por feature segue `screens/`, `components/`, `overlays/`, `state/` do
  `AGENTS.md`.

## 3. Design system

### 3.1 Tema e cor

- `TachiTheme` continua em `:core:designsystem`. Porta o enum `Themes` do J2K (`MONET`, `DEFAULT`,
  `SPRING_AND_DUSK`, `STRAWBERRIES`, `TEAL_AND_SAPPHIRE`, `LAVENDER`, `TOKYO_NIGHT`, `TAKO`,
  `YIN_AND_YANG`, `LIME`, `YOTSUBA`) como esquemas M3 completos de claro/escuro com contraste AA,
  persistidos em `light_theme`/`dark_theme` (nome do enum, como no J2K) e `night_mode` (seguir
  sistema/claro/escuro). `pref_theme_dark_amoled_key` usa preto puro no escuro; dynamic color
  (`MONET`) é o padrão onde o aparelho suporta, como no J2K sem preset salvo. Extras de Aparência do
  J2K: `ui_color_contrast`, `ui_corner_style`, `ui_app_font`, `use_large_toolbar`, `ui_density`,
  `ui_reduce_motion`, `ui_settings_icons`, `ui_nav_labels`.
- Cores derivadas da capa (`CoverPalette` em `:core:ui`) usam AndroidX Palette e geram
  `ColorScheme`/scrim do cabeçalho de detalhes e do leitor de mangá quando `theme_manga_details`
  estiver ativo. Cores de capa são apenas tokens calculados no tema; composables não têm literais de
  cor.
- Temas do leitor novel (claro, sépia, escuro, preto, customizado e temas salvos) são tokens de
  leitura separados, persistidos nas preferências `novel_theme`, `novel_custom_background`,
  `novel_custom_text`, `novel_saved_themes`.

### 3.2 Tipografia, forma e espaçamento

- Tipografia base M3 de `:core:designsystem/theme/Type.kt`; títulos de tela usam `LargeTopAppBar`
  quando o J2K usa barra grande. Leitores novel usam a tipografia de leitura própria (fonte,
  tamanho, entrelinha, espaçamento e margens das preferências `novel_*`).
- Formas M3 do tema existente; cartões de obra, capas, sheets e diálogos usam `Medium`/`Large`.
- Espaçamento em grade de 4 dp; alvos de toque de 48 dp no mínimo; margens de lista seguem o J2K (16
  dp laterais, 8 dp entre itens de grade quando o layout permitir).

### 3.3 Componentes e mapeamento J2K → M3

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

### 3.4 Ícones e imagens

- Ícones são vetores Material Symbols/Material Icons; ícones específicos do J2K são copiados como
  vetores para o módulo dono ou `:core:designsystem` (`ic_novels_filled_24dp`,
  `ic_novels_outline_24dp`, `ic_novels_selector_24dp`, `ic_auto_scroll_24dp`,
  `ic_format_size_24dp`). Todo botão de ícone tem `contentDescription` ou `null` se decorativo.
- Capas e imagens usam Coil 3 (`coil-compose`, `coil-network-okhttp`) com placeholders de tema,
  recorte e crossfade curto quando o J2K usa. Imagens de capítulos baixados usam o
  `OfflineChapterReader` existente, sem rede.
- Selos de obra (não lido, download, idioma, novel) são `LibraryBadge` em `:core:ui` e seguem
  `LibraryBadges` do domínio.

### 3.5 Movimento e háptica

| Id                 | Gatilho                   | Especificação                                                                               | Fallback de redução de movimento |
| ------------------ | ------------------------- | ------------------------------------------------------------------------------------------- | -------------------------------- |
| `M-THEME`          | Troca de tema             | `animateColorAsState` 200 ms                                                                | troca imediata                   |
| `M-NAV`            | Troca de aba/rota         | fade do `NavDisplay` M3 200 ms                                                              | corte seco                       |
| `M-SHEET`          | Abrir/fechar sheet        | padrão M3 `ModalBottomSheet`                                                                | corte seco                       |
| `M-READER-PAGE`    | Página manga paged        | transição do J2K (`pref_enable_transitions_key`, `pager_cutout_behavior`) adaptada ao pager | corte seco                       |
| `M-READER-CHAPTER` | Fim/início de capítulo    | transição de capítulo do J2K (`always_show_chapter_transition`)                             | corte seco                       |
| `M-FLASH`          | Troca de página com flash | flash configurável de `flash_*`                                                             | desligado                        |

- Se `Settings.Global.ANIMATOR_DURATION_SCALE` for 0, nenhuma animação decorativa roda. Háptica
  padrão do Android; sem vibração adicional fora do feedback do sistema.

## 4. Telas

Cada tela tem `XScreen` (stateful, coleta ViewModel) e `XContent` (stateless, com `@Preview`),
estado imutável `@Immutable`, eventos selados e reducer puro, como manda `AGENTS.md`. Todas as telas
têm estados de carregamento, vazio, erro e offline quando aplicável. Textos existentes são os do J2K
nas chaves copiadas; textos novos estão explicitados ou têm chave criada em inglês + pt-BR.

### 4.1 Shell e importação legada

- **MainScreen:** mostra o destino de `starting_tab`; aplica tema, fonte e orientação; observa
  `novels_tab`; barra inferior/trilho; snackbar de erros globais; `LockGate` de segurança quando
  `use_biometrics`/`lock_after` exigirem.
- **LegacyImportDialog:** estados `Checking`, `Available(counts)`, `Importing(progress)`,
  `Done(report)`, `Failed(message)` e `Dismissed`. Textos novos obrigatórios:
  - EN: título `Import TachiyomiJ2K library?`; corpo `Found %1$d entries and %2$d categories in
    tachiyomi.db. The old database stays untouched.`; ações `Import`, `Not now`; progresso
    `Importing library…`; sucesso `Imported %1$d entries, %2$d chapters and %3$d ignored items.`;
    falha `Import failed: %1$s`.
  - pt-BR: `Importar biblioteca do TachiyomiJ2K?`; `Encontramos %1$d obras e %2$d categorias em
    tachiyomi.db. O banco antigo não será alterado.`; `Importar`, `Agora não`; `Importando
    biblioteca…`; `Importadas %1$d obras, %2$d capítulos e %3$d itens ignorados.`; `Falha ao
    importar: %1$s`.
  - "Agora não" fecha e não volta a perguntar na mesma instalação; a ação manual continua em
    Configurações → Avançado.
- **Erro de banco:** se `tachiyomi.db` estiver bloqueado, corrompido ou com versão >30, o diálogo
  mostra o motivo e mantém a biblioteca nova; o arquivo legado não é alterado.

### 4.2 Biblioteca (`:feature:library`)

Referência: `master:ui/library/*` e `feat/novel-support:ui/library/*`.

- **Conteúdo:** seções de categoria do tipo selecionado (`kind = MANGA` ou `NOVEL`), percorridas
  pelo hopper do J2K (categoria anterior, lista de categorias, próxima categoria) e com o nome da
  seção visível como subtítulo da busca flutuante, com categoria Padrão, categoria selecionada
  persistida (`last_used_category`/`novel_last_used_category`) e ordem da categoria no topo
  (`last_used_category_at_top`). Dentro de cada categoria, obras em lista, grade ou grade escalonada
  conforme `pref_display_library_layout` do tipo; tamanho de grade (`grid_size_float`), grade
  uniforme (`uniform_grid`), contorno de capa (`outline_on_covers`), autor compacto
  (`compact_grid_authors`), razão/cor da capa (`cover_ratio`, `cover_colors`), itens não lidos,
  selos e número de itens da categoria (`display_number_of_items`) seguem as preferências do J2K.
- **Cabeçalhos e gestos:** categorias recolhíveis/expansíveis; arrastar para reordenar obras dentro
  da categoria quando a ordenação é manual; arrastar categorias no seletor/gerenciador;
  pull-to-refresh atualiza a biblioteca; toque abre `EntryRoute`; toque longo inicia seleção em
  massa.
- **Busca e filtros:** barra de busca com histórico/sugestões (`show_library_search_suggestions`) e
  sintaxe de busca do J2K; filtros `downloaded`, `unread`, `completed`, `tracked`, `manga_type`,
  gênero/tag, fonte e idioma quando suportados; `show_empty_categories_filtering` controla
  categorias vazias; filtros e ordenação são por tipo (manga/novel) como no J2K.
- **Ordenação:** drag-and-drop, título, última leitura, data de adição, não lidos, total de
  capítulos, último capítulo, autor, artista, fonte e ordem de leitura; sentidos
  ascendente/descendente; ordenação própria por categoria (`manga_sort`).
- **Categorias dinâmicas:** os critérios são os de `LibraryGroup` do J2K (`BY_DEFAULT`/categorias,
  `BY_TAG`, `BY_SOURCE`, `BY_STATUS`, `BY_TRACK_STATUS`, `BY_AUTHOR`, `BY_LANGUAGE`, `UNGROUPED`) e
  as flags de agrupamento de categoria do J2K; mangá e novel são abas separadas e não há agrupamento
  por tipo. O cálculo vem do domínio (`LibraryGrouper`/`LibraryFiltering`), não da UI. A categoria
  dinâmica não é editável como lista manual e mostra o critério no cabeçalho/seletor.
- **Seleção em massa:** selecionar tudo/intervalo, adicionar/remover categorias, marcar lido/não
  lido, baixar/remover download, migrar (quando há obra não local), favoritar/remover com snackbar e
  desfazer; remover obra apaga capítulos e downloads conforme o J2K, com possibilidade de desfazer
  enquanto o snackbar está visível.
- **Gerenciar categorias:** criar, renomear, reordenar, definir pai/subcategoria, excluir (obras
  mantidas na biblioteca ou conforme confirmação do J2K), categoria padrão, flags de atualização e
  filtros; edição de obra (título, autor, artista, descrição, status, gêneros, capa customizada até
  4 MiB) nos diálogos do J2K.
- **Estados:** carregando/importando; vazio com CTA para Navegar (`Your library is empty…`/`Sua
  biblioteca está vazia…`); erro de consulta; nenhum resultado de busca; modo incógnito não altera a
  biblioteca.
- **Novel:** textos e ações adaptados para livro (`Ler`, capítulos, `% lido`, sem termos de página);
  badge Novel nas telas mistas; `NovelLibrary` usa as mesmas categorias com `kind = NOVEL`.
- **Acessibilidade:** cada obra é item focável com descrição `título, autor, não lidos`; selos têm
  descrição; seleção anuncia estado; grade respeita fonte 2,0 sem cortar título/valor.

### 4.3 Recentes, Histórico e Atualizações (`:feature:recents`)

Referência: `feat/novel-support:ui/recents/*`, `master:ui/manga/chapter/*`,
`master:data/library/LibraryUpdateJob.kt`.

- **Recentes agrupados:** seções por período/data com obras recentes; filtros de opções do J2K
  (`show_dls_in_recents`, `show_rem_history_in_recents`, `show_read_in_all_recents`,
  `show_title_first_in_recents`, `show_updated_time`) e chip de tipo Todos/Mangá/Novel quando há
  novel (preferência `recents_content_type`). Toque abre detalhes; toque em capítulo recente abre
  leitor; swipe remove do histórico quando aplicável.
- **Recentes sem agrupar:** lista plana na ordem de leitura/recente; mesmo chip de tipo e opções.
- **Histórico:** lista cronológica de capítulos lidos, com agrupamento por data, filtro de tipo e
  swipe para remover; estado vazio; toque reabre o capítulo.
- **Atualizações:** agrupadas por data de atualização, mostrando capítulos novos por obra e
  contagem; botão/atalho para atualizar biblioteca; estado "sem atualizações"; toque abre
  detalhes/capítulo novo. O worker de atualização grava os dados usados por esta tela e dispara
  notificação opcional (§6.1).
- **Atualização em segundo plano:** configuração de intervalo e restrições na fase E; a tela
  funciona mesmo sem atualização automática habilitada.

### 4.4 Detalhes da obra (`:feature:manga`)

Referência: `feat/novel-support:ui/manga/*` (inclui `MangaDetailsController`, `EditMangaDialog`,
`CoverCropDialog`, `SuggestionsController`, `chapter/*`).

- **Cabeçalho:** capa, título, autor/artista, fonte, estado, gêneros, descrição renderizada (HTML
  com links e imagens se `render_description_images`), cor de tema derivada da capa; botões/ações de
  continuar leitura, favoritar/remover, baixar, migrar, tracking (quando fase E estiver pronta),
  compartilhar, abrir no navegador, editar, capa inteira.
- **Capítulos:** lista virtualizada com filtros e ordenação do J2K (lido/não lido, baixado/não
  baixado, favorito, scanlator, ordem por número/fonte/data, ascendente/descendente, modo
  lista/compacto, ocultar títulos, marcar como lido ao abrir, etc.); agrupamento/ocultação de
  duplicatas por scanlator com `smart_scanlator_merge`; seletor de scanlators e prioridade de
  scanlators; ações de capítulo: abrir, marcar lido/não lido, favoritar com cor,
  baixar/cancelar/remover download, compartilhar, abrir no navegador; seleção em massa de capítulos.
- **Ações locais/novel:** para EPUB local, opção `Ler como livro`/`Ler como quadrinho`
  (`action_read_as`) gravando `content_type_locked`; para novel com capítulos baixados, opção
  `Exportar como EPUB` (`action_export_epub`); para obra baixada, indicadores de capítulos
  disponíveis offline.
- **Sugestões:** linha de obras relacionadas/recomendadas como J2K (`SuggestionsController`), com
  carregamento assíncrono e estado vazio.
- **Merge:** seção/ações de fontes mescladas quando existirem (`Merged sources`, adicionar/remover
  fonte, prioridade, detalhes, updates, unmerge) ligadas na fase D.
- **Estados:** carregando, obra não encontrada, erro de fonte com retry, offline com conteúdo
  baixado, lista de capítulos vazia. Capítulo inválido/ausente mostra erro do leitor existente.

### 4.5 Leitores

#### 4.5.1 Leitor de mangá (`:feature:reader:manga`)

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
  - **Ações e estados:** página carregando/erro rede/fonte/imagem grande/arquivo ausente com
    mensagens do J2K/`ReaderError`; salvar página na galeria; compartilhar página; abrir capítulo
    por intent/deep link. Auto-scroll/auto-flip com `pref_reader_auto_scroll_speed`,
    `pref_reader_auto_flip_interval`, `pref_reader_automation_duration`, botão de iniciar/parar,
    configurações e pausa por toque/tecla; flash de troca (`pref_reader_flash*`);
    `pref_double_tap_anim_speed`, `reader_long_tap`, `reader_volume_keys*`.
  - **Desempenho:** pré-carregar páginas conforme `preload_size`, cancelar cargas antigas, limitar
    memória do cache existente; HDR/LUT/nitidez só aplicam quando a preferência e o aparelho
    permitem.

#### 4.5.2 Leitor de novel (`:feature:reader:novel`)

Referência: `feat/novel-support:ui/reader/novel/*` e `feat/novel-support:novel/*`.

- **Modos:** `NovelReaderViewModel` define 0 contínuo, 1 um capítulo por vez e 2 paginado
  (`MODE_DEFAULT = -1` usa o padrão `novel_reading_mode`; override por série em
  `novel_reading_mode_<seriesKey>`). Contínuo concatena capítulos e carrega próximo/anterior com
  descarte de capítulos distantes; o capítulo único mantém só o capítulo atual; paginado mede o
  layout e distribui páginas horizontais com `NovelPaginator` sem quebrar linha, com imagem grande
  em página própria (`novel_page_animation` só se aplica/exibe nesse modo).
- **Renderização nativa:** documento normalizado em blocos (`NovelChapterDocument`: cabeçalho,
  parágrafo, imagem, regra, citação, tabela, nota), itálico/negrito/sublinhado/tachado/sub/sup,
  alinhamento, recuo, capitular, ruby, escrita vertical quando o conteúdo declara `writing-mode:
  vertical-rl` (vertical-lr cai no fallback horizontal), tabelas como grade, fontes embutidas do
  EPUB (ttf/otf) e fontes importadas em `files/fonts`. Layout pré-calculado em background com cache
  LRU limitado por memória (commit da branch); desenhar/paginar pode usar view/Canvas híbrida via
  `AndroidView`, conforme §1.2.
- **Aparência:** temas de `NovelReaderTheme` (claro/sépia/escuro/preto/customizado), cor de
  fundo/texto customizada e temas salvos (`novel_saved_themes`), tamanho, entrelinha, espaçamento
  entre letras/parágrafos, recuo, margens laterais/vertical, alinhamento/justificar, hifenização,
  fonte do sistema/serifada/monoespaçada/Nunito/importadas (`novel_font`, importar e remover em
  `files/fonts`); configurações aplicadas na hora ao capítulo aberto.
- **Ferramentas:** busca no capítulo (`NovelTextSearch`: caixa/acento insensível, próximo/anterior,
  contagem, destaque temporário), sumário/conteúdo do EPUB/capítulos, posição com `NovelProgress`
  (offset de caractere em `last_page_read` e percentual derivado de `pages_left`, 1–100), slider
  arrastável, auto-scroll com velocidade, leitura biônica, seleção de texto com destaque/nota em
  quatro cores (`NovelHighlightColors`: amarelo/verde/azul/rosa), lista de destaques/notas por obra,
  exportar Markdown, abrir ilustração com zoom e exportar, recarregar capítulo com retry, links
  internos/externos com confirmação e estado vazio/capítulo sem conteúdo.
- **Sessão/plugin:** pedidos de login/verificação Cloudflare do plugin abrem `WebViewRoute` e, ao
  voltar, repetem a operação uma vez; erro tipado de plugin/limite/timeout/vazio tem mensagens do
  J2K; script de leitor de plugin é executado com fallback para o HTML original; storage do plugin
  usa a tabela `novel_plugin_storage` e nunca inclui sessão no backup.
- **Barra/chrome:** barra de capítulo compartilhada, próximo/anterior, transição entre capítulos,
  botão de início do capítulo, volume keys, manter tela ligada, orientação, fullscreen, botões de
  barra inferior configuráveis, barras ocultas; `ReaderChapterBar` existente recebe
  `navigationBarsPadding()`.
- **Download/offline:** capítulo baixado lê `content.html`/imagens locais antes da rede (fallback
  online se faltar imagem); EPUB local (`LocalEpubBooks`) lê o spine sob demanda; PDF não faz parte
  do escopo; capítulos baixados exportam em EPUB 3 com `nav.xhtml`, `toc.ncx`, metadados, capa e
  imagens (§6.3).

### 4.6 Navegar, fontes, busca global e pastas locais (`:feature:browse`)

Referência: `feat/novel-support:ui/source/*`, `master:ui/source/*`,
`feat/novel-support:source/LocalSource.kt`,
`feat/novel-support:ui/setting/SettingsSourcesController.kt`.

- **Navegar (lista):** fontes instaladas + Local + plugins LNReader agrupados por
  idioma/repositório, ordenação e filtro de idioma (`source_languages`, `sources_sort`), busca de
  fonte, chips de tipo Mangá/Novel/Todos (`source_content_type`), seção de
  extensões/plugins/repositórios, fixar/desafixar fontes, ocultar NSFW conforme `show_nsfw_source`;
  toque abre `SourceRoute`; long press/overflow para fixar, configurar fonte, abrir
  repositório/repositórios.
- **Navegar na fonte:** abas Popular/Últimos/Busca (ou equivalentes do `CatalogueSource`/plugin),
  filtros da fonte (`FilterList`/dinâmicos de plugin com `getFilterSuggestions` quando existir),
  paginação infinita, estado inicial/vazio/erro com retry, favoritar obra direto nos resultados,
  abrir detalhes; campos de plugin `pluginSettings` abrem tela de preferências da fonte; busca vazia
  com filtros usa o comportamento do J2K; histórico de buscas e buscas salvas quando habilitado
  (`show_browse_search_history`, `browse_search_history`, `saved_searches`).
- **Busca global:** seleciona fontes fixadas/habilitadas/todas conforme preferências, busca em
  paralelo por fonte com cancelamento e resultado parcial, filtra por tipo Mangá/Novel/Todos, agrupa
  resultados por fonte, estado vazio/erro por fonte com retry, favoritar e abrir detalhes; fonte sem
  resultado é omitida conforme `onlySearchWithResults`.
- **Pastas locais:** tela `LocalFoldersRoute` abre `ACTION_OPEN_DOCUMENT_TREE` via SAF, persiste
  permissão de leitura/escrita, lista pastas adicionadas com tamanho/caminho e permite remover; o
  LocalSource lê `files/local` interno como fallback e as árvores SAF persistidas como raízes
  locais, detectando diretórios de mangá/EPUB/CBZ/ZIP/RAR, capas, metadados e EPUB como
  livro/quadrinho (§6.1). Não pede `MANAGE_EXTERNAL_STORAGE`; guia de ajuda do J2K é adaptado para
  orientar pastas locais.
- **Configuração de fonte:** tela Compose gerada a partir de
  `ConfigurableSource.getSourcePreferences()`/preferências XML expostas pela ABI da extensão, com
  suporte a tipos do J2K (`Text`, `Switch`, `Select`, lista, checkbox, etc.) via ponte
  Android/Compose, e para `pluginSettings` de plugins LNReader (Text/Switch/Select/CheckboxGroup)
  persistidos.

### 4.7 Extensões, plugins e repositórios (`:feature:extensions`)

Referência: `feat/novel-support:ui/extension/*`, `feat/novel-support:ui/source/browse/repos/*`,
`master:ui/webview/*`, backend existente em `:core:extension`/`:source-novel-plugins`.

- **Lista:** extensões Tachiyomi instaladas + plugins LNReader instalados, busca/filtro por idioma,
  tipo (Mangá/Novel/Todos), grupo por idioma/repositório, badge de atualização, ordenação
  (`installed_extensions_order`), ações de atualizar tudo, instalar/atualizar pacote via arquivo
  APK/JS quando aplicável, confiança/aviso de origem; estados vazio/carregando/erro; toque abre
  detalhes.
- **Detalhes:** nome, versão, fonte/idioma, autor, descrição, link do repositório, botões
  instalar/atualizar/remover, confiar/desconfiar, status de compatibilidade (matriz do backend),
  avisos de segurança.
- **Repositórios:** tela de repositórios com abas/segmento Extensões e Plugins LNReader; adicionar
  URL, editar, remover, ativar/desativar, ordenar, buscar índice, mostrar última
  verificação/versão/quantidade, validar JSON de extensão vs índice LNReader, exibir erro por
  repositório; `extension_repos`/`novel_plugin_repos` preservados nas preferências e no backup;
  repositórios de plugin compartilham o gerenciamento de plugins da branch novel.
- **Instalação:** usa o coordenador existente (`ExtensionInstallCoordinator`) com confirmação em
  notificação quando o Android exigir; cache de download/verificação de assinatura,
  rollback/recovery; modos PackageInstaller, Privado e Shizuku (§5.2); instalação de plugin LNReader
  em `files/novel-plugins/...` com limites de tamanho e avisos do D-68.
- **Atualizações:** checagem manual e agendada pelo worker existente (`ExtensionUpdateScheduler`),
  notificação de updates e preferências de atualização automática; plugins LNReader usam o mesmo
  agendamento/fluxo e registro `lnreader:<id>`.

### 4.8 Downloads (`:feature:downloads`)

Referência: `feat/novel-support:data/download/*`, `feat/novel-support:ui/download/*`,
`feat/novel-support:ui/setting/DownloadStorageDialog.kt`, backend `:core:download` existente.

- **Tela de fila:** seções `Na fila`, `Baixando`, `Erro`, `Concluídos recentes` conforme J2K, com
  obra/capítulo, progresso, ações pausar/retomar, cancelar, tentar novamente, remover, mover para
  frente/fim, limpar concluídos; pull-to-refresh não é necessário; estado vazio com orientação;
  swipe para cancelar com tutorial quando a fila está vazia.
- **Origem das ações:** botões de download em Detalhes, Biblioteca (seleção em massa), cartão de
  capítulo e leitor; baixar automático de capítulos novos conforme preferências (`download_new`,
  `pref_download_only_over_wifi_key`, `remove_after_read_slots`, `delete_removed_chapters`,
  `pref_remove_after_marked_as_read_key`); limite/controle por fonte e fila persistente.
- **Armazenamento:** tela de armazenamento (`DownloadStorageDialog` do J2K: uso total, tamanho por
  pasta, remover selecionados) com pasta via SAF (`download_directory` como URI de árvore) ou padrão
  interno `filesDir/downloads`; layout do J2K (`Fonte/Série/Capítulo/...`) para reconhecer downloads
  existentes; `DownloadStorage`/`DownloadIndex`/`Downloader` existentes são integrados à fila
  persistente e ao app; `clean_downloaded_chapters` continua limpando só o índice.
- **Novel e EPUB:** capítulo de novel baixa `content.html` e as imagens referenciadas ao lado,
  marcando cada imagem salva com `data-novel-local` para o leitor usar o arquivo local e cair na
  rede se faltar (`NovelChapterFiles`). Mangá salva páginas como diretório ou CBZ conforme
  `save_chapter_as_cbz` (`split_tall_images` quando ligado); capítulos novel baixados são exportados
  em EPUB 3 (`mimetype`, `container.xml`, OPF, `nav.xhtml`, `toc.ncx`, metadados, capa e imagens)
  via `NovelEpubWriter`/`NovelEpubExporter` para URI escolhida no seletor do sistema.

### 4.9 Configurações (`:feature:settings`)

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

### 4.10 Trackers (`:feature:tracking`)

Referência: `master:data/track/*`, `master:ui/setting/track/*`, `master:ui/manga/track/*`,
`master:ui/setting/SettingsTrackingController.kt`,
`master:ui/setting/SettingsTrackerDetailsController.kt`, adaptações de novel da branch.

- **Serviços:** os nove trackers de serviço com `sync_id` fixo do J2K (`TrackManager`):
  MyAnimeList=1, AniList=2, Kitsu=3, Shikimori=4, Bangumi=5, MangaUpdates=7, Hikka=10, MangaBaka=11,
  ComicK=12. Serviços aprimorados (`EnhancedTrackService`) preservam Komga=6, Kavita=8 e Suwayomi=9
  quando a fonte correspondente está instalada, sem login próprio. Cada serviço mantém as chaves de
  preferência do J2K. Login: AniList, MAL, Shikimori, Bangumi, Hikka, ComicK e MangaBaka usam OAuth
  (WebView/browser pelo `TrackerLoginRoute`, validação de estado/redirect, token em preferências
  privadas); Kitsu e MangaUpdates usam diálogo de usuário/email + senha (`TrackLoginDialog`). Logout
  limpa o token; erro mostra mensagem e ação de tentar de novo.
- **Vinculação:** na tela de detalhes, botão/sheet de tracking lista serviços com estado (não
  logado, logado, vinculado), busca/vínculo de obra, status, score, datas, capítulo lido,
  privacidade e desvincular; conflitos e maior progresso como no J2K. Para novel, só serviços com
  `supportsNovels = true` aparecem: AniList (`format_in: [NOVEL]`), MyAnimeList
  (`light_novel`/novel), Kitsu (subtipo novel) e MangaUpdates (tipo novel); a busca usa
  `search(query, novel)`; os outros cinco ficam ocultos para novel.
- **Sincronização:** manual e automática após leitura/atualização de biblioteca;
  `pref_auto_update_manga_sync_key`, `pref_auto_sync_progress_from_trackers_key`,
  `track_marked_as_read`, `pref_tracking_for_online`; sync aprimorado/enhanced
  (`EnhancedTrackService`, `SmartCategorySync`), `TrackMetadataSync` (com filtro `supportsNovels` e
  `search(query, novel)`), atualização de status/score/datas, `DelayedTrackingUpdateJob`/backlog
  offline com retry, cancelamento e erro por serviço; recomendações/sugestões
  (`TrackRecommendations`) na tela de detalhes/seleção conforme J2K.
- **Estados:** nenhum tracker logado, login pendente, erro de rede/serviço, vínculo existente,
  atualização em progresso; mensagens do J2K. Testes usam MockWebServer/fixtures e redirects falsos;
  nenhuma conta real.

### 4.11 Mais, Sobre e Estatísticas (`:feature:more`)

Referência: `master:ui/more/*`, `master:ui/setting/SettingsMainController` (About),
`master:ui/more/stats/*`.

- **Mais:** menu/overlay do J2K com acesso a Estatísticas, Sobre, Configurações, atualizações e
  ações de overflow; comportamento de diálogo/sheet conforme tela.
- **Sobre:** versão/commit/build time, verificar atualizações (updater), novidades da versão, links
  do fork (GitHub, ajuda, tradução, doações/links conforme J2K), licenças OSS, créditos. Falha de
  rede mostra aviso e não bloqueia.
- **Estatísticas:** totais de obras/capítulos lidos, tempo de leitura, distribuição por
  status/fonte/gênero/tipo (mangá/novel), gráficos em Compose Canvas/M3 com os mesmos dados/filtros
  do J2K (sem MPAndroidChart); tela de detalhes de uma obra com tempo/capítulos lidos e histórico;
  estados vazio/carregando; período/filtros conforme `StatsDetailsController`.

### 4.12 WebView (`:feature:webview`)

Referência: `master:ui/webview/WebViewActivity.kt`, `master:ui/webview/BaseWebViewActivity.kt`,
`feat/novel-support:ui/webview/NovelWebSession.kt`.

- Mantém `WebViewScreen` atual e amplia: título/barra, URL, progresso, erro de página com retry,
  ações de fechar, abrir no navegador, copiar link, recarregar; JavaScript e DOM storage ligados
  quando a origem exigir; limpeza de dados do WebView nas configurações.
- Fluxos de login/Cloudflare de extensões e plugins usam a mesma tela; captura
  cookies/localStorage/sessionStorage seguindo `NovelWebSession` (mesma origem, 16 KiB e 256 chaves
  por storage, snapshot ≤200000 caracteres) e a origem verificada; nunca expõe cookies em logs,
  histórico ou backup; repassa resultado ao chamador e fecha.
- Deep links/redirects de OAuth de tracker podem abrir a rota de login/WebView e voltar ao fluxo
  pendente.

### 4.13 Updater (`:updater`)

- Porta `AppUpdateChecker`/`GithubRelease`/`AppDownloadInstallJob` como no J2K: `GITHUB_REPO =
  "8-six/tachiyomiJ2K"`, canais estável/nightly/beta (`check_for_nightly`/`check_for_betas`, release
  nightly e compare de commits), asset por ABI/universal (preferindo nomes `tachi-` do `next` quando
  existirem), diálogo com versão/notas e ações Baixar/Instalar/Ignorar; baixa com
  progresso/notificação, verifica e abre a instalação. `INCLUDE_UPDATER` fica ativo nos builds do
  app; os workflows de release/nightly continuam desligados no CI (`RELEASES_ENABLED` inalterado).
- Preferência de checagem automática em Geral; releases continuam desabilitados no CI até ativação
  explícita; testes usam MockWebServer com JSON de releases/assets e não baixam APK real.

### 4.14 Widgets, atalhos e deep links (em `:app`)

- **Widget de atualizações (Glance):** porta `UpdatesGridGlanceWidget`/receiver/worker e
  `TachiyomiWidgetManager` do J2K: capas e capítulos novos recentes, estado bloqueado
  (`LockedWidget`) quando o app está bloqueado, atualização periódica pelo worker; toque abre
  Atualizações/obra. Usa `androidx.glance:glance-appwidget` e não mantém cópia da biblioteca.
- **Atalhos dinâmicos:** até o limite do sistema, obras em andamento/lidas recentemente + fontes
  fixadas, respeitando `show_series_shortcuts`, `show_sources_shortcuts`, `open_chapter_shortcuts`;
  atualizados em `LibraryUpdateJob`/abertura; intents abrem a rota correspondente mesmo com app em
  cold start.
- **Deep links:** `MainActivity` aceita `VIEW` para URLs de obra/fonte/leitura do J2K
  (`eu.kanade.tachiyomi`), leitura de fonte externa e atalhos, resolvendo para
  `EntryRoute`/`SourceRoute`/`Reader` ou mostrando erro sem crash.

### 4.15 Telas de debug/avançado

- FlareSolverr foi retirado a pedido do owner (interceptor, ajustes e chaves `flaresolverr_*`); não
  volta (D-238).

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

## 5. Integrações externas

### 5.1 Extensões Tachiyomi

- Mantém a ABI `eu.kanade.tachiyomi.source` afinada com o `source-api` do `next`; todas as extensões
  do J2K carregam pelo loader existente. A UI de extensões (§4.7) usa `ExtensionManager`,
  `SourceRegistry`, `ExtensionRepoStore`, `ExtensionUpdateScheduler` e `ExtensionInstallCoordinator`
  já entregues; adiciona os fluxos de UI e o modo Shizuku.
- Erros de índice/repositório/rede seguem o mapeamento tipado existente e aparecem por
  repositório/fonte; nunca exibem stack trace ao usuário.

### 5.2 Instalação de extensões e Shizuku

- Modos: `PACKAGE_INSTALLER` (0), `SHIZUKU` (1), `PRIVATE` (2), preservando constantes e chaves J2K
  (`use_shizuku`).
- Shizuku usa `dev.rikka.shizuku:api` e `:provider` na versão 13.1.5 do J2K, provider
  `rikka.shizuku.ShizukuProvider` com authority `${applicationId}.shizuku`, o AIDL/serviço do J2K e
  fallback para PackageInstaller quando Shizuku não está rodando/sem permissão; mensagens de erro do
  J2K. Testes JVM mockam o binder; validação em aparelho cobre os modos sem depender de Shizuku
  instalado.

### 5.3 Plugins LNReader e runtime

- O backend D-68 (`NovelPluginManager`, `NovelRuntimePool`, `NovelPluginSource`,
  `FileNovelPluginStorage`, `NovelReaderScript`, `NovelWebviewFetcher`, registro `lnreader:<id>`) é
  a base. A migração porta o que falta de `feat/novel-support:novel/*` e `ui/setting`:
  - filtros/hierarquia e `pluginSettings` (Text/Switch/Select/CheckboxGroup) expostos na
    configuração da fonte e aplicados na busca/browse, com sugestões quando o contrato expõe
    (`NovelPluginFilters`/`NovelPluginSettings` da branch adaptados a `SourceRegistry`/preferências
    da fonte);
  - storage persistente em `novel_plugin_storage` com expiração/chaves reservadas e storage em
    memória para sessão;
  - `fetchViaWebview`/captura de sessão de login (`localStorage`/`sessionStorage`/cookies) para
    origem verificada, com os limites de `NovelWebSession` (mesma origem, 16 KiB e 256 chaves por
    storage, snapshot ≤200000 caracteres) gravados no storage do plugin; credenciais/cookies nunca
    em log nem backup;
  - transformação de capítulo por `NovelReaderScript` com erro tipado e fallback para o HTML
    original; `:core:novel` concentra documento/parser/EPUB/destaques/estilos e
    `:feature:reader:novel` consome; `:source-novel-plugins` fornece páginas/texto e mantém os
    limites de tamanho, timeout/cancelamento da D-68 e a regra R8 `kotlin.UByteArray`.
- Contrato de rede: mantém o já entregue em D-68 (cliente OkHttp/DoH do app, timeout e cancelamento
  do host, corpo binário preservado, respostas inválidas/vazias como erro tipado, nunca capítulo
  vazio publicado no cache).

### 5.4 Trackers

| Serviço               | `sync_id` | Login                                                 | Observações de novel                  |
| --------------------- | --------- | ----------------------------------------------------- | ------------------------------------- |
| MyAnimeList           | 1         | OAuth (WebView/browser)                               | suporta novel (`light_novel`/`novel`) |
| AniList               | 2         | OAuth (WebView/browser)                               | suporta novel (`format_in: [NOVEL]`)  |
| Kitsu                 | 3         | diálogo usuário/email + senha                         | suporta novel (subtipo novel)         |
| Shikimori             | 4         | OAuth (WebView/browser)                               | oculto para novel                     |
| Bangumi               | 5         | OAuth (WebView/browser)                               | oculto para novel                     |
| MangaUpdates          | 7         | diálogo usuário + senha                               | suporta novel (tipo novel)            |
| Hikka                 | 10        | OAuth (WebView/browser)                               | oculto para novel                     |
| MangaBaka             | 11        | OAuth (WebView/browser)                               | oculto para novel                     |
| ComicK                | 12        | OAuth (WebView/browser)                               | oculto para novel                     |
| Komga/Kavita/Suwayomi | 6/8/9     | serviço aprimorado ligado à fonte (sem login próprio) | só quando a fonte está instalada      |

- Endpoints, payloads, mapeamentos de status/score/datas, User-Agents do fork, renovação de token e
  limites são portados dos arquivos `data/track/<serviço>/*` de `master`/`feat/novel-support`; cada
  cliente tem testes MockWebServer com fixtures gravadas e teste de erro/401/timeout/cancelamento.
  Rede do tracker usa o `NetworkHelper` do app (DoH quando aplicável); `supportsNovels` e
  `search(query, novel)` seguem a branch novel.

### 5.5 Updater e rede

- Updater: API GitHub de `8-six/tachiyomiJ2K`, parsing de releases/assets como
  `AppUpdateChecker`/`GithubRelease`; downloads para cache do app e instalação via
  PackageInstaller/notification; sem telemetria. Usa cliente OkHttp do app.
- Rede geral: mantém `core:network` (OkHttp, DoH) e adiciona validação de origem/cookies para
  WebView; todo I/O fora da main thread; timeouts/cancelamento propagados; respostas limitadas;
  erros mapeados para mensagens do usuário. Configuração de rede (DoH, limpar dados) exposta em
  Configurações → Avançado.

## 6. Lógica de domínio

### 6.1 Biblioteca, categorias, busca e atualização

- **Filtros/ordenação/agrupamento:** portar todos os valores/comportamentos de `LibrarySort`,
  `LibraryFiltering`, `LibraryGrouping`, `LibrarySearchParser`, `LibraryBadges` do J2K (`master` +
  novel), mantendo regras de:
  - filtros de lidos/não lidos, baixados/não baixados, favoritos, trackeados, tipo
    (mangá/manhwa/manhua/comic/webtoon), gêneros/tags, fonte, idioma;
  - ordenação manual/drag, título, última leitura, data adicionada, não lidos, capítulos totais,
    último capítulo, autor/artista, fonte e direção; ordenação por categoria;
  - categorias dinâmicas = critérios `LibraryGroup` do J2K (categoria padrão, tag/gênero, fonte,
    status, status de tracker, autor, idioma, sem agrupar); mangá e novel são abas/categorias por
    tipo;
  - contagem de não lidos por obra/categoria, badge de download/idioma/novel, busca por
    título/tags/fonte e filtros de busca avançados (`Show entries that…`);
  - smart scanlator merge: quando ligado, capítulos duplicados por número são reduzidos para uma
    release conforme prioridade de scanlators da obra/global, afetando contagem/badges/lista sem
    apagar capítulos do banco.
- **Edições:** criar/renomear/reordenar/excluir categorias, membros múltiplos, categoria
  pai/subcategoria, categoria padrão, flags de atualização/intervalo/last run, edição de metadados
  customizados/capa, marcar lido/não lido em massa, atualizar estratégia (`update_strategy`), memo e
  preferred tracker; operações atômicas e reativas.
- **Atualização da biblioteca:** worker WorkManager (nome/chaves de agendamento J2K) com
  `LibraryUpdateJob.Target` (CHAPTERS/DETAILS/TRACKING) que percorre obras/categorias elegíveis por
  `updateStrategy` e restrições (Wi-Fi, carregando, bateria), chama fonte/plugin para buscar
  capítulos, mescla novos capítulos sem duplicar URL, atualiza metadados quando
  `refresh_covers_too`/opções permitirem, aplica smart merge/merged source na contagem de novidades,
  sincroniza trackers logados, registra `last_update`/`update_last_run`, gera notificação com
  contagem/ação de abrir Atualizações, dispara auto-download de novos capítulos conforme
  preferências e atualiza atalhos/widgets. Cancelamento e erro por obra são contabilizados e não
  persistem atualização parcial inválida.
- **Histórico:** registrar leitura ao abrir/terminar capítulo (respeitando incógnito e modo de
  leitura), atualizar `last_read`/`time_read`; remover entradas; capítulo lido manualmente também
  atualiza histórico/contadores; recents usam os dados de histórico/último capítulo lido e datas de
  atualização.

### 6.2 Sessão de leitura

- Preserva as regras já entregues em `.agents/docs/done/SPEC_DONE.md` (D-60/D-64/D-65/D-69/D-70):
  progresso mesclado por máximo/lido OR, snapshot anterior contra escrita atrasada, posição novel
  pelo início da linha visível em UTF-16, prefetch de página/next chapter com origem isolada, cache
  por `(sourceId, chapterPath, origin)`, limites de páginas/texto e bytes, leitura offline
  preferindo download, artefato baixado quebrado sem fallback silencioso, pré-carregamento com
  política de geração/cancelamento e `ContentFitsViewport` para novel curto.
- Extensões:
  - modos de leitura do J2K: mangá paged/webtoon/vertical com direção e página dupla; novel
    contínuo/capítulo/paginado (`novel_reading_mode` 0/1/2; default por série -1); troca de modo
    preserva posição lógica (página/offset) e não grava lido indevidamente;
  - livro/quadrinho local: `LocalSource`/`LocalEpubBooks` decidem NOVEL vs MANGA por conteúdo do
    spine/metadados e `content_type_locked` preserva escolha manual; EPUB lê spine sob demanda e
    capítulos só quando alcançados; DRM/charset/ limites do branch novel e `EpubBook` existente;
  - progresso novel: posição é o offset de caractere em `last_page_read` (primeiro caractere
    visível, UTF-16 como o backend), `pages_left` guarda o percentual restante (1–100) e
    `NovelProgress` deriva o `%` exibido; restaurar por offset/bloco e âncora; marcar lido ao fim
    conforme modo e configurações; `skipRead`/`skipFiltered`/`skipDupe` no próximo capítulo;
  - incógnito global (`incognito_mode`) ou por extensão (`incognito_extensions`): não grava
    histórico (`saveChapterHistory`), não marca capítulos duplicados como lidos e não atualiza
    atalhos/recents; exceção do J2K: com tracker vinculado à obra (`hasTrackers`), progresso e
    leitura ainda são gravados para sincronizar o tracker (`shouldTrack` e `saveChapterProgress`);
    ao sair da sessão não fica resíduo;
  - leitura de capítulo baixado/EPUB local continua disponível offline e não faz prefetch de rede
    desnecessário.

### 6.3 Downloads e exportação EPUB

- `DownloadManager`/fila persistente no app: tarefa por `(work, chapter)`, estados
  enfileirado/baixando/pausado/erro/ concluído, persistência em `DownloadIndex`/preferências ou
  tabela conforme decisão de implementação documentada, retomada após processo morto, limite de
  concorrência do J2K, pausa em Wi-Fi/restrições (`pref_download_only_over_wifi_key`), retry/erro
  com mensagem, remoção de capítulo/obra limpa arquivos e índice.
- Layout de pastas compatível com J2K (`<fonte>/<obra>/<capítulo>/...`), usando `DownloadStorage`
  (File interno ou SAF tree do `download_directory`). **Nunca** apagar pasta/arquivo fora do índice;
  downloads existentes do J2K no mesmo layout são reconhecidos quando a pasta for selecionada e
  podem ser lidos offline.
- Mangá: imagens por página no formato atual (`OfflineChapterReader`), integração com leitura
  offline e prefetch.
- Novel: salvar `content.html` + imagens referenciadas na pasta do capítulo com `data-novel-local`
  (leitor cai na rede se a imagem local faltar); exportação EPUB 3
  (`NovelEpubWriter`/`NovelEpubExporter`) com `mimetype`, `META-INF/container.xml`, OPF,
  `nav.xhtml`, `toc.ncx`, metadados, capa e imagens, limites de tamanho; EPUB local importado lê
  pelo mesmo parser.
- Políticas: `download_new`/categorias e `auto_download_while_reading`,
  `pref_download_only_over_wifi_key`, `remove_after_read_slots`, `delete_removed_chapters`,
  `pref_remove_after_marked_as_read_key`, `save_chapter_as_cbz`, `split_tall_images`; notificações
  de progresso/erro; contabilização usada no badge de download e limpeza
  (`clean_downloaded_chapters`).

### 6.4 Migração e merge de fontes

- **Migração por obra e em lote:** porta o fluxo J2K (`ui/migration/*`, `MigrationPlanner`,
  `MigrationRepository` atual): seleção de origem/destino, filtro de fontes
  (fixadas/habilitadas/idioma/tipo), busca de candidato remoto (online) e merge search, pré-migração
  com flags de dados (capítulos, histórico, tracking, metadados customizados, capa, downloads),
  plano com conflitos/não mapeados, confirmação, aplicação transacional, reassociação de downloads e
  relatório/undo quando J2K oferece. Migração em lote aceita N obras da biblioteca e mantém
  progresso/erro por obra.
- **Regras:** mapeamento de capítulos por número normalizado, não sobrescrever dados existentes sem
  regra de conflito, tracking enriquecido D-67, capa/metadados customizados, reassociação de
  downloads D-63, fontes locais/plugins nos candidatos, migração de novel com conteúdo/tipos
  corretos. "Obra precisa ter sido vista para migrar" e demais mensagens do J2K são copiadas.
- **Merge de fontes (`MergedSource`):** portar `MergedSource` (`MERGED_SOURCE_ID = 6969L`) e
  `CustomMangaManager`/tabela `merged_member` do J2K:
  - uma obra mesclada é uma obra na biblioteca com `source_id = MERGED_SOURCE_ID` e membros
    (`merge_id`, `work_id`, prioridade, fonte de detalhes `is_info`, obter atualizações
    `get_chapter_updates`); membros continuam no banco como obras/membros ocultos conforme J2K;
  - detalhes/capa/metadados vêm do membro de detalhes; capítulos agregados dos membros com
    prioridade/ordem e deduplicação por número/scanlator conforme regras J2K; atualização busca
    somente membros `get_chapter_updates`;
  - ações na tela de detalhes: mesclar com outra fonte (`MergeSearchRoute`), mostrar fontes
    mescladas, reordenar "Checar antes/depois", escolher fonte de detalhes, alternar updates,
    remover fonte, desfazer merge (apaga o agregado e devolve o membro escolhido à biblioteca) com
    confirmações/textos J2K;
  - merge sobrevive a backup (`mergedMembers`, campo 810) e importação DB legada quando aplicável;
    exclusão de obra/membro limpa referências sem deixar órfãos.

### 6.5 Preferências e backup

- `:core:preferences` expõe preferências tipadas (`Boolean/Int/Long/Float/String/StringSet`) com
  leitura síncrona, escrita atômica via `SharedPreferences`/equivalente e `Flow` de mudanças;
  chaves/defaults copiados de `PreferenceKeys.kt`/`PreferencesHelper.kt` (master + novel-support),
  incluindo chaves privadas `__PRIVATE_` e chaves de fonte/plugin
  `sourcePreferences(preferenceKey())`.
- Backup: protobuf J2K preservando os números de campo de `master`/`feat/novel-support`:
  - `Backup`: 1 `backupManga`, 2 `backupCategories`, 100 `backupBrokenSources`, 101 `backupSources`,
    104 `backupPreferences`, 105 `backupSourcePreferences`.
  - `BackupManga`: 1 `source`, 2 `url`, 3 `title`, 4 `artist`, 5 `author`, 6 `description`, 7
    `genre`, 8 `status`, 9 `thumbnailUrl`, 13 `dateAdded`, 14 `viewer`, 16 `chapters`, 17
    `categories`, 18 `tracking`, 100 `favorite`, 101 `chapterFlags`, 102 `brokenHistory`, 103
    `viewer_flags`, 104 `history`, 105 `updateStrategy`, 108 `excludedScanlators`, 112 `memo`, 602
    `customStatus`, 800 `customTitle`, 801 `customArtist`, 802 `customAuthor`, 804
    `customDescription`, 805 `customGenre`, 810 `mergedMembers`, 811 `scanlatorPriority`, 812
    `smartMergeMode`, 813 `preferredTracker`, 900 `contentType`, 901 `contentTypeLocked`, 902
    `highlights`.
  - `BackupChapter`: 1 `url`, 2 `name`, 3 `scanlator`, 4 `read`, 5 `bookmark`, 6 `lastPageRead`, 7
    `dateFetch`, 8 `dateUpload`, 9 `chapterNumber` (`Float`), 10 `sourceOrder`, 13 `memo`, 800
    `pagesLeft`, 801 `bookmarkColor`, 802 `blacklisted`.
  - `BackupCategory`: 1 `name`, 2 `order`, 100 `flags`, 800 `mangaSort`, 803 `parentName`, 804
    `trackerStatus`, 805 `updateInterval`, 806 `dateAdded`, 807 `dateModified`, 808 `contentType`.
  - `BackupTracking`: 1 `syncId`, 2 `libraryId`, 3 `mediaIdInt`, 4 `trackingUrl`, 5 `title`, 6
    `lastChapterRead`, 7 `totalChapters`, 8 `score`, 9 `status`, 10 `startedReadingDate`, 11
    `finishedReadingDate`, 12 `private`, 100 `mediaId`.
  - `BackupHistory`: 1 `url`, 2 `lastRead`, 3 `readDuration`; `BrokenBackupHistory`: 0 `url`, 1
    `lastRead`, 2 `readDuration`.
  - `BackupHighlight`: 1 `chapterUrl`, 2 `start`, 3 `end`, 4 `text`, 5 `color`, 6 `note`, 7
    `dateCreated`.
  - `BackupMergedMember`: 1 `source`, 2 `url`, 3 `title`, 4 `thumbnailUrl`, 5 `priority`, 6
    `isInfoManga`, 7 `getChapterUpdates`.
  - `BackupSource`: 1 `name`, 2 `sourceId`; `BrokenBackupSource`: 0 `name`, 1 `sourceId`;
    `BackupPreference`: 1 `key`, 2 `value` (valores tipados
    Int/Long/Float/String/Boolean/StringSet); `BackupSourcePreferences`: 1 `sourceKey`, 2 `prefs`.
- Formato gzip `.tachibk`, nome `<applicationId>_yyyy-MM-dd_HH-mm.tachibk`
  (`Backup.getBackupFilename()`); a importação aceita `.tachibk`/`.proto.gz` com
  `Backup.filenameRegex` (prefixo do applicationId ou `tachiyomi`). Restore atômico por lotes com
  relatório de ignorados (`LegacyBackupDecoder`/`BackupRestoreReport` ampliados): fonte
  desconhecida, tipo inválido, duplicata, categoria inválida, histórico quebrado, tracking inválido.
  Preserva as conversões do J2K: `library_sorting_mode` Int ↔ String (`LibrarySort`), chaves Long do
  Mihon para Int do J2K (`mihonLongToJ2kIntPreferenceKeys`) e `extension_installer` String ↔ Int
  (`PACKAGE_INSTALLER`/`SHIZUKU`/`PRIVATE`). Flags de backup (`BACKUP_ALL = 0x17F`) e restauração
  (`RESTORE_ALL = 0x1F`) de `BackupConst` e chaves de repositório (`extension_repos`,
  `extension_repo_metadata` em `EXTENSION_REPO_PREFERENCE_KEYS`) iguais ao J2K; prefs privadas
  (`__PRIVATE_`) só com o flag; storage de plugin/sessão WebView/cookies nunca entram.
- Backup automático: grava em `<backup_directory>/automatic/`, com `Backup.getBackupFilename()`;
  antes de criar, lista arquivos que casam `Backup.filenameRegex`, ordena por nome decrescente,
  remove `drop(backup_slots - 1)` (default `backup_slots = 2`) e então cria o novo arquivo; backups
  manuais ficam fora de `automatic/` e não são removidos.
- Importação de banco legado: lê `tachiyomi.db` v29 (master) e v30 (novel-support) somente com
  SQLite aberto em leitura, mapeia para a versão atual de `tachi.db` (a partir da v4) em transação:
  obras/tipos/categorias/relações/capítulos (todos os campos relevantes), histórico, tracking,
  metadados customizados/capa, destaques (v30), membros de merge quando existirem; ignora
  entradas/tabelas desconhecidas com relatório; nunca modifica nem apaga `tachiyomi.db`; reexecutar
  é idempotente/relata conflitos. O banco novo usa `tachi.db` atual.

### 6.6 Segurança e bloqueio

- `use_biometrics` + `lock_after`: `BiometricPrompt` aceita `BIOMETRIC_WEAK` ou `DEVICE_CREDENTIAL`,
  como `SecureActivityDelegate`/`AuthenticatorUtil` do J2K; sem biometria/credencial cadastrada
  mostra orientação; bloqueio aplica sobre o grafo de navegação sem perder a tela/posição e restaura
  a rota atual ao desbloquear.
- `secure_screen_v2` (`Values.SecureScreenMode`: ALWAYS, INCOGNITO, NEVER) usa `FLAG_SECURE`
  conforme o J2K; `hide_notification_content` esconde conteúdo em notificações quando bloqueado;
  `last_unlock` decide o tempo ocioso de `lock_after`.
- Incógnito global/por extensão: comportamento em §6.2; cookies/sessões WebView ficam isolados e
  limpáveis, nunca entram em backup ou log.

### 6.7 Estatísticas e widgets

- Consultas de estatísticas agregadas no `:core:data` (contagens, tempo, status, fonte, gênero,
  tipo, período) reativas às mudanças de biblioteca/histórico; gráficos recebem dados prontos; sem
  lógica em composables.
- Widgets/atalhos consultam dados via repositórios/`DownloadManager` e agendam atualização por
  WorkManager/Glance; nunca mantêm cópia divergente da biblioteca.

## 7. Catálogo de recursos

Tabela de rastreabilidade; cada recurso é detalhado em §4–§6 e implementado pelas tarefas do
`.agents/docs/TODO.md` (§8).

| Recurso                                                        | Referência J2K                                           | Requisito principal | Fase       |
| -------------------------------------------------------------- | -------------------------------------------------------- | ------------------- | ---------- |
| Shell, navegação, aba Novel, importação legada                 | `ui/main`, `ui/library/NovelLibraryController`           | §2, §4.1            | A          |
| Biblioteca grade/lista, filtros, categorias, badges, drag/bulk | `ui/library/*`                                           | §4.2, §6.1          | B          |
| Recentes/Histórico/Atualizações + update worker                | `ui/recents/*`, `data/library/*`                         | §4.3, §6.1          | B          |
| Detalhes de obra, capítulos, sugestões, edição/capa            | `ui/manga/*`, `ui/category/*`                            | §4.4                | C          |
| Leitor mangá completo                                          | `ui/reader/*`, `data/preference/*`                       | §4.5.1, §6.2        | C          |
| Leitor novel nativo + EPUB local + exportação                  | `feat/novel-support:ui/reader/novel/*`, `novel/*`        | §4.5.2, §6.2, §6.3  | C          |
| Downloads e exportação EPUB                                    | `ui/download/*`, `data/download/*`, `NovelEpub*`         | §4.8, §6.3          | C          |
| Navegar, busca global, filtros, pastas SAF, settings de fonte  | `ui/source/*`, `sourceLocal`                             | §4.6, §5.1          | D          |
| Extensões/plugins/repos/Shizuku                                | `ui/extension/*`, `ui/source/browse/repos/*`             | §4.7, §5.1–5.3      | D          |
| Migração completa + merge (`MergedSource`)                     | `ui/migration/*`, `source/online/all/MergedSource.kt`    | §4.4, §6.4          | D          |
| WebView/login/Cloudflare sessão                                | `ui/webview/*`, `NovelWebSession`                        | §4.12, §5.3         | D          |
| Configurações completas + busca + debug                        | `ui/setting/*`                                           | §4.9                | E          |
| Backup/restauração e automático                                | `data/backup/*`                                          | §4.9, §6.5          | A/E        |
| Bloqueio biométrico/segurança/incógnito                        | `ui/security/*`, `pref_*`                                | §4.9, §6.6          | E          |
| Nove trackers + tracking UI                                    | `data/track/*`, `ui/manga/track/*`, `ui/setting/track/*` | §4.10, §5.4, §6.5   | E          |
| Mais/Sobre/Estatísticas                                        | `ui/more/*`, `ui/more/stats/*`                           | §4.11               | F          |
| Widgets, atalhos, deep links                                   | `appwidget/*`, `MangaShortcutManager`                    | §4.14, §6.7         | F          |
| Updater in-app                                                 | `data/updater/*`                                         | §4.13, §5.5         | F          |
| Acessibilidade, desempenho e baseline                          | regras `AGENTS.md`, `docs/performance.md`                | §10                 | contínua/F |

## 8. TODO e fases

- O plano executável está em `.agents/docs/TODO.md`, com IDs `A1`…`F5`, dependências (`Needs`) e
  critérios `Done when` verificáveis. São 39 tarefas + 6 marcos: fase A `A1`–`A7` + `A8`; fase B
  `B1`–`B5` + `B6`; fase C `C1`–`C8` + `C9`; fase D `D1`–`D7` + `D8`; fase E `E1`–`E8` + `E9`; fase
  F `F1`–`F4` + `F5`. Cada tarefa referencia seções deste spec (`§`) e arquivos J2K de referência.
- **Marcos:** cada fase termina em um marco de integração (`A8`, `B6`, `C9`, `D8`, `E9`, `F5`). O
  trabalho de cada fase roda em branch/worktree próprio a partir de `next`; tarefas são commits
  coerentes no branch da fase (podem render múltiplos commits por tarefa). Ao passar o marco (gate
  completo + validação no aparelho + docs), o branch da fase é integrado em `next` e publicado.
  Releases permanecem desabilitados (`RELEASES_ENABLED` não é alterado).
- Toda tarefa de UI só marca `verificado` com evidência no Moto G53; tarefas de backend usam
  JVM/fixtures e o marco integrado cobre o aparelho. O orquestrador atualiza `CHANGELOG.md`,
  `docs/j2k-divergences.md`, `.agents/docs/TODO.md` e o journal no mesmo marco/tarefa aplicável. A
  execução só começa depois da aprovação explícita do owner sobre este spec e o TODO.

## 9. Dados, módulos e dependências

### 9.1 Banco SQLDelight

Próxima migração: `3.sqm` (schema atual v3 → v4), depois incrementais na ordem (`4.sqm`…). A
verificação de migrações do SQLDelight e testes de migração (`LibraryMigrationTest` ampliado) são
obrigatórios em toda mudança; o schema completo também precisa pós-migrar de v1/v2 para a versão
nova.

- **`work`:** adicionar `last_update INTEGER NOT NULL DEFAULT 0`, `initialized INTEGER AS
  kotlin.Boolean NOT NULL DEFAULT 0`, `hide_title INTEGER AS kotlin.Boolean NOT NULL DEFAULT 0`
  (mapeia `hideTitle`), `filtered_scanlators TEXT`, `scanlator_priority TEXT`, `smart_merge_mode
  INTEGER NOT NULL DEFAULT 0`, `preferred_tracker INTEGER NOT NULL DEFAULT 0`, `update_strategy
  INTEGER NOT NULL DEFAULT 0`, `memo TEXT NOT NULL DEFAULT '{}'`, `content_type_locked INTEGER AS
  kotlin.Boolean NOT NULL DEFAULT 0`. `kind` continua `MANGA`/`NOVEL` (mapeia `contentType` 0/1 do
  backup; `ContentType` do J2K é 0=mangá, 1=novel).
- **`chapter`:** adicionar `scanlator TEXT`, `bookmark_color INTEGER NOT NULL DEFAULT 0`,
  `blacklisted INTEGER AS kotlin.Boolean NOT NULL DEFAULT 0`, `date_fetch INTEGER NOT NULL DEFAULT
  0`, `date_upload INTEGER NOT NULL DEFAULT 0`, `pages_left INTEGER NOT NULL DEFAULT 0`,
  `chapter_number REAL`, `memo TEXT NOT NULL DEFAULT '{}'`. `position` continua o `last_page_read`
  do J2K (deslocamento de caracteres em novel); `bookmarked` continua `bookmark`; `source_order`
  continua `source_order`.
- **`category`:** adicionar `update_last_run INTEGER NOT NULL DEFAULT 0`; `parent_name` já existe
  (J2K usa `parent_id` no banco e `parentName` no backup; importar/exportar converte por nome) e
  `manga_sort`/`tracker_status`/`update_interval`/ `date_added`/`date_modified`/flags já existem;
  `kind` mapeia `content_type` das categorias.
- **Novas tabelas:**
  - `merged_member (id INTEGER PRIMARY KEY AUTOINCREMENT, merge_id INTEGER NOT NULL REFERENCES
    work(id) ON DELETE CASCADE, work_id INTEGER NOT NULL REFERENCES work(id) ON DELETE CASCADE,
    priority INTEGER NOT NULL DEFAULT 0, is_info INTEGER AS kotlin.Boolean NOT NULL DEFAULT 0,
    get_chapter_updates INTEGER AS kotlin.Boolean NOT NULL DEFAULT 1, UNIQUE(merge_id, work_id))`,
    índice por `work_id`.
  - `highlight (id INTEGER PRIMARY KEY AUTOINCREMENT, work_id INTEGER NOT NULL REFERENCES work(id)
    ON DELETE CASCADE, chapter_path TEXT NOT NULL, start INTEGER NOT NULL, end INTEGER NOT NULL,
    text TEXT NOT NULL, color INTEGER NOT NULL DEFAULT 0, note TEXT, date_created INTEGER NOT NULL
    DEFAULT 0, FOREIGN KEY(work_id, chapter_path) REFERENCES chapter(work_id, path) ON DELETE
    CASCADE)`; índices por `work_id` e `chapter_path`.
  - `novel_plugin_storage (plugin_id TEXT NOT NULL, key TEXT NOT NULL, value TEXT NOT NULL, expires
    INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(plugin_id, key))`.
  - `search_metadata (work_id INTEGER NOT NULL PRIMARY KEY REFERENCES work(id) ON DELETE CASCADE,
    uploader TEXT, extra TEXT NOT NULL, indexed_extra TEXT, extra_version INTEGER NOT NULL
    DEFAULT 0)`, índices por `uploader` e `indexed_extra`.
- Índices adicionais: histórico por `last_read DESC`; tracking por `work_id`; obras por
  `source_id,path` já existente.
- Repositórios em `:core:data` expõem operações atômicas para biblioteca, categorias, capítulos,
  histórico, tracking, merge, destaques, plugin storage, busca de obras, estatísticas e snapshots de
  backup. Nenhuma query SQL em features.

### 9.2 Preferências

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

### 9.3 Backup e formatos

- `:core:backup` amplia os modelos protobuf para todos os campos de `Backup`, `BackupManga`,
  `BackupChapter`, `BackupCategory`, `BackupHistory`, `BackupTracking`,
  `BackupPreference`/`BackupSourcePreferences`, `BackupHighlight`, `BackupMergedMember`,
  `BackupSource` e valores tipados, preservando os `@ProtoNumber` listados em §6.5. Exportação gera
  `.tachibk` gzip; importação aceita `.tachibk`/`.proto.gz`, valida limites e produz
  `BackupRestoreReport`; backup schema/debug expõe formato e relatório. Backup automático grava em
  `<backup_directory>/automatic/` e retém `backup_slots` (default 2) ordenando por nome desc antes
  de criar o novo (§6.5). Sem criptografia extra além do formato J2K; o aviso de dados sensíveis
  permanece. Exportar/importar banco legado J2K é fluxo separado (§6.5).

### 9.4 Dependências novas (sem KSP/kapt)

| Dependência                                                    | Motivo                                               | Onde                          |
| -------------------------------------------------------------- | ---------------------------------------------------- | ----------------------------- |
| `io.coil-kt.coil3:coil-compose`, `coil-network-okhttp`         | carregar capas/imagens com cache e cancelamento      | `:core:ui`, features          |
| `androidx.palette:palette-ktx`                                 | cores dominantes da capa para tema do J2K            | `:core:ui`                    |
| `androidx.glance:glance-appwidget`                             | widget de atualizações do J2K                        | `:app`                        |
| `androidx.biometric:biometric`                                 | bloqueio biométrico/credencial do dispositivo        | `:app`/`:feature:settings`    |
| `dev.rikka.shizuku:api`, `dev.rikka.shizuku:provider` (13.1.5) | modo Shizuku de instalação                           | `:app`/`:core:extension`      |
| `androidx.browser:browser`                                     | Custom Tabs para links externos                      | features/`:core:ui`           |
| `androidx.compose.material:material-icons-extended`            | ícones M3; copiar também vetores customizados do J2K | `:core:designsystem`/features |
| `com.google.android.gms:play-services-oss-licenses`            | tela de licenças OSS do Sobre                        | `:feature:more`               |

- Já existem: Compose/M3/Nav3, WorkManager, OkHttp/DoH, kotlinx.serialization/protobuf, SQLDelight,
  Metro, Jsoup, junrar, quickjs-kt, Robolectric/Roborazzi/JUnit. Não adicionar Firebase, Conductor,
  Storio, Injekt, RxJava, MPAndroidChart, Unifile, AppCompat ou bibliotecas que exijam KSP/kapt; o
  locale do app usa APIs de plataforma (locales por app + configuration override em 29–32) em vez do
  AppCompatDelegate do J2K.

## 10. Requisitos transversais

### 10.1 Segurança e privacidade

- Nunca logar tokens, cookies, senhas, URLs com credenciais ou conteúdo de backup privado.
  Preferências privadas e tokens de tracker ficam no armazenamento privado do app; WebView limpa
  dados sob demanda nas configurações.
- Importação de arquivo/DB usa leitura limitada/validada; nada fora do diretório do app é apagado;
  backup/DB legado são somente leitura. Downloads escrevem apenas em `DownloadStorage` válido (File
  interno ou árvore SAF autorizada).
- WebView só captura cookies/sessão para origem autorizada; links externos pedem confirmação quando
  o J2K pede; deep links validam parâmetros antes de abrir rotas/leitores.
- Permissões: sem `MANAGE_EXTERNAL_STORAGE`, sem telemetria; usar SAF para pastas
  locais/download/backup, POST_NOTIFICATIONS para notificações, biometria para lock,
  INTERNET/ACCESS_NETWORK_STATE já existentes.

### 10.2 Acessibilidade e conteúdo

- Todo controle interativo tem papel semântico (`Role.Button`, `selectable`, `toggleable`), rótulo e
  estado; imagens decorativas têm `contentDescription = null`; ícones de ação sempre descritos;
  listas usam headings/agrupamentos para TalkBack; foco é restaurado após diálogos/sheets; contraste
  segue M3 e não é reduzido.
- Alvos de toque ≥48 dp; textos suportam font scale 1,3 e 2,0 sem corte/sobreposição em retrato,
  paisagem e tablet; leitores têm controles acessíveis por TalkBack (incluindo seleção/destaques
  novel usando o modelo nativo acessível da branch).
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

### 10.3 Testes e validação

- Testes JUnit Jupiter para reducers/domínio/repositórios; Robolectric + Compose UI para interações
  de cada `XContent`; Roborazzi com baselines para estados visíveis (claro/escuro/AMOLED quando
  aplicável); testes de migração SQLDelight; testes de backup com fixtures reais/sintéticas;
  MockWebServer para trackers/repositórios/updater/plugins; WorkManager test para workers.
- Gate por tarefa/marco: `systemd-run --user --scope --quiet -p MemoryMax=6G -p MemorySwapMax=0
  flock -w 1200 /tmp/claude-1000/gradle-build.lock ./gradlew ktlintFormat quality unitTest
  --build-cache --max-workers=2`, com exit 0 e as variáveis
  `JAVA_HOME`/`ANDROID_HOME`/`GRADLE_USER_HOME` do ambiente; encerrar ao fim somente daemons/workers
  próprios (por linha de comando e início, ou `python3 /tmp/opencode/kill-tachi-gradle.py`).
  `checkComposeStability -Ptachi.composeReports=true` roda em comando separado, nunca junto com
  `unitTest`; `:app:assembleDebug` quando a tarefa gerar mudança instalável para o aparelho.
- Toda tarefa de UI tem roteiro de aparelho no Moto G53 (`phone -s moto`), sem `adb` direto;
  captura/observação e `phone -s moto unlock` ao final; registrar comandos/resultados no journal.
  Marcar `TODO.md` só com essa evidência.
- Testes de acessibilidade: TalkBack básico, font scale 1,3/2,0, claro/escuro/AMOLED, rotação;
  testes de desempenho (macrobenchmark/baseline) nos marcos onde houver mudança de partida/rolagem.

### 10.4 Desempenho

- Manter os limites já entregues (cache de páginas/texto, prefetch por origem, leitura de EPUB sob
  demanda, limite de contexto JS, decode de CBZ/EPUB limitado, cache de layout novel limitado por
  memória). Imagens de capa com Coil em tamanho adequado; listas com chaves estáveis e sem trabalho
  pesado no main thread; operações de banco em IO dispatcher injetado.
- Baseline profile e macrobenchmarks: gerar/atualizar antes de release ou após mudança relevante de
  partida/rolagem, em commit `perf(...)` com números em `docs/performance.md` (mesmo
  aparelho/condições anteriores). Metas J2K da branch novel (30 mil caracteres parse/primeiro
  quadro, cache de layout limitado) são referência, não promessa; medir e registrar.

## 11. Fases e critérios de saída

Cada fase roda em branch a partir de `next` e só termina no marco integrado. Caminhos de
documentação: `CHANGELOG.md` em `Unreleased` (Added/Changed/Fixed/Technical),
`docs/j2k-divergences.md` para cada divergência (D-71+), `.agents/docs/TODO.md` e journal.

- **Fase A — Fundação:** `A1`–`A7`; marco `A8`. Critério: schema v4/migração, preferências J2K
  completas, backup total, importador de banco v29/v30, tema/componentes e shell sem Start com
  importação legada. Gate + Moto G53 (abertura na aba configurada, tema, diálogo com banco legado
  semeado).
- **Fase B — Biblioteca e histórico:** `B1`–`B5`; marco `B6`. Critério: Biblioteca completa,
  categorias, filtros, seleção em massa, Recentes/Histórico/Atualizações, worker de
  update/notificações, snapshots e aparelho (criar/editar categorias, atualizar fonte fake/real,
  abrir histórico/recentes).
- **Fase C — Detalhes, leitores e downloads:** `C1`–`C8`; marco `C9`. Critério: Entry completo,
  leitor mangá e novel (todos os modos/ferramentas da branch), EPUB local/livro-quadrinho,
  exportação EPUB, fila de downloads e offline; testes de parser/renderização/backup; aparelho com
  CBZ/EPUB/HTML local e fonte remota/plugin real apropriada.
- **Fase D — Navegar, extensões, migração e merge:** `D1`–`D7`; marco `D8`. Critério: Navegar
  fontes/global/local SAF (incluindo `LocalFoldersRoute` com árvore SAF e fallback `files/local`),
  extensões/plugins/repos, Shizuku, migração por obra/lote e `MergedSource`, WebView/sessão;
  aparelho com fonte pública e pasta SAF.
- **Fase E — Configurações, backup, trackers e segurança:** `E1`–`E8`; marco `E9`. Critério: todas
  as telas de Configurações com busca/reset, backup/restauração/automático, bloqueio/incógnito, nove
  trackers (+ serviços aprimorados) com fake servers e UI de tracking; aparelho cobre settings,
  backup real, lock.
- **Fase F — Extras e fechamento:** `F1`–`F4`; marco `F5`. Critério: Mais/Sobre/Estatísticas,
  widgets/atalhos/deep links, updater, auditoria final de acessibilidade/desempenho/baseline e
  checklist de paridade; aparelho com validação final e documentação completa.

## 12. Adiado e perguntas abertas

### 12.1 Adiado

- Firebase Analytics/Crashlytics (excluído).
- Fases futuras de `feat/novel-support:docs/novel-extensions-plan.md` (perfil CSS avançado, editor
  de CSS/JS/regras do usuário, fases de recursos offline/a11y ainda não codificadas na branch) —
  registrar como spec futura se o owner pedir.
- Traduções para os outros 73 locales; apenas inglês e pt-BR.
- Validação real com contas de tracker/Cloudflare e aparelho A54: opcional; testes automatizados
  usam fixtures e servidores falsos. Ativar releases/CI de release fica fora desta migração.
- Fontes externas/arquivos de exemplo privados: usar fixtures sintéticos e fontes/plugins públicos;
  nunca dados reais.

### 12.2 Perguntas abertas

Nenhuma pergunta bloqueante restante após as rodadas de grilling de 2026-12-16. A execução só começa
após a aprovação explícita deste `SPEC.md` e do `.agents/docs/TODO.md` pelo owner; qualquer mudança
de comportamento durante a implementação volta ao owner antes de virar decisão, e dúvidas locais
seguem `AGENTS.md` e os skills.

## 13. Apêndice

### 13.1 Mapa de arquivos J2K de referência

- **Master:**
  `app/src/main/java/eu/kanade/tachiyomi/ui/{library,recents,manga,reader,source,extension,download,migration,more,setting,security,webview}/*`,
  `data/{preference,backup,database,track,download,library,updater,cache}/*`,
  `app/src/main/res/layout|menu|xml|values/*`, `app/src/main/java/eu/kanade/tachiyomi/source/*`,
  `app/src/main/java/eu/kanade/tachiyomi/extension/*`.
- **Novel-support:** adiciona `novel/{document,epub,highlight,plugin,runtime,text}/*`,
  `ui/reader/novel/*`, `ui/library/NovelLibraryController.kt`, `ui/source/ContentTypeFilterItem.kt`,
  `ui/webview/NovelWebSession.kt`, `data/backup/models/BackupHighlight.kt`,
  `data/database/tables/{HighlightTable,NovelPluginStorageTable}.kt`, `docs/novel-support-plan.md` e
  `docs/novel-extensions-plan.md` (plano futuro não implementado), além das alterações de
  `LibraryController`, `MangaDetailsController`, trackers e strings.
- **Backend já entregue:** `.agents/docs/done/SPEC_DONE.md` e código atual dos módulos `core/*`,
  `feature/*`, `source-*`, `app/src/main/kotlin/eu/kanade/tachiyomi/data/*`; não reimplementar
  leitura offline/cache/prefetch/plugins sem necessidade.

### 13.2 Strings e dados legados

- Copiar textos J2K usados em cada tela de `master:app/src/main/res/values/strings.xml` e
  `feat/novel-support:app/src/main/res/values/strings.xml` para `values/strings.xml`; copiar as
  traduções correspondentes de `values-pt-rBR/strings.xml` do J2K; manter strings existentes do
  `next` usadas por backend/notificações. Conflito de nome com texto diferente: a tela migrada usa a
  chave/texto J2K, e a chave antiga do `next` é mantida com prefixo próprio se ainda usada.
- Preferências: copiar nomes/defaults de
  `master:data/preference/{PreferenceKeys.kt,PreferencesHelper.kt}` e `feat/novel-support`
  (incluindo chaves inline `novel_*`, `recents_content_type`, `novels_tab`, `novel_plugin_repos`,
  `extension_repos`, `disabled_repos`, `extension_repo_metadata`, `app_language`, etc.). Conversões
  de backup do J2K: `library_sorting_mode` int ↔ string serializada, chaves Long do Mihon para Int
  do J2K e `extension_installer` String ↔ Int.
- Banco legado: `tachiyomi.db` v29/v30; tabelas `mangas`, `chapters`, `categories`,
  `mangas_categories`, `history`, `manga_sync`, `merged_manga`, `highlights` (v30),
  `novel_plugin_storage` (v30), `search_metadata`. A importação mapeia os campos usados pelo app
  novo e relata o restante como ignorado; IDs de fonte e URLs são preservados.

### 13.3 Critério de pronto global

- Todos os itens `A1`–`F4` verificados no `.agents/docs/TODO.md`; todos os marcos `A8`–`F5`
  integrados em `next`.
- Gate final completo sem falhas; testes JVM/Robolectric/Roborazzi verdes;
  `verifyMainTachiDatabaseMigration` verde; sem warnings de Compose stability nos composables novos;
  `CHANGELOG.md`, `docs/j2k-divergences.md`, `TODO.md` e journals atualizados; Moto G53 com
  evidência de leitura mangá/novel, biblioteca, downloads, backup, configurações, trackers fake e
  widgets/atalhos; `docs/performance.md` atualizado com as medições feitas.
