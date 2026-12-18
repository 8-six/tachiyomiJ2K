---
id: recents
type: spec
status: active
scope: feature/recents
updated: 2026-12-18
---

# Recentes, Histórico e Atualizações

Cobre o antigo §4.3 (Recentes, Histórico e Atualizações, `:feature:recents`). As regras de histórico
e do worker de atualização estão em [library.md](library.md) (§6.1).

## Behavior

### Recentes, Histórico e Atualizações (§4.3)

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

## Edge cases

- **Atualização em segundo plano:** configuração de intervalo e restrições na fase E; a tela
  funciona mesmo sem atualização automática habilitada.
- Histórico vazio mostra estado vazio; Atualizações sem dados mostra "sem atualizações" (acima).
- O chip de tipo Todos/Mangá/Novel só aparece quando há novel (acima).

## Acceptance criteria

O critério de saída da Fase B (Recentes/Histórico/Atualizações, worker de update/notificações,
aparelho abrindo histórico/recentes) está em [quality-and-closing.md](quality-and-closing.md) (§11).

## Differences from J2K

- Nenhuma além das registradas em `docs/references/j2k-divergences.md`.
