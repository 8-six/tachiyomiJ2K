---
id: widgets-shortcuts-deep-links
type: spec
status: active
scope: app
updated: 2026-12-18
---

# Widgets, atalhos e deep links

Cobre o antigo §4.14 (Widgets, atalhos e deep links, em `:app`) e a parte de widgets do §6.7
(Estatísticas e widgets). A parte de estatísticas do §6.7 está em
[more-and-about.md](more-and-about.md).

## Behavior

### Widgets, atalhos e deep links (§4.14)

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

- **Busca por intent:** `eu.kanade.tachiyomi.SEARCH` aceita `query`, `filter` (pacote da extensão) e
  `sourceId`/`sourceName`/`searchQuery`; com uma fonte instalada a busca roda nela. Texto ou link
  compartilhado que uma extensão instalada (não privada) sabe abrir vai para ela, como no J2K, e ela
  devolve uma busca com `filter`; o resto vai para a busca global.

### Widgets: dados (§6.7)

- Widgets/atalhos consultam dados via repositórios/`DownloadManager` e agendam atualização por
  WorkManager/Glance; nunca mantêm cópia divergente da biblioteca.

## Edge cases

- Widget mostra `LockedWidget` quando o app está bloqueado (acima).
- Atalho aberto com o app em cold start abre a rota correspondente (acima).
- Deep link inválido mostra erro sem crash; deep links validam parâmetros antes de abrir rotas e
  leitores ([security-and-privacy.md](security-and-privacy.md), §10.1).

## Acceptance criteria

O critério de saída da Fase F (widgets/atalhos/deep links) está em
[quality-and-closing.md](quality-and-closing.md) (§11).

## Differences from J2K

- Nenhuma além das registradas em `docs/references/j2k-divergences.md`.
