---
id: novel-reader
type: spec
status: active
scope: feature/reader/novel
updated: 2026-12-18
---

# Leitor de novel

Cobre o antigo §4.5 (Leitores) na parte §4.5.2 (Leitor de novel, `:feature:reader:novel`). As regras
de sessão de leitura (progresso, incógnito, offline) estão em
[reading-session.md](reading-session.md) (§6.2); o runtime de plugins LNReader está em
[novel-plugins.md](novel-plugins.md) (§5.3).

## Behavior

### Leitor de novel (§4.5.2)

Referência: `feat/novel-support:ui/reader/novel/*` e `feat/novel-support:novel/*`.

- **Modos:** `NovelReaderViewModel` define 0 contínuo, 1 um capítulo por vez e 2 paginado
  (`MODE_DEFAULT = -1` usa o padrão `novel_reading_mode`; override por série em
  `novel_reading_mode_<seriesKey>`). Contínuo concatena capítulos e carrega próximo/anterior com
  descarte de capítulos distantes; o capítulo único mantém só o capítulo atual; paginado mede o
  layout e distribui páginas horizontais com `NovelPaginator` sem quebrar linha, com imagem grande
  em página própria (`novel_page_animation` só se aplica/exibe nesse modo).
- **Renderização nativa:** documento normalizado em blocos (`NovelChapterDocument`: cabeçalho,
  parágrafo, imagem, regra, citação, tabela, nota), itálico/negrito/sublinhado/tachado/sub/sup,
  alinhamento, recuo, capitular, ruby, escrita vertical quando o conteúdo declara `writing-mode:
  vertical-rl` (vertical-lr cai no fallback horizontal), tabelas como grade, fontes embutidas do
  EPUB (ttf/otf) e fontes importadas em `files/fonts`. Layout pré-calculado em background com cache
  LRU limitado por memória (commit da branch); desenhar/paginar pode usar view/Canvas híbrida via
  `AndroidView`, conforme §1.2.
- **Aparência:** temas de `NovelReaderTheme` (claro/sépia/escuro/preto/customizado), cor de
  fundo/texto customizada e temas salvos (`novel_saved_themes`), tamanho, entrelinha, espaçamento
  entre letras/parágrafos, recuo, margens laterais/vertical, alinhamento/justificar, hifenização,
  fonte do sistema/serifada/monoespaçada/Nunito/importadas (`novel_font`, importar e remover em
  `files/fonts`); configurações aplicadas na hora ao capítulo aberto.
- **Ferramentas:** busca no capítulo (`NovelTextSearch`: caixa/acento insensível, próximo/anterior,
  contagem, destaque temporário), sumário/conteúdo do EPUB/capítulos, posição com `NovelProgress`
  (offset de caractere em `last_page_read` e percentual derivado de `pages_left`, 1–100), slider
  arrastável, auto-scroll com velocidade, leitura biônica, seleção de texto com destaque/nota em
  quatro cores (`NovelHighlightColors`: amarelo/verde/azul/rosa), lista de destaques/notas por obra,
  exportar Markdown, abrir ilustração com zoom e exportar, recarregar capítulo com retry, links
  internos/externos com confirmação e estado vazio/capítulo sem conteúdo.
- **Barra/chrome:** barra de capítulo compartilhada, próximo/anterior, transição entre capítulos,
  botão de início do capítulo, volume keys, manter tela ligada, orientação, fullscreen, botões de
  barra inferior configuráveis, barras ocultas; `ReaderChapterBar` existente recebe
  `navigationBarsPadding()`.
- **Download/offline:** capítulo baixado lê `content.html`/imagens locais antes da rede (fallback
  online se faltar imagem); EPUB local (`LocalEpubBooks`) lê o spine sob demanda; PDF não faz parte
  do escopo; capítulos baixados exportam em EPUB 3 com `nav.xhtml`, `toc.ncx`, metadados, capa e
  imagens (§6.3).

As preferências `novel_*` em Configurações (aba Novel) estão em [settings.md](settings.md) (§4.9) e
a lista de chaves em [preferences.md](preferences.md) (§9.2).

## Edge cases

### Sessão/plugin (§4.5.2)

- **Sessão/plugin:** pedidos de login/verificação Cloudflare do plugin abrem `WebViewRoute` e, ao
  voltar, repetem a operação uma vez; erro tipado de plugin/limite/timeout/vazio tem mensagens do
  J2K; script de leitor de plugin é executado com fallback para o HTML original; storage do plugin
  usa a tabela `novel_plugin_storage` e nunca inclui sessão no backup.

Outros casos acima: capítulo vazio ou sem conteúdo mostra estado vazio; imagem local ausente cai na
rede; `writing-mode: vertical-lr` cai no fallback horizontal; links pedem confirmação.

## Acceptance criteria

O critério de saída da Fase C (leitor novel com todos os modos/ferramentas da branch, EPUB local
livro/quadrinho, exportação EPUB, testes de parser/renderização) está em
[quality-and-closing.md](quality-and-closing.md) (§11).

## Differences from J2K

- Escrita vertical (`writing-mode: vertical-rl`, em Renderização nativa acima) não foi construída:
  Compose não tem layout de texto vertical, e o owner aprovou deixá-la de fora. O conteúdo vertical
  cai no fallback horizontal. Decisão registrada em `docs/adr/0003-drop-vertical-writing.md`.
- Demais divergências: `docs/references/j2k-divergences.md`.
