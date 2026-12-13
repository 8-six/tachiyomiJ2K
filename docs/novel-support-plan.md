# Suporte a novels: pesquisa e plano

Continuação das fases 0–13: [plano de paridade das extensões LNReader](novel-extensions-plan.md).

Status: plano aprovado nas decisões abaixo; nada implementado ainda.
Referências estudadas (dez/2026): `LNReader/lnreader-plugins` (394 plugins, API v3), `LNReader/lnreader` (host oficial),
`BunoriApp/bunori_lnreader_runtime` + `BunoriApp/Bunori` (host Kotlin/QuickJS), `PineappleTwilight/hyoukan` (leitor de
livros e API `TextSource`, Mihon/Komikku).

## 1. Decisões do usuário

| Tema | Decisão |
| --- | --- |
| Escopo | Plugins LNReader online + EPUB local como livro. Sem TXT/HTML soltos e sem API `TextSource` pública para extensões nesta fase (a interface existe só internamente). |
| Motor JS | Trocar `app.cash.quickjs` por `io.github.dokar3:quickjs-kt` e manter um shim `app.cash.quickjs.QuickJs` para extensões. |
| Renderização | **Nativa** (sem WebView): blocos de texto pré-calculados numa RecyclerView. |
| Modos | Rolagem contínua, rolagem por capítulo e paginado. |
| Fidelidade nativa | Ruby (furigana), tabelas como grade, estilo básico do livro, **escrita vertical**, fontes embutidas do EPUB. |
| CSS/JS dos plugins | Ignorados. Limpeza do HTML por regras genéricas no parser. |
| Bibliotecas | **Separadas**: aba própria "Novels" na barra inferior. Categorias separadas por tipo. |
| Telas mistas | Selo de livro na capa (Recentes, Atualizações, Histórico, busca global) + filtro Tipo em Recentes. |
| Navegar | Plugins junto das fontes/extensões, com chip Mangá/Novel/Todos; busca global inclui ambos, filtrável. |
| Configurações | Configurações → Leitor ganha abas **Mangá \| Novel**. O painel do leitor mostra só opções de texto numa novel. |
| Recursos do leitor | Aparência completa e fontes próprias, busca no capítulo, sumário e progresso em %, rolagem automática, leitura biônica, destaques e notas. **Sem TTS.** |
| Downloads | Mesma fila e pasta dos mangás + exportar capítulos baixados como EPUB. |
| Repositórios | O usuário adiciona a URL do `plugins.min.json`; nada vem por padrão. |
| Rastreadores | AniList, MAL, Kitsu e MangaUpdates com formato Novel; os outros ficam escondidos para novels. |

## 2. O que a pesquisa mostrou

### Plugins LNReader (contrato a ser cumprido)
- Arquivo único CommonJS, TS compilado para ES5 (`__awaiter`/`__generator`): basta Promise + fila de jobs. `exports.default`
  é uma instância ou classe.
- `require()` usado (contagem em 394 plugins): `@libs/fetch` 263, `cheerio` 225, `@libs/filterInputs` 205,
  `@libs/novelStatus` 191, `@libs/storage` 31, `dayjs` 30, `@libs/pluginError` 26, `htmlparser2` 13, `domhandler` 8
  (só tipos), `@libs/isAbsoluteUrl` 7, `@libs/aes` 2, `urlencode` 1, `@libs/defaultCover`, `@libs/utils`.
- API do plugin: `popularNovels(page, {showLatestNovels, filters})`, `searchNovels(term, page)`, `parseNovel(path)`
  (com `totalPages` + `parsePage(path, page)` em 25 plugins), `parseChapter(path) → HTML`, `resolveUrl?(path, isNovel)`,
  `getFilterSuggestions?(key, query)`, `filters`, `pluginSettings` (29 plugins: Text/Switch/Select/CheckboxGroup),
  `imageRequestInit`, `webStorageUtilized` (13), `customJS`/`customCSS`.
- `@libs/fetch`: `fetchApi` (fetch com cookies), `fetchText(url, init, encoding)`, `fetchProto` (1 plugin),
  `fetchFile` (base64), `fetchViaWebview` (2 plugins).
- Índice do repositório: `[{id, name, site, lang, version, url, iconUrl, customCSS?, customJS?}]`; `lang` é o nome
  nativo do idioma ("Português", "日本語"), não código ISO.

### Falhas dos hosts existentes que vamos evitar
- Bunori: storage só em memória (perde login e cache do plugin), corpo binário como string latin1 (perde bytes),
  sem `fetchProto`/`fetchViaWebview`, `setTimeout` imediato, um contexto JS por plugin sem limites nem bytecode.
- Hyoukan: não é compatível com LNReader (API síncrona própria). O valor está no leitor: carga incremental do spine,
  posição em caracteres, sumário real, charset do EPUB, recusa de DRM, escolha livro/quadrinho por entrada.
- LNReader: avalia o plugin com `Function()` no Hermes, sem isolamento entre plugins.

### Neste fork
- `app.cash.quickjs` (fork zhanghai) exposto às extensões via `JavaScriptEngine` e por import direto. Mesmo nome de
  `.so` (`libquickjs.so`) que o quickjs-kt: não podem coexistir → shim.
- `EpubPageLoader` lê EPUB só como imagens; `LocalSource` já lê metadados de EPUB (`EpubFile`).
- Banco storio na versão 29. Jsoup 1.22 já presente.

## 3. Arquitetura

### 3.1 Motor JS e runtime dos plugins (`eu.kanade.tachiyomi.novel.runtime`)
- **Engine**: `quickjs-kt`. Um `QuickJs` por plugin, criado sob demanda, num dispatcher de uma thread só por contexto
  (QuickJS não é thread-safe). LRU de no máximo 4 contextos vivos; os outros fecham após 60 s ociosos.
- **Limites**: `memoryLimit` 48 MB, `maxStackSize` 1 MB, `evaluationTimeoutMillis` por chamada (30 s rede incluída via
  cancelamento da coroutine → `interruptEvaluation`).
- **Bytecode**: o bundle do runtime e cada plugin são compilados uma vez (`compile`) e guardados em
  `files/novel-plugins/<id>/<versão>.qjsc`; partida a frio vira `evaluate(bytecode)`. Chave do runtime = versão do app.
- **Bundle do runtime** (`app/src/main/assets/novel/runtime.js`, gerado por `scripts/novel-runtime/` com esbuild e
  `package-lock.json` fixado; o CI confere o hash): cheerio, htmlparser2, domhandler, dayjs, urlencode,
  `@noble/ciphers` (aes-gcm), protobuf mínimo para `fetchProto`; polyfills URL, URLSearchParams, TextEncoder/Decoder,
  atob/btoa, Headers, FormData, AbortController, Blob mínimo, `setTimeout`/`setInterval` reais (delay no host),
  `console` → logcat com id do plugin.
- **Ponte de rede**: `fetchApi` chama uma `AsyncFunctionBinding` que usa o `OkHttpClient` do app (cookies, DoH,
  interceptador Cloudflare, User-Agent configurável). Corpo de resposta como `ByteArray` → `Uint8Array` (sem perda);
  `text()` decodifica pelo charset do header ou pelo parâmetro `encoding` de `fetchText`. Limite de 16 MB por resposta.
- **`fetchViaWebview`**: WebView oculta no main thread, retorna o HTML final após o desafio. **Desafio Cloudflare**:
  o erro `PluginError.Cloudflare/Captcha` vira o fluxo atual "abrir na WebView" com os cookies compartilhados.
- **Storage**: `@libs/storage` persistente por plugin (tabela `novel_plugin_storage(plugin_id, key, value_json,
  expires)`), com expiração. `localStorage`/`sessionStorage` para `webStorageUtilized`: lidos da WebView do site quando o
  usuário a abre (como no LNReader); sessionStorage só em memória.
- **Segurança**: `require` aceita só a lista acima; sem acesso a arquivos; rede só pela ponte; cada plugin no seu
  contexto; aviso de confiança na primeira instalação de um repositório.

### 3.2 Plugins como fontes
- `NovelPluginSource : CatalogueSource, ConfigurableSource, TextSource(interno)`.
  - ID estável: primeiros 8 bytes de `md5("lnreader/" + pluginId)`, bit de sinal limpo (como as extensões).
  - `popular` = `popularNovels(page, showLatestNovels=false)`, `latest` = `true`; `search` = `searchNovels`, ou
    `popularNovels` com filtros quando a busca está vazia e há filtros.
  - Detalhes: `parseNovel` + todas as `parsePage` (em paralelo limitado a 3) → `SManga` + `SChapter`.
  - Status (`NovelStatus`) e gêneros mapeados; `rating`/`info` vão para a descrição.
  - URLs: guarda o `path` do plugin (não a URL absoluta), resolve com `resolveUrl` ou `site` para abrir na WebView.
- **Filtros**: Text → `Filter.Text`; Picker → `Filter.Select`; Checkbox → `Filter.Group<CheckBox>`; Switch →
  `Filter.CheckBox`; XCheckbox → `Filter.Group<TriState>`; MultiText → `Filter.Text` separado por vírgula.
  `autocomplete` ignorado na 1ª versão.
- **`pluginSettings`** → tela de preferências da fonte (`ConfigurableSource`), gravadas no storage do plugin.
- **Idioma**: tabela nome nativo → ISO 639-1 (inclui "Multi" → `all`).
- **Gerência**: repositórios de plugins na mesma tela dos repositórios de extensões (tipo detectado pelo JSON);
  plugins aparecem na lista de extensões com selo Novel; instalar, atualizar, desinstalar, verificar atualizações
  no mesmo job das extensões; ícone pelo `iconUrl`.

### 3.3 Modelo de dados (migração 29 → 30)
- `mangas.content_type INTEGER NOT NULL DEFAULT 0` (0 mangá, 1 novel) e `mangas.content_type_locked INTEGER DEFAULT 0`
  (escolha manual "abrir como livro/quadrinho" que sobrevive às atualizações).
- `categories.content_type INTEGER NOT NULL DEFAULT 0`.
- `chapters.last_page_read` guarda o **deslocamento em caracteres** do texto do capítulo nas novels;
  `pages_left` = caracteres restantes. Progresso em % = posição / total.
- Nova tabela `highlights(_id, manga_id, chapter_id, start, end, color, note, text, date_created)`.
- Nova tabela `novel_plugin_storage` (3.1).
- **Backup**: campos novos no protobuf (`contentType`, `contentTypeLocked` em manga; `contentType` em categoria;
  lista de highlights; plugins e repositórios de plugins instalados). Campos opcionais: backups antigos restauram como
  mangá. Restaurar num app sem suporte ignora os campos.

### 3.4 Motor de texto nativo (`eu.kanade.tachiyomi.ui.reader.novel`)
1. **Parser** (Jsoup, fora do main thread) → modelo de blocos imutável: `Heading`, `Paragraph(Spanned)`, `Image`,
   `Rule`, `Quote`, `Table`, `Footnote`, com o texto puro do capítulo e o mapa bloco ↔ deslocamento de caracteres.
   - Limpeza: remove `script`, `style`, `iframe`, `noscript`, anúncios por classe/id comuns, parágrafos vazios
     repetidos, `&nbsp;` em série, links de "capítulo anterior/próximo" do site.
   - Estilo mantido: itálico, negrito, sublinhado, tachado, sub/sup, tamanho relativo de títulos, alinhamento, recuo,
     capitular (`::first-letter`/classe comum → `DropCapSpan`), citação, `ruby` (`RubySpan`), links internos de nota.
   - EPUB: lê o CSS do livro só para essas propriedades (parser CSS mínimo por seletor de classe/tag), incluindo
     `writing-mode: vertical-rl` e `@font-face`.
2. **Layout**: cada bloco vira `PrecomputedTextCompat` + `StaticLayout` calculados em background, com cache LRU por
   (capítulo, bloco, largura, hash do estilo). Views próprias desenham o `Layout` direto no `Canvas` (sem `TextView`).
3. **Rolagem contínua**: RecyclerView com os capítulos concatenados (padrão do leitor webtoon atual); carrega o
   próximo capítulo a 1,5 tela do fim e o anterior ao rolar para cima; descarta capítulos a mais de 2 de distância.
4. **Rolagem por capítulo**: mesmo adaptador, um capítulo por vez, com a tela de transição atual entre capítulos.
5. **Paginado**: a paginação percorre as linhas dos `Layout`s e corta páginas pela altura útil (sem cortar linha;
   imagem grande ganha página própria, escalada). Páginas viram itens de um ViewPager no padrão do leitor paginado,
   com toque nas bordas, teclas de volume e animação opcional. Repaginação incremental em background ao mudar fonte.
6. **Escrita vertical** (EPUB com `vertical-rl`, ou forçada por opção tri-estado): layout próprio por colunas da
   direita para a esquerda; CJK em pé, latim girado 90°, `tate-chu-yoko` para números curtos, pontuação vertical por
   tabela de substituição; ruby à direita da coluna. Só no modo paginado e na rolagem horizontal.
7. **Posição**: deslocamento de caracteres do primeiro caractere visível, salvo por capítulo; reabre no mesmo
   parágrafo com outra fonte, outro aparelho ou em paisagem.
8. **Imagens**: Coil 2 com os headers do `imageRequestInit` do plugin; toque abre em tela cheia com zoom.

### 3.5 Recursos do leitor
- **Aparência**: fonte (sistema, serifada, mono, embutidas do EPUB, importadas `.ttf`/`.otf` copiadas para
  `files/fonts`), tamanho, entrelinha, espaço entre parágrafos e letras, recuo de parágrafo, margens laterais e
  verticais, justificar, hifenização (`Layout.HYPHENATION_FREQUENCY_*`), tri-estados "seguir o livro" para justificar,
  hifenização e vertical. Temas: claro, sépia, escuro, preto, temas próprios (fundo + texto, contraste do texto
  calculado automaticamente). Mudanças aplicam ao capítulo aberto na hora.
- **Busca no capítulo**: enquanto digita, sem diferenciar maiúsculas e acentos, trechos de contexto, pulo para o
  resultado com destaque temporário.
- **Sumário e progresso**: sumário do EPUB (NCX ou nav, indentado e aberto na posição atual) ou lista de capítulos; slider
  da barra inferior em % do capítulo, arrastável.
- **Rolagem automática**: Choreographer na rolagem; troca de página temporizada no paginado; velocidade ajustável,
  pausa ao tocar.
- **Leitura biônica**: span de negrito no início das palavras, aplicado no layout (não altera o texto salvo).
- **Destaques e notas**: seleção de texto → menu com cores e nota; lista por série; exportar em Markdown; entram no
  backup.

### 3.6 Bibliotecas separadas e diferenciação
- Barra inferior: **Biblioteca · Novels · Recentes · Navegar**. A aba Novels aparece quando há novel na biblioteca ou
  plugin/EPUB instalado; opção em Aparência → Navegação "Aba Novels: Automático/Sempre/Nunca". No trilho lateral, igual.
- `LibraryController` recebe o `contentType`; filtros, ordenação, layout e "agrupar por" são preferências por tipo
  (chaves com sufixo). Categorias filtradas por tipo; a categoria Padrão existe nas duas.
- Atualização da biblioteca: um job para os dois tipos; as categorias a atualizar são escolhidas por tipo.
- Telas mistas: selo de livro no canto da capa (desligável junto dos outros selos); chip Todos/Mangá/Novel em
  Recentes.
- Página da série numa novel: "Ler", lista de capítulos, sem opções de modo de leitura de mangá; o progresso mostra "%"
  em vez de "página X/Y"; termos adaptados (sem "páginas").
- Navegar: chip Mangá/Novel/Todos nas fontes, extensões e busca global.

### 3.7 Configurações
- Configurações → Leitor com abas **Mangá | Novel** (componente de abas M3; cada aba é uma lista agrupada como as
  outras páginas). Aba Novel: Geral (modo, manter tela ligada, tela cheia, teclas de volume, toque nas bordas),
  Aparência (3.5), Navegação (rolagem automática, biônica), Avançado (limpeza agressiva do HTML, limite de cache).
- Painel dentro do leitor numa novel: abas Leitura, Aparência, Geral; nada que só serve para imagem.
- Toda opção nova com default declarado: recebe o asterisco de "alterado" e o botão de restaurar.

### 3.8 Downloads e exportação
- Novel baixada: `Fonte/Série/Capítulo/` com `content.html` (já limpo pelo parser) + imagens; com "salvar como
  arquivo" vira `.zip` com o mesmo conteúdo. Fila, limite por fonte, "remover após ler" e "baixar novos" iguais aos
  de mangá.
- Exportar como EPUB 3 (com `nav.xhtml` e `toc.ncx` para leitores antigos): seleção de capítulos baixados → arquivo
  pelo seletor do sistema, com capa e metadados.

### 3.9 EPUB local como livro
- Detecção BOOK/COMIC pelo conteúdo: texto relevante nos documentos do spine → livro; só imagens → quadrinho (fica no
  leitor de mangá atual). Escolha manual por entrada ("Abrir como livro/como quadrinho"), guardada em
  `content_type_locked`.
- Spine lido primeiro; cada seção carregada só ao chegar nela (abre um livro de 500 arquivos tão rápido quanto um curto).
- EPUB 2 (`toc.ncx`) e 3 (`nav.xhtml`); charset da declaração XML ou meta (Shift_JIS, EUC-JP, GBK); nomes de arquivo
  com percent-encoding e não ASCII; DRM detectado por `META-INF/encryption.xml` e recusado com mensagem.
- Metadados reais (título, autores, descrição, capa declarada) vão para a biblioteca.
- Fim do livro → próximo volume da mesma série local.

### 3.10 Rastreadores
- AniList: `format_in: [NOVEL]`; MAL: endpoint de mangá filtrando `media_type` light_novel/novel; Kitsu: subtipo
  novel; MangaUpdates: tipo Novel. Progresso por capítulo. Os outros rastreadores somem nas novels.

## 4. Desempenho (metas medidas)
- Plugin a frio (bytecode em cache) < 300 ms até a primeira chamada; sem cache < 1 s.
- Capítulo de 30 mil caracteres: do HTML ao primeiro quadro < 150 ms num aparelho médio (parse + layout dos blocos
  visíveis; o resto em background).
- Rolagem a 60/120 Hz sem layout no main thread (verificar com o JankStats atual).
- Memória: ≤ 48 MB por contexto JS, no máximo 4 contextos; cache de layouts limitado por bytes.
- Texto de capítulos lidos em cache de disco (reusa o `ChapterCache`), pré-carga do próximo capítulo.

## 5. Fases (cada fase: testes, CHANGELOG, `docs/komikku-port-progress.md`, check completo)
0. **Spike de compatibilidade**: shim `app.cash.quickjs` sobre quickjs-kt (create/evaluate/compile/execute/set/get/close)
   e teste com extensões instaladas que usam JS. Medir partida e memória. **Ponto de parada se o shim falhar.**
1. Modelo de dados: migração 30, backup, `content_type` nas consultas.
2. Runtime: bundle, ponte de rede, storage, timers, bytecode, testes JVM (`quickjs-kt-jvm`) contra plugins reais com
   MockWebServer (fixtures gravadas de ~10 plugins de famílias diferentes: madara, lightnovelwp, fictioneer, etc).
3. Plugins como fontes: repositórios, instalação, atualizações, filtros, `pluginSettings`, idioma, Navegar com chip.
4. Motor de texto: parser, blocos, rolagem contínua e por capítulo, posição em caracteres.
5. Modo paginado.
6. Aparência e fontes, abas Mangá | Novel nas configurações, painel do leitor.
7. Aba Novels, categorias por tipo, filtro em Recentes, selos, termos adaptados na página da série.
8. Downloads de novel e exportação EPUB.
9. EPUB local como livro (detecção, spine incremental, sumário, charset, DRM, metadados, fontes embutidas).
10. Busca no capítulo, sumário e %, rolagem automática, biônica.
11. Destaques e notas.
12. Ruby, tabelas, escrita vertical.
13. Rastreadores.

## 6. Riscos e pontos em aberto
- **Shim do QuickJS**: extensões que usam `set`/`get` com interfaces Java dependem de proxies; testar na fase 0.
- **Escrita vertical nativa**: maior parte de trabalho de layout; pode ficar só no paginado.
- **Fidelidade sem WebView**: livros com CSS muito específico perdem parte do visual (decidido).
- **Plugins com Cloudflare forte**: dependem da WebView para os cookies, como no LNReader.
- **woff/woff2**: o Android não carrega; aceitar só `.ttf`/`.otf` nas fontes importadas e embutidas.
- **Licença**: o bundle inclui cheerio (MIT), htmlparser2 (MIT), dayjs (MIT), @noble/ciphers (MIT); o código dos
  plugins é baixado pelo usuário e não vai no APK. Os plugins são MIT.