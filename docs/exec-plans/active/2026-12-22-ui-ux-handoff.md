---
id: 2026-12-22-ui-ux-handoff
type: plan
status: active
scope: repo
updated: 2026-12-22
---

# Handoff: rodada de UI/UX após o teste do owner

## Objective

Atender o que o owner apontou ao testar o Tachi Nightly, e depois terminar a paridade com o J2K
([checklist](2026-12-19-j2k-parity-checklist.md), 47 itens abertos).

## Context

O owner testou o nightly e pediu o seguinte.

- Falta muita transição e motion; ícones da barra inferior sem animação; toque na barra com fundo
  branco.
- Reorganizar as configurações pelo que é lógico estar junto, sem copiar a ordem do Tachiyomi.
- Seletor de tema em modo automático por padrão: escolher um tema que troca claro e escuro sozinho,
  no estilo da bottom sheet da home.
- Títulos das páginas principais desalinhados; tudo grande e em negrito demais, o padrão deve ser
  próximo do TachiyomiJ2K.
- Extensões reais não funcionam. Testar com o repositório do Keiyoushi.
- Extensões e repositórios em bottom sheet, não no menu "...".
- Esconder os atalhos da busca.
- Em Recentes, um calendário bonito de lançamentos previstos, calculado automaticamente.
- Tela de mangá e novel "horrível e incompleta"; edição em bottom sheet; o ícone de filtro na linha
  da contagem de capítulos; faltam sempre os botões voltar e busca no topo.

## Decisões

O owner aceitou as sugestões abaixo e a ordem de trabalho.

- UI/UX: tudo muda, menos as bottom sheets e parte da home, que servem de modelo (leitura do agente
  da resposta "1. Ui/Ux, tudo exceto bottomsheet e parte da home").
- Referência: J2K da `master` (`git show origin/master:<caminho>`), mesmo layout com M3 Expressive.
- Tamanhos do J2K por padrão; o controle de tamanho continua.
- Tema: um carrossel, cada cartão mostrando claro e escuro, modo Auto por padrão.
- Transições do J2K (eixo compartilhado, fade through, voltar preditivo).
- Configurações: Aparência (tema, tamanho, animação, barra, idioma, data), Biblioteca, Leitura
  (mangá e novel), Fontes e downloads, Rastreamento, Backup e armazenamento, Segurança, Avançado,
  Sobre. A seção Geral deixa de existir.
- Calendário: filtro "Próximos" em Recentes, mês no topo e lista por dia, data estimada pelo
  intervalo entre os últimos capítulos das obras em andamento, marcada como "previsto".
- Edição com capas por volume (MangaBaka) e preenchimento automático: aprovado.
- Cada lote verificado pode ir para a `next`, que publica o nightly.
- No máximo 3 agentes em paralelo.

## Next step

Conferir o nightly do lote enviado e, na branch de trabalho, rodar o gate sobre os dois commits
`wip`.

## Estado

| Onde                             | O que tem                                                              |
| -------------------------------- | ---------------------------------------------------------------------- |
| `next`                           | Base `e447b17fa`; o lote até `ea67a2e67` vai para lá se passar         |
| `ea67a2e67` e anteriores         | Transições, barra animada, títulos, tamanhos, busca, link do Keiyoushi |
| `3f6a093aa` (wip, não conferido) | Folha de Extensões, Repositórios e Migração em Navegar                 |
| `bf8dd4502` (wip, não conferido) | Tela de detalhes, menus, folha de edição, capas MangaBaka, ADR 0016    |

Os dois commits `wip` foram feitos com os agentes interrompidos: nada neles foi compilado ou testado
como commit, e há um conflito de documentação resolvido mantendo os dois lados. Eles ficam só na
branch de trabalho. Antes de ir para a `next`, rode o gate, revise os PNGs e troque a mensagem
`chore: wip` por commits normais em um commit novo (sem reescrever o que já foi enviado).

## Steps

1. Terminar extensões: instalação nos dois modos, confiança, carregamento de classes no build
   nightly (R8) e navegação de uma fonte real. A falha no aparelho ainda não foi localizada.
2. Terminar e verificar detalhes e edição; confirmar a causa dos botões ausentes no topo.
3. Configurações reorganizadas, seletor de tema, calendário.
4. Movimento e toque: nada foi visto rodando; o owner precisa conferir no aparelho, inclusive o jank
   do Moto G53 (tech-debt item 23) e a capa sobre a lista.
5. Checklist de paridade.
6. Branches antigas: o owner apaga na página do GitHub (o proxy recusa exclusão e tags).

Achados detalhados: [auditoria](../../references/2026-12-22-ui-audit.md). Os prints do owner não
estão no repositório.

## Ambiente

- `ANDROID_HOME=/opt/android-sdk`; 4 CPUs, 15 GB, sem swap: uma compilação por vez entre agentes.
- `core/extension`: `PrivateExtensionStoreTest` falha só porque o container roda como root.
- `dprint` não baixa plugins: instale `@dprint/json`, `@dprint/markdown`, `@dprint/toml` e
  `dprint-plugin-yaml` do npm e passe os `.wasm` em `--plugins`.
- O índice do Keiyoushi é `index.pb`; `repo.json` não existe mais.

## Verification

`dprint check`, `ktlintCheck`, `quality`, `unitTest`, `checkComposeStability`, assemble e tamanho do
APK, `check_docs.py`, conforme o `AGENTS.md`.
