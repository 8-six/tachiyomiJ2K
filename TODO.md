# TODO: migração completa da UI e recursos do TachiyomiJ2K

Spec: [SPEC.md](SPEC.md). Este arquivo é a fonte de verdade do progresso da PR #1
(`feat/complete-migration` → `next`). Refeito em 2026-12-17 a pedido do owner: o plano antigo por
fases (A1–F5, com marcos) virou blocos por módulo, que fecham inteiros e entram na PR um a um. A
ordem das fases não importa; vale o que deixa a SPEC pronta mais rápido. O escopo e a evidência das
tarefas antigas continuam no apêndice, como referência.

## Como o trabalho anda

- **Bloco:** um pedaço da SPEC num módulo (ou num grupo pequeno de módulos), do tamanho de uma
  rodada de ajudante. Fecha inteiro: código, testes JVM/Compose/Roborazzi, strings EN e pt-BR,
  `CHANGELOG.md` e `docs/j2k-divergences.md` quando houver.
- **Estados:** `pendente`, `em curso`, `pronto` (gate local exit 0 e CI da PR verde no commit que o
  fecha). A validação no Moto G53 de todos os blocos fica junta no bloco `Q2`, por decisão do owner
  (2026-12-17, ao fechar B6 só com o CI); ela não segura nenhum outro bloco.
- **Prioridade:** 1) blocos já adiantados em branch local; 2) restos de tarefas meio feitas na
  PR; 3) o resto, em qualquer ordem, pela trilha livre; 4) `Q1` e `Q2` por último.
- **Trilhas:** blocos da mesma trilha mexem nos mesmos módulos e rodam um de cada vez; trilhas
  diferentes rodam em paralelo sem conflito. No máximo 3 ajudantes ao mesmo tempo, cada um em
  `/home/claude/wt/<bloco>` no branch `wip/<bloco>`, com as regras de `/home/claude/wt/RULES.md`.
- **Tempo por ajudante:** cerca de 35 minutos. Ao fim, o ajudante commita o que fechou e relata o
  que falta; a sessão principal integra o que voltou no mesmo turno e envia. O que sobrar vira um
  bloco novo logo abaixo, em vez de deixar o bloco aberto pela metade.
- **Envio:** só a sessão principal integra (cherry-pick), roda o gate dos módulos tocados e o do
  app, commita (Conventional Commits, só assunto) e faz push na PR a cada bloco. Nada vai para
  `next` sem pedido explícito do owner.
- **Contagem para o owner:** unidades prontas sobre o total (tabela abaixo). As 18 tarefas antigas
  verificadas e as partes antigas já prontas contam como unidades feitas.

## Feito (96 unidades)

| Unidade | O que cobre                                                                                                                               | Estado                   |
| ------- | ----------------------------------------------------------------------------------------------------------------------------------------- | ------------------------ |
| A1–A9   | Fundação: schema, preferências, tema, backup, importador legado, shell, ordem manual                                                      | verificado               |
| B1–B6   | Biblioteca, seleção em massa, Recentes/Histórico/Atualizações, worker de atualização                                                      | verificado (CI)          |
| C1      | `:core:novel`: documento, parser, EPUB, destaques, busca, exportação                                                                      | verificado               |
| C6      | Downloads: fila persistente, worker, políticas, notificações                                                                              | verificado               |
| E1      | `:core:track`: nove trackers, serviços aprimorados, OAuth                                                                                 | verificado               |
| C7      | Tela da fila de downloads e armazenamento                                                                                                 | pronto                   |
| D1      | Navegar: lista de fontes, configuração, pastas locais SAF                                                                                 | pronto                   |
| D2      | Navegar dentro da fonte e filtros                                                                                                         | pronto                   |
| D3      | Busca global                                                                                                                              | pronto                   |
| D4      | Extensões, plugins LNReader, detalhes e repositórios                                                                                      | pronto                   |
| D5      | Modo Shizuku de instalação e seletor                                                                                                      | pronto                   |
| C2-abc  | Detalhes: capítulos, cabeçalho J2K, seleção em massa                                                                                      | pronto                   |
| C3-a    | Leitor de mangá: modos, barras, toques, teclas, transições                                                                                | pronto                   |
| C4-a    | Leitor de novel: três modos, janela de capítulos, painel de ajustes                                                                       | pronto                   |
| E2-a    | Tracking: sheet nos Detalhes e Configurações > Tracking                                                                                   | pronto                   |
| S1      | Configurações: principal, busca, restaurar padrão, Geral e Aparência                                                                      | pronto                   |
| T1      | Sincronização automática de trackers ao ler, marcar lido e atualizar                                                                      | pronto                   |
| N1      | Migração por obra e em lote, com flags, confirmação e relatório                                                                           | pronto                   |
| R1      | Leitor mangá: página dupla, divisão, inversão, corte de bordas, escala e zoom no paginado                                                 | pronto                   |
| R4      | Leitor novel: seleção, destaques e notas, lista e Markdown, busca, sumário de capítulos                                                   | pronto                   |
| M1      | Sugestões nos Detalhes pela própria fonte da obra, com Retry                                                                              | pronto                   |
| R2      | Leitor mangá: brilho, filtro de cor e modos de mistura, cinza, inversão, HDR                                                              | pronto                   |
| T2      | Trackers: chaves e tela de detalhes do tracker (sync, capa, tags e títulos)                                                               | pronto                   |
| R3      | Leitor mangá: auto-scroll, auto-flip e flash na troca de página                                                                           | pronto                   |
| R5      | Leitor novel: estilos, imagens, links, notas, ruby e tabelas                                                                              | pronto                   |
| S2      | Configurações > Biblioteca: categorias e atualização global                                                                               | pronto                   |
| R5b     | Leitor novel: capítulo em HTML formatado, progresso e destaques antigos mantidos                                                          | pronto                   |
| R1b     | Leitor mangá: webtoon com divisão e corte, margens e espaço, slider por página dupla                                                      | pronto                   |
| S3      | Configurações > Leitor (mangá): os padrões do leitor do J2K                                                                               | pronto                   |
| N2      | Fonte mesclada no backend: capítulos por prioridade sem duplicar, atualização só dos membros, limpeza                                     | pronto                   |
| R7      | Leitor: imagens de capítulos baixados e de EPUB local offline, sem prefetch na rede offline                                               | pronto                   |
| S4      | Configurações > Leitor: abas Mangá e Novel, padrões do leitor de novel                                                                    | pronto                   |
| R6      | Leitor novel: auto-scroll, biônico, hifenização e teclas de volume das Config.                                                            | pronto                   |
| N3      | Mesclar pela busca nos Detalhes, folha de fontes mescladas, desfazer mescla                                                               | pronto                   |
| S5      | Configurações > Downloads, e Navegar ampliado                                                                                             | pronto                   |
| X1      | Telas Mais, Sobre e Estatísticas com gráficos (ligação no app em U1)                                                                      | pronto                   |
| R7b     | Erros tipados com Tentar de novo nos dois leitores; script de leitura dos plugins                                                         | pronto                   |
| N2b     | Ler e baixar capítulos mesclados pelo membro, progresso ao mesclar e desfazer                                                             | pronto                   |
| R9      | EPUB local abre no leitor de novel: a fonte local marca livros como novel, EPUB curto só de texto conta como livro                        | pronto                   |
| S6      | Backup: criar com as opções do J2K, restaurar com relatório de ignorados, backup automático com retenção                                  | pronto                   |
| U1      | Config. na ordem e grupos do J2K com Segurança e Sobre; menu ⋮ da Biblioteca do J2K; Estatísticas e Sobre no app                          | pronto                   |
| U2      | Cabeçalho da Biblioteca com título grande do J2K e barra só de busca quando o título grande está desligado                                | pronto                   |
| N4      | Tela de WebView do J2K com voltar, avançar, progresso, erro, abrir no navegador, copiar link e limpar dados do site                       | pronto                   |
| R9b     | EPUBs locais já salvos como mangá passam a novel ao abrir o app, mantendo capítulos, lidos, histórico, tracking e categorias              | pronto                   |
| U2b     | Migração em Navegar: fontes com obras na biblioteca e contagem, ordem do J2K, migrar uma obra ou todas                                    | pronto                   |
| U3      | Buscar duplicados, lojas de extensões, revogar confiança e atualizações do app nas Config.                                                | pronto                   |
| S7      | Bloqueio com biometria e tempo de inatividade, tela segura do J2K, volta para a mesma tela ao desbloquear                                 | pronto                   |
| N4b     | Leitor mostra erro de Cloudflare e de login com Abrir no WebView; detector tipado no :core:network                                        | pronto                   |
| N4c     | Abrir no WebView nos erros de Cloudflare e login dos leitores, repetir uma vez ao voltar, sessão de plugin salva, limpar dados da WebView | pronto                   |
| R8      | Ler obra local como livro ou quadrinho, com o tipo travado; nomes de imagem seguros no EPUB exportado                                     | pronto                   |
| S5b     | Selo de duplicado em Navegar e na busca global; obras da biblioteca escondidas também na busca global                                     | pronto                   |
| X2      | Atalhos do launcher e intents do J2K (Biblioteca, Recentes, Navegar, obra, fonte, busca) abrindo a tela certa, também a frio              | pronto                   |
| U1b     | Menu ⋮ do J2K em Recentes e Navegar, data da build no Sobre, contagem de lojas, capturas da tela de duplicados                            | pronto                   |
| R8b     | Exportar EPUB dos baixados pelos Detalhes (capítulos, SAF, progresso); "ler como" só para EPUB; tipo travado mantido ao reescanear        | pronto                   |
| R7c     | EPUB baixado com HTML e imagens, até 2 livros abertos em cache, scripts de leitor dos plugins já instalados                               | pronto                   |
| S5c     | Remover baixados depois de ler nos leitores de mangá e de novel, por posição e categorias                                                 | pronto                   |
| N4d     | Erro de fonte web em Navegar oferece WebView como no J2K, explica Cloudflare e login e repete ao voltar                                   | pronto                   |
| X2b     | Widget Glance de atualizações do J2K com estado bloqueado, atualizado depois da biblioteca                                                | pronto                   |
| U2c     | Título pequeno do J2K quando o cabeçalho grande da Biblioteca recolhe; ícones de fonte e capas na migração                                | pronto                   |
| S7b     | Desbloqueio do aparelho antes de mudar "Exigir desbloqueio" e o tempo de bloqueio; incógnito por extensão e por plugin                    | pronto                   |
| X3      | Módulo :updater: releases do fork nos canais estável, beta e nightly, APK por ABI e download verificado                                   | pronto                   |
| S8      | Limpar histórico de obras fora da biblioteca (ClearDatabase do J2K) em Avançado, numa transação só                                        | pronto                   |
| S6b     | Fontes e trackers faltando antes de restaurar, progresso por obra na notificação, pasta gravável no Android 11+                           | pronto                   |
| X3b     | Updater no app: checagem em segundo plano, download com notificação, instalação e "Procurar atualizações" no Sobre, que mostra o commit   | pronto                   |
| S5d     | Baixar adiante nos leitores e "Limpar histórico de busca" em Navegar                                                                      | pronto                   |
| N4e     | Abrir no WebView no erro da busca global e no erro de atualização dos Detalhes, com nova tentativa na volta                               | pronto                   |
| S9      | Avançado: DoH e User-Agent chegam ao cliente de rede; grupos Rede e Atividade em segundo plano                                            | pronto                   |
| S8b     | Limpar cache de capítulos com o tamanho, atualizar capas e dados da biblioteca, busca nas configurações                                   | pronto                   |
| R8c     | Exportar EPUB pela barra de seleção dos Detalhes                                                                                          | integrado, aguardando CI |
| X2c     | Atalho da obra abre o próximo capítulo não lido (Detalhes quando tudo foi lido) e mostra a capa                                           | integrado, aguardando CI |
| U2d     | Fontes órfãs e obsoletas marcadas ORPHANED e listadas primeiro na migração                                                                | integrado, aguardando CI |
| S6c     | Exportar o banco pelo SAF (sem o armazenamento dos plugins)                                                                               | integrado, aguardando CI |
| S10     | Avançado: copiar logs de falha sem dados pessoais, info de debug e de workers                                                             | integrado, aguardando CI |
| S5e     | Downloads simultâneos 1 a 10 e 1 a 15, uso de armazenamento e atualização automática de extensões                                         | integrado, aguardando CI |
| S9b     | Busca das configurações acha DoH, user agent, bateria e Don't kill my app (FlareSolverr retirado a pedido do owner)                       | integrado, aguardando CI |
| R1c     | Zoom no webtoon, afastar páginas largas, pinça e rótulos de página dupla no RTL                                                           | integrado, aguardando CI |
| R2b     | Presets de cor, contraste, nitidez e LUT .cube (nitidez e LUT no Android 13+)                                                             | integrado, aguardando CI |
| R3b     | Toque longo na página: salvar, compartilhar e usar como capa                                                                              | integrado, aguardando CI |
| R4b     | Seleção e destaques no modo paginado, destaques sobrepostos editáveis, título do capítulo no sumário                                      | integrado, aguardando CI |
| R5c     | Imagens com proporção real e zoom, links para capítulos fora da janela, tabelas em grade (escrita vertical foi para R5d)                  | integrado, aguardando CI |
| R6b     | Espaço entre parágrafos, rotação por série, tela cheia, fontes importadas, temas salvos, cache de layout, anônimo e páginas restantes     | integrado, aguardando CI |
| M1b     | Recomendações dos trackers, obras relacionadas, tela de sugestões, chave no painel de ordem e selo "Na biblioteca"                        | integrado, aguardando CI |
| T2b     | Ordem dos trackers e dos títulos, seção do MangaBaka e sincronização de detalhes seguindo os ajustes                                      | integrado, aguardando CI |

## Blocos (13 a fazer)

| Bloco | Trilha        | SPEC            | O que fecha                                                                                                                                     | Ex-tarefa                   | Estado                |
| ----- | ------------- | --------------- | ----------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------- | --------------------- |
| S3b   | Configurações | §4.9            | Linhas que faltam em Leitor: botões inferiores, seekbar vertical, HDR, LUT, salvar páginas separadas                                            | E5b                         | pendente              |
| X1b   | Extras        | §4.11           | Estatísticas detalhadas (por obra, período, gênero e categoria), contagem de baixados, licenças                                                 | F1                          | pendente              |
| R5d   | Leitor novel  | §4.5.2          | Escrita vertical (vertical-rl) com layout próprio; imagens e tabelas também no modo paginado                                                    | R5c                         | pendente              |
| K1    | Contrato      | pedido do owner | AGENTS.md novo (até 150 linhas / 8 KiB): Precedência, Comandos do gate, Mapa dos módulos reais, Invariantes, Roteamento, Paradas; sem CLAUDE.md | novo                        | pendente              |
| K2    | Contrato      | pedido do owner | Skill validate-docs com check_docs.py só de stdlib, modelos (adr, spec, exec-plan) e passo no CI                                                | novo                        | pendente              |
| K3    | Contrato      | pedido do owner | docs/rules: estilo Kotlin, Compose e M3 Expressive, testes, commits, segurança                                                                  | novo                        | pendente              |
| K4    | Contrato      | pedido do owner | docs/product-specs: SPEC.md dividido em um arquivo por recurso, sem perder conteúdo                                                             | novo                        | pendente              |
| K5    | Contrato      | pedido do owner | docs/adr: decisões e divergências do J2K, FlareSolverr fora, escrita vertical                                                                   | novo                        | pendente              |
| K6    | Contrato      | pedido do owner | docs/exec-plans: TODO e continuação em active, tech-debt.md com a fila dos celulares                                                            | novo                        | pendente              |
| K7    | Contrato      | pedido do owner | docs/runbooks e docs/references (mapa de módulos, divergências, referência M3) e docs/README                                                    | novo                        | pendente              |
| K8    | Contrato      | pedido do owner | Skills run-gate, device-test e j2k-parity                                                                                                       | novo                        | pendente              |
| Q1    | Fechamento    | §10             | Acessibilidade, estabilidade Compose, desempenho e baseline                                                                                     | F4                          | pendente (por último) |
| Q2    | Fechamento    | §10.3, §13.3    | Roteiro no Moto G53 de todos os blocos e fechamento da PR                                                                                       | F5 e os aparelhos pendentes | pendente (por último) |

Próximo lote: S3b, X1b, R5d e o contrato de docs e agentes (K1 a K8); depois Q1 e Q2. Correções dos
testes nos celulares ficam numa fila separada até o TODO fechar. FlareSolverr foi retirado a pedido
do owner e não volta (D-238).

## Detalhe dos blocos

Cada bloco segue a seção da SPEC indicada, com a referência J2K em `origin/master` (ou
`origin/feat/novel-support` para novel). Testes pedidos em todo bloco: ViewModel/redutores e lógica
em JVM, Compose content tests e Roborazzi (claro, escuro, pt-BR, fonte 1,3) nas telas novas.

- **T1:** após o fim de um capítulo nos dois leitores e ao marcar lido nos Detalhes ou na
  Biblioteca, atualiza os trackers vinculados quando o número é maior (`track_marked_as_read`,
  `pref_tracking_for_online`, incógnito com a exceção `hasTrackers`); `DelayedTrackingUpdateJob` com
  fila offline e retry; atualização da biblioteca com `Target.TRACKING` e sync de progresso a partir
  dos trackers; erro por serviço nunca bloqueia a leitura.
- **S1:** lista de seções com ícones, busca por título e resumo de todas as seções, marca de valor
  alterado com restaurar padrão; Geral (aba inicial, voltar ao início, data, atalhos, idioma
  en/pt-BR e demais chaves J2K); Aparência (temas claro/escuro do J2K, `night_mode`, AMOLED, `ui_*`,
  `use_large_toolbar`, detalhes, navegação e aba Novel).
- **N1:** `MigrationRoute` e `BatchMigrationRoute`: fonte de destino, busca de candidato, flags
  (capítulos, histórico, tracking D-67, categorias, metadados/capa, downloads), plano com conflitos,
  confirmação, aplicação transacional, reassociação de downloads (D-63) e relatório; entradas nos
  Detalhes e na seleção da Biblioteca.
- **R1–R3:** o que falta do leitor de mangá em §4.5.1 sobre o backend D-64/D-65/D-69/D-70, dividido
  em imagem (R1), cor (R2) e extras (R3); fecha a antiga C3.
- **R4–R6:** o que falta do leitor de novel em §4.5.2 sobre `:core:novel`, dividido em texto e
  destaques (R4), blocos e links (R5) e conforto e leitura (R6); fecha a antiga C4.
- **M1:** sugestões e recomendadas nos Detalhes, como no J2K. O gancho de tracking já existe (E2-a);
  o de fontes mescladas vai em N3 e exportar EPUB em R8.
- **T2:** tela de detalhes do tracker (campos de sync, ordem de metadados, capa) e
  `TrackRecommendations`; fecha a antiga E2.
- **R7:** `ReaderContentLoader`/`OfflineReaderContent` com `content.html` e imagens locais, EPUB por
  spine sob demanda, `NovelReaderScript` com fallback ao HTML, erros de plugin/rede/limite/timeout/
  capítulo vazio em `ReaderError`, prefetch sem rede desnecessária offline.
- **R8:** `NovelEpubExporter` a partir dos Detalhes (SAF, progresso, erro, resultado), EPUB local
  como livro ou quadrinho com `content_type_locked`, leitura offline com fallback online,
  marcar/remover download ao ler conforme as preferências.
- **N2:** `MergedSource` (`MERGED_SOURCE_ID=6969L`), `merged_member`, capítulos agregados por
  prioridade com deduplicação, atualização só dos membros com `get_chapter_updates`, backup e
  restauração de `mergedMembers`, limpeza sem órfãos.
- **N3:** `MergeSearchRoute`, mostrar fontes, reordenar, escolher fonte dos detalhes, alternar
  atualizações e unmerge com confirmação, a partir dos Detalhes.
- **N4:** `WebViewRoute` com barra, progresso, erro e retry, abrir no navegador, copiar link,
  recarregar, limpar dados; sessão de plugin (`NovelWebSession`) com limites e sem log/backup;
  `fetchViaWebview`; login e Cloudflare que repetem a operação uma vez ao voltar.
- **S2–S5:** as seções Biblioteca, Leitor Mangá, Leitor Novel (inclui importar fonte e LUT com
  validação), Downloads e Navegar de §4.9, ligadas às chaves J2K existentes.
- **S6:** criar backup com as flags do J2K, restaurar com relatório de ignorados, exportar banco,
  backup automático (`backup_slots`, pasta `automatic/`, retenção) e aviso de dados sensíveis.
- **S7:** `LockGate` com biometria e `lock_after`, `secure_screen_v2`, `hide_notification_content`,
  incógnito global e por extensão, bloqueio que preserva a rota.
- **S8–S10:** Avançado de §4.15: dados e `ClearDatabase` (S8); rede, DoH, FlareSolverr, user agent,
  bateria e segundo plano (S9); `DebugController`, logs e `WorkerInfoController` (S10).
- **X1:** `:feature:more` com Mais, Sobre (versão, links do fork, licenças) e Estatísticas com
  gráficos Compose.
- **X2:** widget Glance de atualizações com estado bloqueado, atalhos dinâmicos e deep links com
  cold start.
- **X3:** `:updater` com `GITHUB_REPO="8-six/tachiyomiJ2K"`, canais, asset por ABI, diálogo,
  download e instalação, checagem automática; releases do CI continuam desligados.
- **Q1:** auditoria de §10: TalkBack, alvos de 48 dp, fonte 1,3/2,0, contraste, rotação,
  `checkComposeStability`, baseline profile e `docs/performance.md`, paridade de strings e checklist
  §4–§7.
- **Q2:** uma sessão no Moto G53 cobrindo o roteiro de cada bloco de UI (os antigos `Done when`),
  com evidência por bloco; gate final completo; documentação fechada. Publicar em `next` só com
  pedido do owner.

## Apêndice: tarefas antigas A1–F5

Escopo detalhado, `Done when` e evidência das tarefas do plano anterior. Os blocos acima mandam; use
este apêndice para o detalhe de escopo e para o roteiro de aparelho de `Q2`.

### Fase A — Fundação

#### A1 — Schema SQLDelight v4, migração e repositórios

- **Status:** verificado
- **Evidência:** commit `d970d68d1` em `feat/phase-a-foundation`; gate `ktlintFormat quality
  unitTest` exit 0 (`/tmp/opencode/a1-minor-gate-final.log`), `verifyMainTachiDatabaseMigration`
  verde (`/tmp/opencode/a1-minor-verify.log`), 34 testes líquidos novos; revisão `Review` aprovada
  em 2026-12-16; journal `2026-12-16__phase-a.md`.
- **Needs:** —
- **Tipo:** backend
- **Escopo:** `3.sqm` (v3→v4) e schema v4 do §9.1: colunas novas de `work`/`chapter`/`category`,
  tabelas `merged_member`, `highlight`, `novel_plugin_storage`, `search_metadata` e índices; modelos
  SQLDelight, repositórios/consultas em `:core:data` para biblioteca, categorias, capítulos,
  histórico, tracking, merge, destaques, plugin storage, metadados de busca, estatísticas e
  snapshots de backup; `LibraryMigrationTest` de v1/v2/v3 para v4.
- **Done when:** `verifyMigrations` e testes de migração cobrem v1/v2/v3→v4 preservando
  obras/capítulos/categorias/custom info; testes JUnit dos repositórios exercitam as tabelas/índices
  novos; `AGENTS.md`/`settings.gradle.kts` coerentes com módulos; gate exit 0.

#### A2 — Módulo `:core:preferences` e paridade de chaves J2K

- **Status:** verificado
- **Evidência:** commit `a4c79c7d5` em `feat/phase-a-foundation`; `:core:preferences` com 283 chaves
  de paridade, 42 testes, gate `ktlintFormat quality unitTest` exit 0
  (`/tmp/opencode/gate-preferences-review-fixes.log`) e gate de integração exit 0
  (`/tmp/opencode/phase-a-integration-gate.log`); revisão `Review` aprovada em 2026-12-16; D-71;
  journal `2026-12-16__phase-a.md`.
- **Needs:** —
- **Tipo:** backend UI-indireta
- **Escopo:** criar `:core:preferences` (§2.3, §9.2) com leitura/escrita/`Flow` de preferências
  tipadas, enums gravados como nome (String), prefs privadas `__PRIVATE_`, chaves/defaults de
  `PreferenceKeys.kt` e `PreferencesHelper.kt` (master + `feat/novel-support`), preferências de
  fonte `sourcePreferences(preferenceKey())` e `app_language`; API de snapshot/restauração tipada
  para backup.
- **Done when:** teste de paridade confere chaves/defaults/tipos das referências J2K, enums e
  privacidade; testes de `Flow`/atualização e escrita atômica; nenhuma chave J2K conhecida dos
  arquivos de referência ausente; `AGENTS.md` tabela de módulos e `settings.gradle.kts` atualizados;
  gate exit 0.

#### A3 — Tema, tipografia, ícones e componentes em `:core:ui`

- **Status:** verificado
- **Evidência:** commit `211b771c1` em `feat/phase-a-foundation`; 28 testes em `:core:designsystem`
  e 37 em `:core:ui`, 7 baselines Roborazzi; gate, `checkComposeStability` e `:app:assembleDebug`
  verdes; validação no Moto G53 em claro/escuro e font scale 1,3/2,0 sem crash (revalidada após as
  correções, `phone -s moto unlock`); revisão `Review` aprovada em 2026-12-16; D-72/D-73; journal
  `2026-12-16__phase-a.md`.
- **Needs:** —
- **Tipo:** UI/design system
- **Escopo:** criar `:core:ui` (§2.3, §3, §4.5.2) com Coil 3 + Palette, paleta de capa
  (`CoverPalette`), estados vazios/erro/carregando, capa, selos, sheets/diálogos, busca, abas/chips;
  portar em `:core:designsystem` o enum `Themes` do J2K para esquemas M3 claro/escuro + AMOLED,
  contraste/estilo de canto/fonte/densidade/redução de movimento, tipografia e vetores J2K
  (`ic_novels_*`, `ic_auto_scroll_24dp`, `ic_format_size_24dp` etc.).
- **Done when:** testes Compose UI/Robolectric e baselines Roborazzi de tema claro/escuro/AMOLED,
  contraste, botões de ≥48 dp, contraste AA e font scale 1,3/2,0; gate exit 0; validação no Moto G53
  com roteiro de tema/fonte registrada no journal e `phone -s moto unlock`.

#### A4 — Backup/restauração J2K total (backend)

- **Status:** verificado
- **Evidência:** commit `515d6ba91` em `feat/phase-a-foundation` (cherry-pick de `e2dab6fbb` em
  `feat/phase-a-backup`, worktree removido); revisão `Review` `APROVAR` em 2026-12-16 após duas
  rodadas (captura de exceções Android, rollback bidirecional de prefs, remapper de campos legados
  100/102, testes de roundtrip); `:core:backup` 42 testes (1 skip legado), `:core:preferences` 42,
  `:app` 96, quality direcionado exit 0; D-74/D-75 (e revisão D-53/D-55), CHANGELOG; journal
  `2026-12-16__phase-a.md`. Dois minors opcionais de cobertura (caminho de cancelamento e ramos
  malformados do remapper) adiados para não atrasar o lote; conflitos de `DatabaseBindings.kt` e
  `docs/j2k-divergences.md` resolvidos na integração.
- **Needs:** A1, A2
- **Tipo:** backend
- **Escopo:** ampliar `:core:backup` (§6.5, §9.3) com todos os modelos/campos `@ProtoNumber` do J2K,
  gzip `.tachibk`, leitura `.proto.gz`, flags `BackupConst` 0x17F/0x1F, prefs e source prefs com
  tipos do J2K (enum String, conversões `library_sorting_mode`, chaves Long→Int e
  `extension_installer` String↔Int), highlights, merged members, contentType/ contentTypeLocked,
  relatório de ignorados `BackupRestoreReport`, escrita atômica em lote; não incluir storage de
  plugin/sessão WebView/cookies; backup schema/debug accessors.
- **Done when:** testes JVM com fixtures sintéticas e round-trip `.tachibk` cobrem todos os
  campos/flags, os três casos de conversão, itens ignorados/duplicados, privacidade e ausência de
  sessão no payload; escrita só altera o banco na transação; gate exit 0.

#### A5 — Importador de banco legado `tachiyomi.db` v29/v30

- **Status:** verificado
- **Evidência:** commit `3089953d8` em `feat/phase-a-foundation` (cherry-pick de `79a469bd4` em
  `feat/phase-a-legacy-import`, worktree removido); revisão `Review` `APROVAR` em 2026-12-16 após
  três rodadas (snapshot WAL privado, adapter read-only, conflitos de obra/categoria/merge
  reportados); `:core:data:unitTest` 109 testes, `:app:unitTest` 100 testes, detekt/ktlint
  direcionados sem issues; D-76/D-77; journal `2026-12-16__phase-a.md`. Minor opcional de tamanho de
  `LibraryRepository.kt` adiado para não conflitar com A4/A6. Correção de integração `d94883ec3`:
  `filterExistingWorks` filtra obra existente de qualquer `kind` (conflito cross-kind reportado),
  `LibraryRestoreWriter` do A4 preservado; revisão `APROVAR`, `:core:data:unitTest` 111 testes
  verdes.
- **Needs:** A1
- **Tipo:** backend
- **Escopo:** leitura somente-leitura de `tachiyomi.db` v29 (master) e v30 (novel-support) (§6.5,
  §13.2), detecção e contagem para abertura, mapeamento transacional para `tachi.db` v4+:
  obras/tipos/`content_type_locked`, categorias (inclusive pai), relações, capítulos (todos os
  campos), histórico, tracking, custom info/capa, gêneros, highlights, membros de merge; relatório
  de ignorados/conflitos e idempotência; comando reutilizável para o diálogo e Configurações →
  Avançado.
- **Done when:** testes JVM com bancos SQLite sintéticos v29 e v30 verificam mapeamento completo,
  relatório, reexecução idempotente e que o arquivo/hash de `tachiyomi.db` não muda; banco
  bloqueado/corrompido/versão >30 vira erro tipado sem alterar `tachi.db`; gate exit 0.

#### A6 — Shell de navegação, tema aplicado e Configurações essenciais

- **Status:** verificado
- **Evidência:** `1290c4f13` (+ `0bac9a1b6`), integrado em `feat/phase-a-foundation`; gate da Fase A
  1439 testes/estabilidade/APK verde (logs `/tmp/opencode/phase-a-gate-*.log`); Moto G53 em
  2026-12-16 (temas/AMOLED sem YOTSUBA, idioma/recriação, rotação, navegação, aba Novel 0/1/2,
  `starting_tab`, `back_to_start` ON/OFF, fonte 2.0;
  `/tmp/opencode/moto-a8-recheck/2026-12-16/report.md`, `phone -s moto unlock` confirmado).
- **Needs:** A1, A2, A3
- **Tipo:** UI
- **Escopo:** remover `StartRoute`/`StartScreen` e aplicar §2.1–2.2, §4.1, §4.9 (Geral/Aparência
  essenciais): `MainActivity`
  - NavDisplay + `MainViewModel` com `starting_tab` (valores J2K, padrão Biblioteca),
    `back_to_start`, barra inferior Biblioteca/Novels/Recentes/Navegar, trilho lateral em telas
    largas com Recentes/Navegar/Configurações, aba Novel (0/1/2), ocultar barra ao rolar, tema
    `Themes`/AMOLED/`night_mode`, `app_language` en/pt-BR via locale de plataforma + recriação e
    font scale do sistema; `:feature:settings` com shell mínimo e telas Geral/Aparência necessárias
    para configurar início/tema/idioma/aba Novel.
- **Done when:** testes de `MainViewModel`/reducers (starting tab, voltar, Novel 0/1/2 e fallback,
  tema/locale) e Compose UI das barras/trilho; baselines Roborazzi claro/escuro/AMOLED e font scale
  1,3/2,0; gate exit 0; Moto G53 abre na aba configurada, troca tema/idioma e mostra a aba Novel
  conforme regra, com evidência no journal e `phone -s moto unlock`.

#### A7 — Diálogo de importação legada na primeira abertura

- **Status:** verificado
- **Evidência:** parte 1 `20ddcf23e`, parte 2 `574473876` e fixes `910be86d8`/`2d4463755`,
  integrados em `feat/phase-a-foundation`; gate 1439 testes/estabilidade/APK verde; Moto G53 em
  2026-12-16 (v30/v29 sem workaround, Available/Done/Corrupt/NotFound EN/pt-BR, hashes legados
  intactos sem sidecars, rotação e `Agora não`; `/tmp/opencode/moto-a8-recheck/2026-12-16/report.md`
  e `/tmp/opencode/moto-a6-a7/2026-12-16/report.md`, `phone -s moto unlock` confirmado).
- **Needs:** A5, A6
- **Tipo:** UI
- **Escopo:** `LegacyImportDialog` (§4.1, §6.5) com estados `Checking`, `Available(counts)`,
  `Importing(progress)`, `Done(report)`, `Failed(message)` e `Dismissed`; textos EN/pt-BR do §4.1;
  primeira abertura sem favoritos e com `tachiyomi.db` presente; "Agora não" persiste a dispensa;
  entrada manual em Configurações → Avançado; falha/arquivo bloqueado/versão >30 mostra motivo e
  mantém biblioteca e arquivo legado intactos.
- **Done when:** testes de ViewModel/reducer para todos os estados e dispensa, testes
  Compose/Roborazzi do diálogo em EN/pt-BR e erro; gate exit 0; Moto G53 com `tachiyomi.db`
  sintético v29/v30 semeado importa, relata contagem/ignorados e preserva o arquivo antigo, com
  evidência no journal e `phone -s moto unlock`.

#### A9 — Ordem manual das obras por categoria (complemento de A1/A5)

- **Status:** verificado
- **Evidência:** `b5d5e157f`, integrado em `feat/phase-a-foundation`; testes de migração/importação/
  ordem e gate da Fase A 1439 testes/estabilidade/APK verde (`/tmp/opencode/phase-a-gate-*.log`);
  aparelho e `phone -s moto unlock` no lote A8.
- **Needs:** A1, A5
- **Tipo:** backend
- **Escopo:** `work_category.position` no schema v4, ainda não publicado; importar a lista de
  `manga_order` do `tachiyomi.db`; ler e gravar a ordem em `:core:data` sem perdê-la ao editar
  associações. Sem isso, a importação descarta a ordem de arrastar e soltar do J2K.
- **Done when:** testes de migração, importação v29/v30, gravação e preservação da ordem; revisão
  aprovada e gate do lote exit 0.

#### A8 — Marco da Fase A

- **Status:** verificado
- **Evidência:** todos A1–A7/A9 `verificado`; gate completo verde no HEAD `d0e861f2c` (1439 testes,
  estabilidade e APK; logs `/tmp/opencode/phase-a-gate-*.log`); Moto G53 2026-12-16 com 14/14 PASS
  (`/tmp/opencode/moto-a8-recheck/2026-12-16/report.md`, `moto-a6-a7/2026-12-16/report.md`),
  settings restaurados e `phone -s moto unlock` confirmado (`who` free); `CHANGELOG.md`,
  `docs/j2k-divergences.md`, TODO e journal atualizados. Publicado em `next`:
  `feat/phase-a-foundation` (`d0e861f2c`) fast-forward de `2b373f583..d0e861f2c` e push para
  `origin/next` confirmado (hook pre-push `quality unitTest` passou).
- **Needs:** A1, A2, A3, A4, A5, A6, A7, A9
- **Tipo:** integração
- **Done when:** todos os itens A1–A7 e A9 `verificado`; gate completo exit 0 (incluindo
  `checkComposeStability` em comando separado e `:app:assembleDebug`); roteiro de marco no Moto G53
  (abertura na aba configurada, tema, importação do banco legado e restauração de backup J2K pela
  Biblioteca); criação de backup coberta por testes JVM de ida e volta, pois sua UI só chega em
  `E6`; roteiro registrado no journal com `phone -s moto unlock`; `CHANGELOG.md`,
  `docs/j2k-divergences.md`, este TODO e journal atualizados; branch da fase integrado e publicado
  em `next`.

### Fase B — Biblioteca e histórico

#### B1 — Domínio da biblioteca, busca, filtros, agrupamento e smart merge

- **Status:** verificado
- **Evidência:** `b24edeeaf` integrado em `next` (`af60dabb6`); testes `:core:domain` 252 e
  `:core:data` 129; gate integrado exit 0 em 2026-12-16 (1701 testes, 0 falhas, 1 skip
  pré-existente; `/tmp/opencode/b-integration-gate.log`), `checkComposeStability` e
  `:app:assembleDebug` verdes.
- **Needs:** A1
- **Tipo:** backend
- **Escopo:** portar para `:core:domain`/`:core:data` (§4.2, §6.1) `LibrarySort`,
  `LibraryFiltering`, `LibraryGrouping`, `LibraryGrouper`, `LibrarySearchParser`, `LibraryBadges`,
  `ArrangeLibrary`, smart scanlator merge/prioridade (`smart_scanlator_merge`, `smart_merge_mode`,
  `scanlator_priority`, `filtered_scanlators`), estratégias de atualização e contagem de não
  lidos/selos/ordenação por categoria e dinâmica; consultas reativas para a UI.
- **Done when:** testes JUnit portados/cobrindo cada filtro, ordenação (asc/desc, drag), agrupamento
  (`LibraryGroup` BY_TAG/BY_SOURCE/BY_STATUS/BY_TRACK_STATUS/BY_AUTHOR/BY_LANGUAGE/UNGROUPED),
  parser de busca, badges, smart merge e categorias dinâmicas; snapshots de consultas reativos; gate
  exit 0.

#### B2 — Tela Biblioteca completa (exibição, navegação e filtros)

- **Status:** verificado
- **Evidência:** B2a `c73d72a5c` (estado/dados/preferências; revisão final `APROVAR`) integrada em
  `next` (`af60dabb6`). B2b refeita em `feat/complete-migration` (PR #1), commit a commit: grade,
  lista e escalonada J2K, cabeçalho recolhível, busca flutuante com sugestão e pesquisas recentes,
  hopper de categorias, sheets de filtro, agrupamento e exibição, ordenação no cabeçalho, arrastar
  para reordenar e para mover entre categorias com desfazer; D-100 a D-107. `:feature:library`
  quality e 144 testes verdes localmente, com baselines claro/escuro/AMOLED/fonte 1,3 e 2,0/pt-BR.
  Puxar para atualizar e botão de atualizar no cabeçalho feitos com a B5. Arrastar categorias feito
  na tela Editar categorias da B3. CI da PR verde no run `50042756425` (`e0070d538`). Validação no
  Moto G53 pendente por decisão do dono (2026-12-17: fechar a Fase B só com o CI).
- **Needs:** A6, A3, B1
- **Tipo:** UI
- **Escopo:** reescrever `feature/library` (§4.2) com abas de categoria MANGA/NOVEL, categoria
  selecionada (`last_used_category`/`novel_last_used_category`), categoria no topo,
  lista/grade/grade escalonada, tamanho/razão/cor de capa, grade uniforme, contorno, autor compacto,
  selos, contagem, categorias recolhíveis/expansíveis, dinâmicas, drag de obras/categorias,
  pull-to-refresh, busca com sugestões/histórico, filtros, ordenação, estado vazio com CTA Navegar,
  carregando/erro/nenhum resultado; strings EN/pt-BR.
- **Done when:** testes Compose UI/Robolectric e baselines Roborazzi dos estados claro/escuro/AMOLED
  e font scale 1,3/2,0; testes de ViewModel/reducers das interações; gate exit 0; Moto G53 abre
  Biblioteca, rola grade/lista, alterna categoria, busca/filtra/ordena, testa tema/fonte e registra
  evidência no journal + `phone -s moto unlock`.

#### B3 — Biblioteca: seleção em massa, categorias, edição e capa

- **Status:** verificado
- **Evidência:** feita em `feat/complete-migration` (PR #1), commit a commit: estado de seleção,
  toque longo/intervalo/seção, barra de seleção J2K (fechar, contagem, mover para categorias,
  excluir, migrar, menu com selecionar tudo/inverter/baixar não lidos/marcar lido e não lido com a
  confirmação sobre as capas), ações em massa com desfazer em `:core:data` (categorias, remoção da
  biblioteca, marcas de leitura), tela Editar categorias (criar, renomear, arrastar, excluir com
  desfazer), diálogo Gerenciar categoria (download e atualização automáticos), edição de
  título/autor/artista/descrição/status/gêneros e capa customizada de até 4 MiB guardada no banco e
  exibida pela biblioteca via Coil; D-110 a D-113. Desfavoritar é o "Excluir da biblioteca", como no
  J2K (a biblioteca só tem favoritos). Gates de `:core:data`, `:core:ui`, `:feature:library` e
  `:feature:manga` verdes localmente, com baselines claro/escuro/pt-BR dos diálogos; CI do app verde
  em `ea3b846b4`. Edição em massa (status, tipo de série e tags compartilhadas, numa transação com
  desfazer) e compartilhar os links da seleção, como no menu de seleção do J2K; D-174. Migrar várias
  obras de uma vez fica com a D6, e sincronizar metadados/capa de rastreador e colar capa (D-112)
  com a fase E. Validação no Moto G53 pendente por decisão do dono (2026-12-17: fechar a Fase B só
  com o CI).
- **Needs:** B2, C6
- **Tipo:** UI
- **Escopo:** seleção em massa (selecionar tudo/intervalo, adicionar/remover categorias, lido/não
  lido, baixar/remover download, migrar, favoritar/desfavoritar, excluir com desfazer), gerenciar
  categorias (criar/renomear/reordenar/pai/ excluir/padrão/flags/update), editar obra
  (título/autor/artista/descrição/status/gêneros) e capa customizada até 4 MiB, confirmar/excluir
  com manutenção coerente de capítulos/downloads; diálogos/sheets M3.
- **Done when:** testes de repositório/ViewModel para cada ação em massa, edição, capa grande
  rejeitada, exclusão/undo e reordenação; Compose UI/Roborazzi dos diálogos; gate exit 0; Moto G53
  executa seleção em massa, cria/edita categoria, edita obra/capa e desfaz exclusão, com evidência
  no journal e `phone -s moto unlock`.

#### B4 — Recentes, Histórico e Atualizações (UI)

- **Status:** verificado
- **Evidência:** B4 refeita em `feat/complete-migration` (PR #1), commit a commit: dados de Recentes
  em `:core:data` (`RecentsRepository`, `recentsAdded`), módulo `:feature:recents` com Histórico,
  Atualizações e Recentes agrupado/Todos (seções "Novos capítulos", "Continuar lendo" e "Adicionados
  recentemente" com a lógica do `RecentsPresenter` do J2K), swipe, reset com diálogo, busca, chips
  de tipo e a folha de opções (Geral/Histórico/Atualizações, limpar histórico); as três rotas
  ligadas no app sem placeholders; D-108 e D-109. `:feature:recents` quality e 57 testes verdes
  localmente, com 25 baselines (claro/escuro, fonte 1,3, pt-BR, vazio, carregando); CI do app verde
  em compilação e testes. Botão de download (com "Show download button") em Recentes, Histórico e
  Atualizações, e atualizar a biblioteca pelas Atualizações, feitos com a B5 (D-119, D-120). CI da
  PR verde no run `50042756425` (`e0070d538`). Validação no Moto G53 pendente por decisão do dono
  (2026-12-17: fechar a Fase B só com o CI).
- **Needs:** A1, A3, A6, B1
- **Tipo:** UI
- **Escopo:** criar `:feature:recents` (§4.3) com Recentes agrupados e sem agrupar (período/data,
  capítulo recente abre leitor, swipe remove do histórico, opções `show_dls_in_recents`,
  `show_rem_history_in_recents`, `show_read_in_all_recents`, `show_title_first_in_recents`,
  `show_updated_time`, chip `recents_content_type` 0/1/2), Histórico cronológico agrupado com filtro
  de tipo/remoção, Atualizações agrupadas por data com capítulos novos, contagem, atualizar
  biblioteca, vazio/erro/carregando; rotas `RecentsRoute`/`HistoryRoute`/`UpdatesRoute` ligadas ao
  shell.
- **Done when:** testes de reducers/ViewModel e Compose UI/Roborazzi de vazios, listas,
  agrupamentos, filtros e swipe; gate exit 0; Moto G53 abre Recentes/Histórico/Atualizações, alterna
  filtros, remove item e registra evidência no journal + `phone -s moto unlock`.

#### B5 — Atualização da biblioteca: worker, notificações e auto-download

- **Status:** verificado
- **Evidência:** feita em `feat/complete-migration` (PR #1): contratos em `:core:domain`
  (`domain/library/update`), sincronização de capítulos e detalhes em uma transação por obra
  (`SourceChapterSync`, 11 testes), motor com regras de categoria/restrição/estratégia, até 5 fontes
  em paralelo e cancelamento sem gravação parcial (`LibraryUpdater`, 15 testes), worker WorkManager
  com agendamento por intervalo e restrições, início manual, notificações de progresso, novos
  capítulos (abre Atualizações) e erros, download automático por categoria e exclusão de downloads
  removidos, fonte local incluída; puxar para atualizar na Biblioteca e nas Atualizações; D-114 a
  D-120. Gates de `:core:data`, `:feature:library` e `:feature:recents` verdes localmente; app
  compilado e testado no CI. CI da PR verde no run `50042756425` (`e0070d538`). A execução do alvo
  TRACKING fica com a E3, a atualização de atalhos com a F2 e as fontes mescladas nas novidades com
  a D6, cada uma no escopo dessas tarefas. Validação no Moto G53 pendente por decisão do dono
  (2026-12-17: fechar a Fase B só com o CI).
- **Needs:** A1, A2, B4, C6
- **Tipo:** backend + integração
- **Escopo:** `LibraryUpdateJob` em WorkManager (§4.3, §6.1) com `Target` CHAPTERS/DETAILS/TRACKING,
  agendamento/intervalo (`pref_library_update_interval_key`), restrições Wi-Fi/carregando/bateria,
  estratégia por obra, merge de capítulos sem duplicar URL, atualização de metadados/capas
  (`refresh_covers_too`), smart merge/merged source em novidades, notificação com contagem/ação de
  abrir Atualizações, auto-download de novos capítulos conforme prefs, atualização de atalhos
  (contrato para F2) e hook de sincronização de trackers (implementação em E3); contabilização de
  erros/cancelamento sem persistir atualização parcial.
- **Done when:** testes com WorkManager test/servidor fake cobrem agendamento, restrições,
  estratégias, deduplicação, notificação, auto-download e erro/cancelamento; teste de atualização
  real via fonte fake/plugin local; gate exit 0; Moto G53 dispara atualização, vê capítulos novos em
  Atualizações, notificação e auto-download, com evidência no journal + `phone -s moto unlock`.

#### B6 — Marco da Fase B

- **Status:** verificado
- **Evidência:** B1–B5 `verificado`; CI da PR verde no run `50101996728` (`34183663c`), com o limite
  do APK em 64 MiB fixado pelo dono. Por decisão do dono (2026-12-17) a fase fecha com o CI da PR: o
  roteiro no Moto G53 fica pendente e nada foi publicado em `next`.
- **Needs:** B1, B2, B3, B4, B5, C6
- **Tipo:** integração
- **Done when:** B1–B5 `verificado`; gate completo exit 0 + `checkComposeStability` separado;
  roteiro no Moto G53 (categorias/edição/seleção em massa, atualizar biblioteca,
  Recentes/Histórico/Atualizações, auto-download) com evidência no journal + `phone -s moto unlock`;
  `CHANGELOG.md`, `docs/j2k-divergences.md`, TODO e journal atualizados; branch da fase integrado e
  publicado em `next`.

### Fase C — Detalhes, leitores e downloads

#### C1 — `:core:novel`: documento, parser, EPUB, destaques, busca e exportação

- **Status:** verificado
- **Evidência:** refeito em `feat/complete-migration` a partir de `feat/novel-support`:
  `:core:novel` puro JVM com 93 testes JUnit 5, 0 falhas; ktlint e detekt limpos localmente;
  divergências D-121 a D-124. Gate Gradle no CI verde (`:core:novel:test`, detekt, ktlint). O cache
  de layout limitado por memória depende da medição de texto do leitor e passa para o C4 (a).
- **Needs:** A1
- **Tipo:** backend
- **Escopo:** criar `:core:novel` (§4.5.2, §6.3, §9.1) portando de `feat/novel-support:novel/*` o
  que não está no backend D-68: `NovelChapterDocument` (blocos, inline, ruby, vertical-rl/lr,
  tabelas, notas), `NovelChapterParser`, `NovelChapterContent`, `NovelTextSearch`, `NovelSelection`,
  `NovelHighlight`/Markdown/repositório (tabela `highlight`), `NovelBionic`, `NovelVerticalText`,
  `NovelCss`, `NovelEpub`/`LocalEpubBooks`/`NovelEpubFonts` (spine sob demanda, detecção
  NOVEL/MANGA, `content_type_locked`), `NovelEpubWriter`/`NovelEpubExporter` (EPUB 3 completo),
  cache de layout limitada por memória; adaptar imports ao
  `:core:domain`/`:core:data`/`:core:download`.
- **Done when:** testes JUnit portados/cobrindo parser de HTML/EPUB (blocos, ruby, vertical,
  tabelas, imagens, entidades), busca, seleção, destaques/notas/exportação Markdown, EPUB
  writer/reader/fontes e limites de memória/tamanho; nenhum tipo Android em testes JVM; gate exit 0.

#### C2 — Detalhes da obra completo

- **Status:** em execução
- **Evidência:** fatia (a) na PR #1: regras de capítulo do J2K em `:core:domain` (`chapter_flags`,
  ordenação por fonte/número/data, filtros lido/baixado/favorito, títulos ocultos, scanlator
  merge/prioridade) e consultas novas sem mudança de esquema; estado e ações de capítulo em
  `:feature:manga` (lido/não lido, anteriores, favorito com cor, baixar/iniciar/cancelar/retry/
  remover, categorias), folha de filtro e ordenação, seletor de scanlators, menu do capítulo,
  compartilhar e abrir no navegador; no app, downloads da obra, links da fonte e repositório de
  capítulos. `:core:domain` 334 e `:feature:manga` 50 testes verdes localmente, 6 baselines. Fatia
  (b) na PR #1: cabeçalho J2K acima dos capítulos (capa com tela cheia, título, autor/artista,
  status, fonte, gêneros, descrição que dobra e desdobra com links e imagens opcionais, cores da
  capa com "Theme manga details") e botões Na biblioteca (toque longo edita categorias), Navegador e
  Compartilhar; 9 baselines novas; D-175. Fatia (c) na PR #1: seleção em massa por toque longo,
  intervalo com segundo toque longo, selecionar tudo/inverter, voltar limpa, barra flutuante com
  lido/não lido, anteriores como lidos (uma escolha), favoritar/desfavoritar, baixar e apagar
  downloads com confirmação, reaproveitando as ações de um capítulo (D-181); testes
  `EntryViewModelSelectionTest` (9), `EntrySelectionContentTest` e 4 baselines. Faltam: exportar
  EPUB (com a C8), recomendadas, hooks de tracking e fontes mescladas, e validação no aparelho.
- **Needs:** A3, A6, B1, C1
- **Tipo:** UI
- **Escopo:** reescrever `feature/manga` (§4.4) com cabeçalho (capa, título, autor/artista, fonte,
  status, gêneros, descrição HTML/imagens conforme `render_description_images`, tema derivado da
  capa `theme_manga_details`), ações (continuar/ler, favoritar, baixar, migrar, compartilhar, abrir
  no navegador, editar, capa inteira, exportar EPUB de novel baixado), lista virtualizada de
  capítulos com filtros/ordenação do J2K, scanlator merge/prioridade/seletor, ações de capítulo
  (abrir, lido/não lido, favoritar com cor, baixar/cancelar/remover, compartilhar, navegador),
  seleção em massa, sugestões/recomendadas, seção/hook de tracking (E2), seção/hook de fontes
  mescladas (D6), estados carregando/não encontrado/erro/vazio.
- **Done when:** testes de ViewModel/redutores (filtros, sort, scanlator merge, ações de capítulo,
  seleção) e Compose UI/Roborazzi dos estados; gate exit 0; Moto G53 abre detalhes de mangá e novel,
  rola/filtra capítulos, alterna lido/favorito, abre capa, copia link/compartilha e registra
  evidência no journal + `phone -s moto unlock`.

#### C3 — Leitor de mangá completo

- **Status:** em execução
- **Evidência:** primeira fatia na PR #1: modos paginado LTR/RTL, vertical, webtoon e vertical
  contínuo com o padrão do J2K e os `viewer_flags` por obra (consulta nova em `:core:data`), barras
  superior e inferior do J2K com seekbar, número da página e botões, zonas de toque por modo, teclas
  de volume e teclado, tela sempre ligada, tela cheia e recorte, rotação, página de transição com
  capítulo anterior/próximo e aviso de capítulos faltando, posição salva no histórico; carregamento
  de páginas fora da thread principal com pré-carga limitada; testes de navegação, teclas,
  transições e sessão, e baselines da barra e da transição (claro, escuro, fonte 1,3, pt-BR).
  Faltam: página dupla/divisão/inversão, corte de bordas, margens e zoom, brilho e filtro de cor,
  nitidez/LUT/HDR, auto-scroll e auto-flip, salvar/compartilhar página, flash de transição, e
  validação no aparelho.
- **Needs:** A2, A3, A6
- **Tipo:** UI
- **Escopo:** ampliar `feature/reader/manga` e `feature/reader/shared` (§4.5.1, §6.2) sobre o
  backend D-64/D-65/D-69/D-70: modos paged/webtoon/vertical, direção LTR/RTL, dupla
  página/split/inversão, crop/margens/gap/scale type/zoom, brilho, filtro de cor,
  presets/contraste/cinza/inversão, nitidez/LUT `.cube` (cópia para armazenamento do app)/HDR com
  fallback, chrome superior/inferior/seekbar vertical/botões configuráveis,
  gestos/toques/volume/teclas, corte por `ReaderHideThreshold`,
  `keepScreenOn`/fullscreen/orientação/cutout, transições/flash, auto-scroll/auto-flip/duração com
  pausa, salvar/compartilhar página, erros `ReaderError`, próximo capítulo com
  `NextChapterPreloader` e sessão/incógnito corretos.
- **Done when:** testes de ViewModel/redutores/gestos, Compose UI/Roborazzi de controles e estados,
  testes de preferências (LUT/HDR/nitidez com suporte/fallback); gate exit 0; Moto G53 lê capítulo
  remoto/fake e offline em paged e webtoon, vira página, ajusta brilho/zoom/página dupla, testa
  auto-scroll e transição de capítulo, com evidência no journal + `phone -s moto unlock`.

#### C4 — Leitor de novel completo

- **Status:** em execução
- **Evidência:** fatia (a) na PR #1: modos contínuo, capítulo e paginado (`NovelPaginator` com
  linhas inteiras por página, toques nos terços laterais, `novel_page_animation`), janela de
  capítulos no contínuo (um atrás, dois à frente), botões de capítulo anterior/próximo, `%` com
  slider, menu de modo por obra, painel de tema/cores/fonte (sistema, serifada, mono,
  Nunito)/tamanho/entrelinha/espaçamento/recuo/margens/alinhamento sobre as preferências existentes,
  posição salva por offset com `NovelProgressTracker` (D-182); testes JVM de páginas, progresso,
  janela e ajustes, 23 de ViewModel, Compose e 11 baselines. Faltam: seleção/destaques/notas, busca,
  auto-scroll, fontes importadas, biônico, hifenização, espaço entre parágrafos, temas salvos,
  blocos (imagens, tabelas, ruby, vertical), sumário, ilustrações, links, teclas de volume/
  orientação/tela cheia, cache de layout limitado, `pages_left`, incógnito e aparelho.
- **Needs:** A2, A3, A6, C1
- **Tipo:** UI
- **Escopo:** ampliar `feature/reader/novel` (§4.5.2, §6.2) sobre `:core:novel`: modos 0 contínuo /
  1 capítulo / 2 paginado (`NovelPaginator`, `novel_page_animation`), capítulos anteriores/próximos
  com descarte distante, renderização híbrida/Canvas permitida de
  blocos/ruby/vertical-rl/tabelas/imagens, temas/fundo/texto/temas salvos, fontes (sistema/
  serifada/mono/Nunito/importadas com importar/remover),
  tamanho/entrelinha/espaçamento/recuo/margens/alinhamento/ hifenização/biônico, busca no capítulo,
  sumário/conteúdo, progresso `%`+slider/`NovelProgress`, auto-scroll, seleção de texto com
  destaque/nota 4 cores e lista por obra/exportar Markdown, abrir/exportar ilustração,
  recarregar/retry, links internos/externos, volume keys/keep screen/insets/orientação, estados
  vazio/erro/`novel_chapter_*`, posição por offset/ âncora e `NovelPositionStore`, incógnito e
  marcar lido conforme modo. Inclui o cache de layout limitado por memória vindo do C1.
- **Done when:** testes JVM de layout/páginas/progresso/posição e testes Compose UI/Roborazzi dos
  controles/sheets; gate exit 0; Moto G53 lê EPUB/HTML local e capítulo remoto/plugin nos modos
  contínuo/capítulo/paginado, muda tema/fonte na hora, busca, destaca/nota, exporta Markdown,
  recarrega e registra evidência no journal + `phone -s moto unlock`.

#### C5 — Leitores: conteúdo baixado/EPUB local/plugin e erros

- **Status:** pendente
- **Needs:** C3, C4
- **Tipo:** backend + integração
- **Escopo:** integrar `ReaderContentLoader`/`AppReaderContentLoader`/`OfflineReaderContent` (§6.2,
  §6.3, §5.3) com `content.html`/imagens locais de novel, EPUB local por spine sob demanda,
  EPUB/quadrinho em `LocalEpubBooks`, script de leitor `NovelReaderScript` com erro tipado/fallback
  ao HTML original, mapeamento de erros de plugin/rede/limite/timeout/ capítulo vazio para
  `ReaderError`/strings J2K, prefetch da próxima página/capítulo sem rede desnecessária em offline,
  `ContentFitsViewport`/sessão; sessão/login/Cloudflare via WebView fica para D7.
- **Done when:** testes JVM/Robolectric com EPUB/HTML local, `MockWebServer`, plugin fake e falhas
  de arquivo/script cobrem leitura offline antes da rede, fallback de imagem/script, erros tipados,
  prefetch/cancelamento; gate exit 0; Moto G53 lê CBZ/EPUB local e capítulo baixado com modo avião,
  abre capítulo de plugin com fallback/erro visível, com evidência no journal + `phone -s moto
  unlock`.

#### C6 — Downloads: fila persistente, worker, políticas e notificações

- **Status:** verificado
- **Evidência:** C6a aprovada (rodada 3) `04f52bcac` + C6b aprovada (rodada 2) `aaed5c082`
  integradas em `next` (`89f7dc871`); `:core:download` 175 testes, `:app` 314; gate integrado exit 0
  em 2026-12-16 (1701 testes, 0 falhas, 1 skip pré-existente;
  `/tmp/opencode/b-integration-gate.log`), `checkComposeStability` e `:app:assembleDebug` verdes.
  Restam 3 MINOR/3 NIT não bloqueantes registrados no relatório da rodada 2.
- **Needs:** A1, A2
- **Tipo:** backend
- **Escopo:** `DownloadManager` em `:core:download`/`:app` integrado ao
  `Downloader`/`DownloadQueue`/`DownloadIndex` existentes (§4.8, §6.3): tarefa por `(work,
  chapter)`, estados fila/baixando/pausado/erro/concluído, persistência e retomada após processo
  morto, concorrência `concurrent_source_downloads`/`concurrent_page_downloads`,
  `pref_download_only_over_wifi_key`, retry/cancelar/mover/remover, layout `Fonte/Série/Capítulo` em
  `DownloadStorage` interno ou árvore SAF (`download_directory`), mangá diretório/CBZ
  (`save_chapter_as_cbz`/`split_tall_images`), novel `content.html`+imagens `data-novel-local`,
  políticas `download_new`/categorias/`auto_download_while_reading`/`remove_after_read_slots`/
  `delete_removed_chapters`/`pref_remove_after_marked_as_read_key`, `clean_downloaded_chapters`
  limitado ao índice, notificações de progresso/erro.
- **Done when:** testes JVM de fila/persistência/retomada/políticas/limpeza e downloads reais de
  mangá/novel contra servidor fake em storage interno e SAF; testes WorkManager para
  agendamento/restrições; nunca toca arquivo fora do índice; gate exit 0.

#### C7 — Downloads: tela de fila e armazenamento

- **Status:** em execução
- **Evidência:** na PR #1: `DownloadManager` reordena, cancela tudo e apaga pastas, e
  `DownloadUsageScanner` mede o uso por pasta (`:core:download` 185 testes); módulo
  `:feature:downloads` com fila em seções Baixando/Na fila/Falhou/Concluídos recentes por obra,
  progresso, pausar/retomar, mover para o topo ou fim, cancelar, retry, limpar concluídos, cancelar
  tudo, tutorial de deslizar e vazio/erro, e tela de armazenamento com pasta, uso por obra e
  exclusão (70 testes, 11 baselines claro/escuro/pt-BR/vazio/erro); botão da fila no topo de
  Recentes; D-173. Falta: validação no aparelho (baixar, operar a fila, trocar a pasta SAF).
- **Needs:** A3, A6, C2, C6
- **Tipo:** UI
- **Escopo:** criar `:feature:downloads` (§4.8) com `DownloadsRoute`, seções Na
  fila/Baixando/Erro/Concluídos recentes, obra/capítulo/progresso, ações
  pausar/retomar/cancelar/retry/remover/mover/limpar concluídos, estado vazio/orientação, tutorial
  da fila, integração dos botões de download em Detalhes/Biblioteca/capítulo; tela/diálogo de
  armazenamento com escolha SAF, uso total/tamanho por pasta e remover selecionados; strings
  EN/pt-BR.
- **Done when:** testes de ViewModel/redutores e Compose UI/Roborazzi das
  seções/ações/armazenamento; gate exit 0; Moto G53 baixa capítulos, opera a fila
  (pausa/retry/mover/remover), troca pasta SAF e vê uso/tamanho, com evidência no journal + `phone
  -s moto unlock`.

#### C8 — Exportação EPUB e leitura offline integrada

- **Status:** pendente
- **Needs:** C1, C2, C4, C5, C6
- **Tipo:** backend + UI
- **Escopo:** fechar o fluxo de §6.3/§4.5.2: exportar capítulos novel baixados como EPUB 3 via
  `NovelEpubExporter` a partir de Detalhes (seletor SAF, progresso/erro/resultado), importar/ler
  EPUB local como livro ou quadrinho com `content_type_locked` e alternância no Detalhes, ler
  capítulos baixados de mangá/novel offline com imagens locais e fallback online, marcar/remover
  downloads ao ler conforme prefs.
- **Done when:** testes JVM/Robolectric de exportação EPUB (conteúdo, spine/nav/OPF, capa, imagens,
  limites, URI inválida) e de leitura offline/EPUB local; gate exit 0; Moto G53 exporta EPUB de
  capítulos baixados, abre o arquivo exportado no leitor local, alterna livro/quadrinho e lê offline
  em modo avião, com evidência no journal + `phone -s moto unlock`.

#### C9 — Marco da Fase C

- **Status:** pendente
- **Needs:** C1, C2, C3, C4, C5, C6, C7, C8
- **Tipo:** integração
- **Done when:** C1–C8 `verificado`; gate completo exit 0 + `checkComposeStability` separado;
  roteiro no Moto G53 cobrindo detalhes, leitor mangá/novel em todos os modos/ferramentas,
  EPUB/CBZ/HTML local, fonte remota e plugin, exportação EPUB, fila/armazenamento e offline, com
  evidência no journal + `phone -s moto unlock`; `CHANGELOG.md`, divergências, TODO e journal
  atualizados; branch da fase integrado e publicado em `next`.

### Fase D — Navegar, extensões, migração e merge

#### D1 — Navegar: lista de fontes, configuração e pastas locais SAF

- **Status:** em execução
- **Evidência:** fatia (a) na PR #1: lógica pura em `:core:domain` (`domain/browse`): lista por
  idioma ou repositório, fixadas, último usado, tipo, NSFW, busca, filtro de fontes, pastas SAF e
  detecção de arquivos locais, 70 testes JVM; D-167..D-171. Fatia (b) na PR #1, a partir do patch
  não enviado da sessão anterior, revisado e completado: módulo `:feature:browse` com lista de
  fontes, filtro de fontes, navegação e DI, 40 testes e 7 baselines Roborazzi; D-172. Fatia (c) na
  PR #1: preferência `local_source_folders`, tela de pastas locais (adicionar pelo seletor do
  sistema, permissão guardada, pasta perdida), configurações de fonte nativa e de plugin LNReader
  pelo menu da linha (`:core:extension` grava nas chaves das fontes), 79 testes em `:feature:browse`
  e 13 baselines. Fatia (d) na PR #1: `:source-local` lê EPUB/CBZ/ZIP/pastas de imagens das árvores
  SAF por `LocalFile`, com `files/local` como fallback, e o app compartilha as raízes com a
  atualização da biblioteca e o leitor. Falta: validação no aparelho.
- **Needs:** A2, A3, A6, C1
- **Tipo:** UI
- **Escopo:** criar `:feature:browse` (§4.6) com `BrowseRoute`: fontes Tachiyomi + Local + plugins
  LNReader agrupados por idioma/repositório, filtros de idioma/tipo (`source_content_type`),
  ordenação (`sources_sort`), busca, NSFW (`show_nsfw_source`), fixar/ocultar (`pinned_catalogues`,
  `hidden_catalogues`), seções de extensões/repositórios, `SourceRoute` configurável; tela de
  configuração de fonte nativa (`ConfigurableSource.getSourcePreferences`) e plugin
  (`pluginSettings`); `LocalFoldersRoute` com SAF `OPEN_DOCUMENT_TREE`, persistência de
  permissões/árvores e detecção de mangá/EPUB/CBZ/ZIP/RAR, mantendo `files/local` como fallback e
  sem `MANAGE_EXTERNAL_STORAGE`; estados vazio/erro.
- **Done when:** testes de ViewModel/redutores e Compose/Roborazzi de
  lista/filtros/configuração/pastas; testes de persistência SAF/`LocalSource` com árvore fake; gate
  exit 0; Moto G53 lista fontes/plugins, fixa/oculta, configura uma fonte, adiciona pasta SAF com
  EPUB/CBZ e lê os arquivos, com evidência no journal + `phone -s moto unlock`.

#### D2 — Navegar na fonte e filtros

- **Status:** em execução
- **Evidência:** na PR #1: `SourceRoute` com Populares/Últimos/Busca para extensões, plugins
  LNReader (com os filtros do plugin) e fonte local, paginação infinita com cancelamento e linha de
  erro com retry, estados inicial/vazio/erro, grade e lista, folha de filtros com reset e pesquisas
  salvas, histórico de busca (chaves do J2K), toque longo adiciona ou remove da biblioteca com
  escolha de categoria, toque abre os detalhes (obras de fora da biblioteca gravadas como linhas não
  favoritas); 18 testes de ViewModel com fonte fake, testes de UI e 11 baselines; D-176. Falta:
  validação no aparelho.
- **Needs:** C2, D1
- **Tipo:** UI
- **Escopo:** `SourceRoute` (§4.6): abas Popular/Últimos/Busca (e equivalentes de catálogo/plugin),
  filtros da fonte (`FilterList` + filtros/hierarquia/sugestões `NovelPluginFilters`),
  `pluginSettings` aplicados, paginação infinita, cancelamento/erro parcial, estado
  inicial/vazio/erro com retry, favoritar direto nos resultados, abrir Detalhes, busca com filtros
  vazios e histórico/sugestões (`show_browse_search_history`, `browse_search_history`,
  `saved_searches`).
- **Done when:** testes de ViewModel com fonte/catálogo/plugin fake e `MockWebServer`, Compose
  UI/Roborazzi de filtros e estados; gate exit 0; Moto G53 navega Popular/Últimos/Busca de uma fonte
  real/pública, aplica filtros/configuração de plugin, pagina, favorita e abre Detalhes, com
  evidência no journal + `phone -s moto unlock`.

#### D3 — Busca global

- **Status:** em execução
- **Evidência:** `GlobalSearchRoute` na PR #1: fontes dos idiomas ativos, fixadas primeiro, filtros
  Pinned only e Has results, tipo de conteúdo mangá/novel; no máximo cinco fontes por vez, cada
  linha preenche quando sua fonte responde, nova busca e saída cancelam as pendentes, erro com retry
  por fonte, até dez capas por fonte; histórico e buscas lembradas (fora do modo anônimo); toque
  abre Detalhes, toque longo favorita com confirmação e desfazer; gêneros do cabeçalho buscam na
  fonte (toque) ou em todas (toque longo). Testes `GlobalSearchCoordinatorTest`,
  `GlobalSearchViewModelTest`, `GlobalSearchContentTest`, `EntryHeaderTest` e baselines
  claro/escuro/fonte 1,3/pt-BR/parcial/erro/vazio/histórico. Falta a validação no aparelho.
- **Needs:** A2, D2
- **Tipo:** UI
- **Escopo:** `GlobalSearchRoute` (§4.6): seleção de fontes conforme `only_search_pinned`,
  `only_search_with_results`, tipo de conteúdo e idiomas; busca paralela por fonte com cancelamento
  e resultados parciais; agrupamento por fonte, filtro/tipo, erro/vazio com retry por fonte;
  favoritar e abrir Detalhes; integração com histórico/saved searches; estados de progresso.
- **Done when:** testes JVM de coordenação concorrente/cancelamento/parcial com fontes fake e
  `MockWebServer`, Compose UI/Roborazzi de resultados/parcial/erro/vazio; gate exit 0; Moto G53
  busca termo em múltiplas fontes instaladas, cancela e refaz, favorita resultado e abre Detalhes,
  com evidência no journal + `phone -s moto unlock`.

#### D4 — Extensões, plugins LNReader e repositórios (UI)

- **Status:** em execução. Feito: fatia (a) lista, com `:feature:extensions`, `ExtensionsRoute`
  aberto pelo menu do Explorar (D-178), grupos do J2K (atualizações, instaladas, por idioma),
  ordenação `installed_extensions_order`, busca, chip de tipo, filtro NSFW/idioma,
  instalar/atualizar/Atualizar tudo/confiar/tentar novamente com etapas, plugins LNReader na mesma
  lista, releitura dos repositórios ao abrir; testes `ExtensionSectionsTest`,
  `ExtensionsViewModelTest`, `ExtensionsContentTest`, `ExtensionsScreenshotTest`,
  `ExtensionCatalogMapperTest`. Fatia (b) detalhes: `ExtensionDetailsRoute` aberto ao tocar numa
  extensão instalada, cabeçalho com versão/idioma/18+/pacote, atualizar/confiar, desinstalar
  (remover para cópia privada e plugin) com confirmação via `ExtensionManager.uninstallPrivate` ou o
  diálogo do Android, informações do app, aviso de obsoleta/não confiável, chave por fonte
  (`hidden_catalogues`) e configurações da fonte (D-179); testes `ExtensionDetailsViewModelTest`,
  `ExtensionDetailsContentTest`, `ExtensionDetailsScreenshotTest`, `ExtensionDetailsMapperTest`,
  `ExtensionManagerRecoveryTest`. Fatia (c) repositórios: `ReposRoute` aberto pela lista, abas
  Extensões e Plugins LNReader, adicionar/editar/remover com desfazer, ativar/desativar, validação
  da URL antes de salvar com erro no campo, nome dos metadados e resultado da última leitura, e a
  lista lida de novo após cada mudança (D-180); testes `ReposViewModelTest`, `ReposContentTest`,
  `ReposScreenshotTest`, `RepoListMapperTest`, `PreferencesExtensionRepoStoreTest`. Modo de
  instalação: seletor na seção Navegar das Configurações, aberto também pela lista (com a D5).
  Falta: aparelho.
- **Needs:** A2, A3, A6, D1
- **Tipo:** UI
- **Escopo:** criar `:feature:extensions` (§4.7) com
  `ExtensionsRoute`/`ExtensionDetailsRoute`/`ReposRoute`: lista de extensões e plugins (busca/filtro
  idioma/tipo/NSFW, agrupamento, badge de atualização, ordenação `installed_extensions_order`),
  detalhes (instalar/atualizar/remover, confiar/desconfiar, compatibilidade/avisos, confirmação em
  notificação via `ExtensionInstallCoordinator` existente), repositórios de extensões e plugins
  LNReader (adicionar/editar/remover/ativar/desativar/ordenar/validar/status de verificação) com
  `extension_repos`, `disabled_repos`, `novel_plugin_repos`, `extension_repo_metadata`, atualização
  automática/agendada e notificações existentes; instalação de plugin LNReader com limites/avisos
  D-68; seleção do modo de instalação (PackageInstaller/Privado/Shizuku) preparada para D5; estados
  vazio/erro/carregando.
- **Done when:** testes de ViewModel/redutores com `ExtensionManager`/repositórios/`MockWebServer`
  fake e Compose UI/Roborazzi; gate exit 0; Moto G53 instala/remove extensão de teste e plugin
  LNReader, adiciona/valida/remove repositório, atualiza lista e abre detalhes, com evidência no
  journal + `phone -s moto unlock`.

#### D5 — Modo Shizuku de instalação

- **Status:** em execução (falta aparelho)
- **Evidência:** na PR #1: `ExtensionInstallerMode` 0/1/2 relido a cada instalação, `ShizukuBridge`
  (falso nos testes) e `AndroidShizukuBridge` com Sui, pedido de permissão e o user service AIDL do
  J2K, `ShizukuExtensionInstaller`, `PreferredExtensionInstaller` com volta ao instalador do sistema
  e aviso quando o Shizuku falta, parou ou a permissão é negada, provider
  `rikka.shizuku.ShizukuProvider`, Shizuku 13.1.5 no catálogo; seção Navegar nas Configurações com o
  seletor e o diálogo "Shizuku ausente" do J2K, aberta pela lista de extensões (D-183); testes JVM
  dos três modos, fallback, permissão e erros, ViewModel/conteúdo/navegação das Configurações e
  baselines. Falta: instalação real com Shizuku/Sui e o fallback no Moto G53.
- **Needs:** D4
- **Tipo:** backend + integração
- **Escopo:** implementar `ExtensionInstaller`/`ShizukuInstaller` (§5.2) nos modos
  `PACKAGE_INSTALLER=0`, `SHIZUKU=1`, `PRIVATE=2`, preferência `use_shizuku`/`extension_installer` e
  manifest provider `rikka.shizuku.ShizukuProvider`; fluxo Shizuku com permission request/AIDL,
  fallback PackageInstaller quando Shizuku ausente/sem permissão, mensagens do J2K; integração do
  seletor de modo na UI de Configurações/Extensões.
- **Done when:** testes JVM mockando binder/Shizuku cobrem os três modos, fallback, permissão negada
  e erros; gate exit 0; Moto G53 confirma instalação via PackageInstaller e Privado e, sem Shizuku
  instalado, vê fallback/mensagem correta (sem crash), com evidência no journal + `phone -s moto
  unlock`.

#### D6 — Migração por obra/lote e merge de fontes (`MergedSource`)

- **Status:** pendente
- **Needs:** A1, A2, A4, B2, C2, D1
- **Tipo:** UI + backend
- **Escopo:** portar §§4.4/6.4/6.5: `MigrationRoute`/`BatchMigrationRoute` com seleção
  origem/destino/filtros, busca de candidato online, pré-migração com flags (capítulos, histórico,
  tracking D-67, metadados/capa, downloads), plano com conflitos/não mapeados, confirmação,
  aplicação transacional, reassociação de downloads D-63 e relatório; migração em lote com
  progresso/erro por obra; `MergedSource` (`MERGED_SOURCE_ID=6969L`), `MergeSearchRoute`,
  `MergedSource`/membros no banco (`merged_member`), detalhes/capítulos agregados por
  prioridade/deduplicação, atualização só de membros `get_chapter_updates`, ações de detalhes
  (mesclar, mostrar fontes, reordenar, escolher fonte de detalhes, alternar updates, remover/unmerge
  com confirmação), backup/restore de `mergedMembers` (A4) e limpeza sem órfãos.
- **Done when:** testes JVM de planejamento/aplicação/lote/reassociação/relatório e de
  `MergedSource` (capítulos, updates, detalhes, unmerge, backup round-trip) com fontes fake/plugins;
  Compose UI/Roborazzi das telas; gate exit 0; Moto G53 migra obra e lote entre fontes/fake e faz
  merge/unmerge com atualização de detalhes, com evidência no journal + `phone -s moto unlock`.

#### D7 — WebView, sessão de plugin e login/Cloudflare

- **Status:** pendente
- **Needs:** C4, C5, D2, D4
- **Tipo:** UI + backend
- **Escopo:** ampliar `:feature:webview`/`WebViewRoute` (§4.12, §5.3, §6.6):
  barra/título/URL/progresso/erro com retry, fechar/abrir no navegador/copiar link/recarregar,
  JS/DOM storage, limpeza de dados; captura de cookies/localStorage/ sessionStorage de
  `NovelWebSession` para origem verificada com limites (16 KiB/256 chaves, snapshot ≤200000),
  persistida no storage do plugin e nunca em log/backup; `fetchViaWebview` via
  `HiddenWebViewFetcher`/fetcher do backend; handshake de login/Cloudflare de extensão/plugin que
  abre a rota, repete a operação uma vez ao voltar e mostra `novel_chapter_login_required`/
  `novel_chapter_blocked` quando necessário; deep links/redirects OAuth de tracker reutilizáveis por
  E2.
- **Done when:** testes Robolectric/Compose UI com página local e origem errada, limites de storage,
  falha de rede/retry e replay único; testes JVM de captura/replay; gate exit 0; Moto G53 abre
  página de login/Cloudflare local servida pelo aparelho/reverse, captura/limpa sessão e retoma
  leitura/capítulo, com evidência no journal + `phone -s moto unlock`.

#### D8 — Marco da Fase D

- **Status:** pendente
- **Needs:** D1, D2, D3, D4, D5, D6, D7
- **Tipo:** integração
- **Done when:** D1–D7 `verificado`; gate completo exit 0 + `checkComposeStability` separado;
  roteiro no Moto G53 cobrindo Navegar/local SAF/busca global/filtros de plugin,
  extensões/repos/Shizuku, migração por obra e lote, merge/unmerge, WebView/sessão e login simulado,
  com evidência no journal + `phone -s moto unlock`; `CHANGELOG.md`, divergências, TODO e journal
  atualizados; branch da fase integrado e publicado em `next`.

### Fase E — Configurações, backup, trackers e segurança

#### E1 — `:core:track`: nove trackers, serviços aprimorados e OAuth

- **Status:** verificado
- **Evidência:** fatia (a) na PR #1: contratos, OAuth com `state`/PKCE e AniList, MyAnimeList e
  Kitsu com testes MockWebServer (login, 401, timeout, cancelamento, busca e novel, vínculo, sync,
  erros e token fora de mensagens); ktlint, detekt e compilação JVM limpos; D-141..D-147. Fatia (b)
  na PR #1: Shikimori, Bangumi, MangaUpdates, Hikka, MangaBaka e ComicK com os mesmos testes, 361
  testes JVM no total; D-148..D-153. Fatia (c) na PR #1: serviços aprimorados Komga, Kavita e
  Suwayomi com `EnhancedTrackService` e `EnhancedSourceSettings`, 443 testes JVM no total;
  D-154..D-157. Fatia (d1) na PR #1: modelo comum de metadados (título, descrição, tags, escolha de
  capa medindo a imagem) e leitura de recomendações de AniList, MyAnimeList, MangaUpdates e ComicK,
  517 testes JVM no total; D-158..D-161. Fatia (d2) na PR #1: metadados dos nove trackers e
  recomendações de AniList, MyAnimeList, MangaUpdates, MangaBaka e ComicK, 676 testes JVM no total;
  D-162..D-166. Gate Gradle no CI verde em `a435026` (`:core:track:test`, detekt, ktlint, dprint e
  gitleaks); a ligação `TrackMetadataSync` com banco e cache de capas fica no E3, que já a inclui no
  escopo.
- **Needs:** A2
- **Tipo:** backend
- **Escopo:** criar `:core:track` (§4.10, §5.4) portando `data/track/*` de master/novel-support:
  serviços AniList(2), MyAnimeList(1), Kitsu(3), Shikimori(4), Bangumi(5), MangaUpdates(7),
  Hikka(10), MangaBaka(11), ComicK(12) e Enhanced Komga(6)/Kavita(8)/Suwayomi(9); `sync_id` fixo,
  login OAuth (auth URL/redirect/estado/token) e diálogo usuário/email/senha (Kitsu/MangaUpdates),
  logout, preferências privadas, endpoints/payloads/status/score/datas/User-Agents do fork,
  `supportsNovels`/`search(query, novel)` (AniList/MAL/Kitsu/MangaUpdates),
  pesquisa/refresh/vínculo/desvínculo, metadados (`TrackMetadataSync`) e recomendações
  (`TrackRecommendations`).
- **Done when:** testes MockWebServer com fixtures para cada serviço cobrem
  login/refresh/401/timeout/cancelamento, busca, vínculo, sync, novel e erros; token nunca aparece
  em log; gate exit 0.

#### E2 — UI de tracking e configurações de trackers

- **Status:** em execução
- **Evidência:** `:feature:tracking` na PR #1. Botão Tracking/Tracked no cabeçalho de Detalhes com o
  número de vínculos e a sheet do J2K: cartão por tracker com logo, status, capítulos, nota e datas
  de início/fim (com data sugerida), menu com abrir no navegador, copiar link, privado/público e
  remover (também no tracker, se quiser); busca e vínculo, vínculo privado, aviso ao trocar de
  vínculo, estado não logado com Log in. Configurações > Tracking com opções de progresso, serviços
  e serviços aprimorados, login OAuth pelo navegador com retorno validado por `state` e diálogo de
  usuário/senha, logout e tipo de nota do AniList. Testes `TrackingSheetViewModelTest`,
  `TrackingSheetReducerTest`, `TrackersViewModelTest`, `TrackerLoginSessionsTest`,
  `ReadingDatesTest`, `TrackingSheetContentTest`, `TrackersContentTest`, `EntryHeaderTest` e
  baselines claro/escuro/fonte 1,3/pt-BR da sheet, busca, diálogos e lista de trackers. Faltam a
  tela de detalhes do tracker (campos de sync, ordem de metadados, capa, tags, títulos),
  recomendações e a validação no aparelho; a sincronização em si é a E3.
- **Needs:** A3, C2, D7, E1
- **Tipo:** UI
- **Escopo:** criar `:feature:tracking` (§4.10, §4.9 Tracking): `TrackerLoginRoute`/tela de login
  OAuth (WebView) e diálogo de credenciais, sheet de tracking em Detalhes (estado não
  logado/logado/vinculado, buscar/vincular, status, score, datas, capítulo lido, privacidade,
  desvincular, conflitos/maior progresso), lista de trackers em Configurações (ícone, status,
  login/logout, descrição, seção de serviços aprimorados), tela de detalhes do tracker
  (`SettingsTrackerDetailsController`/ `TrackPreferences`: campos de sync, ordem de metadados, capa,
  tags, títulos, score AniList), recomendações/sugestões na UI; strings EN/pt-BR.
- **Done when:** testes de ViewModel/redutores e Compose UI/Roborazzi de sheet/login/lista/detalhes;
  gate exit 0; Moto G53 mostra trackers, abre login (OAuth/credenciais) contra stub local ou
  pré-estado semeado, vincula/edita/desvincula obra e altera opções de metadados, com evidência no
  journal + `phone -s moto unlock`.

#### E3 — Sincronização automática de trackers na leitura/biblioteca

- **Status:** pendente
- **Needs:** B5, C3, C4, E1
- **Tipo:** backend + integração
- **Escopo:** integrar `TrackManager`/`TrackService` (§6.1, §6.2, §4.10) com leitura (auto update
  após fim de capítulo, `track_marked_as_read`, `pref_tracking_for_online`,
  incógnito/`hasTrackers`), atualização de biblioteca (`Target.TRACKING`,
  `pref_auto_update_manga_sync_key`, `pref_auto_sync_progress_from_trackers_key`,
  `EnhancedTrackService`/`SmartCategorySync`),
  `TrackMetadataSync`/`DelayedTrackingUpdateJob`/backlog offline com retry, `TrackRecommendations` e
  atualização de status/ score/datas; cancelamento/erro por serviço sem bloquear leitura.
- **Done when:** testes com WorkManager/`MockWebServer` cobrem sync ao ler, marcar lido, sync
  bidirecional, metadados, recomendações, retry/offline e incógnito (incluindo exceção
  `hasTrackers`); gate exit 0; Moto G53 com tracker fake local lê capítulo e vê progresso/status
  sincronizado no servidor fake, com evidência no journal + `phone -s moto unlock`.

#### E4 — Configurações: shell, busca, reset, Geral e Aparência

- **Status:** pendente
- **Needs:** A2, A3, A6
- **Tipo:** UI
- **Escopo:** completar `:feature:settings` (§4.9) com tela principal, ícones (`ui_settings_icons`),
  busca indexando título/resumo de todas as seções, indicação de preferência alterada e restaurar
  padrão; Geral completo (starting tab, back to start, notificações, data, updater, atalhos,
  `app_language` en/pt-BR, demais chaves J2K); Aparência completa (`Themes` claro/escuro,
  `night_mode`, AMOLED, `ui_*`, `use_large_toolbar`, detalhes page prefs, navegação e aba Novel).
- **Done when:** testes de busca/reset/índice de chaves e Compose UI/Roborazzi de todas as seções
  nos temas claro/escuro/ AMOLED e font scale 1,3/2,0; gate exit 0; Moto G53 busca e altera
  preferências (tema/idioma/aba Novel/barra) e restaura padrão, com evidência no journal + `phone -s
  moto unlock`.

#### E5 — Configurações: Biblioteca, Leitor (Mangá|Novel), Downloads e Navegar

- **Status:** pendente
- **Needs:** A2, E4
- **Tipo:** UI
- **Escopo:** completar as seções de §4.9: Biblioteca
  (layout/grade/capas/badges/categorias/filtros/ordenação padrão/
  atualização/intervalo/restrições/`refresh_covers_too`/smart merge/auto-reread/por tipo), Leitor em
  abas **Mangá | Novel** (todos os grupos e chaves `pref_*`/`reader_*` e `novel_*`, importar/remover
  fonte, LUT `.cube` com seletor do sistema, validação 3D, cópia para `files/reader_lut.cube` e erro
  `reader_color_lut_invalid`, HDR/nitidez visíveis conforme suporte J2K), Downloads (armazenamento
  SAF, políticas, concorrência) e Navegar (atualização de extensões, idiomas, NSFW,
  ordenação/filtros, sugestões/histórico, migração, repositórios).
- **Done when:** testes de bindings/defaults J2K e Compose UI/Roborazzi das seções; gate exit 0;
  Moto G53 altera preferências de biblioteca/leitor mangá e novel/downloads/navegar e vê efeito
  imediato, com evidência no journal + `phone -s moto unlock`.

#### E6 — Backup/restauração: UI, automático e banco

- **Status:** pendente
- **Needs:** A4, E4
- **Tipo:** UI + backend
- **Escopo:** tela Configurações → Backup (§4.9) com criar backup (checkboxes/diálogo de flags do
  J2K, SAF, progresso, notificação), restaurar backup (seletor SAF, flags de restauração, validação,
  progresso, relatório de ignorados/erros, confirmação de fontes/trackers ausentes), exportar banco,
  backup automático (frequência, direção SAF, pasta SAF, `backup_slots` default 2,
  worker/WorkManager, pasta `automatic/`, nome `Backup.getBackupFilename()` e retenção por nome
  desc) e aviso de dados sensíveis; integração com `:core:backup` (A4).
- **Done when:** testes JVM/Robolectric/WorkManager de flags, progresso, retenção automática,
  relatório de ignorados e cancelamento; Compose UI/Roborazzi da tela/diálogos; gate exit 0; Moto
  G53 cria backup `.tachibk` em SAF, restaura em banco limpo com relatório, agenda/executa backup
  automático e exporta banco, com evidência no journal + `phone -s moto unlock`.

#### E7 — Segurança, bloqueio e incógnito

- **Status:** pendente
- **Needs:** A3, A6, E4
- **Tipo:** UI + integração
- **Escopo:** implementar §6.6/§4.9 Segurança: `LockGate`/`BiometricPrompt` com `use_biometrics`,
  `lock_after` (`last_unlock`, tempo ocioso), fallback `DEVICE_CREDENTIAL`/`BIOMETRIC_WEAK`, sem
  credencial cadastrada mostra orientação; `secure_screen_v2` (`FLAG_SECURE`
  ALWAYS/INCOGNITO/NEVER), `hide_notification_content`, incógnito global (`incognito_mode`) e por
  extensão (`incognito_extensions`) com barra/imersão/toolbar/seções J2K, bloqueio preservando a
  rota ao desbloquear, limpar dados WebView/cookies; tela Segurança (sem Firebase).
- **Done when:** testes JVM/Robolectric de gate/tempo/rota, reducer de bloquear/desbloquear, flags
  de tela e notificação; Compose UI/Roborazzi da tela/overlay; gate exit 0; Moto G53 ativa bloqueio,
  bloqueia/desbloqueia com credencial do aparelho (ou valida fallback/erro sem credencial), testa
  tela segura/incógnito e limpeza WebView, com evidência no journal + `phone -s moto unlock`.

#### E8 — Configurações avançadas, debug e manutenção

- **Status:** pendente
- **Needs:** A5, B5, D4, E4, E6
- **Tipo:** UI + backend
- **Escopo:** implementar §4.15/§4.9 Avançado: segundo plano/bateria (`disable_batt_opt`,
  `pref_dont_kill_my_app`), dados (limpar cache de capítulos/capas/notificações/downloads,
  `clean_downloaded_chapters`, `ClearDatabase` para histórico de itens fora da biblioteca com
  contagem por fonte, seleção/ordenação/inverse/uninstalled, confirmação e opção
  `clear_db_exclude_read`, remoção de histórico órfão via `deleteHistoryNoLastRead`,
  `clear_database_completed` e `database_clean`), rede (`clear_cookies`, `doh_provider`,
  FlareSolverr `*` + teste, `default_user_agent`), `refresh_lib_meta`/`refresh_teacking_meta`,
  importação manual `LegacyImportDialog`, telas `DebugController` (informações/logs/download de logs
  `dump_crash_logs`), `WorkerInfoController` (workers agendados/executar/cancelar),
  `BackupSchemaController` (schema/relatório).
- **Done when:** testes de ViewModel/ações com repositórios/WorkManager fake cobrem inclusive
  `ClearDatabase` preservando obras/capítulos da biblioteca, downloads, backup e `tachiyomi.db`, e
  inclusão do import legado manual; Compose UI/Roborazzi; gate exit 0; Moto G53 executa cada ação
  destrutiva com confirmação (incluindo limpar não-biblioteca), vê workers/schema/logs e importa
  banco legado manualmente, com evidência no journal + `phone -s moto unlock`.

#### E9 — Marco da Fase E

- **Status:** pendente
- **Needs:** E1, E2, E3, E4, E5, E6, E7, E8
- **Tipo:** integração
- **Done when:** E1–E8 `verificado`; gate completo exit 0 + `checkComposeStability` separado;
  roteiro no Moto G53 cobrindo Configurações completas/busca/reset,
  backup/restauração/automático/exportar banco, bloqueio/tela segura/incógnito, nove trackers +
  aprimorados com servidor fake e avançado/debug; evidência no journal + `phone -s moto unlock`;
  `CHANGELOG.md`, divergências, TODO e journal atualizados; branch da fase integrado e publicado em
  `next`.

### Fase F — Extras e fechamento

#### F1 — Mais, Sobre e Estatísticas

- **Status:** pendente
- **Needs:** A1, A3, A6
- **Tipo:** UI + backend
- **Escopo:** criar `:feature:more` (§4.11) com `MoreRoute`/overlay (Estatísticas, Sobre,
  Configurações, atualizações, overflow/incógnito), `AboutRoute` (versão/build/commit, verificar
  atualizações, links do J2K: mihon.app/redes/GitHub 8-six/tachiyomiJ2K, licenças OSS),
  `StatsRoute`/`StatsDetailsRoute` com consultas agregadas em `:core:data` (status, score, fonte,
  gênero, tipo, tempo de leitura, período/filtros) e gráficos Compose Canvas M3 sem MPAndroidChart;
  estados vazios/erro/carregando.
- **Done when:** testes JVM das consultas/estatísticas e Compose UI/Roborazzi de
  More/About/Stats/detalhes; gate exit 0; Moto G53 abre Mais/Sobre/Estatísticas, vê gráficos/filtros
  e licenças/links, com evidência no journal + `phone -s moto unlock`.

#### F2 — Widgets Glance, atalhos dinâmicos e deep links

- **Status:** pendente
- **Needs:** A1, A6, B4, C2, D2
- **Tipo:** UI + backend
- **Escopo:** implementar §4.14 em `:app`: `UpdatesGridGlanceWidget`/receiver/worker com
  capas/capítulos novos, estado bloqueado (`LockedWidget`) e atualização periódica;
  `MangaShortcutManager` com limite do sistema e prefs
  `show_series_shortcuts`/`show_sources_shortcuts`/`open_chapter_shortcuts`, atualização por
  leitura/biblioteca; deep links `VIEW`/intents para obra/fonte/capítulo/leitor com validação e cold
  start, erros visíveis sem crash.
- **Done when:** testes Robolectric/Compose UI de widget (glance/testing), receiver/worker, atalhos
  e resolução de deep links válidos/inválidos; gate exit 0; Moto G53 adiciona widget à tela inicial,
  confere atualização/bloqueio, cria/abre atalho e abre deep link em cold start, com evidência no
  journal + `phone -s moto unlock`.

#### F3 — Updater in-app (`:updater`)

- **Status:** pendente
- **Needs:** A2, A6, E4, F1
- **Tipo:** backend + UI
- **Escopo:** criar `:updater` (§4.13, §5.5) portando
  `AppUpdateChecker`/`GithubRelease`/`AppDownloadInstallJob`/UI de atualização:
  `GITHUB_REPO="8-six/tachiyomiJ2K"`, canais estável/nightly/beta, comparação de versão/commit,
  asset por ABI/universal (`tachi-` do `next` preferido), diálogo de versão/notas, download com
  progresso/notificação, verificação e instalação, preferência automática em Geral,
  `INCLUDE_UPDATER` ativo sem habilitar releases no CI.
- **Done when:** testes com `MockWebServer` para releases JSON/asset/erro/timeout/cancelamento e
  WorkManager para checagem automática; testes de UI/Roborazzi do diálogo/notificação; gate exit 0;
  Moto G53 verifica atualização contra stub local, mostra versão/notas e baixa instala, sem baixar
  APK real, com evidência no journal + `phone -s moto unlock`.

#### F4 — Acessibilidade, desempenho, baseline e auditoria final

- **Status:** pendente
- **Needs:** F1, F2, F3
- **Tipo:** QA + docs + UI
- **Escopo:** auditar e corrigir §10: TalkBack (rótulos/roles/foco/estados), alvos ≥48 dp, font
  scale 1,3/2,0, contraste claro/escuro/AMOLED, rotação/telas largas; rodar `checkComposeStability
  -Ptachi.composeReports=true` separado e corrigir parâmetros instáveis; atualizar baseline profile
  e macrobenchmarks no Moto G53 registrando números em `docs/performance.md` (commit `perf(...)`
  quando houver mudança de performance); revisar paridade de strings EN/pt-BR (sem literais em
  composables), `docs/j2k-divergences.md` (D-71+), checklist §4–§7 e tabela §7 completa; registrar
  limitações não verificadas.
- **Done when:** checklist §4–§7 sem lacunas conhecidas; `checkComposeStability` sem violação;
  baseline regenerado e `docs/performance.md` atualizado com dispositivo/data/log; auditoria de
  aparelho (TalkBack, fontes 1,3/2,0, temas, rotação, fluxos de
  leitura/biblioteca/downloads/backup/configurações) com evidência no journal e `phone -s moto
  unlock`; gate exit 0; `CHANGELOG.md`/TODO/docs atualizados.

#### F5 — Marco final

- **Status:** pendente
- **Needs:** F1, F2, F3, F4
- **Tipo:** integração
- **Done when:** todos os itens A1–F4 `verificado`; gate final completo exit 0 (`ktlintFormat
  quality unitTest`, verificação de migrações, `checkComposeStability` em comando separado,
  `:app:assembleDebug`/release build quando aplicável) e Moto G53 com roteiro completo de ponta a
  ponta (biblioteca/recents/atualizações, detalhes, leitores mangá/novel, EPUB/CBZ local,
  downloads/exportação, navegar/busca/extensões/plugins, migração/merge, configurações,
  backup/restauração, trackers fake, segurança, estatísticas, widgets/atalhos/deep links, updater
  stub) registrado no journal; `CHANGELOG.md`, `docs/j2k-divergences.md`, `docs/performance.md`,
  `.agents/docs/TODO.md` e journals atualizados; branch final integrado e publicado em `next` com
  `RELEASES_ENABLED` inalterado.

### Critério de pronto global

- Todos os 40 itens de tarefa (A1–A7, A9, B1–B5, C1–C8, D1–D7, E1–E8, F1–F4) `verificado` e os 6
  marcos (A8, B6, C9, D8, E9, F5) integrados em `next`, com as evidências no journal.
- `SPEC.md` §13.3 e §10 atendidos: gate limpo, migração v1/v2/v3→v4 verificada, sem warnings de
  stability nos composables novos, a11y/performance/baseline medidos, paridade de strings EN/pt-BR e
  divergências registradas.
