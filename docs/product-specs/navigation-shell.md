---
id: navigation-shell
type: spec
status: active
scope: app
updated: 2026-12-18
---

# Estrutura, navegação, shell e importação legada

Cobre o antigo §2 (Estrutura e navegação: §2.1 e §2.2) e o §4.1 (Shell e importação legada). Os
módulos e a direção de dependência (§2.3) estão em
[modules-and-dependencies.md](modules-and-dependencies.md).

## Behavior

### Destinos (§2.1)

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
| `FilteredLibraryRoute(title, …)`                                                | Biblioteca filtrada                        | F                      |
| `WebViewRoute(url, originSourceId?, pluginId?, flow)`                           | Login/Cloudflare/WebView manual            | D (existente ampliado) |

### Shell principal (§2.2)

- **Telefone retrato:** `Scaffold` com barra superior específica da tela, `NavigationBar` inferior
  com Biblioteca, Novel (condicional), Recentes e Navegar; a barra inferior some ao rolar para baixo
  quando `hide_bottom_nav_on_scroll` estiver ligada e volta ao rolar para cima.
- **Tablet/paisagem e telas largas:** `NavigationRail`/trilho expansível no lado esquerdo, com os
  mesmos destinos mais Configurações. Recolhido tem um só item Recentes, que abre a última visão
  escolhida (`recents_view_type`); expandido lista as visões (Agrupado, Todos, Histórico,
  Atualizações, Próximos). O modo e o alinhamento seguem `side_nav_mode` e
  `pref_side_nav_icon_alignment` do J2K.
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

### Shell e importação legada (§4.1)

- **MainScreen:** mostra o destino de `starting_tab`; aplica tema, fonte e orientação; observa
  `novels_tab`; barra inferior/trilho; snackbar de erros globais; `LockGate` de segurança quando
  `use_biometrics`/`lock_after` exigirem.
- **LegacyImportDialog:** estados `Checking`, `Available(counts)`, `Importing(progress)`,
  `Done(report)`, `Failed(message)` e `Dismissed`. Os textos novos obrigatórios estão em Acceptance
  criteria.
  - "Agora não" fecha e não volta a perguntar na mesma instalação; a ação manual continua em
    Configurações → Avançado.

A lógica de importação do banco legado (`tachiyomi.db` v29/v30) está em
[backup-restore.md](backup-restore.md) (§6.5).

## Edge cases

### Erro de banco (§4.1)

- **Erro de banco:** se `tachiyomi.db` estiver bloqueado, corrompido ou com versão >30, o diálogo
  mostra o motivo e mantém a biblioteca nova; o arquivo legado não é alterado.

### Outros casos

- Aba Novel que some com a raiz de Novel aberta: volta para Biblioteca (regra em `MainViewModel`,
  acima).
- Instalação nova sem a chave `starting_tab`: o padrão é Biblioteca (acima).

## Acceptance criteria

### Textos novos obrigatórios do LegacyImportDialog (§4.1)

Textos novos obrigatórios:

- EN: título `Import TachiyomiJ2K library?`; corpo `Found %1$d entries and %2$d categories in
  tachiyomi.db. The old database stays untouched.`; ações `Import`, `Not now`; progresso `Importing
  library…`; sucesso `Imported %1$d entries, %2$d chapters and %3$d ignored items.`; falha `Import
  failed: %1$s`.
- pt-BR: `Importar biblioteca do TachiyomiJ2K?`; `Encontramos %1$d obras e %2$d categorias em
  tachiyomi.db. O banco antigo não será alterado.`; `Importar`, `Agora não`; `Importando
  biblioteca…`; `Importadas %1$d obras, %2$d capítulos e %3$d itens ignorados.`; `Falha ao importar:
  %1$s`.

O critério de saída da Fase A (shell sem Start com importação legada, abertura na aba configurada,
diálogo com banco legado semeado) está em [quality-and-closing.md](quality-and-closing.md) (§11).

## Differences from J2K

- Não existe mais `StartRoute`/`StartScreen`: a tela inicial vem de `starting_tab` (§2.1).
- O `LegacyImportDialog` e a importação de `tachiyomi.db` não existem no J2K; são o caminho de
  entrada de quem vem do J2K.
- Demais divergências: `docs/references/j2k-divergences.md`.
