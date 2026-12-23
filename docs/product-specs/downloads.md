---
id: downloads
type: spec
status: active
scope: feature/downloads
updated: 2026-12-18
---

# Downloads e exportação EPUB

Cobre o antigo §4.8 (Downloads, `:feature:downloads`) e o §6.3 (Downloads e exportação EPUB).

## Behavior

### Downloads (§4.8)

Referência: `feat/novel-support:data/download/*`, `feat/novel-support:ui/download/*`,
`feat/novel-support:ui/setting/DownloadStorageDialog.kt`, backend `:core:download` existente.

- **Tela de fila:** seções `Na fila`, `Baixando`, `Erro`, `Concluídos recentes` conforme J2K, com
  obra/capítulo, progresso, ações pausar/retomar, cancelar, tentar novamente, remover, mover para
  frente/fim, limpar concluídos; pull-to-refresh não é necessário; estado vazio com orientação;
  swipe para cancelar com tutorial quando a fila está vazia.
- **Agrupamento e ordem:** dentro de cada seção, um cabeçalho por fonte com a contagem, como no J2K
  (D-310). Na fila, arrastar a alça muda a ordem dos capítulos dentro da fonte, ou das fontes entre
  si; leitores de tela têm "Mover para cima" e "Mover para baixo". Mover um capítulo para o topo ou
  o fim age dentro da fonte dele.
- **Origem das ações:** botões de download em Detalhes, Biblioteca (seleção em massa), cartão de
  capítulo e leitor; baixar automático de capítulos novos conforme preferências (`download_new`,
  `pref_download_only_over_wifi_key`, `remove_after_read_slots`, `delete_removed_chapters`,
  `pref_remove_after_marked_as_read_key`); limite/controle por fonte e fila persistente.
- **Armazenamento:** tela de armazenamento (`DownloadStorageDialog` do J2K: uso total, tamanho por
  pasta, remover selecionados) com pasta via SAF (`download_directory` como URI de árvore) ou padrão
  interno `filesDir/downloads`; layout do J2K (`Fonte/Série/Capítulo/...`) para reconhecer downloads
  existentes; `DownloadStorage`/`DownloadIndex`/`Downloader` existentes são integrados à fila
  persistente e ao app; `clean_downloaded_chapters` continua limpando só o índice.
- **Novel e EPUB:** capítulo de novel baixa `content.html` e as imagens referenciadas ao lado,
  marcando cada imagem salva com `data-novel-local` para o leitor usar o arquivo local e cair na
  rede se faltar (`NovelChapterFiles`). Mangá salva páginas como diretório ou CBZ conforme
  `save_chapter_as_cbz` (`split_tall_images` quando ligado); capítulos novel baixados são exportados
  em EPUB 3 (`mimetype`, `container.xml`, OPF, `nav.xhtml`, `toc.ncx`, metadados, capa e imagens)
  via `NovelEpubWriter`/`NovelEpubExporter` para URI escolhida no seletor do sistema.

### Downloads e exportação EPUB (§6.3)

- `DownloadManager`/fila persistente no app: tarefa por `(work, chapter)`, estados
  enfileirado/baixando/pausado/erro/ concluído, persistência em `DownloadIndex`/preferências ou
  tabela conforme decisão de implementação documentada, retomada após processo morto, limite de
  concorrência do J2K, pausa em Wi-Fi/restrições (`pref_download_only_over_wifi_key`), retry/erro
  com mensagem, remoção de capítulo/obra limpa arquivos e índice.
- Mangá: imagens por página no formato atual (`OfflineChapterReader`), integração com leitura
  offline e prefetch.
- Novel: salvar `content.html` + imagens referenciadas na pasta do capítulo com `data-novel-local`
  (leitor cai na rede se a imagem local faltar); exportação EPUB 3
  (`NovelEpubWriter`/`NovelEpubExporter`) com `mimetype`, `META-INF/container.xml`, OPF,
  `nav.xhtml`, `toc.ncx`, metadados, capa e imagens, limites de tamanho; EPUB local importado lê
  pelo mesmo parser.
- Políticas: `download_new`/categorias e `auto_download_while_reading`,
  `pref_download_only_over_wifi_key`, `remove_after_read_slots`, `delete_removed_chapters`,
  `pref_remove_after_marked_as_read_key`, `save_chapter_as_cbz`, `split_tall_images`; notificações
  de progresso/erro; contabilização usada no badge de download e limpeza
  (`clean_downloaded_chapters`).

As preferências de Downloads em Configurações estão em [settings.md](settings.md) (§4.9).

## Edge cases

### Layout de pastas e downloads existentes (§6.3)

- Layout de pastas compatível com J2K (`<fonte>/<obra>/<capítulo>/...`), usando `DownloadStorage`
  (File interno ou SAF tree do `download_directory`). **Nunca** apagar pasta/arquivo fora do índice;
  downloads existentes do J2K no mesmo layout são reconhecidos quando a pasta for selecionada e
  podem ser lidos offline.

Outros casos acima: retomada após processo morto; pausa sem Wi-Fi quando
`pref_download_only_over_wifi_key` exige; imagem local de novel ausente cai na rede;
`clean_downloaded_chapters` limpa só o índice; fila vazia mostra estado vazio com orientação.

## Acceptance criteria

O critério de saída da Fase C (exportação EPUB, fila de downloads e offline) está em
[quality-and-closing.md](quality-and-closing.md) (§11).

## Differences from J2K

- Nenhuma além das registradas em `docs/references/j2k-divergences.md`.
