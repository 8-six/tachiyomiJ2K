# Continuação da migração J2K → Tachi

Atualizado em 2026-12-17, a cada push da PR #1. Este arquivo é o que um chat ou uma máquina nova
precisa para continuar o trabalho só a partir do repositório. As regras de engenharia, testes,
commits e subagents estão em `AGENTS.md`; o contexto de ambiente (URLs, fontes J2K, comandos) em
`SPEC.md` §0.1. A fonte de verdade do progresso, tarefa a tarefa, é `TODO.md`; as divergências do
J2K estão em `docs/j2k-divergences.md` e o que mudou em `CHANGELOG.md`. Os journals em
`.agents/docs/` são locais e ficam fora do Git: tudo que importa deles está resumido aqui e no
`TODO.md`.

## Onde está o trabalho

- Repositório `https://github.com/8-six/tachiyomiJ2K`. A PR #1 (rascunho) leva o branch
  `feat/complete-migration` para `next`. Todo commit novo vai para esse branch, com push a cada
  etapa.
- Referência J2K somente leitura no mesmo remoto: `master` (J2K estável) e `feat/novel-support`
  (novel, plugins e leitor de novel). Use `git show origin/master:<caminho>`.
- Commits: Conventional Commits, só o assunto (minúsculo, até 72 caracteres), sem corpo nem
  `Co-authored-by`, identidade do owner.

## Decisões do owner (2026-12-17)

- Terminar a PR sem depender dele, com foco em paridade de UI com o TachiyomiJ2K e Material 3
  Expressive (a Home do J2K é a referência que ele gosta), desempenho e estabilidade.
- Paralelizar com no máximo 3 subagents, cada um no seu worktree; só a sessão principal integra,
  roda o gate, commita e faz push na PR. Subagents rodam em segundo plano; integre cada um assim que
  terminar, sem esperar o lote inteiro.
- Resumo para o owner a cada ~30 minutos de trabalho, e um aviso em cada marco (B6, C9, D8, E9, F5)
  com quantas das 47 tarefas estão verificadas.
- B6 (marco da Fase B) fechou só com o CI verde da PR. A validação no Moto G53 de B2–B5 fica
  pendente por decisão do owner, e nada é publicado em `next` sem pedido explícito dele.
- Limite de tamanho do APK (`tachi.apkSizeBudgetKiB`): 65.536 KiB (64 MiB), definido pelo owner em
  2026-12-17 quando o universal passou de 19.456 KiB. Não suba nem baixe sem pedido dele.

## Estado das tarefas

Verificadas (18 de 47): A1–A9, B1–B6, C1, C6, E1. B6 fechou com o CI verde no run `50101996728`
(`34183663c`); B2–B5 têm a validação no aparelho pendente por decisão do owner.

Em execução na PR, com o que falta no `TODO.md` de cada uma:

- **C2:** fatias (a) regras e controles de capítulos, (b) cabeçalho J2K e (c) seleção em massa
  (D-181) feitas; faltam recomendadas, ganchos de tracking e de fontes mescladas, exportar EPUB (C8)
  e aparelho.
- **C4:** fatia (a) do leitor de novel: três modos, janela de capítulos, painel de ajustes, slider e
  posição por offset (D-182); faltam seleção/destaques, busca, auto-scroll, fontes importadas,
  blocos, sumário, teclas e aparelho (lista completa no `TODO.md`).
- **C3:** primeira fatia do leitor de mangá integrada (modos, barras, zonas de toque, teclas,
  rotação, transições); faltam página dupla, corte de bordas, brilho e filtro de cor, auto-scroll,
  LUT/HDR, salvar/compartilhar página e aparelho.
- **C7:** fila de downloads e tela de armazenamento; falta aparelho.
- **E2:** sheet de tracking nos Detalhes e Configurações > Tracking; faltam a tela de detalhes do
  tracker, recomendações e aparelho.
- **D3:** busca global e busca por gênero no cabeçalho; falta aparelho.
- **D4:** lista (D-178), detalhes (D-179) e repositórios (D-180) feitos; o seletor do modo de
  instalação veio com a D5; falta aparelho.
- **D5:** modo Shizuku com volta ao instalador do sistema (D-183) e seção Navegar nas Configurações;
  falta instalação real com Shizuku/Sui e o fallback no aparelho.
- **D1, D2:** fontes, configurações, pastas locais SAF e navegação dentro da fonte; falta aparelho.

Ajudantes: a ferramenta de subagente segura a sessão principal até o fim, então eles rodam em lote
(até 3 de uma vez, cada um em `/home/claude/wt/<tarefa>` no branch `wip/<tarefa>`, regras em
`/home/claude/wt/RULES.md`) e a sessão integra com cherry-pick ao fim de cada lote. Lote integrado:
`wip/c2-chapters`, `wip/d5-shizuku`, `wip/c4-novel-reader`.

Pendentes, na ordem sugerida: C5, C8 e C9; D6–D8; E3–E9; F1–F5.

## Como verificar

- `:app` depende de `com.github.mihonapp:injekt` do jitpack. Onde o jitpack estiver bloqueado, um
  stub local de Maven (fora do Git) permite compilar e testar o app com `--init-script`; o CI usa o
  jitpack normal.
- Gate por módulo: `:X:quality` e `:X:unitTest` (`:X:test` nos módulos `core`),
  `checkComposeStability -Ptachi.composeReports=true` nos módulos de UI. O CI roda também detekt com
  tipos (`detektDebug`) e Android Lint (`lintDebug`), que pegam o que o `quality` local não pega:
  rode-os no app antes do push.
- Com memória curta, aumente o metaspace do Gradle (`-Dorg.gradle.jvmargs="-Xmx3g
  -XX:MaxMetaspaceSize=1536m"`) e divida o gate em partes.
- Depois do push, confira o CI da PR antes de marcar qualquer tarefa como verificada.

## Divergências e IDs

Os IDs de divergência usados vão até D-183. Use o próximo livre (confira o maior D em
`docs/j2k-divergences.md` antes de reservar).
