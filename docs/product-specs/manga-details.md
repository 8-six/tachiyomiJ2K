---
id: manga-details
type: spec
status: active
scope: feature/manga
updated: 2026-12-22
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
- **Tela:** barra transparente sobre o fundo (voltar, busca, baixar, menu), que ganha cor ao rolar.
  Os botões aparecem desde o primeiro quadro; busca e baixar ficam desativados até haver capítulos,
  e uma obra local não tem baixar. Ações planas, descrição com fade, contagem com o botão de filtro,
  capítulos em grupos de cartões compactos com botão de download redondo. As opções de um capítulo
  ficam na barra de seleção quando só ele está marcado.
- **Tablet em paisagem:** com a janela mais larga que alta e 600 dp ou mais de altura, o cabeçalho
  fica à esquerda (40% da largura) e os capítulos à direita, cada lado com sua rolagem. O painel do
  cabeçalho tem a descrição aberta, o botão de leitura e as sugestões; a contagem com o filtro fica
  no topo dos capítulos. Telefones e tablets em retrato mantêm uma lista só.
- **Abertura:** a biblioteca, uma fonte e a pesquisa global passam título e capa; o cabeçalho mostra
  os dois no primeiro quadro e o resto entra em fade. Das outras telas, o cabeçalho espera o banco.
- **Capa:** toque abre a capa inteira, com salvar, compartilhar e, na biblioteca, substituir. Toque
  longo copia, e cola a imagem da área de transferência em uma obra da biblioteca. Substituir e
  colar abrem o editor com a imagem.
- **Enquadrar:** uma imagem escolhida ou colada abre em uma moldura 2:3, com arrastar, pinça e
  botões de mover e ampliar que fazem o mesmo. "Recortar" usa o que a moldura mostra, "Usar como
  está" mantém a imagem inteira e Cancelar mantém a capa anterior. As capas dos rastreadores não
  passam por ela. A leitura vai até 32 MiB; o que é guardado cabe em 4 MiB, e uma foto maior usada
  inteira é gravada de novo em até 2048 px por lado.
- **Menus:** um ícone por item; os submenus trocam o conteúdo no lugar, com título e voltar.
  "Atualizar monitoramento" aparece com um serviço vinculado. Na ordenação, a seta fica na opção
  ativa, e tocar nela inverte a direção.
- **Editar:** bottom sheet com Cancelar/Salvar fixos; carrossel com a capa atual e as capas dos
  rastreadores (volumes do MangaBaka, ADR 0016), ordenadas por volume, idioma ou fonte; imagem do
  aparelho ou colada; título, autor, artista, descrição, estado, cada um com o valor original e
  restaurar quando mudou; tags com adicionar, remover e as tags da fonte fora de uso; preenchimento
  pelos rastreadores e comparação campo a campo. Nada é salvo antes de Salvar, e sair com mudanças
  pergunta antes.
- **Serviços no editor:** nunca bloqueiam editar ou salvar. O que falhou aparece pelo nome com
  "Tentar de novo"; salvar com uma capa ainda carregando guarda os campos e aplica a capa depois.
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
