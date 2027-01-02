# Handoff

02/01/2027. É por aqui que se continua o trabalho. O que está escrito pode ter mudado: confira no código antes de se
apoiar nisso.

## Onde está

Tudo está na `next`, que não tem ancestral comum com a `master`. O último commit de código é `d43bb7258`, com o CI e o
nightly verdes. Depois dele só entraram textos e maquetes.

A reconstrução do J2K está inteira na `next`. Por cima dela veio um redesenho pedido pelo dono, em seis lotes:

| Lote                                                                       | Estado              |
| -------------------------------------------------------------------------- | ------------------- |
| 1. Movimento, seleção, Library igual à lista de capítulos, botão flutuante | feito               |
| 2. Página da obra: tracking, editar detalhes, capa, menus                  | feito               |
| 3. Capa automática (`CoverQuality`, `CoverChooser`)                        | feito               |
| 4. Extensões só para gerenciar, e a página de obras de uma fonte           | falta, veja abaixo  |
| 5. Configurações de tracking, com a ordem por arrasto (`LazyReorder`)      | feito               |
| 6. Menus do app na mesma ordem                                             | feito, na `compose` |

Do lote 4 já estão no app: os repositórios na própria tela, o catálogo numa gaveta (`TachiDrawer`), os detalhes em outra
(`ExtensionSheet`), a linha que abre a fonte, o topo da página de obras (`TachiSearchPageScaffold`), a barra
Populares/Novidades (`TachiFloatingSwitch`), o layout da Library por fonte (`SourceLayout`) e a seleção de várias obras
(`SourceSelection`, `SourceWorksEditor`).

O banco está na versão 6. Quem instala não volta a um nightly antigo sem apagar os dados.

**Combinado agora: só desenhos.** O dono pediu em 01/01/2027 para não escrever código novo. Só o que derruba o app ou
perde dados se corrige sem perguntar. Os desenhos pedidos estão prontos, e três esperam a escolha dele: a gaveta da
Library, a marca de novel em Extensões e os botões da gaveta de downloads. As opções estão em
[docs/mocks/README.md](../../docs/mocks/README.md). Quando ele liberar o código, siga a ordem abaixo.

## O que falta no código, na ordem

Nada disto foi começado. Não há branch nem patch com uma parte.

1. **Busca em todas as fontes e novidades das fixadas, dentro da busca da Library.** Com texto, os resultados das fontes
   vêm depois dos da Library, no lugar da linha `LibraryExploreRow`, que hoje só leva à `GlobalSearchRoute`. Sem texto,
   `LibrarySearchStart` mostra também as capas das fontes fixadas. Reaproveite `SourceShelves`, `BrowseShelfItem`,
   `GlobalSearchViewModel` e `GlobalSearchSourceRow`, da `:feature:browse`. Quem liga os dois módulos é a `:app`, em
   `TachiNavDisplay`, por um espaço que a `LibraryScreen` recebe.
2. **Tirar a aba Explorar**, só depois do item 1. Precisam de outro lugar: fixar, esconder e agrupar fontes, idiomas,
   pastas locais, categorias e configurações de cada fonte, última usada e o filtro por tipo. Mudam também
   `MainDestination.BROWSE`, `BrowseRoute`, a aba inicial -3, o toque longo que abre Extensões, o `onBrowseClick` da
   Library vazia e o `BrowseMotionTest`.
3. **Extensões:** a linha e a gaveta de detalhes novas.
4. **Recentes em três abas:** Resumo, Novos e Histórico.
5. **Gaveta de downloads** em Recentes.
6. **Gaveta da Library.**

Como ficam os itens 3 a 6, e o que neles ainda espera a escolha do dono, está em
[docs/mocks/README.md](../../docs/mocks/README.md), junto do código das maquetes.

## Defeitos abertos

O último número usado é 36. Os defeitos 1 a 33 estão corrigidos.

- **34, médio: o topo da página de obras não tem fundo.** Ao rolar, as capas passam por trás do título, dos botões e da
  barra de status. Repetir: Extensões, tocar numa extensão, rolar. Em `TachiSearchPageScaffold`, a `Column` do `topBar`
  não tem cor; na Library o topo é opaco. Visto num celular com Android 14; o outro usa o mesmo código.
- **35, médio: a gaveta de detalhes põe todos os idiomas antes das ações.** Numa extensão com dezenas de idiomas é
  preciso rolar a lista inteira até fixar, modo anônimo, configurações, site e desinstalar. Repetir: o ⋮ de uma extensão
  com muitos idiomas. Em `ExtensionSheetContent`, `SourceSwitches` vem antes de tudo. O desenho novo da gaveta resolve.
- **36, baixo: dois menus "Mais opções" durante a seleção na página de obras.** `SourceTitleActions` segue no topo
  enquanto `SourceSelectionActions` já tem o seu. Veja como a Library faz antes de mexer.

## Falta testar

Num celular, com uma extensão de verdade:

- Extensões: instalar, cancelar, atualizar uma e todas, desinstalar, remover um repositório, abrir um link que adiciona
  repositório, fixar, modo anônimo.
- Página de obras: busca com filtros, falha de rede, layout Compacta; na seleção, categorias e compartilhar.
- As transições dessas telas, gravadas. A imagem de teste não mostra movimento.
- Leitor: ler sem internet um capítulo já lido. Busca dentro da novel: ver se a ocorrência atual fica escondida sob a
  barra de busca, o que só foi notado na leitura do código.
- Com uma conta: o botão + do tracking e o menu de um serviço conectado. Nenhuma conta foi usada nos testes.
- TalkBack, alvos de toque de 48 dp e contraste nas telas principais.
- O roteiro inteiro com um backup de verdade.
- Os perfis de desempenho, que precisam ser gerados de novo (`benchmark/generate-profile.sh`).

Já foi visto em dois celulares, com Android 14 e 16: a atualização do banco da versão 5 para a 6 sem perda, o arrasto em
Categorias e nos serviços de tracking, a seleção da Library e dos capítulos, a fila de downloads e a página da obra.

## Decisões do dono

Valem até ele mudar:

- Cada item pronto vai logo para a `next`. O CI valida depois, e CI vermelho vem antes de um item novo.
- O CI e o nightly do GitHub continuam automáticos. Não junte a branch `ci/manual-only`.
- Regra de lint só muda por motivo forte. CI, release e dependência nova são pergunta para ele.
- O J2K é só a referência: não se mexe no código dele nem no app instalado.
- Teste em celular é sempre sem som.
- Texto de menu em 14 sp. Ele já recusou 16.
- Os menus da página da obra e dos capítulos estão aprovados.
- Extensões: a aba serve só para gerenciar, com os repositórios primeiro. "Loja" virou "Repositório". Idiomas e seções
  são títulos fora dos cards.
- Nenhum filtro em gavetas. A gaveta fecha até sobrar só a alça.
- O redesenho de notificações e widgets está guardado. Só começa quando ele voltar ao assunto.
- Gosto, para qualquer tela: simples e parecida com o resto do app, sem "•" como separador, sem subtítulo que repete o
  óbvio, sem contagem que não ajuda.

Escolhas de quem desenvolveu, ditas a ele: a capa escolhida à mão não é trocada pelo Sync, e as capas que já existiam
contam como escolhidas à mão.

As decisões mais antigas estão em `git show d318ce3bc^:HANDOFF.md`, e as de desenho em
[design.md](../skills/compose/references/design.md).

## Como trabalhar

- Ambiente, build, testes e estrutura: [AGENTS.md](../../AGENTS.md). Testes em celular: a skill `device-qa`.
- Um Gradle por vez. Dois juntos esgotam uma máquina de 16 GB.
- `:core:ui` e `:core:designsystem` têm um dono por vez, porque uma mudança ali redesenha as imagens de teste de todas
  as telas. Um celular também tem um dono por vez.
- O repositório é público: nada de título, capa ou captura de obra real, conta, endereço ou número de série de celular.
- Na nuvem não há KVM, então não há emulador. O Maven Central responde 429 e o JitPack é bloqueado:
  `mirrors.init.gradle.kts` usa o espelho do Google e um Injekt compilado do código do mesmo commit que o projeto pede.

## Branches

Nenhuma guarda trabalho que falte na `next`. Só o dono apaga branch.

| Branch                                                           | O que tem                                                                                             |
| ---------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------- |
| `feat/motion-and-menus`, `fix/screens-and-reader`, `wip/batch-2` | tudo na `next`                                                                                        |
| `fix/library-ux`                                                 | tudo na `next`, com outros hashes: `b23873af7` entrou como `1b7a231df`, `ef030c328` como `18192a7c0`  |
| `fix/reader-qa`                                                  | tudo na `next`: o que faltava era o teclado que corrigia endereços, também com outro hash, e um merge |
| `ci/manual-only`                                                 | um commit que desliga o CI automático, recusado pelo dono                                             |
| `master`                                                         | o J2K original, que é a referência                                                                    |
