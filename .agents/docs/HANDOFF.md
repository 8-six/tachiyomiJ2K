# Handoff

01/01/2027. O que está aqui pode ter mudado: confira no código antes de se apoiar nisso.

## Onde está

Branch `next`, sem ancestral comum com a `master`. A reconstrução do J2K está inteira nela. As versões antigas deste
arquivo e dos planos saíram em `d318ce3bc`; `git show d318ce3bc^:HANDOFF.md` mostra a última, com cada decisão do dono.

| Frente                                        | Estado                                                     |
| --------------------------------------------- | ---------------------------------------------------------- |
| Ambiente na nuvem (`tools/cloud/setup.sh`)    | feito                                                      |
| Verificação no commit e no push para a `next` | feito                                                      |
| Trocar o CI pela verificação local            | pronto em `ci/manual-only`, espera o sim do dono           |
| Redesenho pedido pelo dono, em seis lotes     | todos menos o 4 na `next`; a revisão no celular vem depois |

Os seis lotes do redesenho, um de cada vez:

1. Movimento e seleção: botão de baixar, modo de seleção, Library igual à lista de capítulos, botão flutuante. Feito.
2. Página da obra: botão + do tracking, editar detalhes, capa que segue o tracker, menus. Feito.
3. Capa automática: a mais nova entre as nítidas (`CoverQuality`, `CoverChooser`). Feito.
4. Extensões só para gerenciar: repositórios, pendentes e instaladas na tela, o catálogo numa gaveta e os detalhes de
   cada uma em outra. Estrutura aprovada, em partes: nome Repositório, ícone e idiomas como títulos (feito),
   repositórios na própria tela (feito), gaveta de instalar (feita, com `TachiDrawer`), gaveta de detalhes (feita,
   `ExtensionSheet`; a linha abre a fonte). Falta o dono escolher o desenho da linha. Página de obras da fonte: topo
   igual ao das abas, com a busca e o filtro juntos, e a barra Populares/Novidades (feito, `TachiSearchPageScaffold` e
   `TachiFloatingSwitch`), e o layout da Library com opção por fonte (feito, `SourceLayout`; título e legenda das capas
   em `CoverTitle` e `CoverCaption`, na `core:ui`). Seleção ao segurar com as peças da Library (feito,
   `SourceSelection`, `SourceWorksEditor`, `TachiSelectionSwap`); a busca em todas as fontes segue uma obra por vez.
5. Configurações de tracking: só os serviços numa página; na outra, os serviços numa lista que se arrasta, como em
   Categorias (`LazyReorder`), e um só botão que restaura os padrões. Feito.
6. Menus do app inteiro com a mesma ordem e sem itens repetidos; a regra está na skill `compose`, em `design.md`. Feito.

O banco passou da versão 5 para a 6 no lote 2: quem instala não volta a um nightly antigo sem apagar os dados.

## O que falta, na ordem

Parado em 01/01/2027 a pedido do dono. Nada disto foi começado no código.

1. **Busca em todas as fontes e novidades das fixadas na busca da Library.** Com texto, os resultados das fontes vêm
   depois dos da Library, no lugar da linha `LibraryExploreRow`, que hoje só leva à `GlobalSearchRoute`. Sem texto,
   `LibrarySearchStart` mostra também as capas das fontes fixadas. Reaproveitar `SourceShelves`, `BrowseShelfItem`,
   `GlobalSearchViewModel` e `GlobalSearchSourceRow`, da `:feature:browse`. Quem liga os dois módulos é a `:app`, em
   `TachiNavDisplay`, por um espaço que a `LibraryScreen` recebe.
2. **Tirar a aba Explorar**, só depois do item 1. Precisam de outro lugar: fixar, esconder e agrupar fontes, idiomas,
   pastas locais, categorias e configurações de cada fonte, última usada e o filtro por tipo. Mudam também
   `MainDestination.BROWSE`, `BrowseRoute`, a aba inicial -3, o toque longo que abre Extensões, o `onBrowseClick` da
   Library vazia e o `BrowseMotionTest`.
3. **Desenhos à espera da escolha do dono.** As imagens foram entregues na conversa e não ficam no repositório:
   - linha de Extensões: quatro alternativas;
   - Recentes: três modelos, com Próximos dentro do Resumo;
   - gaveta de Recentes: só os downloads em andamento, e só a alça quando não há nenhum;
   - gaveta da Library: três jeitos, com o desenho do layout e o card de obra mais compacto.
4. **Notificações e widgets:** há propostas guardadas; só começam quando o dono voltar ao assunto.

O gosto do dono, para qualquer tela: simples e parecida com o resto do app, sem "•" como separador, sem subtítulo que
repete o óbvio, sem contagem que não ajuda, títulos de seção fora dos cards e nenhum filtro nas gavetas.

## Falta provar num celular

- TalkBack, alvos de toque de 48 dp e contraste nas telas principais.
- O roteiro inteiro com um backup de verdade, no G53 e no A54.
- Os perfis de desempenho, que precisam ser gerados de novo (`benchmark/generate-profile.sh`).

## Ajudantes em paralelo

- Cada um trabalha na sua máquina e na sua branch. Quem cuida do fluxo revisa, junta e leva à `next` cada tarefa assim
  que fica pronta, sem esperar o CI da anterior. CI vermelho vem antes de uma tarefa nova.
- **`:core:ui` e `:core:designsystem` têm um dono por vez.** Uma mudança ali redesenha todas as telas e as imagens de
  teste.
- **Um celular tem um ajudante por vez.** O A54 é de quem cuida da interface. O G53 alterna entre dados e leitor.
- Script que apaga o app (a lista está na skill `device-qa`) nunca roda enquanto outro ajudante usa o aparelho.
- O repositório é público: nada de título, capa ou captura de obra real, conta, endereço ou número de série de celular.

## Nuvem: o que saber

- O Maven Central responde 429 e o JitPack é bloqueado. `mirrors.init.gradle.kts` usa o espelho do Google e um Injekt
  compilado do código do mesmo commit que o projeto pede.
- Não há KVM, então não há emulador.
