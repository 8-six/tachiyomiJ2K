# Handoff

Leia isto primeiro ao continuar o Tachi em outra sessão. Depois leia o [AGENTS.md](AGENTS.md).
Atualize este arquivo no mesmo commit de cada mudança: ele é o único registro do que falta.

Atualizado em 2026-12-26, 1h40 (Brasília).

## Como trabalhar

- Direto na branch `next`. Cada push nela publica o `tachi-nightly` em cerca de 6 minutos, salvo se
  só mudar arquivos `.md` ou `docs/`; o CI leva de 10 a 14. Um push novo cancela o nightly anterior
  ainda em andamento: espere ele sair.
- Checagem antes do push (decisão do dono): compilar, testar e rodar o `typedDetekt` dos módulos
  alterados. O resto fica com o CI. Se ele reprovar, corrija logo em seguida. Planeje, faça todas as
  mudanças juntas e só então compile, uma vez.
- Tempos-limite perto do tempo normal de cada passo (compilação local: 6 minutos). Um limite alto
  esconde o erro: estourar é falha a investigar, não motivo para esperar mais (decisão do dono).
- As sessões de 2026-12-24 a 26 (Desenvolvedor, Desenvolvedor 2 e QA) terminaram; nada ficou fora da
  `next`. Se abrir outras, cada uma é uma VM com limite de 400 mil tokens de contexto
  (`.claude/settings.json`), e todas publicam na `next` (`git fetch` antes).
- Ferramentas no repositório: `tools/check.sh` (checagem antes do push), `tools/screenshots` (gravar
  e ver as imagens das telas, [guia](docs/screenshots.md)) e `e2e/qa` (cenários no emulador, no
  celular e medidas de quadros, [guia](e2e/qa/README.md)). Os workflows `qa-*` começam à mão, em
  Actions.
- Escopo congelado, salvo o que o QA encontrar: corrija conforme chega, publique e avise o QA
  (decisão do dono, 2026-12-24). O resto que aparecer vira uma linha em "Pendências", salvo queda do
  app, perda de dados ou função que não abre.
- Responda em português. Commits com autor `8-six <8-six@users.noreply.github.com>`, só o assunto.
- Sem PR, sem force-push, sem apagar branch remota (o proxy recusa; o dono apaga).

## Estado

Os itens 1 a 47 estão na `next`. O que falta, em ordem:

1. Conferir em um aparelho os itens 46 e 47: nenhum dos dois passou pelo QA.
2. Reproduzir o erro da Asura Scans no leitor ("a fonte respondeu com erro"): a tela agora mostra o
   que a fonte respondeu, e a causa segue desconhecida.
3. Abrir o leitor a partir da linha do capítulo, como o J2K (veja "Pendências").
4. As quedas de quadro, que esperam a escolha do dono.
5. Rodar uma vez os workflows `qa-*`: vieram da `work/qa` com caminhos e entradas novos e ainda não
   rodaram assim. Comece por `qa-emulator` com `only=perf_screens`, que também mostra as abas novas
   de Navegar. Os scripts de `e2e/qa/phone` e `e2e/qa/tour` também não foram repetidos em um
   celular.

Provado aqui, sem aparelho: testes, detekt, ktlint, Android Lint dos módulos alterados, estabilidade
do Compose, compilação do `:app` e do `:benchmark`, `tools/check.sh` e os scripts de
`tools/screenshots`. Confira o CI do último commit da `next` antes de começar: esta sessão terminou
sem ver o resultado.

## Feito

Erros vistos nos vídeos do dono em 2026-12-24. Marque aqui o que entrar na `next`.

1. [x] Detalhes e capítulos em uma chamada só; antes as extensões novas falhavam com "must not be
       called concurrently" (`LibraryUpdateSource.together`).
2. [x] O que se lê volta a entrar no Histórico (`ReaderHistorySession`). O que foi lido antes não
       volta.
3. [x] Leitor paginado: página muito alta colada à direita; agora fica no centro.
4. [x] Ao sair do leitor, a página de trás pulava quando as barras do sistema voltavam
       (`keepBarSpace`). Em telas com recorte de câmera o espaço era somado duas vezes; e em
       Detalhes a altura da barra era lida um quadro depois do resto (`barSpace`). Passou no QA, no
       Moto G53, com Recentes e com Detalhes atrás.
5. [x] Leitor todo branco enquanto carrega, no tema escuro: o fundo do tema aparece até a página ser
       lida (`e54e1713`) e, agora, também na passagem entre capítulos.
6. [x] Capas em Navegar usam o cliente e os cabeçalhos da fonte (`SourceCover`).
7. [x] Aviso de erro ao atualizar os Detalhes sai em 6 segundos.
8. [x] Navegar mostra o ícone do APK da extensão, sem depender da leitura dos repositórios
       (`ExtensionIconFetcher`).
9. [x] Busca na biblioteca sem resultado só fala de filtros quando há algum ligado.
10. [x] QA final no nightly com tudo isso: MangaDex, uma fonte do Keiyoushi, Histórico, Continuar
        lendo, Estatísticas, download até o fim, leitura sem internet, Desfazer da marca de lido.
        Passou em 2026-12-24 (`aa52e346`), sem nenhuma queda.
11. [x] Capítulo baixado com grupo de tradução era lido da internet, e a migração e o EPUB não o
        achavam: o arquivo leva o nome do grupo e a busca não. Passou no QA, sem rede.
12. [x] Aparência, escolha do dono em 2026-12-24: faixa branca sob os três botões no tema claro
        (`NavigationBarStripEffect`), botão da barra da fonte redondo, colunas da grade iguais
        (`TachiGridCells`), abas da folha de Navegar sem corte, Recentes com espaço e chips que
        esmaecem. Os ícones do sistema seguem o tema do app. Passou no QA, menos a faixa, que
        voltava antes de a barra sair, e o botão, quadrado enquanto apertado: corrigidos em
        `db57819d`, falta repetir os dois.
13. [x] Sem rede, os avisos de Detalhes, do catálogo e da busca global dizem para verificar a
        conexão, em vez do erro cru com o endereço do servidor (`CatalogWebIssue.NETWORK`); em
        Detalhes, sem o botão do WebView. Passou no QA.
14. [x] Busca enviada por um teclado físico: o foco ia para o botão de voltar e a dica dele ficava
        presa na tela (`rememberTypingEnd`). Falta o QA repetir.

15. [x] Crashes dos registros do dono (nightly `c1093e78`): o aviso de fim da restauração, com um
        nome de texto repetido em dois módulos (`StringNamesTest` agora confere); a lista de
        extensões com a mesma extensão duas vezes; e a resposta de um rastreador lida na thread
        principal.
16. [x] Detalhes, pedido do dono com vídeo em 2026-12-24: botão de baixar menor, respiro no topo do
        cabeçalho, esqueleto nas sugestões, sinopse e tags sem salto, sem o botão de pesquisar
        capítulos, lista compacta, "N capítulos" no estilo de "Sugestões", barra de seleção embaixo
        e nas cores da capa (`EntrySelectionBar`; o tom de seleção agora segue a capa,
        `CoverPalette`). Falta o QA conferir.
17. [x] Capa aberta: os três botões em um grupo e as capas dos rastreadores embaixo; um toque troca
        a capa na hora, e "Original" volta à da fonte (`EntryCoverSwitch`). Falta o QA conferir.
18. [x] Folha de Rastreamento: compacta, nas cores da capa (`EntryCoverThemed`), uma vista só com
        menos e mais no cartão, ícones nos menus, altura que desliza e "Adicionar outro rastreador"
        com os serviços sem login. O texto na cor da capa tem sempre contraste de 4,5:1
        (`CoverPalette`). Falta conferir com conta.
19. [x] Configurações: o espaço em volta do ícone é o mesmo dos quatro lados (`SettingsListItem`), e
        também o dos logos em Rastreamento; em linha de texto quebrado o ícone fica no topo. Falta o
        QA conferir.
20. [x] Listas mais compactas: extensões, repositórios, fontes de Navegar, downloads, migração e o
        que usa `TachiListItem` têm 48 dp na densidade padrão, com uma linha ou duas. Falta o QA
        conferir.

21. [x] Detalhes: sem o vazio embaixo do último capítulo, e o botão "Capítulo N" pode ser arrastado
        para a esquerda, o centro ou a direita, como o seletor de categoria da Biblioteca
        (`ReadButtonSide`). O seletor, que parava atrás dos três botões do sistema ao rolar, agora
        sai inteiro (`hopperExit`). Falta o QA conferir.
22. [x] Falhas que os revisores provaram com teste em 2026-12-24, parte do desenvolvedor:
    - Downloads: capítulo grande em CBZ estourava a memória ao baixar e ao ler (`CbzArchive.write` e
      `read`, um arquivo por vez); baixar ou apagar o capítulo de um grupo apagava o mesmo capítulo
      sem grupo; CBZ com nome fora de UTF-8 derrubava o leitor; título longo em japonês ou russo
      passava do nome que o sistema aceita; atualizar o índice com o cartão fora o apagava
      (`DownloadStorage.isReachable`).
    - Leitores: recorte de bordas em página quase vazia, título "#12 - 20241218" e página muito fina
      derrubavam o leitor; capítulo que falha prendia nele, e uma página quebrada fechava o capítulo
      todo (agora ela mostra o erro com "Tentar de novo"); capítulo curto se pulava sozinho na faixa
      longa; tabela de novel alta demais.
    - Link ou seletor de arquivo sem app que o abra avisa em vez de derrubar (`ExternalApps.kt`).
    - Capa escolhida com mais de 2 MB não podia ser lida, nem o backup feito
      (`CURSOR_WINDOW_BYTES`); a mesma obra podia ser migrada duas vezes; extensão com duas fontes
      do mesmo id derrubava a tela dela.
    - EPUB local que não abre apagava os capítulos e o histórico do livro ao atualizar; agora a
      atualização falha e diz qual arquivo (`LocalChapters`). Arquivo local apagado por outro app
      derrubava a leitura (`DocumentTree`). Login recusado por um rastreador aparecia como erro de
      rede (`UncaughtExceptionInterceptor`). Uma atualização automática que esperava outra perdia as
      séries que ia atualizar (`LibraryUpdateRunState`).
    - Backup: um automático interrompido deixava um arquivo vazio que depois expulsava o bom
      (`AutomaticBackupWriter` só apaga os antigos depois de gravar o novo); categorias com a mesma
      ordem perdiam as obras ao restaurar; biblioteca com mais de 32 MiB não tinha backup (o limite
      de leitura agora segue a memória, `MAX_RESTORE_BYTES`); nota que não é número desfazia a
      restauração inteira; pasta vinda das configurações de outro aparelho parava o backup.
    - Login nos rastreadores e busca do Kitsu fechavam o app no Android 10 a 12L: usavam chamadas do
      Android 13 (`AndroidApiLevelTest`). Falta o QA conferir em um emulador com API 29 a 32.

23. [x] Obras mescladas, pedido do dono em 2026-12-24. A folha (`MergedSourcesSheet`) tem uma linha
        por fonte, com capa, quantos capítulos dela aparecem e se está instalada; arrasta-se para a
        ordem, um toque abre a obra e o menu escolhe os detalhes, os capítulos novos ou remove. A
        busca de união marca várias obras e mescla todas de uma vez (`MergePickBar`). Desfazer pode
        devolver todas à biblioteca, com categorias, lidos e rastreadores (`MergeUndo`). Detalhes
        mostra os nomes das fontes, e um gênero busca em todas. Falta o QA conferir.

24. [x] Biblioteca: trocar de aba a levava ao topo; como no J2K, ela abre na última categoria vista
        (`LastCategoryEffect`). E puxar para atualizar, com todas as categorias à vista, atualizava
        só uma; agora atualiza a biblioteca toda.

25. [x] As dez últimas suspeitas dos revisores, conferidas uma a uma. Tinham razão, e foram
        corrigidas com teste: código não terminado de uma extensão (`TODO()`), pilha estourada ou
        `id` com erro derrubava o app ou a carga de todas (`extensionCall`, `ExtensionLoader`); o
        prazo que uma fonte dá a si mesma deixava o leitor carregando sem fim; imagem danificada de
        um CBZ local fechava o app ao salvar ou compartilhar; capítulo de novel só com imagem, como
        a capa de um EPUB, não abria; EPUB em codificação antiga perdia os acentos; e com o relógio
        adiantado por engano, atualizações de categorias e do app paravam. O resto está em
        "Pendências".

26. [x] Achados do QA na mescla (`2d1c9229`). Fontes que não mandam o número do capítulo ficavam sem
        ele, e a mesma obra em duas fontes aparecia com os capítulos dobrados; agora o número sai do
        nome, como no J2K (`ChapterNumberRecognition`), o que também serve à ordem, aos capítulos
        faltando e aos rastreadores. Vale a partir da próxima atualização de cada obra. "Usar os
        detalhes daqui" leva também o título (no J2K ele não muda); o autor só fica se a fonte nova
        não disser nenhum. Duas fontes de mesmo nome mostram o idioma, e na busca o selo da mescla
        toma o lugar do da biblioteca. Falta o QA conferir.

27. [x] Seis pontos de "Pendências", cada um com um teste que falhava antes, menos onde dito:
    - Sem WebView (ausente, desligado ou sendo atualizado pela loja) o app caía na primeira conexão,
      no desafio do Cloudflare e na tela do WebView. Agora funciona sem cookies, e a tela mostra o
      erro com "Tentar de novo" (`AndroidCookieJar`, `WebViewHost`).
    - Android encerrando o renderizador do WebView fechava o app junto (`onRenderProcessGone`); na
      busca de página dos plugins de novel, corrigido sem teste.
    - Erro ao guardar os detalhes de um rastreador recém-ligado (`MetadataTrackLinkListener`), e
      erro do banco nos botões das notificações (`launchNotificationAction`, teste só da correção).
    - Capítulo 0 de um backup voltava sem número; agora o nome decide (`LegacyChapter.numberIn`), e
      o backup escreve -1 para quem não tem número, como o J2K.
    - `HttpSource.prepareNewChapter` é chamado, como no J2K.
28. [x] Faixa longa: o texto entre capítulos saía preto sobre preto com fundo branco ou automático;
        agora é sempre branco, como no J2K.
29. [x] Fontes mescladas: a página não relia a obra depois de uma mudança na folha (detalhes de
        outra fonte, ordem, fonte removida) e só mudava ao tocar em Atualizar
        (`MergedSourcesEffect`). WebView e Compartilhar da obra mesclada abrem a página da fonte que
        dá os detalhes, como no J2K; sem WebView no celular, o aviso não culpa mais a conexão.

30. [x] Uma página acima de 100 MB decodificada (faixa de 1600 × 16.400, por exemplo) fechava o app:
        o Android recusa desenhar o bitmap. Agora ela é decodificada pela metade, ou menos, até
        caber.

31. [x] Com a pasta de downloads em um cartão ou nuvem (SAF), perder a permissão com o app aberto
        fechava o app ao abrir um capítulo baixado. Agora a pasta conta como fora de alcance e o
        capítulo é lido da fonte (`SafTree`).

32. [x] Rolar a folha de Navegar escondia a barra inferior, que não voltava ao fechar a folha, e a
        página dela aparecia atrás dos botões do sistema. Agora fechar traz a barra, e em repouso a
        folha não desenha a página (`BrowseSheetRisingPage`).

33. [x] Downloads em pasta escolhida (SAF) não checavam o espaço livre. Agora a pasta é aberta e o
        disco dela responde (`SafDownloadStorage.availableBytes`); uma nuvem, que não responde,
        segue sem checagem. Falta conferir em um aparelho.

34. [x] As categorias escolhidas nas configurações (atualizar, baixar, padrão, recolhidas) são
        guardadas pelo número, que muda em cada banco. O backup agora leva o número, no campo 3 do
        Mihon, e a restauração e a primeira importação do J2K refazem as escolhas
        (`CategoryPreferences`).

35. [x] Com o layout por categoria ligado, renomear, mover ou reordenar uma categoria perdia o
        layout dela. Ele agora é guardado pelo número (`LibrarySection.sectionId`); o que já estava
        guardado é aproveitado.

36. [x] Uma pasta de downloads que sumiu mostrava o texto cru do sistema na notificação. Agora ela,
        a falta de espaço e o capítulo sem páginas têm aviso próprio nos dois idiomas
        (`downloadErrorText`). O capítulo segue marcado como baixado enquanto a pasta não responde:
        um cartão fora do lugar não apaga as marcas.

37. [x] Relatório do QA sobre `596dbe25`:

        - Sombras da busca, do botão flutuante e dos avisos sobravam nas transições: o Android não
          aplica a transparência da página às sombras. Essas partes agora somem como uma figura só
          (`fadesWithPage`).
        - A capa de uma obra mesclada demorava ou não vinha após reiniciar, e a cor também: o app
          procurava a fonte da mesclada, que não existe, e esperava até 10 s. Agora pede a capa à
          fonte do membro dono dela (`MergedCovers`). A cor azul não foi reproduzida aqui: o QA confere.
        - "<Nome>" numa descrição sumia, lido como HTML.
        - O nome da fonte local segue o idioma sem reiniciar o app.
        - As três abas da folha do Browse têm letras do mesmo tamanho.
        - Aparência: cartões iguais em Extensões, Migração e Repositórios; Estatísticas em colunas;
          Recentes alinhada ao título; resumos do Tracking no tamanho dos outros; "Agora mesmo" no lugar
          de "Há 0 minutos"; "Esta obra" na busca de mesclagem; rótulo na alça dos filtros.
        - Fica assim: a faixa do sistema sob os três botões (evita texto legível atrás deles); os
          controles de 42 dp (a densidade os encolhe, e o toque segue em 48 dp); o controle que muda com o
          idioma (segmentado quando cabe na largura).

38. [x] Relatório do QA sobre `3b6b2b9c`:

        - O app fechava ao recriar a tela (fonte, tema, rotação, idioma) com a folha do Browse aberta: a
          posição da folha era lida antes de existir.
        - O layout de cada categoria se perdia na atualização: a chave antiga era só o número dela.
        - Com a barra de baixo escondida, sobrava uma faixa vazia sob a lista da folha.
        - Tocar em Browse com a folha aberta agora a fecha, como no J2K.
        - Na Biblioteca, o seletor de categorias cobria os filtros quando a gaveta crescia.
        - Os botões de escolha não quebram mais no meio de uma palavra (`fittingTextSize`).
        - A pasta de downloads aparece pelo caminho, sem "primary:", e a tela Armazenamento diz quando ela
          é a do próprio app. Trocar a pasta oferece reiniciar o app.
        - Fica assim: um capítulo de novel com 150 mil caracteres prende um quadro por 150 a 200 ms ao
          abrir no G53 (o de 20 mil, até 31 ms); as categorias restauradas seguem a ordem do backup.

39. [x] Os três relatórios de aparência do QA, num lote só. Falta o QA conferir.

        Defeitos:

        - A barra de baixo trocava os ícones entre as abas quando a de Novels aparecia (`key`).
        - Com letra grande, a folha parada de Browse cortava as próprias abas: ela agora se mede.
        - O Histórico dizia "páginas restantes" num novel, que não tem páginas: agora "35% lido".
        - Detalhes mostrava o "✓" de recém-baixado em capítulos que já estavam no disco.
        - Uma pasta de downloads perdida repetia o erro em cada linha: agora uma vez por fonte, com
          "Escolher pasta".
        - A moldura cinza da capa ficava na tela ao trocar de página (`fadesWithPage`).
        - "Capítulos lidos na última semana" contava os abertos: o texto agora diz isso.

        Aparência:

        - Um título de seção só (`TachiSectionTitle`, `TachiGroupTitle`), do mesmo tamanho, cor e
          espaço em todas as telas; margem de 16 dp nas buscas e nos cartões.
        - Fila e armazenamento de downloads em cartões; repositórios com nome, situação e endereço em
          linhas próprias; ícones de extensão sem a borda vazia que vem no arquivo (`TrimmedIcon`).
        - Estatísticas em blocos iguais; textos de apoio de um tamanho só; ícones de editar e apagar
          mais leves; filas de chips que esmaecem na borda.

        Fica assim, por ser do J2K ou decisão anterior: capítulo antes do título em Recentes (há o
        ajuste), selos no canto da capa, grade a 8 dp da borda, asterisco no ajuste mudado, cores do
        gráfico, setas dos cabeçalhos da Biblioteca, espaço reservado para o botão de restaurar
        (`297dbdb6`). O quadro cinza do MangaUpdates é do logotipo dele.

40. [x] Relatório do QA sobre `02580cef`. Falta o QA conferir:

        - Ao voltar para a Biblioteca, os selos e o botão de ler esperam a capa pousar.
        - Leitor de mangá: o número da página só aparece depois que a barra de baixo sai.
        - WebView: a página entra antes de o WebView ser criado, que prende alguns quadros.
        - O aviso de baixo ("Atualizando biblioteca") tem cantos arredondados.
        - Fica assim: com o celular deitado, o botão de ler dos Detalhes já vira só o ícone sobre o
          cabeçalho e pode ser arrastado para o outro lado.

41. [x] Leitores de mangá e de novel com a mesma cara e as mesmas funções (34 pontos do QA). As
        peças comuns ficam em `:feature:reader:shared`. Falta o QA conferir:
    - Barra de cima, menu, barra de baixo, linha de progresso, lista de capítulos com marcador em
      cada linha, folha de ajustes e página de transição são os mesmos.
    - Novel: deslizar além da última página abre o próximo capítulo; número da página ou percentual
      com o menu fechado; brilho personalizado; o texto rola até a borda em tela cheia; a última
      página não fica com uma linha só; a rolagem automática segue para o próximo capítulo no modo
      paginado.
    - Mangá: iniciar a rolagem automática fecha o menu; "Recarregar capítulo" mantém a página.
    - Fica como está: o botão do modo de leitura na barra do mangá é opcional, como no J2K.

42. [x] Relatório do QA sobre `fb620bfa`. Falta o QA conferir:
    - Ao voltar para a Biblioteca, nada aparece sobre a capa antes de ela pousar.
    - Pasta de downloads trocada: ao abrir, o app relê a pasta nova uma vez, e um capítulo que ficou
      na antiga deixa de constar como baixado. A primeira abertura depois de atualizar também relê.
    - O que falhou por falta da pasta recomeça sozinho ao abrir o app com a pasta acessível.
    - Fila: "Tentar novamente todos" no menu; "Escolher pasta" abre direto o seletor do sistema.
    - Armazenamento de downloads: diz que a pasta não pôde ser acessada, em vez de "vazio".
    - Editar categorias em cartões; a última linha das estatísticas preenche a largura.
    - Leitores com o celular deitado: progresso e atalhos em uma linha, barra fora do recorte da
      câmera, folhas de ajustes e de capítulos com a mesma altura e a página à vista, número da
      página no meio da página.
    - Mapa de toques: os nomes não ficam sob a barra vertical.
    - Fica assim: o botão de cortar bordas na faixa longa é do J2K; o traço do chip "Nunito" é o da
      própria fonte.

43. [x] Leitores, relatório do QA sobre `81aee115`. Falta o QA conferir:
    - Lista de capítulos da novel: o nome que repete o título aparece uma vez só.
    - Novel rolada: o texto termina acima do percentual, e o toque vale até a borda.
    - Contínuo: entre dois capítulos, "Concluído / Próximo" com "Sempre mostrar transição" ligado;
      com ele desligado, só a linha e o título.
    - Mangá: o aviso do modo de leitura fica acima do número da página.
    - Tela de erro: as barras do sistema aparecem junto com as do leitor.
    - Folha de ajustes: o mesmo espaço antes de cada controle deslizante e depois de cada grupo de
      chips.
    - Fica assim: a barra de cima cobre o começo do texto enquanto o menu está aberto, como no J2K,
      e o brilho fica em "Filtro" no mangá (J2K) e em "Geral" na novel, que não tem essa aba.

44. [x] Queda e "Baixado" falso, achados pelo QA no `7adaca54`. Falta o QA conferir:
    - Girar o celular com uma folha dos leitores aberta pela metade: não cai, e a folha continua
      aberta, nos dois sentidos.
    - Ao abrir, o app relê a pasta de downloads quando ela mudou, sem "Atualizar o cache". O
      carregamento das extensões que ele esperava era de outra instância e nunca terminava; as capas
      na abertura a frio esperavam 10 s pelo mesmo motivo.

45. [x] Relatório do QA sobre `7adaca54`. Falta o QA conferir:
    - Downloads, a atualização agendada da biblioteca e o leitor esperam as extensões carregarem
      (`SourcesReady`): com o app recém-aberto, uma fonte ainda não carregada contava como ausente.
    - Voltar além da primeira página abre o capítulo anterior no fim, como no J2K, nos dois
      leitores; o botão da barra continua a abrir onde a leitura parou.
    - Novel rolada: a última linha some aos poucos acima do percentual, sem corte.
    - Novel: escolher de novo o modo já aberto não troca o número da página por "0%".
    - Lista de capítulos: a data vem sempre primeiro na segunda linha.
    - Fica assim: o toque no centro da faixa mais baixa da tela pertence à barra de gestos do
      Android.

46. [x] Componentes iguais em todas as telas. Falta o QA conferir, nas densidades compacta, normal e
        espaçosa:
    - As margens e folgas acompanham a densidade em todas as telas (`scaled`), e a regra
      `tachi:fixed-gap` do ktlint recusa uma nova folga fixa. Barras, selos e miniaturas desenhadas
      mantêm o tamanho.
    - Títulos de seção: um só estilo, azul, também em Migração, Sugestões, Duplicatas, Detalhes da
      extensão, backup e capas dos rastreadores.
    - Escolher uma opção abre o mesmo diálogo em Configurações, Rastreadores, Categorias, filtros da
      fonte e nos campos Status e Tipo de "Editar detalhes", que antes abriam um menu.
    - Linhas de marcar: mesma altura, mesmo texto e mesma distância até a caixa.
    - Folhas com o mesmo cabeçalho: construtor de busca, editar detalhes, capas dos rastreadores,
      busca manual da migração em lote e resultados da busca na novel.

47. [x] Rodada do dono de 2026-12-26 e seis achados do QA sobre `7adaca54`. Falta o QA conferir:
    - Navegar: Fontes, Extensões, Repositórios e Migração são abas da tela, sem folha. Voltar em
      outra aba leva às Fontes. Deslizar troca de aba só fora de Fontes, onde o gesto esconde a
      fonte.
    - As capas não voam mais entre as telas (`TileSharedCover` e o resto saíram). Páginas, voltar
      com o dedo e folhas usam os tempos e as curvas do J2K (`PageMotion`, `SheetMotion`). O J2K
      também abre o leitor a partir da linha do capítulo (`MaterialContainerTransform`): isso não
      foi feito.
    - Fonte do app: a tela de queda e as novels a seguem (a opção "Sistema" do leitor virou "Fonte
      do app"), e os 15 estilos `Emphasized` também. Notificações e o widget usam a do sistema, que
      o Android não deixa trocar.
    - Leitor: o erro da fonte mostra o que ela respondeu e oferece o WebView. Falta reproduzir com
      uma fonte real para saber o motivo. O título trocado em "Editar detalhes" aparece no leitor.
    - Novel: capítulo que falha mostra os nomes e para a rolagem; toque nas margens da página vale;
      a faixa sob o número não deixa mais uma linha; o leitor de tela fala a posição na barra.
    - Notificação de capítulo novo diz o número quando o nome do capítulo não diz.
    - Detalhes nas proporções do J2K e folga entre as capas da grade (`45532772`).

## Agora: quedas de quadro

O QA mede no Moto G53 a 120 Hz, com o nightly compilado pelo perfil (`cmd package compile -m
speed-profile -f`): instalado por `adb`, o app fica sem compilar e os números não valem. Uma causa
por commit; só conta o ganho que se repete.

Antes das correções (`aa52e346`), cinco repetições, tempos em ms:

| Percurso                      | Quadros lentos | p95     | Pior    |
| ----------------------------- | -------------- | ------- | ------- |
| Biblioteca, Detalhes e voltar | 4,0 a 7,3%     | 28 a 40 | 46 a 73 |
| Detalhes, leitor e sair       | 3,2 a 5,8%     | 20 a 40 | 53 a 69 |
| Trocar de aba                 | 3,0 a 4,5%     | -       | 48 a 53 |
| Virar 15 páginas              | 1,2 a 2,0%     | 10 a 11 | 19 a 24 |
| Rolar a lista de uma fonte    | 1,2 a 1,5%     | -       | 18 a 32 |

Nos dois primeiros, o quadro mais longo é a thread principal compondo e medindo a página que chega,
sem esperar CPU nem coleta de lixo.

- [x] Todas as páginas eram medidas duas vezes, paradas ou não: o `SharedTransitionLayout` da capa
      que voa cobria o app inteiro. Agora o voo só desenha (`CoverFlights`). O QA mediu: o pior
      quadro da volta não baixou (46 a 57 ms antes, 48 a 65 depois).
- [x] Ao voltar, a aba era composta de novo do zero, e era esse o pior quadro: agora ela fica
      montada e só deixa de ser desenhada (`KeptTab`). Junto, a capa acompanha o gesto de voltar em
      vez de chegar antes dele (`SharedCoverPage`). O QA mediu: o pior quadro da volta caiu de 48 a
      65 ms para 36 a 61, quase sempre perto de 45. Achou também uma queda do app ao voltar ("no
      event up from DESTROYED", o lugar novo da aba começa abaixo de `CREATED`) e o selo da grade no
      ar durante o gesto; as duas corrigidas com teste.
- [x] Cada navegação recriava os callbacks de todas as páginas, e a Biblioteca inteira era composta
      de novo ao ser coberta e outra vez na volta, sem nada ter mudado; ao trocar de aba, a que saía
      também. Agora só se compõe o item tocado, e os callbacks ficam (`TachiNavDisplay`): com uma
      obra só na grade, de 3197 para 2262 funções ao abrir e de 1794 para 866 ao voltar
      (`CoveredTabCompositionTest`). O QA mediu a volta de Detalhes: o pior quadro não baixou (32 a
      61 ms, antes 36 a 61; p95 de 26 a 38), e a queda do app ao voltar não se repetiu em 40 voltas.
      Falta saber que funções pesam no quadro que resta, antes de mudar mais. Medido de novo em
      `d7463ea1`: volta de Detalhes 34 a 38 ms (150 na primeira, a frio), sair do leitor 46 a 53,
      trocar de aba 46 a 69.
- [x] Ao chegar à Biblioteca, a folha de filtros fechada era composta inteira; agora ela espera a
      aba chegar (`LibraryFilterDrawer`). Com uma obra só na grade, de 2780 para 2110 funções. O QA
      mediu: o pior quadro da troca foi de 46 a 69 para 40 a 69 ms, sem diferença clara.
- [ ] Trocar de aba ainda compõe a aba que chega inteira (46 a 69 ms em `d7463ea1`).
- [x] O deslocamento da página refaz a posição de cada elemento dela a cada quadro (`RectManager`,
      13% dos quadros lentos da volta). Movê-la só no desenho (`b2dd7d82`) não deu ganho em 4
      rodadas alternadas: volta de 32 a 53 ms contra 36 a 40, com 5 a 9% de quadros lentos contra 4
      a 6. Desfeito; não tentar de novo sem outra ideia.
- [x] O ícone da barra inferior era composto a cada quadro só para mudar de cor. O QA mediu: a troca
      de aba não mudou (46 a 81 ms, antes 48 a 65); fica porque compõe menos.
- [x] O quadro de 150 ms é o de abrir a primeira obra depois de limpar os dados do app (227 a 296 ms
      com o perfilador ligado). Fechar e abrir o app não o repete: em 16 aberturas, 38 a 69 ms. Fica
      assim.
- [x] O leitor mexia seis vezes nos atributos da janela ao abrir e fechar, mesmo com tudo no padrão
      (recorte, brilho, HDR), e cada vez refaz a janela. Agora só mexe no que foi escolhido. O QA
      mediu: de 53 a 69 ms para 38 a 65.
- [ ] Ao abrir e fechar o leitor, esconder as barras do sistema ainda custa uma espera
      (`relayoutWindow`, 10 ms).
- [ ] Alocação de memória: ainda não medida.

## Pendências

Conferir em um aparelho:

- Os itens 46 e 47; voltar com o dedo no meio da transição; permissão da pasta revogada; instalação
  limpa; o que o TalkBack fala.
- Notificações no Android 13 ou mais novo: pedido de permissão e botões.
- Gestos: toque longo e segundo toque nas abas, deslizar entre categorias, folha do leitor deitado.
- Passagem para o próximo capítulo no fim da faixa longa; atalhos do launcher; exportar EPUB;
  migração automática; login nos rastreadores e WebView do Cloudflare com contas de teste.
- Dobráveis; teclado no modo anônimo.

Por fazer:

- Abrir o leitor a partir da linha do capítulo. No J2K é o `MaterialContainerTransform` da linha até
  a tela inteira, 500 ms na ida e 400 na volta, e volta para a linha do capítulo em que se saiu; o
  botão de ler da biblioteca também faz, o flutuante de Detalhes não. Ideia: guardar a posição da
  linha tocada e desenhar a página recortada e em escala a partir dela, em `TachiNavTransitions`.
- Botão "Capítulo N" mais largo, como no J2K: início 16, ícone e texto a 12, fim 20
  (`TachiExtendedFab`).
- O ícone de filtro de Detalhes não indica mais que há filtro ligado.
- O perfil de compilação do app é anterior a estas telas: gerar outro com o workflow `qa-baseline`.

Limitações conhecidas:

- Um backup do J2K não traz o número das categorias: restaurado em outro aparelho, as escolhidas
  para atualizar e baixar podem apontar para outra, como no J2K. Os backups do Tachi trazem (item
  34).
- Séries que começaram a ser lidas sem as tags seguem no modo paginado: escolher "Faixa longa" uma
  vez em cada uma.
- Restaurar um backup antigo tira da biblioteca a obra adicionada depois dele, como no J2K.
- MANGA Plus fora do escopo, a pedido do dono.
- Uma capa do MangaDex vista pelo QA que não carrega depois de restaurar um backup: causa
  desconhecida.
- Uma linha de Recentes pode continuar destacada ao voltar para ela.
- Páginas de mangá são decodificadas no tamanho original, o que gasta memória.
- Novel: o modo paginado monta o capítulo inteiro na thread principal, e o rolado desenha cada
  capítulo como um texto só.
- Série local que mistura um EPUB de figuras e um só de texto abre como quadrinho, e o de texto
  aparece sem conteúdo.

Aparência, da revisão de design do QA no Moto G53 (`eef4588f`); o dono já escolheu o que entrava
(item 12), isto ficou para depois:

- "Selecionado" tem duas cores: azul forte (barra da fonte, botões das Configurações) e cinza
  azulado (barra inferior, chips de Recentes).
- Biblioteca: na capa, os selos de não lidos e de "Na biblioteca" seguem estilos diferentes.
- O botão "Latest" da fonte se chama "Recentes" em português, como a aba; o J2K faz igual.

## Branches remotas

- Fica a `next`, com tudo, e a `master`: ela é a referência do J2K que o `AGENTS.md` e o `git show
  origin/master:<path>` usam, com commits que não estão na `next`.
- Podem ser apagadas: `work/details-reader`, `work/gaps`, `work/qa` e `work/qa-shots`. O que servia
  da `work/qa` está em `e2e/qa` e em `benchmark/generate-profile.sh`; o resto eram cenários de uma
  vez só e capturas.

## Ambiente na nuvem

- Sessões novas usam o ambiente "Tachi": o script de configuração instala o Android SDK e aquece o
  cache do Gradle. Cada sessão é uma VM nova; só o que o script grava é reaproveitado.
- `ANDROID_HOME=/opt/android-sdk`, 4 CPUs e 15 GB: uma compilação do Gradle por vez.
- O `dprint` já vem no ambiente "Tachi". Em um sem acesso livre à internet ele não baixa os plugins:
  instale `@dprint/json`, `@dprint/markdown`, `@dprint/toml` e `dprint-plugin-yaml` do npm e passe
  os `.wasm` em `--plugins`.
- O repositório é público: nada de contas, chaves, prints ou vídeos do dono, nem títulos e capas de
  fontes reais.
- O Android Lint local pode derrubar o processo do Gradle em `KaFirJavaInteroperabilityComponent`
  (no CI não acontece). Contorno: `./gradlew --stop` e, na chamada, `-Dorg.gradle.jvmargs` com o
  valor do `gradle.properties` mais `-XX:CompileCommand=quiet` e `-XX:CompileCommand=exclude,`
  seguido do método que o `hs_err_pid*.log` mostra.
