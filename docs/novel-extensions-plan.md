# Extensões LNReader: plano de paridade no leitor nativo

## 1. Objetivo e escopo

Completar o contrato de plugins LNReader no TachiyomiJ2K. Renderizar capítulos com fidelidade ao perfil CSS deste plano. Manter a leitura rápida, fluida, configurável e acessível.

O plano cobre catálogo, sessão, requisições, recursos do leitor, downloads e exportação com imagens. O EPUB local atual passa a fornecer o mesmo modelo de documento, com o comportamento atual. EPUB completo, síntese de voz (TTS), uma API pública de fontes de texto e um motor de navegador de propósito geral ficam fora do escopo.

A análise de lacunas está em `~/.local/share/opencode/files/docs/tachiyomiJ2K/novel-extensions-gap-analysis.md`. Ela fixa J2K em `0a16dbf8`, o catálogo em `b068412` e o host LNReader em `30a7f95`. A varredura de 394 candidatos mede sinais estáticos. Ela não mede disponibilidade de sites nem taxa de compatibilidade. O [plano anterior](novel-support-plan.md) e o [registro de progresso](komikku-port-progress.md#novel-support) documentam as fases 0–13 já entregues.

## 2. Decisões

| Tema | Decisão |
| --- | --- |
| Motor | Kotlin nativo, sem WebView, crengine ou outro motor para renderizar capítulos. |
| Documento | Introduzir blocos, trechos de texto, estilos e recursos na fase 1. Plugins usam a interface de conteúdo primeiro. Adaptar o EPUB atual na mesma fase. |
| CSS | Aplicar `customCSS` do plugin. Definir um perfil fechado. Medir as caixas de todos os blocos contra uma WebView em testes no telefone. |
| Aparência | A fonte, o tamanho, a entrelinha, as cores de texto e fundo e as margens do usuário prevalecem por padrão. Preservar as demais regras do site. Oferecer «Respeitar estilos do site» por novel e por plugin. |
| Código do usuário | CSS e JavaScript globais e por plugin, em Configurações → Leitor → Novel. Incluir no backup e oferecer «Testar no capítulo atual». |
| JavaScript | QuickJS transforma o HTML antes do parser. Fornecer a API `$` do Cheerio. Proibir rede. Limitar a 200 ms. Se falhar, avisar sem interromper a leitura e usar o HTML original. |
| Links | Abrir links externos no navegador após confirmação. Rolar até âncoras internas. Abrir notas de tradução em popup. Abrir outro capítulo da mesma novel no leitor. |
| Imagens | Renderizar em linha e em bloco. Aplicar `imageRequestInit`. Aceitar imagens base64. Reservar espaço. Toque amplia. Pressão longa salva ou compartilha. |
| Navegação | Reutilizar os mapas de toque do leitor de mangá. Oferecer animações, volume, gesto de troca de capítulo, barra arrastável e tela cheia imersiva. Expor esquerda, centro, direita e justificado. |
| Acessibilidade | TalkBack lê por parágrafo e navega por página. Seleção e destaques têm ações acessíveis. O leitor respeita escala de fonte e contraste. O teclado opera o leitor. |
| Downloads | Guardar HTML original, imagens e documento processado. Incluir imagens na exportação EPUB. |
| Teste de plugins | Executar popular, busca, detalhes e um capítulo de cada plugin em sites reais, manualmente. Gerar relatório por plugin. O CI usa fixtures gravadas. |
| Desempenho | Medir com AndroidX Macrobenchmark em alvo não depurável no telefone. Primeira tela ≤ 20 ms em cache e ≤ 60 ms de disco sem cache processado. Excluir rede. Pré-carregar o próximo capítulo. Manter menos de 0,5% de quadros com atraso na rolagem. Incluir Baseline Profile. |
| Quebra de linha | Usar `BREAK_STRATEGY_BALANCED` por padrão. Oferecer `BREAK_STRATEGY_HIGH_QUALITY`. Hifenizar somente texto justificado e respeitar a opção existente de desligar a hifenização. |
| Entrega | Continuar em `feat/novel-support`, com um commit por fase. Seguir a ordem 1–7 do leitor. Desenvolver as fases A e B de plugins em paralelo às fases indicadas. Corrigir as lacunas 1–4 e 8 no início. |

## 3. Decisões assumidas

| ID | Escolha | Motivo |
| --- | --- | --- |
| D1 | A opção por novel oferece «Herdar», «Respeitar» e «Usar minha aparência». Depois da novel, vale o padrão do plugin. O EPUB local mantém o padrão anterior. | Permite substituir a opção de um plugin para uma só novel. |
| D2 | A aparência padrão do usuário substitui a tipografia do corpo e as margens da página. Mantém diferenças semânticas de títulos, ruby e código. Preserva cores de painéis decorativos quando mantêm contraste. | Mantém personalização sem apagar caixas ou hierarquia do texto. |
| D3 | Executar `customJS` do plugin e os trechos do usuário no mesmo perfil de transformação. Aplicar plugin → regras de texto → JS global → JS do plugin. Usar 200 ms no total. | Preserva o contrato do arquivo de plugin com um único limite. Scripts que exigem DOM de navegador recebem aviso de incompatibilidade. |
| D4 | Usar `p95` por cenário para os limites da primeira tela. Considerar a troca pré-carregada instantânea se não houver indicador de espera e o primeiro conteúdo aparecer em até dois quadros de 60 Hz, após o comando ou a animação. | Define critérios que o Macrobenchmark pode repetir. |
| D5 | Manter o deslocamento UTF-16 e a identidade atual dos capítulos. Guardar apenas sessão, posição e revisão no estado de recriação. No modo anônimo não gravar progresso, histórico ou remoções; permitir o envio a rastreadores conforme a opção existente. | Preserva dados existentes e separa acompanhamento remoto de histórico local. |
| D6 | A lista de capítulos só substitui a lista persistida após receber todas as páginas. Reter a origem de cada item e as páginas já obtidas durante uma tentativa retomável. | Aproveita o contrato paginado sem alterar a ABI de extensões nem apagar capítulos após uma falha parcial. |
| D7 | Usar dois níveis de cache: documento versionado, recuperável a partir do HTML, e geometria descartável em memória. Gravar links, recursos e revisões por identificadores; manter credenciais fora do cache e do backup. | Permite mudar aparência sem baixar o capítulo de novo. |
| D8 | Preservar áudio, vídeo e SVG estático dentro dos limites da seção 5. Abrir outro título do mesmo plugin só quando a origem retornar uma identidade inequívoca. | Fecha diferenças observadas sem adivinhar URLs ou introduzir um navegador no leitor. |
| D9 | O preview usa o capítulo que o usuário abriu por último na sessão atual e mantém os rascunhos fora da leitura até «Salvar». Sem capítulo disponível, oferecer abrir um capítulo. O backup guarda código, mas exige nova habilitação de JS restaurado. | Permite testar código sem gravar posição nem ativar código importado por surpresa. |
| D10 | A WebView de login captura `localStorage` por plugin e origem. Captura `sessionStorage` para a sessão do app. O teste manual visita os plugins publicados, incluindo variantes geradas; lista separadamente os excluídos pelo upstream. | Delimita a sessão do site e o universo reproduzível do relatório. |

## 4. Arquitetura

### 4.1 Modelo e fonte de conteúdo

Crie a fronteira em `J/novel/document/` (novo). `J/` significa `app/src/main/java/eu/kanade/tachiyomi/`. Substitua o contrato de leitura de `NovelChapterContent` gradualmente. Use o mesmo documento nos três modos. Os nomes no esboço são novos, exceto `SChapter`, `String`, `Int` e os tipos de coleção.

```kotlin
internal data class ChapterKey(val sourceId: Long, val novelPath: String, val chapterPath: String)
internal data class TextRange(val start: Int, val endExclusive: Int)
internal data class NovelLocation(
    val chapter: ChapterKey,
    val offset: Int,
    val revision: String?,
    val context: AnchorContext?,
)

internal data class NovelChapterDocument(
    val key: ChapterKey,
    val revision: String,
    val text: String,
    val blocks: List<DocumentBlock>,
    val anchors: Map<String, Int>,
    val resources: Map<ResourceKey, ResourceDescriptor>,
    val flow: DocumentFlow,
)

internal sealed interface DocumentBlock {
    val id: BlockId
    val range: TextRange
    val style: ComputedStyle
}
internal data class InlineRun(
    val range: TextRange,
    val style: ComputedStyle,
    val payload: InlinePayload? = null,
)

internal data class TextBlock(
    override val id: BlockId,
    override val range: TextRange,
    override val style: ComputedStyle,
    val role: TextRole,
    val runs: List<InlineRun>,
) : DocumentBlock

internal data class TableBlock(
    override val id: BlockId,
    override val range: TextRange,
    override val style: ComputedStyle,
    val cells: List<TableCell>,
) : DocumentBlock

internal data class TableCell(
    val row: Int,
    val column: Int,
    val rowSpan: Int,
    val columnSpan: Int,
    val children: List<DocumentBlock>,
)

internal data class ComputedStyle(
    val box: BoxStyle,
    val text: TextStyle,
    val flow: DocumentFlow,
)

internal sealed interface InlinePayload {
    data class Link(val target: LinkTarget) : InlinePayload
    data class Image(val key: ResourceKey, val alt: String?) : InlinePayload
    data class Ruby(val annotation: String) : InlinePayload
}

internal interface NovelDocumentSource {
    suspend fun loadChapter(chapter: SChapter, options: ChapterLoadOptions): NovelChapterResult
    suspend fun loadResource(key: ResourceKey): NovelResourceResult
}
internal sealed interface NovelChapterResult {
    data class Ready(
        val document: NovelChapterDocument,
        val warnings: List<ChapterWarning>,
    ) : NovelChapterResult

    data class Failed(val failure: ChapterFailure) : NovelChapterResult
}
```

- Cada tipo concreto de `DocumentBlock` registra semântica e ordem: texto, título, contêiner, citação, código, lista, regra, figura, mídia, tabela ou seção de expansão. Listas guardam nível, marcador e numeração. Células guardam posição, extensão e blocos filhos.
- `InlinePayload` representa link, imagem em linha, par ruby ou ajuste tipográfico. `ComputedStyle` guarda propriedades tipadas, herdáveis, relativas quando necessário e com origem da regra. `DocumentFlow` guarda idioma, direção e modo de escrita.
- Um `ResourceDescriptor` descreve tipo, tamanho intrínseco e identidade de um recurso. `ResourceKey` pertence ao documento e resolve por meio da fonte. O resultado do carregamento pode entregar bytes ou uma referência local concedida pelo provedor. O documento não guarda caminhos temporários, cabeçalhos sensíveis ou clientes HTTP.
- As faixas são semiabertas e medem unidades UTF-16. Preserve os separadores usados para texto, imagens e células onde a normalização não muda. O identificador do bloco identifica o nó normalizado dentro de uma revisão. O contexto da âncora usa trecho e vizinhança; ele permite reancorar uma revisão alterada. Em caso ambíguo, mantenha a posição aproximada e preserve o destaque original.
- `ChapterLoadOptions` indica leitura normal, download, recarga forçada ou preview e leva as revisões das entradas. `ChapterFailure` identifica conteúdo vazio ou inválido, autenticação, desafio, remoção, limite de requisições, indisponibilidade, tempo limite ou erro de plugin. Inclui recuperação e alvo quando disponíveis. Cancelamento de coroutine se propaga.
- O repositório roteia fonte online, download e EPUB. A fonte LNReader chama `parseChapter`, resolve a base do capítulo e entrega o documento. O adaptador de download lê o formato já existente e o novo manifesto. Mantenha `NovelTextSource.getChapterText` para os consumidores de HTML até a migração.
- O adaptador EPUB usa `LocalSource`, `LocalEpubBooks` e `NovelEpub` por seção do spine. Converte as convenções legadas de CSS, fontes e imagens em estilos e recursos antes de entrar no leitor. Mantém índice, charsets, capas, detecção de livro/quadrinho, fontes embutidas e recusa de DRM. Um EPUB futuro pode entregar blocos diretamente ou usar o parser de HTML. O renderizador aceita ambos sem conhecer o ZIP.

### 4.2 Do HTML ao documento

1. Obtenha e preserve os bytes de HTML originais. Associe a URL base real disponível, o charset e a revisão. Use a URL canônica resolvida do capítulo quando a API retorna apenas uma string.
2. Quando houver transformação habilitada, carregue o HTML em um contexto QuickJS dedicado ao capítulo. Entregue `$` para ler e alterar o HTML. Em falha, descarte todo o resultado transformado e emita um aviso.
3. Analise o HTML com Jsoup. Sanitize elementos, atributos e URLs. Remova conteúdo executável e preserve semântica, direção, espaço significativo, folhas de estilo e atributos permitidos.
4. Calcule a cascata. Use três origens: padrões nativos, autor e usuário. Na origem de autor, ordene regras do capítulo antes da folha do plugin e trate `style` como declaração em linha. Na origem de usuário, ordene o CSS global antes do CSS por plugin. Resolva `!important`, origem, especificidade e ordem das declarações. A origem de usuário vence a de autor quando ambas as declarações têm a mesma importância.
5. Aplique as preferências explícitas do leitor. No modo padrão, elas prevalecem sobre as propriedades de leitura definidas em D2. Com «Respeitar estilos do site», a cascata decide essas propriedades e as preferências fornecem os valores ausentes. A escala do sistema e o contraste acessível valem nos dois modos.
6. Construa o documento neutro e valide se há conteúdo legível. Uma imagem válida pode bastar. Texto oculto, regra isolada ou uma página de erro inteira não bastam. Se apenas a transformação do usuário produziu o vazio, avise e reconstrua do HTML original.

O sanitizador preserva `id`, `class`, `lang`, `dir` e atributos semânticos permitidos. Restringe as heurísticas de anúncios e navegação a marcadores testados. Nunca executa JavaScript do HTML. Resolve links e recursos em tipos distintos. O JS de transformação não recebe rede, host do plugin, módulos externos, temporizadores, disco, cookies ou segredos. Instale limite de avaliação no motor; um timeout de coroutine sozinho não basta. Limite memória, tamanho de entrada e saída. Destrua o contexto ao fim da execução. Meça o teto com um laço infinito e com alocação excessiva.

### 4.3 Layout, paginação e cache

`NovelTextRenderer` usa `StaticLayout` para texto horizontal. `NovelBlockLayout` mede caixas, trechos em linha, elementos substituídos, células e escrita vertical. Separe a caixa de conteúdo, preenchimento, borda e margem. Preserve o fluxo dos blocos e normalize coordenadas para desenho, toque e acessibilidade. Invalide apenas a pintura quando geometria e métricas não mudarem.

`NovelPaginator` mede primeiro até completar a tela inicial ou atingir a posição restaurada. Reuse um índice de quebras apenas se toda a chave geométrica corresponder. Para posição distante sem índice, avance até a âncora sem calcular o restante antes de publicar. Mostre paginação parcial sem inventar o total. Preserve uma posição canônica quando chegarem novas páginas ou quando a largura mudar. Divida texto entre linhas. Continue células altas sem cortar texto. A imagem mantém a caixa reservada; imagens maiores que a página ajustam-se à área útil. Inclua rodapé em páginas só de imagem.

- **Documento processado:** chave por capítulo, hash do HTML, base, fonte, revisões de parser e perfil, folhas CSS, regras de texto e JS. Inclua configuração que muda o conteúdo ou a cascata serializada. Não serialize layouts, fontes Android ou caminhos de extração. Separe o snapshot da resposta de rede do cache de documentos.
- **Geometria:** chave por revisão de documento, bloco, área útil, escala de fonte, métricas, fontes, direção, estado de expansão e estratégia de quebra. Limite por bytes. Use o orçamento atual de 8 MiB como ponto de partida. Retenha apenas a janela ativa, o capítulo anterior necessário e a próxima tela.
- **Armazenamento:** grave somente após validar. Faça publicação atômica dos arquivos. Remova entradas incompatíveis ou corrompidas; reconstrua do original. Se a revisão do documento mudou, nunca reutilize páginas ou intervalos sem reancorar.
- **Pré-carga:** após a primeira tela, prepare apenas o próximo capítulo, incluindo o primeiro layout. Compartilhe a chamada com a navegação explícita. Se o usuário avançar, priorize a preparação pedida. Cancele fora da janela. A ausência de um evento de rolagem não deve impedir a pré-carga.

### 4.4 Threads e estado

| Trabalho | Onde roda |
| --- | --- |
| WebView de login ou de aquisição de HTML | Thread principal, com ciclo de vida delimitado. Nunca participa do renderizador. |
| Rede, ZIP, arquivos e SQLite | `Dispatchers.IO` ou execução assíncrona do cliente. Cancelar chamadas descartadas. |
| QuickJS | Thread exclusiva por contexto. O pool de plugins segue separado da transformação de capítulos. |
| Jsoup, CSS, normalização, decodificação e layout | Trabalho limitado em background. Priorizar o trecho visível. Nunca montar layout por falta de cache durante o bind da interface. |
| Desenho, interação e semântica | Thread principal. Publicar resultados imutáveis da geração ativa. |
| Progresso e histórico | Um escritor ordenado recebe snapshots, fora da thread principal. Não compartilha objetos `Chapter` mutáveis com a UI. |

Cada abertura ou mudança de geometria gera uma chave de execução. Trabalhos antigos não publicam páginas nem erros na nova geração. Salve posição da sessão antes de mudar de capítulo ou modo. O estado salvo identifica o capítulo aberto e o deslocamento, inclusive num capítulo já lido. O modo anônimo pode recuperar estado de sessão, sem atualizar os registros de leitura. Marque a conclusão quando o leitor atingir o fim por leitura ou avanço normal. Um salto direto ao fim não marca como lido. Num capítulo curto, registre a conclusão após mostrar o conteúdo e a saída ou o avanço explícito.

### 4.5 Recursos, downloads e exportação

Um carregador compartilhado recebe apenas identificadores do provedor. Processe `src`, candidatos responsivos, imagens base64, recursos locais validados e fontes. Use URL completa depois da resolução, método, corpo e escopo de acesso como parte da chave do resultado de rede. Separe cabeçalhos de imagem dos cabeçalhos gerais do catálogo. Restrinja credenciais a origens autorizadas, inclusive em redirecionamentos. Reutilize bytes no desenho, zoom, download, salvamento e compartilhamento. Não abra um caminho de arquivo vindo do HTML.

Reserve a caixa pela dimensão declarada, proporção do cabeçalho da imagem ou proporção padrão. Dentro de uma revisão exibida, use ajuste proporcional na caixa. Preserve a posição se o usuário solicitar nova medição. Falha individual mostra texto alternativo, aviso e ação de tentar de novo. Limite bytes e dimensões antes de alocar bitmaps. Carregue fontes instaladas pelo usuário, fontes permitidas do provedor e fontes embutidas no EPUB. Use fonte substituta quando uma família ou formato não estiver disponível.

Nos novos downloads, preserve o HTML original byte a byte. Guarde imagens locais com manifesto de identificadores e o documento processado. Mantenha `content.html` legível em pastas e CBZ antigos. Prepare novos downloads em área temporária antes de publicar. Se faltar uma imagem, registre a ausência explícita para nova tentativa e mantenha a leitura offline e o texto alternativo. Preserve recursos extraídos enquanto um documento em uso os referencia. O exportador gera EPUB 3 com imagens localizadas, caminhos válidos, metadados e texto alternativo para ausências. Ele não exporta JavaScript, credenciais nem arquivos de cache.

## 5. Perfil CSS de web novel

**Completo** cobre os valores descritos na linha. **Restrito** cobre um subconjunto com fallback. **Fora** ignora a propriedade ou reduz o elemento conforme a linha. Uma declaração desconhecida não invalida as demais. Use fluxo normal para elementos desconhecidos e preserve seus filhos legíveis.

O perfil cobre os sinais de markup da análise e as folhas completas de Genesis e NovelUpdates nas revisões de referência.

### Elementos

| Elemento | Nível | Comportamento |
| --- | --- | --- |
| `html` | Completo | Define idioma, direção e fluxo do documento. |
| `head` | Restrito | Fornece folhas de estilo permitidas. Não cria caixa. |
| `body` | Completo | Define a caixa raiz. |
| `div` | Completo | Cria contêiner de blocos e trechos em linha. |
| `section` | Completo | Cria seção semântica. |
| `article` | Completo | Cria artigo semântico. |
| `main` | Completo | Identifica o conteúdo principal. |
| `span` | Completo | Aplica estilo ao trecho em linha. |
| `p` | Completo | Cria parágrafo. |
| `br` | Completo | Cria quebra. Preserva quebras consecutivas. |
| `h1` | Completo | Cria título com nível correspondente. |
| `h2` | Completo | Cria título com nível correspondente. |
| `h3` | Completo | Cria título com nível correspondente. |
| `h4` | Completo | Cria título com nível correspondente. |
| `h5` | Completo | Cria título com nível correspondente. |
| `h6` | Completo | Cria título com nível correspondente. |
| `strong` | Completo | Aplica ênfase forte e peso. |
| `b` | Completo | Aplica peso. |
| `em` | Completo | Aplica ênfase e itálico. |
| `i` | Completo | Aplica itálico. |
| `u` | Completo | Sublinha o texto. |
| `s` | Completo | Risca o texto. |
| `del` | Completo | Risca o texto removido. |
| `ins` | Completo | Sublinha o texto inserido. |
| `small` | Completo | Reduz o tamanho relativo. |
| `big` | Completo | Aumenta o tamanho relativo. |
| `sub` | Completo | Reduz e baixa o trecho. |
| `sup` | Completo | Reduz e eleva o trecho. |
| `bdi` | Completo | Isola a direção do trecho. |
| `bdo` | Completo | Substitui a direção do trecho. |
| `blockquote` | Completo | Cria bloco de citação com estilo próprio. |
| `q` | Completo | Cria citação em linha com aspas adequadas ao idioma. |
| `pre` | Completo | Preserva espaços e quebras. Permite ler linhas largas. |
| `code` | Completo | Cria trecho de código com fonte monoespaçada. |
| `hr` | Completo | Desenha regra com caixa e borda configuráveis. |
| `ul` | Completo | Cria lista não ordenada com níveis. |
| `ol` | Completo | Cria lista ordenada com níveis. Respeita `start`, `reversed` e `type`. |
| `li` | Completo | Cria item. Respeita `value` e listas filhas. |
| `dl` | Completo | Cria lista de definições. |
| `dt` | Completo | Identifica termo. |
| `dd` | Completo | Associa a definição ao termo. |
| `table` | Completo | Cria grade, inclusive aninhada. |
| `caption` | Completo | Associa legenda à tabela. |
| `thead` | Completo | Agrupa linhas de cabeçalho. |
| `tbody` | Completo | Agrupa linhas de corpo. |
| `tfoot` | Completo | Agrupa linhas de rodapé. |
| `colgroup` | Completo | Agrupa colunas. |
| `col` | Completo | Aplica restrição de largura à coluna. |
| `tr` | Completo | Cria linha. Retira linhas ocultas da grade. |
| `th` | Completo | Cria cabeçalho. Respeita `colspan`, `rowspan` e `scope`. |
| `td` | Completo | Cria célula com blocos e mídia. Respeita `colspan` e `rowspan`. |
| `ruby` | Completo | Mantém cada associação entre base e anotação. |
| `rb` | Completo | Delimita a base ruby. |
| `rt` | Completo | Anota a base correspondente. |
| `rp` | Completo | Omite os parênteses de fallback quando desenha ruby. |
| `details` | Completo | Respeita `open`. Mantém a posição ao alternar expansão. |
| `summary` | Completo | Mostra acionador de expansão e expõe seu estado. |
| `a` | Completo | Registra destino ou âncora. Reconhece notas e referências de retorno. |
| `aside` | Completo | Cria bloco complementar. Identifica notas por semântica explícita. |
| `figure` | Completo | Agrupa figura e legenda. |
| `figcaption` | Completo | Associa legenda à figura. |
| `img` | Completo | Cria imagem em linha ou em bloco. Respeita `alt`, dimensões e `srcset`. |
| `picture` | Completo | Seleciona fonte por tipo e largura. Mantém o `img` alternativo. |
| `source` | Restrito | Interpreta candidatos e condições de largura para imagens. Usa tipos suportados em mídia. |
| `style` | Completo | Aplica regras do perfil. Não cria caixa. |
| `link` | Restrito | Carrega folha permitida. Ignora os demais vínculos. |
| `audio` | Restrito | Mostra controle nativo para formato suportado. Sem reprodução automática. |
| `video` | Restrito | Mostra pôster e controle nativo. Usa fallback de texto ou link. |
| `svg` | Restrito | Desenha geometria, traços e preenchimentos estáticos. Remove execução e referências externas. |
| `iframe` | Fora | Remove o elemento. |
| `canvas` | Fora | Preserva texto alternativo quando existir. |
| `script` | Fora | Remove sem executar. O arquivo `customJS` vem do contrato do plugin. |
| `noscript` | Restrito | Mantém conteúdo alternativo legível e sanitizado. |
| `object` | Fora | Mantém conteúdo alternativo legível, sem carregar o objeto. |
| `embed` | Fora | Remove o objeto. |
| `form` | Fora | Preserva texto estático. Não envia dados nem cria controles de formulário. |

Preserve `dir`, `lang`, `id`, `class`, `hidden`, atributos semânticos de nota e dimensões permitidas. Remova atributos de evento e URLs executáveis. O atributo HTML `hidden` retira a caixa e o conteúdo navegável.

### Seletores, regras e valores

| Item | Nível | Comportamento |
| --- | --- | --- |
| Seletores | Restrito | Aceita universal, tipo, classe, ID, presença e igualdade de atributo, lista, descendente e filho. |
| Pseudoclasses | Restrito | Aceita `:first-child`, `:last-child`, `:nth-child()` e `:not()` simples. O leitor fornece estados interativos. |
| Pseudoelementos | Fora | Ignora `::before`, `::after` e outros. Usa marcadores semânticos de lista. |
| `!important` | Completo | Aplica precedência dentro da cascata. Mantém a política de aparência e acessibilidade. |
| `@media` | Restrito | Aceita `screen`, largura, orientação e esquema claro ou escuro. |
| `@font-face` | Restrito | Registra família, peso e estilo. Aceita TTF/OTF. Usa fonte substituta para WOFF/WOFF2. |
| `@import` | Restrito | Aplica limites de tamanho, origem e profundidade. Detecta ciclos. |
| `--*` | Restrito | Guarda propriedades personalizadas herdáveis no documento. |
| `var()` | Completo | Resolve referências e fallback antes de validar declarações. Detecta ciclos. |
| Unidades | Restrito | Aceita `px`, `em`, `rem`, `%`, `vw`, `vh`, zero e fatores sem unidade quando definidos. |
| Cores | Completo | Aceita nomes CSS, hexadecimal com alfa, RGB, HSL, `transparent` e `currentColor`. |
| `calc()` | Restrito | Aceita soma e subtração de comprimentos compatíveis no perfil. |

### Propriedades

| Propriedade | Nível | Comportamento |
| --- | --- | --- |
| `display` | Restrito | Aceita `none`, `block`, `inline`, `inline-block`, `list-item`, `table` e flex restrito. `none` retira caixa e semântica. Outros valores usam fluxo normal. |
| `visibility` | Restrito | `hidden` reserva a caixa sem expor o conteúdo oculto. |
| `box-sizing` | Completo | Calcula `content-box` e `border-box`. |
| `width` | Completo | Aceita comprimento, porcentagem, `auto` e `fit-content`. |
| `min-width` | Completo | Limita a largura mínima. |
| `max-width` | Completo | Limita a largura máxima. |
| `height` | Completo | Aceita comprimento, `auto` e porcentagem com pai de altura definida. |
| `min-height` | Completo | Limita a altura mínima. |
| `max-height` | Completo | Limita a altura máxima. Oferece rolagem se o texto exceder a caixa. |
| `aspect-ratio` | Completo | Reserva caixa proporcional quando uma dimensão é automática. |
| `margin` | Completo | Expande os quatro lados. Colapsa margens verticais no fluxo normal. |
| `margin-top` | Completo | Aplica a margem superior. |
| `margin-right` | Completo | Aplica a margem direita; `auto` pode centralizar a caixa. |
| `margin-bottom` | Completo | Aplica a margem inferior. |
| `margin-left` | Completo | Aplica a margem esquerda; `auto` pode centralizar a caixa. |
| `padding` | Completo | Expande o preenchimento dos quatro lados. |
| `padding-top` | Completo | Aplica o preenchimento superior. |
| `padding-right` | Completo | Aplica o preenchimento direito. |
| `padding-bottom` | Completo | Aplica o preenchimento inferior. |
| `padding-left` | Completo | Aplica o preenchimento esquerdo. |
| `border` | Completo | Expande largura, estilo e cor. |
| `border-top` | Completo | Aplica a borda superior. |
| `border-right` | Completo | Aplica a borda direita. |
| `border-bottom` | Completo | Aplica a borda inferior. |
| `border-left` | Completo | Aplica a borda esquerda. |
| `border-width` | Completo | Expande larguras. Aceita `thin`, `medium` e `thick`. |
| `border-style` | Restrito | Aceita `none`, `hidden`, `solid`, `dashed`, `dotted`, `double` e `ridge`. Aplica variantes por lado. |
| `border-color` | Completo | Expande cores. Aplica variantes por lado. |
| `border-radius` | Completo | Aplica raios circulares ou elípticos por canto. |
| `border-collapse` | Completo | Usa bordas separadas ou compartilhadas na tabela. |
| `border-spacing` | Completo | Aplica espaçamento horizontal e vertical a bordas separadas. |
| `table-layout` | Completo | Aceita `auto` e `fixed`. Reparte a largura entre as colunas. |
| `caption-side` | Completo | Posiciona legenda acima ou abaixo. |
| `background` | Restrito | Aceita cor, imagem ou gradiente linear em uma camada. Ignora camadas adicionais. |
| `background-color` | Completo | Pinta a caixa com alfa. |
| `background-image` | Restrito | Aceita `linear-gradient()` e imagem permitida em camada única. |
| `background-size` | Restrito | Aceita `auto`, `cover`, `contain` e dimensões explícitas. |
| `background-position` | Restrito | Aceita posições cardeais e pares de comprimentos ou porcentagens. |
| `background-repeat` | Restrito | Aceita `repeat` e `no-repeat`. |
| `box-shadow` | Restrito | Desenha sombras internas e externas com deslocamento, desfoque, espalhamento e cor. Limita raio e camadas. |
| `text-shadow` | Restrito | Desenha sombras com deslocamento, desfoque e cor. Limita raio e camadas. |
| `backdrop-filter` | Fora | Ignora o filtro. Mantém fundo e contorno. |
| `position` | Restrito | Trata `static` e `relative` sem deslocamento. Outros valores usam fluxo normal. |
| `overflow` | Restrito | Aceita `visible`, `hidden`, `auto` e `scroll`. Caixa larga pode rolar. Mantém o conteúdo legível no modo paginado. |
| `overflow-wrap` | Completo | Aceita `normal`, `break-word` e `anywhere`. |
| `word-wrap` | Completo | Alias de `overflow-wrap`. |
| `word-break` | Restrito | Aceita `normal`, `break-all`, `keep-all` e `break-word`. Não corta grafemas. |
| `white-space` | Completo | Aceita `normal`, `nowrap`, `pre`, `pre-wrap`, `pre-line` e `break-spaces`. Preserva espaços inseparáveis. |
| `flex-direction` | Restrito | Aceita `row` e `column` em `flex` e `inline-flex`, sem reordenação. Outros fluxos usam blocos. |
| `align-items` | Restrito | Aceita `start`, `end`, `flex-start`, `flex-end`, `center` e `stretch`. |
| `justify-content` | Restrito | Aceita `start`, `end`, `flex-start`, `flex-end`, `center`, `space-between` e `space-around`. |
| `gap` | Completo | Expande os espaços entre itens do flex restrito. |
| `row-gap` | Completo | Aplica espaço no eixo das linhas. |
| `column-gap` | Completo | Aplica espaço no eixo das colunas. |
| `flex-wrap` | Fora | Mantém uma linha de itens. Usa rolagem ou fluxo de bloco quando necessário. |
| `color` | Completo | Aplica cor de texto herdável, sujeita à aparência e ao contraste. |
| `opacity` | Restrito | Aplica alfa ao grupo de desenho. |
| `font-family` | Completo | Resolve a lista de famílias por ordem. Usa fontes permitidas e famílias genéricas. |
| `font-size` | Completo | Calcula tamanhos absolutos e relativos. Respeita a escala de fonte. |
| `font-weight` | Completo | Aceita pesos numéricos, `normal`, `bold`, `bolder` e `lighter`. |
| `font-style` | Completo | Aceita `normal`, `italic` e `oblique`. |
| `line-height` | Completo | Aceita fator, porcentagem, comprimento ou `normal`. |
| `letter-spacing` | Completo | Aplica espaçamento sem mudar o deslocamento canônico. |
| `text-indent` | Completo | Aplica recuo à primeira linha. |
| `text-decoration` | Completo | Aceita `none`, `underline` e `line-through`, inclusive em combinação. |
| `text-transform` | Completo | Aplica `none`, `uppercase`, `lowercase` e `capitalize` ao desenho. Mapeia a seleção ao texto original. |
| `text-align` | Completo | Aceita `left`, `center`, `right`, `justify`, `start` e `end`. Esquerda e direita são físicas. |
| `vertical-align` | Restrito | Aceita base, meio, topo, fundo, `sub`, `super` e deslocamento em trechos em linha. Alinha células no eixo vertical. |
| `direction` | Completo | Aplica `ltr` e `rtl` com herança. |
| `unicode-bidi` | Restrito | Aceita isolamento, embedding e substituição de direção explícitos. |
| `writing-mode` | Restrito | Aceita modo horizontal, `vertical-rl` e `vertical-lr` no paginado. Mantém fallback horizontal na rolagem e o comportamento atual no EPUB. |
| `text-orientation` | Restrito | Aceita `mixed`, `upright` e `sideways` em trechos verticais. |
| `ruby-position` | Restrito | Aceita `over` e `under` na horizontal. Aplica o lado correspondente na vertical. |
| `hyphens` | Restrito | Aceita `none`, `manual` e `auto` para texto justificado, conforme idioma e preferência. |
| `list-style` | Restrito | Expande tipo e posição de marcador. Marcador por imagem usa fallback de texto. |
| `list-style-type` | Restrito | Aceita `none`, `disc`, `circle`, `square`, `decimal`, `decimal-leading-zero`, romano e alfabético. |
| `list-style-position` | Completo | Posiciona marcador dentro ou fora da caixa. |
| `object-fit` | Restrito | Ajusta imagem com `contain`, `cover`, `fill`, `none` ou `scale-down`. |
| `object-position` | Restrito | Posiciona a imagem com alinhamento ou porcentagem. |
| `break-before` | Restrito | Aceita quebra de página explícita no modo paginado. |
| `break-after` | Restrito | Aceita quebra de página explícita no modo paginado. |
| `break-inside` | Restrito | Tenta manter a caixa junta se couber na página. |
| `float` | Fora | Mantém a figura no fluxo normal. |

A fase 3 mede imagens com recursos locais determinísticos. A fase 4 completa a seleção responsiva e a rede. O teste visual registra fallbacks intencionais. Ele não dispensa comparações geométricas para os valores cobertos.

## 6. Fases

A numeração 1–7 define a ordem do leitor. A fase A pode avançar junto da fase 1. A fase B pode avançar junto da fase 2. Ordem de integração: **1 → A → 2 → B → 3 → 4 → 5 → 6 → 7**. A fase 3 usa os campos do manifesto consolidados na fase B. A fase 4 usa o contrato de requisição da fase B. Os commits que compartilham entradas de arquivos aplicam as mudanças na ordem de integração.

Todos os caminhos começam na raiz, exceto os prefixos abaixo. **Novo** identifica um caminho ainda inexistente. Cada fase atualiza `CHANGELOG.md` em `Unreleased` e acrescenta a linha indicada na seção **Novel support** de `docs/komikku-port-progress.md`. Registre testes de fato executados. Use um commit por fase em `feat/novel-support`. Antes de cada commit, execute `./gradlew formatKotlin --build-cache` e `scripts/check.sh` conforme `AGENTS.md`.

| Prefixo | Diretório |
| --- | --- |
| `J/` | `app/src/main/java/eu/kanade/tachiyomi/` |
| `R/` | `app/src/main/java/eu/kanade/tachiyomi/ui/reader/novel/` |
| `T/` | `app/src/test/java/eu/kanade/tachiyomi/` |
| `I/` | `app/src/androidTest/java/eu/kanade/tachiyomi/` |

### 1. Documento, parser e posição

- **Objetivo:** ligar o leitor ao modelo da seção 4. Substituir a travessia do parser por normalização com estilos herdados, sem exigir o perfil CSS completo nesta fase. Adaptar plugins, downloads legados e EPUB atual.
- **Estado e correção:** rejeitar resultados de capítulo não textuais na API. Validar o documento antes de publicar cache. Diferenciar HTML vazio, bloqueio conhecido, imagem válida e conteúdo removido. Invalidar cache histórico inválido. Dar opções de recarregar e obter novo conteúdo sem repetir a mesma entrada de cache. Manter um download válido se a recarga falhar.
- **Posição:** capturar o capítulo e a linha visíveis antes da mudança de modo. Invalidar a posição fixa ao virar página. Restaurar por capítulo e deslocamento após morte do processo. Salvar antes de sair, inclusive em salto por botão. Aplicar os critérios da seção 4.4 para capítulos curtos, conclusão, escrita concorrente e modo anônimo. Separar falha de cancelamento.
- **Arquivos:** `J/novel/document/NovelChapterDocument.kt` (novo), `J/novel/document/NovelDocumentSource.kt` (novo), `J/novel/document/NovelDocumentRepository.kt` (novo), `J/novel/NovelTextSource.kt`, `J/novel/text/NovelChapterContent.kt`, `J/novel/text/NovelChapterParser.kt`, `J/novel/runtime/NovelPluginApi.kt`, `J/novel/plugin/NovelPluginSource.kt`, `J/novel/epub/LocalEpubBooks.kt`, `J/novel/epub/NovelEpub.kt`, `J/source/LocalSource.kt`, `J/data/cache/ChapterCache.kt`, `R/NovelReaderViewModel.kt`, `R/NovelReaderActivity.kt`, `R/NovelReaderAdapter.kt`, `R/NovelTextRenderer.kt`, `R/NovelPaginator.kt`, `R/NovelProgress.kt`, `app/src/main/res/values/strings.xml`, `I/ui/reader/novel/NovelFidelityTest.kt` (novo), `app/src/androidTest/assets/novel/fidelity/` (novo).
- **Dados e backup:** preserve `last_page_read`, `pages_left` e os destaques existentes. Use versão de normalização e mapa de offsets para os formatos anteriores. Guarde revisão e contexto da âncora em metadados locais limitados, vinculados ao deslocamento gravado. Não guarde contexto do modo anônimo em disco. Quando faltar contexto, use o deslocamento legado. Não altere a tabela de capítulos nem o backup.
- **Aceite:** `T/novel/text/NovelChapterParserTest.kt`, `T/novel/epub/NovelEpubTest.kt` e `T/ui/reader/novel/NovelProgressTest.kt` cobrem normalização, EPUB e snapshots. `I/ui/reader/novel/NovelReaderRestoreTest.kt` (novo) cobre troca de modo após virar página, restauração no capítulo já lido e fechamento durante carga. Distinga recriação de Activity de morte de processo no teste manual. Teste desafio, HTML inválido, capítulo só com imagem, capítulo curto e falha do vizinho. Execute a primeira comparação de caixas da seção 7.
- **CHANGELOG:** **Changed** — capítulo passa a usar documento comum. **Fixed** — posição, conclusão, modo anônimo e cache inválido.
- **Progresso:** `Extensões LNReader 1 — Documento e posição | done | Fonte comum, EPUB preservado, cache validado e recuperação de posição`.
- **Risco:** mudança de normalização desloca seleção. Fixe fixtures antigas e valide reancoragem antes da migração.

### A. Correções de catálogo, sessão e recuperação

- **Objetivo:** fechar primeiro as lacunas de páginas e autenticação. Se `parseNovel` retornar capítulos, use-os como primeira página. Se retornar lista vazia com `totalPages > 0`, solicite `parsePage` a partir de `"1"`. Preserve a ordem, deduplique pelo caminho e mantenha o marcador `page` opaco. Trate `totalPages` inválido e páginas ausentes. Cancele a tentativa interrompida. Uma falha não substitui a lista persistida por uma lista incompleta.
- **Sessão:** nos fluxos de login da novel e do capítulo, capture `localStorage` e `sessionStorage` apenas quando `webStorageUtilized` estiver ativo. Verifique a origem final da página e capture na conclusão da navegação e na saída explícita. Não sobrescreva valores válidos com falha de captura. Compartilhe cookies pelo caminho existente. Limpe os snapshots no logout ou na remoção do plugin. Use memória para a sessão e o armazenamento privado do plugin para `localStorage`.
- **Recuperação:** retenha `NovelPluginException` e seu código, status e URL verificada. Separe autenticação de verificação Cloudflare/captcha, timeout, rede, 404, limite e resposta vazia. Ofereça login ou verificação interativa quando aplicável. Ao voltar, repita a operação uma vez. Mantenha o erro tipado se o site continuar bloqueando. Ofereça recarregar, abrir no navegador, abrir a página do site na WebView de aquisição, compartilhar o link e relatar a falha; não inclua dados de sessão no relatório.
- **Arquivos:** `J/novel/plugin/NovelPluginSource.kt`, `J/novel/plugin/HiddenWebViewFetcher.kt`, `J/novel/runtime/NovelPluginApi.kt`, `J/novel/runtime/NovelPluginModels.kt`, `J/novel/runtime/NovelJsHost.kt`, `J/novel/runtime/NovelPluginStorage.kt`, `J/novel/runtime/DbNovelPluginStorage.kt`, `J/novel/plugin/NovelWebSession.kt` (novo), `J/network/NetworkHelper.kt`, `J/ui/webview/WebViewActivity.kt`, `J/ui/manga/MangaDetailsController.kt`, `R/NovelReaderViewModel.kt`, `R/NovelReaderActivity.kt`, `R/NovelReaderAdapter.kt`, `app/src/main/res/values/strings.xml`.
- **Dados e backup:** reutilize o armazenamento de plugins. Reserve os campos de sessão e isole por origem. Não inclua snapshots ou cookies no backup. Mantenha os marcadores de página no catálogo interno durante a carga e a retomada, sem alterar `SChapter` ou o esquema.
- **Aceite:** `T/novel/plugin/NovelPluginSourceTest.kt` cobre página 1 implícita e explícita, falha parcial e retomada. Use casos de WebNovelWorld, LightNovelPubVip, LightNovelCave, NovelFire e NovelPhoenix. `T/novel/runtime/NovelRuntimeTest.kt` cobre isolamento. `I/novel/plugin/NovelWebSessionTest.kt` (novo) cobre ida e volta de storage em origem local, redirecionamento rejeitado e cancelamento. Verifique as ações de login e desafio com respostas gravadas. Use cenário sintético de Ranobelib sem conta real.
- **CHANGELOG:** **Fixed** — primeira página ausente, sessão de login e ações de recuperação específicas.
- **Progresso:** `Extensões LNReader A — Catálogo e sessão | done | Página 1, captura de sessão e recuperação tipada`.
- **Risco:** a chamada de um contexto QuickJS é serial. Compartilhe pedidos em andamento e permita repetir só as páginas faltantes. Não conte três coroutines como três avaliações simultâneas.

### 2. Desempenho e medição

- **Objetivo:** introduzir cache processado, paginação incremental e pré-carga. Priorize primeira tela e restauração. Remova trabalho de layout dos binds. Atualize somente as linhas afetadas por seleção e busca. Reuse faixas de leitura biônica por revisão e bloco. Separe pintura de geometria. Cancele cargas e páginas ao sair da janela.
- **Tipografia:** ligue as opções de estratégia de quebra nesta fase. Compare `BALANCED` e `HIGH_QUALITY` com parágrafos longos, CJK, RTL, emoji, ruby, tabelas e leitura biônica. Inclua idioma e direção na chave de layout. Mantenha hifenização restrita ao alinhamento efetivo justificado.
- **Arquivos:** `J/data/cache/ChapterCache.kt`, `J/novel/document/NovelDocumentRepository.kt` (novo na fase 1), `J/novel/document/NovelDocumentCache.kt` (novo), `J/data/preference/PreferencesHelper.kt`, `J/ui/setting/SettingsReaderController.kt`, `R/NovelReaderViewModel.kt`, `R/NovelReaderActivity.kt`, `R/NovelReaderAdapter.kt`, `R/NovelBlockLayout.kt`, `R/NovelPaginator.kt`, `R/NovelTextRenderer.kt`, `app/src/main/res/values/strings.xml`, `settings.gradle.kts`, `app/build.gradle.kts`, `app/src/perf/AndroidManifest.xml`, `app/src/main/baseline-prof.txt`, `buildSrc/src/main/kotlin/Dependencies.kt`, `benchmark/build.gradle.kts` (novo) e `benchmark/src/main/java/eu/kanade/tachiyomi/benchmark/NovelReaderBenchmark.kt` (novo). Adicione arquivos de geração e preparação indicados na seção 7.
- **Dados e backup:** versione o cache processado fora do banco. Descarte entradas incompatíveis e preserve o HTML original. A estratégia de quebra entra no backup de preferências. O padrão de instalações existentes passa a `BALANCED`; mantenha a preferência de hifenização.
- **Aceite:** `T/ui/reader/novel/NovelPaginatorTest.kt` cobre publicação em lotes, índice incompatível e última página. Teste corrida entre recarga, descarte e pré-carga. Rode o Macrobenchmark da seção 7 no telefone. Verifique primeira tela, troca, jank e memória depois de percorrer muitos capítulos. Rode a comparação geométrica antes da mudança e repita após a mudança.
- **CHANGELOG:** **Changed** — páginas por lotes, pré-carga e nova estratégia padrão. **Technical** — cache processado, Macrobenchmark e Baseline Profile. Registre números medidos e condições.
- **Progresso:** `Extensões LNReader 2 — Desempenho | done | Paginação incremental, cache processado, pré-carga e resultados do Macrobenchmark`.
- **Risco:** a leitura do arquivo e o parse podem consumir o orçamento antes do layout. Meça por etapa. Reduza cópias e custos de normalização antes de aumentar cache. Não altere o critério se a fase não bater a meta.

### B. Contrato restante dos plugins e teste ao vivo

- **Objetivo:** completar metadados, métodos opcionais, filtros e ponte de rede. Diferencie lista vazia de resposta inválida; aceite itens válidos e registre descartes. Mantenha `ratingCount`, `info` na ordem recebida e os estados `STUB` e `Inactive`. Use metadados tipados no catálogo interno. Mostre avaliação, estado e informações na página da novel sem alterar a ABI.
- **Filtros e URLs:** implemente `getFilterSuggestions` para `autocomplete` e callbacks existentes. Debounce e descarte resultados de consultas antigas. Preserve valores múltiplos individualmente em `MultiText`. Distinga `isNovel` omitido, `true` e `false`. Para o plugin, preserve a semântica de `resolveUrl` do LNReader. Para abrir URLs ou buscar imagens, resolva e valide o destino separadamente. Evite bloquear o thread principal por até três segundos. Preserve armazenamento e formas de `pluginSettings`.
- **Rede:** compare `fetchApi`, `fetchText`, `fetchFile`, `fetchProto` e globals usados em fixtures. Aplique default UTF-8 do helper e mantenha override explícito. Cubra framing, status e trailers gRPC-web unários; não simule streaming. Preserve leitura binária. Implemente cancelamento até OkHttp, `redirect` e consumo de corpo segundo o Fetch efetivamente exposto. Preserve cabeçalhos, corpo de formulário e limites. Teste importações registradas, versão do Cheerio, codificações e seletores. O registro não aceita pacotes arbitrários. DOM e `crypto.subtle` não integram a superfície de plugins confirmada.
- **WebView oculta:** aceite `userAgent`, seletor, timeout e tempo de estabilização. Retorne `ok`, HTML, URL final e título. Preserve erros tipados por trás do resultado compatível. Avalie origem ao longo da navegação. Não extraia HTML de destino não autorizado. Ofereça a mesma recuperação interativa da fase A quando o site exigir.
- **Assets e mídia:** decodifique `imageRequestInit` com método, cabeçalhos e corpo. Compare o default de User-Agent. Adicione campos de manifesto e verificação de origem para `customCSS` e `customJS`. Baixe os arquivos em suas fases de consumo: CSS na fase 3; JS na fase 6. Um pacote só passa a versão ativa depois de validar código e assets exigidos pela versão do app.
- **Arquivos:** `J/novel/plugin/NovelPluginEntry.kt`, `J/novel/plugin/NovelPluginManager.kt`, `J/novel/plugin/NovelPluginSource.kt`, `J/novel/plugin/NovelPluginFilters.kt`, `J/novel/plugin/NovelPluginSettings.kt`, `J/novel/plugin/HiddenWebViewFetcher.kt`, `J/novel/runtime/NovelPluginApi.kt`, `J/novel/runtime/NovelPluginModels.kt`, `J/novel/runtime/NovelJsContext.kt`, `J/novel/runtime/NovelJsHost.kt`, `J/ui/source/browse/BrowseSourceController.kt`, `J/ui/source/browse/SourceFilterSheet.kt`, `J/ui/manga/MangaDetailsController.kt`, `scripts/novel-runtime/src/index.js`, `scripts/novel-runtime/src/polyfills.js`, `scripts/novel-runtime/package.json`, `scripts/novel-runtime/package-lock.json`, `scripts/novel-runtime/runtime.sha256`, `app/src/main/assets/novel/runtime.js`, `app/src/main/res/values/strings.xml`, `I/novel/plugin/NovelPluginLiveTest.kt` (novo).
- **Dados e backup:** os campos novos do manifesto são opcionais. Instalações antigas continuam legíveis. Cache metadados de apresentação e descritores por revisão. Não inclua cache derivado no backup nem sobrescreva configurações do plugin.
- **Aceite:** `T/novel/runtime/NovelPluginFixturesTest.kt`, `T/novel/runtime/NovelRuntimeTest.kt` e `T/novel/plugin/NovelPluginSourceTest.kt` cobrem fixtures e respostas do contrato. Inclua AO3, NovelFire, NovelPhoenix, Asianovel, FenrirRealm, Madara, WuxiaWorld novo e antigo, ixdzs8 e Rain of Snow. Rode manualmente o relatório da seção 7. Registre os resultados por revisão, inclusive inacessíveis e excluídos.
- **CHANGELOG:** **Added** — sugestões de filtro e dados do catálogo. **Fixed** — compatibilidade de URL, rede e WebView de aquisição. **Technical** — relatório manual e contrato de assets.
- **Progresso:** `Extensões LNReader B — Contrato de plugins | done | Filtros, metadados, rede, assets e relatório por plugin`.
- **Risco:** novas bibliotecas e polyfills podem mudar o bytecode e o tempo de partida. Rode as fixtures antigas e compare inicialização antes de aceitar.

### 3. Caixas e fidelidade CSS

- **Objetivo:** implementar a seção 5 e aplicar `customCSS` de plugin. Armazene e versione a folha junto à versão do plugin. Revalide assets de plugins já instalados quando o manifesto informar novos campos. Se a folha falhar, informe o usuário e mantenha a versão instalada utilizável. Preserve o estilo limitado do EPUB atual por meio do adaptador da fase 1.
- **Layout:** calcule caixas, bordas, cores, margens, alinhamentos, gradientes, sombras e flex restrito. Organize listas, tabelas, ruby, detalhes, código e escrita bidi/vertical. Trate linhas de tabela maiores que a área útil com continuação sem perda de texto. Preserve estilos herdados através das quebras. A direção de navegação vem do capítulo ativo; um capítulo pré-carregado nunca a muda.
- **Aparência:** implemente a precedência da seção 4.2 e D1/D2. Ofereça a opção por plugin nas configurações do leitor e por novel no painel do leitor. Preserve a direção sem trocar esquerda por início. Exponha os quatro alinhamentos na fase 5.
- **Arquivos:** `J/novel/document/NovelCssProfile.kt` (novo), `J/novel/document/NovelStylesheet.kt` (novo), `J/novel/plugin/NovelPluginManager.kt`, `J/novel/plugin/NovelPluginEntry.kt`, `J/novel/text/NovelChapterParser.kt`, `J/novel/text/NovelTableColumns.kt`, `J/novel/text/NovelVerticalText.kt`, `J/data/preference/PreferencesHelper.kt`, `J/ui/setting/SettingsReaderController.kt`, `R/NovelBlockLayout.kt`, `R/NovelTextRenderer.kt`, `R/NovelPaginator.kt`, `R/NovelReaderAdapter.kt`, `R/NovelReaderActivity.kt`, `R/NovelReaderSettingsSheet.kt`, `app/src/main/res/layout/novel_reader_settings_sheet.xml`, `app/src/main/res/values/strings.xml`.
- **Dados e backup:** guardar a escolha por plugin ID e por identidade de novel em preferências versionadas. Usar o backup de preferências. Versão nova do perfil invalida documentos processados, sem apagar downloads.
- **Aceite:** `T/novel/document/NovelCssProfileTest.kt` (novo) cobre cascata, herança, variáveis e comportamento fora do perfil. Estenda `T/novel/text/NovelTableColumnsTest.kt` e `T/novel/text/NovelVerticalTextTest.kt`. A comparação de caixas cobre Genesis, NovelUpdates, lista aninhada, tabela com spans, escrita mista, detalhes abertos/fechados, fontes e precedência. Verifique o EPUB conhecido. Rode o Macrobenchmark depois da mudança.
- **CHANGELOG:** **Added** — CSS de plugins, opção de respeitar o site e perfil visual. **Fixed** — tabelas, ruby, espaçamento, bidi e paginação de caixas altas.
- **Progresso:** `Extensões LNReader 3 — Perfil CSS | done | Folhas de plugins, caixas e cascata comparadas com a referência`.
- **Risco:** regras CSS do site podem retirar legibilidade ou reintroduzir custo de layout. Limite a gramática e a profundidade. Compare com as opções padrão e de respeito ao site.

### 4. Links, imagens e arquivos offline

- **Objetivo:** ativar links pelo resultado do hit test, antes das zonas de toque. Trate fragmentos, IDs codificados, âncoras em detalhes recolhidos, notas em popup, retorno ao trecho e links para capítulos da mesma novel. Para outro título, confirme a identidade pelo plugin. Para URL externa válida, mostre o destino e peça confirmação. Retenha posição e restaure foco ao voltar.
- **Recursos:** implemente a seção 4.5. Use largura, densidade e tipo em `srcset`, `sizes` e `picture`. Aceite atributos lazy observados. Considere `data:image` uma origem embutida com limite; exiba primeiro quadro de GIF quando animação não estiver habilitada. Respeite método, cabeçalhos, corpo, redirecionamento e a base do HTML. Abrir zoom, salvar e compartilhar usa o mesmo recurso. Implemente controles restritos para áudio, vídeo e SVG da seção 5. Áudio e vídeo remotos não entram no download desta fase.
- **Arquivos:** `J/novel/document/NovelResourceLoader.kt` (novo), `J/novel/document/NovelLinkResolver.kt` (novo), `J/novel/NovelChapterFiles.kt`, `J/novel/plugin/NovelPluginSource.kt`, `J/data/download/Downloader.kt`, `J/novel/epub/NovelEpubExporter.kt`, `J/novel/epub/NovelEpubWriter.kt`, `R/NovelReaderActivity.kt`, `R/NovelReaderAdapter.kt`, `R/NovelBlockLayout.kt`, `R/NovelImageViewer.kt` (novo), `R/NovelFootnotePopup.kt` (novo), `app/src/main/res/values/strings.xml`.
- **Dados e backup:** mantenha pasta e CBZ atuais legíveis. Adicione manifesto de download e documento processado em arquivos laterais versionados aos novos downloads. Não migre a coleção inteira. Preserve a exclusão pela fila existente. Exportação inclui imagens sem expor dados de sessão. Backups de biblioteca continuam a referenciar capítulos; não passam a transportar downloads.
- **Aceite:** `T/novel/NovelChapterFilesTest.kt` e `T/novel/epub/NovelEpubWriterTest.kt` cobrem compatibilidade, bytes originais, base64, EPUB com imagens e ausência de arquivo. `T/novel/document/NovelResourceLoaderTest.kt` (novo) cobre método, corpo, cabeçalhos, redirecionamentos e credenciais. Teste em aparelho os três modos, imagens em tabelas, erro/retry, zoom, salvar, compartilhar e abrir capítulo offline. Rode testes de caixas com imagens antes e depois da mudança. Valide o EPUB com EPUBCheck.
- **CHANGELOG:** **Added** — links acionáveis, notas, visor de imagem, mídia restrita e ações de imagem. **Changed** — downloads preservam HTML, imagens e documento. **Fixed** — exportação com imagens e requisições de imagem compatíveis.
- **Progresso:** `Extensões LNReader 4 — Links e recursos | done | Destinos, zoom, arquivos offline e EPUB exportado com imagens`.
- **Risco:** credenciais em redirecionamento, blobs grandes, duplicação de arquivos e recursos temporários vencidos. Teste limites, limpeza e retomada com arquivos incompletos.

### 5. Gestos, navegação e controles de paridade

- **Objetivo:** reaproveitar `ViewerNavigation` e seus mapas. Oferecer seleção e inversão próprias para novels. Respeitar gestos do sistema e ações de links, mídia e seleção. Usar toques e swipes conforme o modo. Volume configurável com distância em rolagem e um avanço em paginado. Respeitar redução de movimento.
- **Leitor:** inclua transições e estado final no paginado, salto ao início, atalhos de lista no sumário, marcador de capítulo, busca anterior/próxima com contador e destaque. Permita barra arrastável horizontal ou vertical. Dê controles de visibilidade para porcentagem, bateria e relógio. Preserve rodapé em páginas de imagem. A preferência imersiva é independente do estado das barras. Preserve opções existentes de tela ligada, rolagem automática e leitura biônica.
- **Preferências:** exponha esquerda, centro, direita e justificado, com fallback para a preferência anterior. Inclua remoção de espaçamento extra, distância e intervalo de rolagem automática, temas próprios salvos, preview de aparência e fontes licenciadas de referência, incluindo Lora e OpenDyslexic. Adicione um preset de e-paper reversível. Mantenha o passo suave como opção. Pause o tempo de leitura após inatividade e retome com atividade. Preserve o deslocamento, histórico e rastreadores conforme a fase 1.
- **Arquivos:** `J/ui/reader/viewer/ViewerNavigation.kt`, `J/ui/reader/viewer/navigation/`, `J/ui/reader/ReaderNavigationOverlayView.kt`, `J/ui/reader/viewer/ReaderTransitionView.kt`, `J/ui/manga/MangaDetailsController.kt`, `J/ui/setting/SettingsReaderController.kt`, `J/data/preference/PreferencesHelper.kt`, `R/NovelReaderActivity.kt`, `R/NovelReaderAdapter.kt`, `R/NovelReaderViewModel.kt`, `R/NovelContentsSheet.kt`, `R/NovelSearchSheet.kt`, `R/NovelReaderSettingsSheet.kt`, `R/NovelReaderTheme.kt`, `R/NovelAutoScroll.kt`, `app/src/main/res/layout/novel_reader_activity.xml`, `app/src/main/res/layout/novel_reader_settings_sheet.xml`, `app/src/main/res/values/strings.xml`. Fontes e licenças em `app/src/main/assets/novel/fonts/` (novo).
- **Dados e backup:** reaproveite marcador de capítulo. Converta `novel_justify` em alinhamento inicial na ausência da nova preferência. Preserve tema próprio existente como o primeiro tema salvo. Guarde ajustes e preset em preferências respaldadas no backup. Não altere as preferências de mangá.
- **Aceite:** `I/ui/reader/novel/NovelNavigationTest.kt` (novo) cobre zonas, inversão, movimento reduzido, RTL/vertical, volume, busca, sumário, marcador, rodapé, modo e barra. Teste gestos com barras ocultas e navegação do sistema. Rode a comparação inicial e final de caixas para controles que alteram a área útil. Repita o benchmark de troca e rolagem.
- **CHANGELOG:** **Added** — gestos e ferramentas de navegação, alinhamentos, temas, preview e e-paper.
- **Progresso:** `Extensões LNReader 5 — Navegação | done | Zonas compartilhadas, transições e controles de leitura`.
- **Risco:** conflito entre toque de página, seleção e links. Dê precedência à interação com conteúdo e preserve o estado da posição em qualquer mudança.

### 6. CSS, JavaScript e regras de texto do usuário

- **Objetivo:** adicionar editor Compose/Material 3 em Configurações → Leitor → Novel. Oferecer edição, ativação e reset por escopo global ou ID de plugin. CSS usa o perfil da fase 3. JS usa a transformação com Cheerio da seção 4.2 e o teto de 200 ms. Baixe e versione `customJS` quando o manifesto o declarar. Avise quando um script exigir APIs fora do perfil.
- **Regras de texto:** oferecer remoção e substituição literal ou por expressão regular, por escopo. Aplicar apenas a nós de texto do capítulo. Documentar ordem e limite de execução. Da seleção, abrir o editor com o trecho preenchido. «Testar no capítulo atual» usa o documento e o renderizador reais em preview isolado. O preview não grava progresso, histórico, downloads ou configurações em uso.
- **Arquivos:** `J/ui/setting/SettingsReaderController.kt`, `J/data/preference/PreferencesHelper.kt`, `J/data/backup/BackupCreator.kt`, `J/data/backup/BackupRestorer.kt`, `J/novel/plugin/NovelPluginManager.kt`, `J/novel/document/NovelDocumentRepository.kt` (novo na fase 1), `J/novel/document/NovelChapterTransform.kt` (novo), `J/novel/document/NovelCodePreferences.kt` (novo), `scripts/novel-runtime/src/chapter-transform.js` (novo), `scripts/novel-runtime/build.mjs`, `app/src/main/assets/novel/chapter-transform.js` (novo), `app/src/main/java/eu/kanade/presentation/reader/NovelCodeEditor.kt` (novo), `R/NovelReaderViewModel.kt`, `R/NovelReaderActivity.kt`, `R/NovelHighlightSheet.kt`, `app/src/main/res/values/strings.xml`.
- **Dados e backup:** use preferências versionadas e restauração no fluxo de preferências do app. Identifique plugins pelo ID estável e preserve código de plugin ainda não instalado. Restaure CSS, JS, regras e escopos. Exija habilitação do JS restaurado conforme D9. A troca de código invalida o cache processado. Reancore progresso e destaques quando o texto mudar. Preserve downloads com o HTML original.
- **Aceite:** `T/novel/document/NovelChapterTransformTest.kt` (novo) cobre ordem, timeout, Cheerio, ausência de rede, erro, limite de saída, expressão inválida e fallback de HTML. `T/data/backup/NovelCodeBackupTest.kt` (novo) cobre ida e volta, backup antigo, plugin ausente e ativação. Teste preview no telefone sem efeitos laterais. Compare caixas antes e depois de CSS ou JS alterar o conteúdo e rode o benchmark.
- **CHANGELOG:** **Added** — código por escopo, regras de texto, preview e suporte a `customJS` de transformação. **Technical** — versão de preferências e restauração do código.
- **Progresso:** `Extensões LNReader 6 — Código do usuário | done | CSS, JS isolado, regras, preview e backup`.
- **Risco:** travamento do motor, regex longa, CSS que oculta tudo e offsets divergentes. Teste cancelamento e fallback. Mantenha acesso ao editor mesmo quando a leitura falhar.

### 7. Acessibilidade

- **Objetivo:** fornecer nós de acessibilidade por parágrafo e por ação a partir da geometria nativa. Expor títulos, lista, células, imagem, links, resumo e estado expandido. Usar texto navegável, não uma única descrição de página. Manter ordem de leitura por documento, inclusive com RTL, páginas parciais e tabelas.
- **Ações:** TalkBack navega pelo texto e muda de página. Selecionar início e fim, copiar, criar, abrir, editar e excluir destaque não exigem toque longo. Em seleção, mostre o intervalo e anuncie o estado. Use teclado para foco, rolagem, páginas, links e operações de seleção. Restaure foco após diálogos, mudanças de página e relayout. Controle volume e barra também sem gestos.
- **Aparência:** respeite escala de fonte não linear quando disponível. Teste a 200% sem cortar texto. Garanta contraste de 4,5:1 para texto e 3:1 para texto grande e controles. Dê foco visível, nomes de ações e alvos de 48 dp. Uma cor sozinha não identifica destaques, links ou estado. Se estilo de site e contraste entrarem em conflito, ajuste a pintura e mantenha a geometria sempre que possível.
- **Arquivos:** `R/NovelReaderAccessibility.kt` (novo), `R/NovelReaderAdapter.kt`, `R/NovelReaderActivity.kt`, `R/NovelBlockLayout.kt`, `R/NovelTextRenderer.kt`, `R/NovelReaderTheme.kt`, `R/NovelHighlightSheet.kt`, `R/NovelHighlightsListSheet.kt`, `R/NovelContentsSheet.kt`, `app/src/main/res/layout/novel_reader_activity.xml`, `app/src/main/res/values/strings.xml`.
- **Dados e backup:** use os mesmos deslocamentos, repositório e backup dos destaques. Não crie um segundo armazenamento para ações acessíveis.
- **Aceite:** `I/ui/reader/novel/NovelReaderAccessibilityTest.kt` (novo) cobre árvore, ordem, texto, estado, foco e ações. No telefone, leia e destaque um trecho em cada modo com TalkBack. Repita com teclado e vistas estreitas, paisagem, fontes 1,3 e 2,0 e alto contraste. Rode a comparação de caixas nas escalas avaliadas e o benchmark na mesma configuração de referência.
- **CHANGELOG:** **Added** — leitura acessível, seleção, destaques e navegação por teclado. **Fixed** — escala, contraste e foco em relayout.
- **Progresso:** `Extensões LNReader 7 — Acessibilidade | done | TalkBack, teclado, seleção e destaques verificados`.
- **Risco:** mudanças frequentes na árvore acessível podem perder foco ou atrasar a rolagem. Recicle nós invisíveis. Mantenha identidades estáveis para o conteúdo que continua visível.

### Rastreabilidade da análise de lacunas

| Achado da análise | Fase e fechamento |
| --- | --- |
| API §1: identidade, instalação, versão e ícone já funcionam; manifesto perde assets | B verifica o contrato; 3 instala CSS; 6 instala JS. |
| API §1: popular, novidades e busca; item inválido parece lista vazia | B distingue resposta inválida e preserva listas válidas. |
| API §1: avaliação, `ratingCount`, `info`, `STUB` e `Inactive` | B mantém metadados e estado. |
| API §1 e §2: itens, marcador `page`, página 1 vazia, falha parcial e serialização | A preserva identidade, página de origem e lista persistida. |
| API §1: `parseChapter` converte tipos inválidos; vazio parece sucesso | 1 valida resposta e documento antes do cache. A mostra recuperação tipada. |
| API §1: `resolveUrl`, argumento opcional, fallback e espera no thread principal | B separa semântica do plugin e resolução de destino. |
| API §1 e §2: autocomplete, sugestões e filtro de valores múltiplos | B cobre filtros e callbacks. |
| API §1 e §2: `pluginSettings` e `storage` presentes | B verifica valores, defaults, formas e expiração. |
| API §1 e §2: flag de WebView, snapshots ausentes e login Ranobelib | A captura storage e verifica isolamento. |
| API §1 e §2: fetch, charset, base64, gRPC-web e evolução de WuxiaWorld | B compara helpers e fixtures da versão atual e histórica. |
| API §1: desafio, login e exceção reduzida a «Tentar de novo» | A dá ação por causa; B completa a classificação na WebView oculta. |
| API §1: WebView oculta, UA, título, URL final, erro e redirecionamento | B completa o contrato e liga a recuperação da fase A. |
| API §1 e §2: módulos emitidos e versão de Cheerio | B compara a superfície usada; 6 testa Cheerio no contexto de transformação. |
| API §1 e §2: Fetch, globals, corpo, redirecionamento e cancelamento | B cobre o contrato de rede usado por plugins. DOM completo fica fora do escopo. |
| API §1 e §2: `imageRequestInit` incompleto | B decodifica método, cabeçalhos e corpo. 4 executa e compartilha a requisição. |
| API §1 e §2: `customCSS`, `customJS`, fonte quebrada e transformações embutidas | B lê o manifesto; 3 e 6 aplicam os assets. O teste distingue código do plugin de script do leitor. |
| Varredura §2: 236 standalone, 158 variantes e 14 arquivos `.broken` | B fixa inventário e registra exclusões no relatório. |
| HTML §2: parágrafos, quebras, títulos e spans; herança e numeração | 1 corrige normalização; 3 implementa perfil, listas e geometria. |
| HTML §2: lazy, `srcset`, `picture`, imagens embutidas e GIF | 4 seleciona candidatos, decodifica e localiza recursos. |
| HTML §2: folhas ignoradas, CSS de classe, cor e tamanhos relativos | 3 aplica perfil e cascata. |
| HTML §2: ruby, tabelas e objetos dentro de células | 3 mantém pares e spans. 4 habilita a requisição de mídia nas células. |
| HTML §2: notas, spoilers e links | 3 monta detalhes; 4 ativa destinos; 7 expõe as ações. |
| HTML §2: iframe, canvas, SVG, áudio e vídeo | 3 fixa o perfil; 4 entrega SVG estático e mídia restrita. Fallbacks na seção 5. |
| Leitor §3: três modos já presentes | 1 mantém a abertura; 2 mede; 5 e 7 verificam controles e acessibilidade. |
| Leitor §3: barras, títulos e tela cheia | 5 separa preferência imersiva e barras. |
| Leitor §3: toque, swipe, animação, tap-to-scroll e volume | 5 entrega mapas, gestos, rolagem e distância configuráveis. |
| Leitor §3: anterior/próximo, ir ao início e saltos no sumário | 5 completa as ações. |
| Leitor §3: transições, pré-carga, curto e fim | 1 corrige o estado; 2 pré-carrega; 5 completa transições e fim. |
| Leitor §3: progresso, histórico, inatividade, rastreadores e modo anônimo | 1 estabiliza snapshots e separa rastreadores. 5 inclui política de inatividade. |
| Leitor §3: slider, percentual, rodapé, relógio e bateria | 5 inclui orientações e controles. |
| Leitor §3: rolagem automática, intervalo e distância | 5 inclui ajustes e preserva modo suave. |
| Leitor §3: manter tela ligada | 5 preserva a preferência existente. |
| Leitor §3: família, tamanho, altura, margens e preview | 3 aplica cascata e aparência. 5 completa catálogo de fontes e preview. |
| Leitor §3: quatro alinhamentos, parágrafos e leitura biônica | 2 mede quebras e cache biônico; 3 compõe alinhamento físico; 5 expõe controles. |
| Leitor §3: temas salvos | 5 preserva o tema atual e permite vários. |
| Leitor §3: RTL, idioma e direção | 1 representa metadados. 3 implementa fluxos. 5 e 7 verificam navegação e foco. |
| Leitor §3: marcador de capítulo | 5 reutiliza o marcador existente. |
| Leitor §3: busca com contador e anterior/próxima | 5 preserva busca sem acentos e acrescenta navegação. |
| Leitor §3: seleção, cópia e regras de texto | 6 adiciona regras e editor a partir da seleção; 7 expõe ações acessíveis. |
| Leitor §3: CSS e JS do usuário | 6 entrega edição, execução e backup. |
| Leitor §3: TTS | Futuro; exclusão decidida. |
| Leitor §3: recarregar, reportar, WebView, navegador e compartilhar | 1 e A corrigem recarga e falhas. A inclui ações do capítulo. 4 trata links do conteúdo. |
| Leitor §3: links para capítulos, outras novels e imagem | 4 ativa links, zoom, salvar e compartilhar. |
| Leitor §3: offline e e-paper | 1 mantém downloads; 4 completa recursos e exportação; 5 inclui preset reversível. |
| Leitor §3: pontos fortes atuais do J2K | 1 preserva offsets, EPUB e destaques; 3 mantém a escrita vertical; 5 mantém busca e rolagem suave; 7 torna destaques acessíveis. |
| Correção §4: resposta vazia ou erro no cache | 1 valida e invalida. A separa as causas e ações. |
| Correção §4: rotação, mudança de modo e morte de processo | 1 corrige captura e restauração; 2 mantém âncora durante lotes. |
| Correção §4: capítulo curto, salto, conclusão e escrita concorrente | 1 aplica regras explícitas, snapshots e ordem. |
| Correção §4: cancelamento, páginas obsoletas e revisão de conteúdo | 1 propaga cancelamento; 2 limita trabalho e indexa por revisão. |
| Correção §4: espaços, estilos aninhados, idioma, bidi e heurísticas | 1 corrige a normalização; 3 mede tipografia e direções. |
| Correção §4: células altas, ruby e rodapé | 3 implementa continuação; 5 verifica rodapé. |
| Correção §4: capítulo vizinho altera direção da navegação | 3 deriva fluxo da origem ativa; 5 testa trocas mistas. |
| Correção §4: links, credenciais, imagens e vida útil de recursos | 4 unifica resolução e carregamento com fallback offline. |
| Correção §4: TalkBack, seleção e escala | 7 entrega semântica, ações, escala e contraste. |
| Correção §4: cobertura de UI ausente | 1, 3, 5 e 7 cobrem processo, vizinho com falha, direções e acessibilidade. |
| Desempenho §4: primeira página, cache, marcações, quebras e pré-carga | 2 mede estágios, memória e carga representativa; 3–7 repetem os casos afetados. |
| Arquitetura §4: acoplamento EPUB, arquivos HTML e proposta de fronteira | 1 migra os provedores ao documento. 2 versiona o cache. 4 mantém HTML e recursos portáveis. |

## 7. Testes e ferramentas

### 7.1 Fixtures e CI

Use `app/src/test/resources/novel/plugins/` e as respostas consumidas por `NovelPluginFixturesTest`. Acrescente fixtures mínimas por sinal e arquivo anotado de referência. Guarde a revisão do plugin, caso, URL pública sem dados de sessão e resultado esperado. Não confunda um sinal estático com sucesso em execução. Cubra capítulo curto, 30 mil caracteres, capítulo longo, somente imagem, tabela extensa, fontes, texto RTL/CJK e três capítulos com fluxo misto.

Fixtures JVM e instrumentadas usam conteúdo sintético ou gravado, sem chamadas a sites. Teste rede e recuperação com servidor local ou interceptação de fixtures. O CI nunca abre sites reais, nunca usa contas do usuário e nunca executa a ferramenta ao vivo. O CI pode rodar os testes puros de normalização e cascata sem executar o oráculo visual.

### 7.2 Fidelidade WebView × Kotlin

Crie `I/ui/reader/novel/NovelFidelityTest.kt` (novo). Adicione HTML, CSS, fontes licenciadas e imagens a `app/src/androidTest/assets/novel/fidelity/` (novo). Use a WebView apenas no APK instrumentado como referência. Não carregue a página pública. O teste injeta o mesmo corpo sanitizado e os estilos do caso com identificadores de teste. Nenhum código obtido de site roda na referência.

1. Rode manualmente no telefone antes de cada fase que altera layout. Registre app, Android, WebView, fonte, densidade, escala, dimensões e modo. Na fase 1, execute o oráculo contra uma medição do leitor antigo para registrar as diferenças iniciais.
2. Forneça os mesmos arquivos de fonte, pesos, escala, idioma, dimensões, insets, fundo, regras de quebra e origem de coordenadas. Verifique que ambas as árvores terminaram de aplicar fontes e recursos.
3. Colete `getBoundingClientRect()` de **todo** bloco, por ID de fixture. Compare `x`, `y`, largura e altura com a caixa nativa. Converta as unidades para pixels CSS. A tolerância inicial é o maior valor entre 2 px CSS e 1% da dimensão correspondente. Conte bloco faltante ou a mais como falha. Verifique ausência de caixa para `display:none`.
4. Compare o fluxo inteiro em rolagem. Para o paginado, use uma referência WebView com colunas de altura e largura iguais à área útil da página. Compare `getClientRects()` dos fragmentos com os fragmentos nativos. Compare as caixas de linhas, imagens e células nos casos de corte. O total de páginas não pode mascarar perda de texto ou mudança de posição.
5. Confira cores, preenchimentos, bordas e raios com amostras dentro das caixas e uma captura lado a lado. Registre diferenças do perfil restrito. Para divergência tipográfica, anote o fixture, o bloco, o motor e o valor medido. Uma exceção visual exige caso delimitado e revisão; não aumente a tolerância global.
6. Repita a matriz afetada depois da fase. Guarde valores esperados, medidos, desvio e imagem no relatório de teste. Verifique claro e escuro, retrato e paisagem e fonte 1,3. Inclua 200% no aceite de acessibilidade.

Inclua casos de duas folhas reais, seletores e `!important`, texto invisível, detalhes, ruby, `rowspan` e `colspan`, espaços inseparáveis e código. Compare separadamente «Respeitar estilos do site» e aparência padrão. Execute os testes com as mesmas preferências em ambos os lados.

### 7.3 Ferramenta manual de plugins

`NovelPluginLiveTest` (novo, fase B) roda por instrumentação com argumento explícito de execução ao vivo. Reutilize `NovelPluginManager`, o runtime e as fontes do app para incluir WebView, armazenamento e tipos do app. A ausência do argumento encerra o teste antes de qualquer acesso real.

- Receba manifesto e revisão fixados, seeds de busca quando necessárias e teto de tempo por plugin. Liste todos os plugins publicados na revisão, inclusive variantes multisrc. Registre exclusões upstream separadamente. Aceite repetir um plugin sem reexecutar os demais.
- Para cada plugin: instale numa área isolada, abra popular, pesquise um título retornado ou a seed, abra detalhes e carregue um capítulo válido. Colete a validação de documento. Acione o fluxo oficial de verificação apenas quando manualmente autorizado. Registre autenticação pendente em vez de usar credenciais reais.
- Limite concorrência por domínio. Respeite `429` e `Retry-After`. Diferencie site indisponível, autenticação, bloqueio, falha do plugin, incompatibilidade de host, resposta vazia e sucesso. Não converta um bloqueio em falha genérica do host.
- Escreva um relatório JSON por plugin e um índice Markdown (novos, na área de saída do teste). Registre revisão, família, versão, duração, resultado por etapa, tipo de erro e passos não executados. Use identificadores ou URLs redigidas. Não grave cookies, storage, tokens, HTML privado nem cabeçalhos de autenticação.

### 7.4 Macrobenchmark e Baseline Profile

O conjunto histórico usa APK debug e telefone a 60 Hz. Num capítulo de 30.145 caracteres, a leitura de texto levou 0–89 ms e o Jsoup levou 17–56 ms. Paginar 18 páginas levou 33–49 ms fora do thread principal. O primeiro quadro levou 6–14 ms depois desse trabalho. A rolagem teve 0,23% de quadros com atraso e p99 de 7 ms. O contexto de plugin abriu em 177 ms a frio. Para comparação, uma WebView custou 165–255 ms e cerca de 130 MB. Esses dados orientam as medições. Eles não demonstram as novas metas.

- Crie o módulo `:benchmark` com AndroidX Macrobenchmark. Aponte o alvo explícito para `:app` no flavor `dev` com a variante `release` não depurável. Reuse `-PperfBuild=1`: o sufixo `.perf` separa o alvo do app de uso normal. O manifesto `app/src/perf/AndroidManifest.xml` habilita perfil pelo shell. Verifique no APK final que a depuração está desabilitada e o perfil habilitado.
- Prepare dados locais determinísticos no alvo separado. Adicione `app/src/perf/java/eu/kanade/tachiyomi/benchmark/NovelBenchmarkSeed.kt` (novo) e `app/src/perf/assets/novel/benchmark/` (novo). Ligue os caminhos ao build de desempenho, sem incluir dados no APK distribuído. O seed não usa a biblioteca real. O benchmark controla apenas arquivos e preferências desse alvo.
- Gere o Baseline Profile com `benchmark/src/main/java/eu/kanade/tachiyomi/benchmark/NovelBaselineProfileGenerator.kt` (novo). Exercite entrada do leitor, abertura por cache e disco, rolagem, paginado e troca. Atualize `app/src/main/baseline-prof.txt` sem perder regras existentes. Compare compilação sem perfil e com Baseline Profile exigido. Após criar o módulo, use `./gradlew -PperfBuild=1 :benchmark:connectedCheck --build-cache` para a verificação conectada. Use a configuração com perfil como aceite de desempenho.
- Marque o início quando o leitor recebe o comando de abertura. Marque o fim no primeiro quadro apresentado com conteúdo legível. Trace separadamente leitura de disco, transformação, sanitização, parse, cascata, primeira tela, paginação restante e fila de imagens. Não conte a criação da tela vazia como resultado.
- Interprete cache quente como documento e geometria reutilizáveis em memória. Registre também cache de documento em disco sem geometria. No cenário de disco sem cache processado, mantenha apenas o HTML gravado e os recursos locais. Limpe os caches de app entre iterações. Registre separadamente o cenário após reiniciar o processo. Nenhum desses cenários inclui rede.
- Registre pelo menos 30 iterações por cenário de latência. Fixe taxa de 60 Hz e condições térmicas comparáveis. Capture métricas de quadro e rastros do Android. Use `FrameTimingMetric` e marcadores de trace para isolar as etapas do leitor. Use `p95` para limites de 20 ms e 60 ms e relate mediana e p99. Para jank, conte quadros acima do prazo de apresentação usando o mesmo critério em todas as rodadas. Exija menos de 0,5% durante a rolagem representativa.
- Teste troca após pré-carga, troca antes de completar, restauração perto do fim, fonte aumentada, imagens e tabelas grandes e vários capítulos em sequência. Em pré-carga pronta, exija a troca definida em D4. Reporte separadamente a latência de rede simulada e a partida de plugin. O ganho da pré-carga não esconde falhas do capítulo atual.
- Para regressão, repita em condições iguais o último commit aceito e o candidato. Compare métricas e rastros. Se o candidato cruzar uma meta, identifique o estágio regressivo e corrija antes do aceite. Registre contagem de caches, memória e partições de tempo. Se um teste não rodar, registre o motivo no progresso.

## 8. Riscos e mitigação

| Risco | Mitigação |
| --- | --- |
| Confundir paridade de contrato com disponibilidade de sites | Fixar versões e separar fixtures, sinais estáticos e relatório ao vivo. |
| CSS não reproduzir página ou remover legibilidade | Limitar o perfil, preservar fallbacks e comparar todas as caixas suportadas no telefone. |
| Posição e destaques quebrarem após mudança de HTML | Versionar conteúdo, reancorar por contexto e preservar o trecho salvo quando não houver correspondência única. |
| Resultado antigo sobrescrever capítulo ou posição | Cancelar trabalho obsoleto, validar geração e ordenar snapshots persistidos. |
| Credenciais ou dados de arquivo atravessarem origens | Resolver recursos pelo provedor, validar a origem final e manter sessão fora de arquivos portáveis. |
| Falha interromper leitura ou substituir download válido | Validar antes de publicar, preservar original, usar gravação atômica e aplicar fallback por recurso. |
| Capítulo longo, Ruby, tabelas ou fontes estourarem o orçamento | Medir primeira tela por estágio, limitar cache, paginar em lotes e testar as capítulos com mídia e tabelas. |
| JS, CSS ou regras de texto acidentalmente esconderem conteúdo | Limitar o motor, emitir aviso não fatal, usar o HTML original em falha de transformação e manter acesso ao editor. |
| Semântica acessível perder foco em uma troca de página | Associar foco ao bloco e à posição, atualizar apenas a árvore visível e verificar com TalkBack e teclado. |
| Mudança no leitor regredir o EPUB atual | Rodar os EPUBs de regressão em cada alteração da fronteira, da fonte, da geometria ou dos recursos. |

## 9. Fases futuras (sugestões)

- **TTS:** integrar o Android Text-to-Speech ao documento. Destacar a frase falada. Oferecer controle em segundo plano pela notificação de mídia. Implementar avanço automático de capítulo e temporizador de suspensão.
- **EPUB completo:** adicionar leitura integral do pacote à fonte EPUB, com navegação hierárquica, links entre seções, notas, folhas e recursos do livro. Manter o mesmo contrato de documento, o leitor nativo e a validação por fixtures de EPUB 2 e EPUB 3.
