# Continuação da migração J2K → Tachi

Atualizado em 2026-12-18, a cada push da PR #1. Este arquivo é o que um chat ou uma máquina nova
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
- Plano em blocos (2026-12-17): o owner pediu para refazer as tarefas só a partir da SPEC, na ordem
  mais rápida. Primeiro os blocos adiantados, depois os restos de tarefas meio feitas, depois o
  resto por trilha livre; nada fica meio feito na PR.
- Resumo para o owner a cada ~30 minutos de trabalho, com a primeira linha "X de N unidades prontas"
  e o % que falta, uma tabela Bloco | Estado | Detalhe (com os ajudantes rodando) e uma tabela
  Trilha | Ainda por fazer.
- Aparelhos (2026-12-18): o owner ligou um desktop com adb na rede local para o Moto G53 e o Galaxy
  A54 (este tem um TachiyomiJ2K funcional para referência). Outra sessão testa o APK do CI verde
  neles; o Q2 usa esses testes e não depende mais de o owner testar à mão.
- Ajudantes (2026-12-18): o owner pediu 5 em paralelo, cada um numa trilha dona das suas pastas. As
  sessões no desktop do owner só testam nos aparelhos e analisam telas; todo código é feito aqui.
  Achados delas viram blocos U (paridade de UI) ou R9 (bugs). O guia de M3 Expressive está em
  `docs/m3-expressive-reference.md` e vale para os blocos de UI.
- B6 (marco da Fase B) fechou só com o CI verde da PR. A validação no Moto G53 de B2–B5 fica
  pendente por decisão do owner, e nada é publicado em `next` sem pedido explícito dele.
- Limite de tamanho do APK (`tachi.apkSizeBudgetKiB`): 65.536 KiB (64 MiB), definido pelo owner em
  2026-12-17 quando o universal passou de 19.456 KiB. Não suba nem baixe sem pedido dele.

## Estado das tarefas

O `TODO.md` foi refeito em 2026-12-17 a pedido do owner: o plano por fases (A1–F5) virou blocos por
módulo que fecham inteiros e entram na PR um a um, sem ordem de fases. A validação no Moto G53 de
todos os blocos fica junta no bloco `Q2` (por decisão do owner ao fechar B6 só com o CI). Contagem
para o owner: 96 de 109 unidades prontas (tabelas "Feito" e "Blocos" do `TODO.md`).

Nenhum bloco fica só em branch local: tudo o que os ajudantes entregaram já está na PR, e o que
sobrou de cada bloco virou um bloco com sufixo (R1c, R4b, R5c, M1b, R2b, T2b, R3b, S3b, N2b, R7b,
R5d, X1b, K1 a K8 do contrato de docs e agentes).

Ajudantes: a ferramenta de subagente segura a sessão principal até o fim, então eles rodam em lote
de até 3, um por trilha, com cerca de 35 minutos cada; o que não fechar vira bloco novo. Regras em
`/home/claude/wt/RULES.md`; integração por cherry-pick, gate e push a cada bloco.

## Fila dos testes nos celulares (depois do TODO)

O owner pediu em 2026-12-18 para fechar todos os blocos do TODO antes de corrigir o que os testes no
G53 acharam. Já corrigido: MangaDex com 0 capítulos (`05a75174f`) e o commit no Sobre (`9003552a1`).
Na fila, do teste do APK de `666c620`:

- Recentes sem o menu ⋮ e Biblioteca com ⋮ sem efeito (o código liga os dois; reconferir com um APK
  que mostra o commit no Sobre).
- Sem atalhos do launcher (X2) e sem exportar EPUB nos Detalhes (R8b): mesma reconferência.
- "Ler como livro" sem efeito visível: o menu deve trocar para "Ler como quadrinho" e o capítulo
  abrir no leitor de novel.
- Migração: busca automática sem resultado para uma obra de teste; a busca manual fica no ⋮ de cada
  linha do lote e no campo "Online" da migração de uma obra.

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

Os IDs de divergência usados vão até D-238. Use o próximo livre (confira o maior D em
`docs/j2k-divergences.md` antes de reservar).
