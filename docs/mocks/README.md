# Maquetes

Os desenhos que o dono aprovou, ou que ainda espera escolher, e o código que os desenha. Nada aqui entra no app, nos
testes ou no CI. São telas de mentira feitas com os componentes de verdade da `:core:ui`, com obras, capas e extensões
inventadas.

```sh
docs/mocks/render.sh RecentsMockTest
```

As imagens saem em `build/mocks`, uma para cada `@Test`, com o nome que ele tem. O script copia os arquivos para os
testes da `:core:ui` e os tira de lá ao terminar. O código é rascunho: copie o desenho, não o código.

As imagens já mostradas ao dono ficam com ele, numa página privada, e não no repositório. O hook de commit trata os
`.kt` daqui como código e testa o projeto inteiro, o que demora: junte as mudanças de maquete num commit só.

Os `MockX.kt` são as peças comuns. Cada `XMockTest.kt` é uma tela.

## Extensões: `ExtensionsMockTest`

Aprovado o modelo 1, uma linha para cada extensão.

| Imagem      | O que mostra                                                     |
| ----------- | ---------------------------------------------------------------- |
| `c1`, `c1l` | a tela, no escuro e no claro                                     |
| `c1o`       | o catálogo aberto na gaveta                                      |
| `d1`, `d2`  | os detalhes, com um idioma e com vários: ainda sem o ajuste novo |
| `c2` a `c4` | os modelos recusados                                             |

O dono pediu mudanças que a maquete ainda não tem:

- A linha é a mesma do capítulo na página da obra (`ChapterItem`), com o nome como está hoje.
- Novel é uma etiqueta, como o +18, ou o mesmo ícone da Library (`LibraryNovelMark`). Falta ele escolher.
- Nos detalhes, Atualizar fica em cima. Embaixo, Abrir e um botão só com o ícone vermelho de desinstalar, juntos num
  grupo de botões.
- Com muitos idiomas, as ações continuam à mão. É o defeito 35 do [handoff](../../.agents/docs/HANDOFF.md).

## Recentes: `RecentsMockTest`

Aprovadas as três abas, sem mudança:

| Imagem      | O que mostra                                                                        |
| ----------- | ----------------------------------------------------------------------------------- |
| `a1`, `a1r` | Resumo: Continuar lendo, Novos e os próximos dias; "Ver todos" abre a tela Próximos |
| `a2`        | Novos: por dia, e vários capítulos da mesma obra numa linha que abre                |
| `a3`        | Histórico: por dia, com a página e a hora                                           |
| `b*`, `g*`  | os modelos recusados                                                                |

Histórico deixa de ser um item do ⋮, e a fila de downloads passa para a gaveta.

### A gaveta de downloads

Aprovada com um capítulo por linha (`q2`). Ela mostra só os downloads em andamento. Fechada, tem uma linha com o
progresso (`q1`); sem nada baixando, só a alça. Aberta e vazia, está em `q4`. `q3` foi recusada.

Falta desenhar o que o dono pediu por cima:

- As linhas se arrastam pela mesma alça de Categorias.
- Um menu na linha leva o capítulo ou a série inteira ao topo ou ao fim da fila.
- Pausar e Cancelar num grupo de botões, no lugar de "Cancelar tudo".
- Uma carinha no vazio, sorteada de uma lista a cada vez. A Library vazia ganha a mesma coisa (`LibraryEmptyStates.kt`).

## Gaveta da Library: `LibraryMockTest` e `LibraryDrawerMockTest`

O dono escolheu os botões com ícone: `p2`, `p2b`, `p2l`, com a gaveta fechada em `p0`. Ela tem os quatro formatos
desenhados como no app de hoje, o tamanho, e uma linha com as opções do card. Nenhum filtro. As opções de categorias
ficam nos três pontos da Library. `p1` e `p3` foram recusadas.

Ele pediu alternativas parecidas, que esperam a escolha:

| Imagem | Alternativa          | O que muda                                                             |
| ------ | -------------------- | ---------------------------------------------------------------------- |
| `t1`   | Nome dentro do botão | duas linhas de três; lê-se sem decorar ícones, mas é mais alta         |
| `t2`   | Tudo num toque       | nenhum menu: não lidos e capas viram botões juntos; a que recomendamos |
| `t3`   | O ligado diz o nome  | a mais baixa; o que está desligado é só um ícone                       |

O sufixo `b` é a gaveta com opções mudadas, e o `l` é o tema claro.

## Notificações e widgets: `SystemMockTest`

Proposta guardada, sem decisão. Não comece sem o dono pedir. A ordem sugerida:

1. Capítulos novos com a capa e o botão Baixar.
2. Downloads com a fila inteira numa notificação só, com Tentar de novo. No Android 16, também na barra de status.
3. Widget Continuar lendo, atalho para a obra e botão rápido do modo anônimo.
4. Widget Atualizações refeito, erros da biblioteca por motivo e canais em grupos.

## Já no app

Destas maquetes já saíram a faixa de atividade e a gaveta de duas etapas (`TachiDrawer`), a ordem da tela de Extensões,
com os repositórios primeiro, e a página de obras da fonte com a cara da Library.
