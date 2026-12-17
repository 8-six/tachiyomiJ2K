# Continuação da migração J2K → Tachi

Atualizado em 2026-12-16, após a interrupção dos subagents B2b, B4 e C1 a pedido do owner.

Este documento registra o estado das frentes interrompidas e o caminho de retomada. As regras
completas de engenharia, arquitetura, testes, commits e subagents estão em `AGENTS.md`; o contexto
para uma máquina nova (URLs, fontes J2K, ambiente e comandos) está em `SPEC.md` §0.1. A fonte de
verdade do progresso é `TODO.md`.

## Repositório e fontes

- Tachi: clone `https://github.com/8-six/tachiyomiJ2K.git` e trabalhe no branch `next`; PRs apontam
  para `next`.
- Referência J2K (somente leitura) está no mesmo remoto: `master` em `0378bb1e7` (J2K estável) e
  `feat/novel-support` em `b4069e6d2` (25 commits de novel/plugins/leitor); URLs em `SPEC.md` §0.
  Onde `master` e `feat/novel-support` divergirem em novel, `feat/novel-support` vence.
- Documentos públicos: `AGENTS.md`, `SPEC.md` (incluindo §0.1), `TODO.md`,
  `docs/j2k-divergences.md`, `CHANGELOG.md`, este arquivo. `.agents/docs/` é local, ignorado pelo
  Git e nunca deve ser commitado.
- Skills ficam em `.agents/skills/`; carregue as correspondentes antes de escrever ou revisar.

## Estado publicado em `origin/next`

Até o commit `07fa143fa` (`docs: publish spec and todo at project root`), `origin/next` contém:

| Entrega                                                 | Commits e integração                                |
| ------------------------------------------------------- | --------------------------------------------------- |
| Fase A (A1–A9 e marco A8)                               | `d0e861f2c` (Fase A publicada)                      |
| B1 + B2a (Biblioteca: domínio e estado/ViewModel)       | B1 `b24edeeaf`, B2a `c73d72a5c`; merge `af60dabb6`  |
| C6a + C6b (Downloads: motor/fila e worker/notificações) | C6a `04f52bcac`, C6b `aaed5c082`; merge `89f7dc871` |
| SPEC/TODO públicos e onboarding                         | `07fa143fa`                                         |

O commit deste handoff foi publicado em seguida em `origin/next` (`git log -1 origin/next`).

Gate integrado verificado em `next` em 2026-12-16:

- `./gradlew ktlintFormat quality unitTest --build-cache --max-workers=3`: exit 0; 1701 testes, 0
  falhas, 0 erros, 1 skip pré-existente (`/tmp/opencode/b-integration-gate.log`).
- `./gradlew checkComposeStability -Ptachi.composeReports=true`: exit 0
  (`/tmp/opencode/b-integration-stability.log`).
- `./gradlew :app:assembleDebug`: exit 0 (`/tmp/opencode/b-integration-assemble.log`).
- Hook `pre-push` (`quality unitTest`) passou no push para `origin/next`.

`TODO.md` marca A1–A8, B1 e C6 como `verificado`. A Fase B está aberta: B2 (B2a publicado; B2b
interrompida), B4 interrompida, B3/B5/B6 pendentes. C1 está em execução (implementação local
concluída, sem revisão/commit). Marcos publicados: A8; próximos marcos: B6, C9, D8, E9, F5.

## Subagents interrompidos em 2026-12-16

Os subagents de B2b, B4 e C1, e o revisor de contexto limpo da C1, foram interrompidos a pedido do
owner. Nenhum deixou commit, push ou relatório final. Os daemons/processos de build remanescentes
desses worktrees foram encerrados. As alterações abaixo estão **não commitadas** e existem apenas
nos worktrees locais da máquina original (ao lado do checkout principal); não estão em `origin/next`
e não haverá como acessá-las em outro computador sem transferir os arquivos/worktrees. Se não for
possível reutilizar a máquina original, reimplemente a partir de `TODO.md`, `SPEC.md`, das regras e
dos detalhes abaixo.

Briefs e logs originais (locais, fora do Git; só na máquina original):
`/tmp/opencode/{b2b,b4,c1}-brief.md`, `/tmp/opencode/b2b-*.log`, `/tmp/opencode/b4-*.log`,
`/tmp/opencode/c1-*.log`.

### B2b — UI completa da Biblioteca (interrompida)

> Atualização de 2026-12-17: a B2b foi refeita em `feat/complete-migration` (PR #1) a partir de
> `next`, sem o worktree original. O estado atual está em `TODO.md` (B2); o texto abaixo descreve só
> o worktree interrompido e fica como histórico.

- **Worktree/branch/base:** worktree `../tachi-next-phase-b-library`, branch `feat/phase-b-library`,
  HEAD `c73d72a5c` (B1+B2a).
- **Estado local:** 13 modificados, 1 removido (`feature/library/.../state/LibraryRow.kt`) e 15
  entradas não rastreadas (12 novos Kotlin em `feature/library/.../components/` e `overlays/`, 4
  drawables em `res/drawable/`, `LibrarySheetsTest.kt` e `LibraryTestSupport.kt`). O diff rastreado
  tem 14 arquivos e +1551/−282 linhas; toca `feature/library` (tela, componentes, sheets,
  estado/eventos/ViewModel, strings EN/pt-BR, testes) e `app/.../TachiNavDisplay.kt`.
- **O que existe até parar:** reescrita da `LibraryScreen`/`LibraryContent` com faixa de categorias,
  controles, busca/histórico/sugestões, sheets de filtro e ordenação/exibição, seções recolhíveis,
  grade/lista/escalonada, capas customizadas carregadas pelo loader, selos, contagem,
  drag/reordenação manual, pull-to-refresh, estados vazio/erro/carregando/sem resultados, CTA para
  Navegar e status de importação; `LibraryRoute.kind` e `BrowseRoute` ligados em `TachiNavDisplay`;
  `LibraryRow` legado removido; strings e testes Compose expandidos; novos testes de screenshot
  nomeados (`libraryAmoled`, `libraryFontScale13`, `libraryFontScale20`, `libraryPortuguese`).
- **Última verificação:** `:feature:library:quality` verde em 2026-12-16 16:36
  (`/tmp/opencode/b2b-quality-library6.log`, após corrigir dois erros de lint Compose nos
  modificadores de `LibraryEntryCard.kt`/`LibrarySectionHeader.kt`). `:feature:library:unitTest`
  passou com 79 testes, 0 falhas às 16:26 (`/tmp/opencode/b2b-unit-iteration3.log`), mas não foi
  reexecutado depois das edições de lint das 16:35. Só existem os dois baselines antigos
  `libraryLight.png`/`libraryDark.png` (13:02) em `feature/library/src/test/screenshots`; os
  baselines novos (claro/escuro/AMOLED/font scale 1,3/2,0/pt-BR) não foram gravados.
- **Não verificado/restante:** reexecutar `:feature:library:unitTest` após as últimas edições;
  gravar e verificar os PNGs de Roborazzi; rodar `:app:ktlintFormat :app:quality :app:unitTest` (a
  navegação do app mudou); adicionar entrada no `CHANGELOG.md` e divergências D-101+ em
  `docs/j2k-divergences.md` (ainda não alterados); revisão de contexto limpo (`APROVAR`) antes do
  commit; validação no Moto G53 (abrir Biblioteca, rolar, alternar categoria,
  buscar/filtrar/ordenar, testar tema/fonte) com registro no journal e `phone -s moto unlock`;
  commit na branch e gate integrado antes de integrar em `next`.

### B4 — Recentes, Histórico e Atualizações (interrompida)

> Atualização de 2026-12-17: a B4 foi refeita em `feat/complete-migration` (PR #1) a partir de
> `next`, sem o worktree original. O estado atual está em `TODO.md` (B4); o texto abaixo descreve só
> o worktree interrompido e fica como histórico.

- **Worktree/branch/base:** worktree `../tachi-next-phase-b-recents`, branch `feat/phase-b-recents`,
  HEAD `aaed5c082` (B1+C6).
- **Estado local:** 7 modificados, 3 removidos (placeholders do app `HistoryScreen.kt`,
  `RecentsScreen.kt`, `UpdatesScreen.kt`) e 7 entradas não rastreadas: `feature/recents/` (novo
  módulo: 42 arquivos, 39 Kotlin, 4069 linhas em `src`), 5 arquivos novos em `core/data`
  (`RecentsChapter.kt`, `RecentsHistoryEntry.kt`, `RecentsRepository.kt`, `RecentsSnapshot.kt`,
  `RecentsWork.kt`, 149 linhas) e `core/data/src/test/.../RecentsRepositoryTest.kt` (283 linhas,
  ainda não executado). Modificados: `AGENTS.md`, `app/build.gradle.kts`, `settings.gradle.kts`,
  `HistoryRepository.kt`, `Library.sq` (somente queries SELECT/DELETE, sem mudança de schema) e
  navegação/testes do app (`TachiNavDisplay.kt`, `TachiNavDisplayTestSupport.kt`).
- **O que existe até parar:** módulo `:feature:recents` com telas/conteúdos de Recentes, Histórico e
  Atualizações, componentes, estado/reducers/ViewModels/preferências, bindings/grafo Metro,
  dispatcher de IO, provedores de estado de download e strings EN/pt-BR; repositório de recentes em
  `:core:data`; rotas ligadas em `TachiNavDisplay` com abertura de obra/capítulo/leitor;
  placeholders removidos do app.
- **Última verificação:** `:feature:recents:compileDebugKotlin` verde em 2026-12-16 16:34
  (`/tmp/opencode/b4-feature-compile3.log`), depois de corrigir o `when` exaustivo (`EntryDeleted`)
  e warnings `-Werror` em `OptionsSheet.kt`, `HistoryContent.kt` e nos três ViewModels. Não há
  testes do módulo `feature/recents` criados/executados e o `RecentsRepositoryTest` não foi rodado.
  Nada de quality/unitTest, Roborazzi, `CHANGELOG.md` ou divergências D-131+ foi feito.
- **Não verificado/restante:** rodar `RecentsRepositoryTest` e `:core:data:quality
  :core:data:unitTest`; `:core:database:quality :core:database:unitTest` e verificação de migração
  (a mudança em `Library.sq` é só de queries, sem schema novo); quality, unitTest e testes
  Compose/Robolectric do `:feature:recents`; baselines Roborazzi e estados visuais das três telas;
  `:app:ktlintFormat :app:quality :app:unitTest`; `CHANGELOG.md` e divergências D-131+; revisão de
  contexto limpo, commit, validação no Moto G53 (abre Recentes/Histórico/Atualizações, alterna
  filtros, remove item) e gate integrado. B5 (`LibraryUpdateJob`, notificações e auto-download)
  continua fora do escopo desta fatia.

### B3 — Seleção em massa, categorias, edição e capa

> Atualização de 2026-12-17: a B3 foi feita em `feat/complete-migration` (PR #1). O estado e o que
> falta estão na entrada B3 do `TODO.md`. A capa customizada fica em `work_custom_info.cover` (até 4
> MiB) e chega às telas pelo `CoverImageLoader` de `:core:ui`, com a chave de cache
> `custom_cover:<fonte>:<caminho>:<tamanho>`; o app registra o carregador em `App.newImageLoader`. A
> remoção em massa apaga os downloads ao fechar o aviso de desfazer, ou pelo escopo da aplicação
> quando a biblioteca é destruída antes disso.

### C1 — `:core:novel` (implementação concluída; revisão interrompida)

- **Worktree/branch/base:** worktree `../tachi-next-phase-c-novel`, branch `feat/phase-c-novel`,
  HEAD `d0e861f2c` (Fase A; sem as integrações B/C6).
- **Estado local:** 66 arquivos Kotlin novos em `core/novel/src/main` (5526 linhas), 16 arquivos de
  teste (2695 linhas), `core/novel/build.gradle.kts`, remoção de `core/novel/.gitkeep`,
  `settings.gradle.kts`, `AGENTS.md` (linha do módulo), `CHANGELOG.md` e `docs/j2k-divergences.md`
  com D-121..D-124. Nenhum outro módulo, schema ou migração foi alterado.
- **O que foi implementado:** módulo JVM puro `:core:novel` cobrindo documento/parser (blocos,
  inline, ruby, vertical, tabelas, imagens, HTML malformado/limites), busca/seleção/bionic/vertical,
  destaques (Markdown e repositório sobre a tabela `highlight`), EPUB (leitura sob demanda,
  `LocalEpubBooks`, fontes, CSS, writer EPUB 3, exporter), `NovelChapterFiles` sobre
  `DownloadStorage`/`DownloadPath` e `NovelMemoryCache` LRU por peso. APIs públicas para C2/C4/C8
  estão em `NovelDocumentSource`, `HtmlDocumentSource`, `NovelDocumentRepository`,
  `NovelChapterDocument`, `NovelChapterParser`, `NovelTextSearch`, `NovelSelection`, `NovelBionic`,
  `NovelVerticalText`, `NovelTableColumns`, `NovelEpub`/`LocalEpubBooks`/
  `NovelEpubFonts`/`NovelCss`/`NovelEpubWriter`/`NovelEpubExporter`,
  `NovelHighlight`/`NovelHighlightMarkdown`/`NovelHighlightRepository`, `NovelChapterFiles` e
  `NovelMemoryCache`; decisões registradas em D-121..D-124.
- **Verificação:** `./gradlew :core:novel:ktlintFormat :core:novel:quality :core:novel:unitTest
  --build-cache --max-workers=3` → BUILD SUCCESSFUL em 13s (`/tmp/opencode/c1-final.log`); 108
  testes, 0 falhas, 0 erros, 0 ignorados; `dprint check CHANGELOG.md docs/j2k-divergences.md` e `git
  diff --check` exit 0; sem imports `android.*`/`androidx.*` no módulo/testes e sem `!!` em `src`.
- **Riscos/limitações registradas pelo implementador:** `NovelImageRequests` e `NovelAutoScroll` não
  foram portados (dependem de UI/`NetworkHelper`/Injekt/OkHttp; ficam para a UI/C2/C4/C8);
  `NovelSourceException` substitui `NovelPluginException`; `NovelHighlightColors` não carrega
  strings localizadas (a UI mapeia); exportação via SAF fica em C8 (`NovelEpubExporter` recebe
  `OutputStream`/storage); arquivos grandes portados do J2K mantêm estrutura e supressões detekt
  justificadas; C2/C4/C8 precisam adaptar `SChapter`/exceções para `chapterPath` e
  `NovelSourceException` e implementar o cliente de imagens com headers/redirect e URIs de recursos
  do WebView.
- **Revisão interrompida:** o revisor de contexto limpo foi cancelado antes de devolver achados ou
  veredito; não há `APROVAR`, commit ou merge. **Próximo passo:** revisar em contexto limpo contra
  `SPEC.md` §4.5.2/§6.3/§9.1, `TODO.md` C1, D-121..D-124 e paridade com
  `feat/novel-support:novel/*`; corrigir achados; commitar na branch (reconciliar com `next`, que já
  tem B1/C6/B2a); rodar gate/merge e só então marcar C1 `verificado`. Se o worktree não estiver
  disponível, reimplementar a partir de `TODO.md`/`SPEC.md` (o resumo acima serve de mapa de APIs).

## Próximos passos

1. Retomar as frentes interrompidas (máximo 3 subagents, um escritor por worktree, revisor de
   contexto limpo antes de cada commit; não commite `.agents/docs/`). Se estiver em outra máquina,
   crie worktrees a partir de `origin/next` e refaça as partes parciais conforme acima.
2. Fechar B2b e B4 com testes/baselines/docs/revisão/validação em aparelho e integrar em `next`; em
   paralelo, concluir a revisão e o commit da C1. Depois seguir a ordem do `TODO.md`: B3 (seleção em
   massa/categorias/edição/capa), B5 (worker/notificações/auto-download) e B6 (marco da Fase B). C1
   desbloqueia C2 (detalhes), C4 (leitor de novel) e C8 (exportação/offline).
3. Para cada fatia: branch/worktree a partir de `origin/next`, skills aplicáveis, testes
   direcionados, quality/unitTest do módulo e afetados, gate integrado (`ktlintFormat quality
   unitTest`, `checkComposeStability -Ptachi.composeReports=true`, `:app:assembleDebug`), docs
   (`CHANGELOG.md`, `docs/j2k-divergences.md`, `TODO.md`) e journal local. IDs novos de divergência:
   confira o maior D existente antes de reservar; faixas já citadas: D-86..D-92 (C6), D-96..D-100
   (B2a), D-121..D-124 (C1, local), B2b D-101+, B4 D-131+.
4. UI: grave/verifique baselines Roborazzi e valide no Moto G53 usando `phone -s moto` (nunca `adb`
   direto), registre evidência no journal e termine com `phone -s moto unlock`. Nunca use
   contas/tokens reais.
5. Push em `next` só com gate verde e autorização explícita do owner registrada em `TODO.md` ou
   journal. Commits seguem `AGENTS.md` (Conventional Commits, assunto imperativo/minúsculo/≤72
   caracteres, sem corpo nem `Co-authored-by`, identidade do owner). Encerre daemons/processos de
   build próprios antes de encerrar a sessão.
