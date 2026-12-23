---
id: library
type: spec
status: active
scope: feature/library
updated: 2026-12-23
---

# Biblioteca

Cobre o antigo §4.2 (Biblioteca, `:feature:library`) e o §6.1 (Biblioteca, categorias, busca e
atualização).

## Behavior

### Biblioteca (§4.2)

Referência: `master:ui/library/*` e `feat/novel-support:ui/library/*`.

- **Conteúdo:** seções de categoria do tipo selecionado (`kind = MANGA` ou `NOVEL`), percorridas
  pelo hopper do J2K (categoria anterior, lista de categorias, próxima categoria) e com o nome da
  seção visível como subtítulo da busca flutuante, com categoria Padrão, categoria selecionada
  persistida (`last_used_category`/`novel_last_used_category`) e ordem da categoria no topo
  (`last_used_category_at_top`). Dentro de cada categoria, obras em lista, grade ou grade escalonada
  conforme `pref_display_library_layout` do tipo; tamanho de grade (`grid_size_float`), grade
  uniforme (`uniform_grid`), contorno de capa (`outline_on_covers`), autor compacto
  (`compact_grid_authors`), razão/cor da capa (`cover_ratio`, `cover_colors`), itens não lidos,
  selos e número de itens da categoria (`display_number_of_items`) seguem as preferências do J2K.
- **Cabeçalhos e gestos:** categorias recolhíveis/expansíveis; arrastar para reordenar obras dentro
  da categoria quando a ordenação é manual; arrastar categorias no seletor/gerenciador;
  pull-to-refresh atualiza a biblioteca; toque abre `EntryRoute`; toque longo inicia seleção em
  massa.
- **Busca e filtros:** barra de busca com histórico/sugestões (`show_library_search_suggestions`) e
  sintaxe de busca do J2K; filtros `downloaded`, `unread`, `completed`, `tracked`, `manga_type`,
  gênero/tag, fonte e idioma quando suportados; `show_empty_categories_filtering` controla
  categorias vazias; filtros e ordenação são por tipo (manga/novel) como no J2K.
- **Uma categoria por vez:** com `show_all_categories` desligado e agrupamento por categoria, a
  lista mostra só a categoria escolhida no seletor e a busca olha dentro dela. O botão no campo de
  busca (`show_all_categories_when_searching_single_category`) alarga a busca a todas as categorias,
  abertas.
- **Construtor da busca (`Show entries that…`):** com a busca aberta, um botão abre a folha do J2K:
  incluir ou excluir, opcional ("ou", só quando já há texto) e os campos. Texto entra entre aspas
  com o cursor dentro; tipo de série e cor do marcador têm menu; números têm mais que, exatamente e
  menos que; data de inclusão tem depois, exatamente, antes e entre, com calendário da primeira obra
  adicionada até hoje. A nota só aparece com um rastreador conectado (D-312).
- **Ordenação:** drag-and-drop, título, última leitura, data de adição, não lidos, total de
  capítulos, último capítulo, autor, artista, fonte e ordem de leitura; sentidos
  ascendente/descendente; ordenação própria por categoria (`manga_sort`).
- **Categorias dinâmicas:** os critérios são os de `LibraryGroup` do J2K (`BY_DEFAULT`/categorias,
  `BY_TAG`, `BY_SOURCE`, `BY_STATUS`, `BY_TRACK_STATUS`, `BY_AUTHOR`, `BY_LANGUAGE`, `UNGROUPED`) e
  as flags de agrupamento de categoria do J2K; mangá e novel são abas separadas e não há agrupamento
  por tipo. O cálculo vem do domínio (`LibraryGrouper`/`LibraryFiltering`), não da UI. A categoria
  dinâmica não é editável como lista manual e mostra o critério no cabeçalho/seletor.
- **Biblioteca filtrada:** uma linha das estatísticas detalhadas abre uma página só com as obras
  daquele grupo (estado, rastreamento, tipo, fontes, idiomas, tags, nota, ano de início, número de
  capítulos, categorias), como `FilteredLibraryController`. A barra tem voltar, título, agrupar e
  opções de exibição; não há gaveta de filtros, busca nem atualização, e agrupar vale só para a
  visita. Mangá e novel ficam separados (D-311).
- **Seleção em massa:** selecionar tudo/intervalo, adicionar/remover categorias, marcar lido/não
  lido, baixar/remover download, migrar (quando há obra não local), favoritar/remover com snackbar e
  desfazer; remover obra apaga capítulos e downloads conforme o J2K, com possibilidade de desfazer
  enquanto o snackbar está visível.
- **Gerenciar categorias:** criar, renomear, reordenar, definir pai/subcategoria, excluir (obras
  mantidas na biblioteca ou conforme confirmação do J2K), categoria padrão, flags de atualização e
  filtros; edição de obra (título, autor, artista, descrição, status, gêneros, capa customizada até
  4 MiB) nos diálogos do J2K.
- **Novel:** textos e ações adaptados para livro (`Ler`, capítulos, `% lido`, sem termos de página);
  badge Novel nas telas mistas; `NovelLibrary` usa as mesmas categorias com `kind = NOVEL`.

### Biblioteca, categorias, busca e atualização (§6.1)

- **Filtros/ordenação/agrupamento:** portar todos os valores/comportamentos de `LibrarySort`,
  `LibraryFiltering`, `LibraryGrouping`, `LibrarySearchParser`, `LibraryBadges` do J2K (`master` +
  novel), mantendo regras de:
  - filtros de lidos/não lidos, baixados/não baixados, favoritos, trackeados, tipo
    (mangá/manhwa/manhua/comic/webtoon), gêneros/tags, fonte, idioma;
  - ordenação manual/drag, título, última leitura, data adicionada, não lidos, capítulos totais,
    último capítulo, autor/artista, fonte e direção; ordenação por categoria;
  - categorias dinâmicas = critérios `LibraryGroup` do J2K (categoria padrão, tag/gênero, fonte,
    status, status de tracker, autor, idioma, sem agrupar); mangá e novel são abas/categorias por
    tipo;
  - contagem de não lidos por obra/categoria, badge de download/idioma/novel, busca por
    título/tags/fonte e filtros de busca avançados (`Show entries that…`);
  - smart scanlator merge: quando ligado, capítulos duplicados por número são reduzidos para uma
    release conforme prioridade de scanlators da obra/global, afetando contagem/badges/lista sem
    apagar capítulos do banco.
- **Edições:** criar/renomear/reordenar/excluir categorias, membros múltiplos, categoria
  pai/subcategoria, categoria padrão, flags de atualização/intervalo/last run, edição de metadados
  customizados/capa, marcar lido/não lido em massa, atualizar estratégia (`update_strategy`), memo e
  preferred tracker; operações atômicas e reativas.
- **Atualização da biblioteca:** worker WorkManager (nome/chaves de agendamento J2K) com
  `LibraryUpdateJob.Target` (CHAPTERS/DETAILS/TRACKING) que percorre obras/categorias elegíveis por
  `updateStrategy` e restrições (Wi-Fi, carregando, bateria), chama fonte/plugin para buscar
  capítulos, mescla novos capítulos sem duplicar URL, atualiza metadados quando
  `refresh_covers_too`/opções permitirem, aplica smart merge/merged source na contagem de novidades,
  sincroniza trackers logados, registra `last_update`/`update_last_run`, gera notificação com
  contagem/ação de abrir Atualizações, dispara auto-download de novos capítulos conforme
  preferências e atualiza atalhos/widgets. Cancelamento e erro por obra são contabilizados e não
  persistem atualização parcial inválida.
- **Histórico:** registrar leitura ao abrir/terminar capítulo (respeitando incógnito e modo de
  leitura), atualizar `last_read`/`time_read`; remover entradas; capítulo lido manualmente também
  atualiza histórico/contadores; recents usam os dados de histórico/último capítulo lido e datas de
  atualização.

As preferências de Biblioteca em Configurações estão em [settings.md](settings.md) (§4.9).

## Edge cases

### Estados (§4.2)

- **Estados:** carregando/importando; vazio com CTA para Navegar (`Your library is empty…`/`Sua
  biblioteca está vazia…`); erro de consulta; nenhum resultado de busca; modo incógnito não altera a
  biblioteca.

Outros casos acima: categoria dinâmica não editável como lista manual; desfazer remoção só enquanto
o snackbar está visível; atualização cancelada ou com erro por obra não persiste dado parcial
inválido; smart scanlator merge nunca apaga capítulos do banco.

## Acceptance criteria

### Acessibilidade (§4.2)

- **Acessibilidade:** cada obra é item focável com descrição `título, autor, não lidos`; selos têm
  descrição; seleção anuncia estado; grade respeita fonte 2,0 sem cortar título/valor.

O critério de saída da Fase B (Biblioteca completa, categorias, filtros, seleção em massa, worker de
update/notificações, snapshots e aparelho) está em [quality-and-closing.md](quality-and-closing.md)
(§11).

## Differences from J2K

- Mangá e novel são abas separadas; não há agrupamento de biblioteca por tipo (§4.2, Categorias
  dinâmicas).
- Demais divergências: `docs/references/j2k-divergences.md`.
