# Detalhes da obra

Cobre o antigo §4.4 (Detalhes da obra, `:feature:manga`). O merge de fontes (`MergedSource`) está em
[migration.md](migration.md) e o tracking em [tracking.md](tracking.md).

## Behavior

### Detalhes da obra

Referência: `feat/novel-support:ui/manga/*` (inclui `MangaDetailsController`, `EditMangaDialog`,
`CoverCropDialog`, `SuggestionsController`, `chapter/*`).

## Edge cases

### Estados

- **Estados:** carregando, obra não encontrada, erro de fonte com retry, offline com conteúdo
  baixado, lista de capítulos vazia. Capítulo inválido/ausente mostra erro do leitor existente.
