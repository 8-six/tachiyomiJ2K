---
id: quality-and-closing
type: spec
status: active
scope: repo
updated: 2026-12-18
---

# Qualidade, fases e fechamento

Cobre o antigo §8 (TODO e fases), o §10 (Requisitos transversais) nas partes §10.3 (Testes e
validação) e §10.4 (Desempenho), o §11 (Fases e critérios de saída) e o §13.3 (Critério de pronto
global). Segurança (§10.1) está em [security-and-privacy.md](security-and-privacy.md) e
acessibilidade (§10.2) em [design-system.md](design-system.md).

## Behavior

### TODO e fases (§8)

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

### Desempenho (§10.4)

- Manter os limites já entregues (cache de páginas/texto, prefetch por origem, leitura de EPUB sob
  demanda, limite de contexto JS, decode de CBZ/EPUB limitado, cache de layout novel limitado por
  memória). Imagens de capa com Coil em tamanho adequado; listas com chaves estáveis e sem trabalho
  pesado no main thread; operações de banco em IO dispatcher injetado.
- Baseline profile e macrobenchmarks: gerar/atualizar antes de release ou após mudança relevante de
  partida/rolagem, em commit `perf(...)` com números em `docs/performance.md` (mesmo
  aparelho/condições anteriores). Metas J2K da branch novel (30 mil caracteres parse/primeiro
  quadro, cache de layout limitado) são referência, não promessa; medir e registrar.

## Edge cases

- Tarefas de backend não exigem aparelho por tarefa: usam JVM/fixtures, e o marco integrado cobre o
  aparelho (§8, acima).
- Falta de memória no gate: reduza `--max-workers` (§0.1, em [overview.md](overview.md)).

## Acceptance criteria

### Testes e validação (§10.3)

- Testes JUnit Jupiter para reducers/domínio/repositórios; Robolectric + Compose UI para interações
  de cada `XContent`; Roborazzi com baselines para estados visíveis (claro/escuro/AMOLED quando
  aplicável); testes de migração SQLDelight; testes de backup com fixtures reais/sintéticas;
  MockWebServer para trackers/repositórios/updater/plugins; WorkManager test para workers.
- Gate por tarefa/marco: `systemd-run --user --scope --quiet -p MemoryMax=6G -p MemorySwapMax=0
  flock -w 1200 <arquivo de lock do Gradle da máquina> ./gradlew ktlintFormat quality unitTest
  --build-cache --max-workers=2`, com exit 0 e as variáveis
  `JAVA_HOME`/`ANDROID_HOME`/`GRADLE_USER_HOME` do ambiente; encerrar ao fim somente daemons/workers
  próprios (por linha de comando e início, ou o script local `kill-tachi-gradle.py`).
  `checkComposeStability -Ptachi.composeReports=true` roda em comando separado, nunca junto com
  `unitTest`; `:app:assembleDebug` quando a tarefa gerar mudança instalável para o aparelho.
- Toda tarefa de UI tem roteiro de aparelho no Moto G53 (`phone -s moto`), sem `adb` direto;
  captura/observação e `phone -s moto unlock` ao final; registrar comandos/resultados no journal.
  Marcar `TODO.md` só com essa evidência.
- Testes de acessibilidade: TalkBack básico, font scale 1,3/2,0, claro/escuro/AMOLED, rotação;
  testes de desempenho (macrobenchmark/baseline) nos marcos onde houver mudança de partida/rolagem.

### Fases e critérios de saída (§11)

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

### Critério de pronto global (§13.3)

- Todos os itens `A1`–`F4` verificados no `.agents/docs/TODO.md`; todos os marcos `A8`–`F5`
  integrados em `next`.
- Gate final completo sem falhas; testes JVM/Robolectric/Roborazzi verdes;
  `verifyMainTachiDatabaseMigration` verde; sem warnings de Compose stability nos composables novos;
  `CHANGELOG.md`, `docs/j2k-divergences.md`, `TODO.md` e journals atualizados; Moto G53 com
  evidência de leitura mangá/novel, biblioteca, downloads, backup, configurações, trackers fake e
  widgets/atalhos; `docs/performance.md` atualizado com as medições feitas.

## Differences from J2K

- As metas de desempenho do J2K (branch novel) são referência, não promessa (§10.4, acima).
- Demais divergências: `docs/references/j2k-divergences.md`.
