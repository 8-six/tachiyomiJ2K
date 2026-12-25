# Leitor de novel

Cobre o antigo §4.5 (Leitores) na parte §4.5.2 (Leitor de novel, `:feature:reader:novel`). As regras
de sessão de leitura (progresso, incógnito, offline) estão em
[reading-session.md](reading-session.md); o runtime de plugins LNReader está em
[novel-plugins.md](novel-plugins.md).

## Behavior

### Leitor de novel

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
  `AndroidView`.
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
- **Barra/chrome:** barras, menu, lista de capítulos, folha de ajustes, transição entre capítulos e
  número da página são os mesmos do leitor de mangá, em `:feature:reader:shared`. O lugar no texto é
  a página no modo paginado e o percentual nos outros. Deslizar além da última ou da primeira página
  abre o capítulo vizinho, passando pela página de transição quando ela é mostrada. O brilho
  personalizado tem chaves próprias (`novel_custom_brightness`, `novel_custom_brightness_value`);
  "mostrar número da página", "sempre mostrar transição" e tela cheia valem para os dois leitores.
- **Download/offline:** capítulo baixado lê `content.html`/imagens locais antes da rede (fallback
  online se faltar imagem); EPUB local (`LocalEpubBooks`) lê o spine sob demanda; PDF não faz parte
  do escopo; capítulos baixados exportam em EPUB 3 com `nav.xhtml`, `toc.ncx`, metadados, capa e
  imagens.

## Edge cases

### Sessão/plugin

- **Sessão/plugin:** pedidos de login/verificação Cloudflare do plugin abrem `WebViewRoute` e, ao
  voltar, repetem a operação uma vez; erro tipado de plugin/limite/timeout/vazio tem mensagens do
  J2K; script de leitor de plugin é executado com fallback para o HTML original; storage do plugin
  usa a tabela `novel_plugin_storage` e nunca inclui sessão no backup.

Outros casos acima: capítulo vazio ou sem conteúdo mostra estado vazio; imagem local ausente cai na
rede; `writing-mode: vertical-lr` cai no fallback horizontal; links pedem confirmação.
