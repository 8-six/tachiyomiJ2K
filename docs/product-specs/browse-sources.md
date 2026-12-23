---
id: browse-sources
type: spec
status: active
scope: feature/browse
updated: 2026-12-18
---

# Navegar, fontes, busca global e pastas locais

Cobre o antigo §4.6 (Navegar, fontes, busca global e pastas locais, `:feature:browse`). Extensões,
plugins e repositórios estão em [extensions.md](extensions.md) (§4.7, §5.1, §5.2).

## Behavior

### Navegar, fontes, busca global e pastas locais (§4.6)

Referência: `feat/novel-support:ui/source/*`, `master:ui/source/*`,
`feat/novel-support:source/LocalSource.kt`,
`feat/novel-support:ui/setting/SettingsSourcesController.kt`.

- **Navegar (lista):** fontes instaladas + Local + plugins LNReader agrupados por
  idioma/repositório, ordenação e filtro de idioma (`source_languages`, `sources_sort`), busca de
  fonte, chips de tipo Mangá/Novel/Todos (`source_content_type`), seção de
  extensões/plugins/repositórios/migração numa bottom sheet com três abas, fixar/desafixar fontes,
  ocultar NSFW conforme `show_nsfw_source`; toque abre `SourceRoute`; long press/overflow para
  fixar, configurar fonte, abrir repositório/repositórios.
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
- **Categorias de fontes (J2K `SourceCategories`):** grupos de fontes com nome, guardados em
  `source_categories`. Navegar (`browse_source_category`) e a busca global
  (`global_search_source_category`) limitam cada um a sua lista a uma categoria; na busca global a
  categoria vale mais que "Somente fixadas". O seletor abre pelo menu de Navegar ou pelo chip da
  busca e leva à edição (criar, marcar fontes, excluir). Excluir a categoria ativa volta a mostrar
  todas.
- **Busca limitada a uma extensão:** o extra `filter` do intent `eu.kanade.tachiyomi.SEARCH` traz o
  pacote da extensão; a busca global pergunta só às fontes dela, com um chip que remove o limite.
  Sem a extensão instalada, busca em todas.
- **Buscas salvas na folha de filtros:** a primeira linha da folha abre o histórico de buscas,
  quando há alguma salva para a fonte.
- **Pastas locais:** tela `LocalFoldersRoute` abre `ACTION_OPEN_DOCUMENT_TREE` via SAF, persiste
  permissão de leitura/escrita, lista pastas adicionadas com tamanho/caminho e permite remover; o
  LocalSource lê `files/local` interno como fallback e as árvores SAF persistidas como raízes
  locais, detectando diretórios de mangá/EPUB/CBZ/ZIP/RAR, capas, metadados e EPUB como
  livro/quadrinho (§6.1). Não pede `MANAGE_EXTERNAL_STORAGE`; guia de ajuda do J2K é adaptado para
  orientar pastas locais.
- **Edição de obra local:** salvar a edição grava também o arquivo de detalhes e a capa na pasta da
  obra (ou na pasta local do app, quando a obra vem de uma pasta escolhida, que só é lida). O banco
  continua a mostrar a edição (D-301).
- **Configuração de fonte:** tela Compose gerada a partir de
  `ConfigurableSource.getSourcePreferences()`/preferências XML expostas pela ABI da extensão, com
  suporte a tipos do J2K (`Text`, `Switch`, `Select`, lista, checkbox, etc.) via ponte
  Android/Compose, e para `pluginSettings` de plugins LNReader (Text/Switch/Select/CheckboxGroup)
  persistidos.

As preferências de Navegar em Configurações estão em [settings.md](settings.md) (§4.9).

## Edge cases

Casos acima: estado inicial/vazio/erro com retry ao navegar numa fonte; estado vazio/erro por fonte
com retry e resultado parcial na busca global, com cancelamento; fonte sem resultado omitida
conforme `onlySearchWithResults`; busca vazia com filtros segue o J2K; o LocalSource cai em
`files/local` quando não há árvore SAF.

## Acceptance criteria

O critério de saída da Fase D (Navegar fontes/global/local SAF, incluindo `LocalFoldersRoute` com
árvore SAF e fallback `files/local`; aparelho com fonte pública e pasta SAF) está em
[quality-and-closing.md](quality-and-closing.md) (§11).

## Differences from J2K

- Pastas locais usam SAF e não pedem `MANAGE_EXTERNAL_STORAGE`; o guia de ajuda do J2K é adaptado
  (Pastas locais, acima).
- Demais divergências: `docs/references/j2k-divergences.md`.
