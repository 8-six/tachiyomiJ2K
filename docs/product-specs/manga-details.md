---
id: manga-details
type: spec
status: active
scope: feature/manga
updated: 2026-12-18
---

# Detalhes da obra

Cobre o antigo §4.4 (Detalhes da obra, `:feature:manga`). O merge de fontes (`MergedSource`) está em
[migration.md](migration.md) (§6.4) e o tracking em [tracking.md](tracking.md) (§4.10).

## Behavior

### Detalhes da obra (§4.4)

Referência: `feat/novel-support:ui/manga/*` (inclui `MangaDetailsController`, `EditMangaDialog`,
`CoverCropDialog`, `SuggestionsController`, `chapter/*`).

- **Cabeçalho:** capa, título, autor/artista, fonte, estado, gêneros, descrição renderizada (HTML
  com links e imagens se `render_description_images`), cor de tema derivada da capa; botões/ações de
  continuar leitura, favoritar/remover, baixar, migrar, tracking (quando fase E estiver pronta),
  compartilhar, abrir no navegador, editar, capa inteira.
- **Capítulos:** lista virtualizada com filtros e ordenação do J2K (lido/não lido, baixado/não
  baixado, favorito, scanlator, ordem por número/fonte/data, ascendente/descendente, modo
  lista/compacto, ocultar títulos, marcar como lido ao abrir, etc.); agrupamento/ocultação de
  duplicatas por scanlator com `smart_scanlator_merge`; seletor de scanlators e prioridade de
  scanlators; ações de capítulo: abrir, marcar lido/não lido, favoritar com cor,
  baixar/cancelar/remover download, compartilhar, abrir no navegador; seleção em massa de capítulos.
- **Ações locais/novel:** para EPUB local, opção `Ler como livro`/`Ler como quadrinho`
  (`action_read_as`) gravando `content_type_locked`; para novel com capítulos baixados, opção
  `Exportar como EPUB` (`action_export_epub`); para obra baixada, indicadores de capítulos
  disponíveis offline.
- **Sugestões:** linha de obras relacionadas/recomendadas como J2K (`SuggestionsController`), com
  carregamento assíncrono e estado vazio.
- **Merge:** seção/ações de fontes mescladas quando existirem (`Merged sources`, adicionar/remover
  fonte, prioridade, detalhes, updates, unmerge) ligadas na fase D.

## Edge cases

### Estados (§4.4)

- **Estados:** carregando, obra não encontrada, erro de fonte com retry, offline com conteúdo
  baixado, lista de capítulos vazia. Capítulo inválido/ausente mostra erro do leitor existente.

## Acceptance criteria

O critério de saída da Fase C (Entry completo) está em
[quality-and-closing.md](quality-and-closing.md) (§11).

## Differences from J2K

- Nenhuma além das registradas em `docs/references/j2k-divergences.md`.
