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

Aprovado: uma linha para cada extensão, igual à do capítulo na página da obra (`ChapterItem`). Nos detalhes, Atualizar
fica em cima. Embaixo, Abrir e o ícone vermelho de desinstalar formam um grupo de botões.

Falta o dono escolher como a linha mostra que a extensão é de novels:

| Imagem | Opção                                                              |
| ------ | ------------------------------------------------------------------ |
| `e1`   | etiqueta ao lado do nome, como a do +18; a que recomendamos        |
| `e2`   | o ícone da Library (`LibraryNovelMark`) no canto do ícone da fonte |

O sufixo `o` é o catálogo aberto, o `d` são os detalhes, e o `l` é o tema claro.

Com muitos idiomas, os detalhes têm uma linha só, "Idiomas" (`m1`, `m1l`), que abre a lista na mesma gaveta (`m2`). É a
saída para o defeito 35 do [handoff](../../.agents/docs/HANDOFF.md).

## Recentes: `RecentsMockTest`

Aprovadas as três abas, sem mudança:

| Imagem      | O que mostra                                                                        |
| ----------- | ----------------------------------------------------------------------------------- |
| `a1`, `a1r` | Resumo: Continuar lendo, Novos e os próximos dias; "Ver todos" abre a tela Próximos |
| `a2`        | Novos: por dia, e vários capítulos da mesma obra numa linha que abre                |
| `a3`        | Histórico: por dia, com a página e a hora                                           |
| `b*`, `g*`  | os modelos recusados                                                                |

Histórico deixa de ser um item do ⋮, e a fila de downloads passa para a gaveta.

### A gaveta de downloads: `RecentsDrawerMockTest`

Aprovada com um capítulo por linha. Ela mostra só os downloads em andamento. Fechada, tem uma linha com o progresso
(`q1` de `RecentsMockTest`); sem nada baixando, só a alça.

Falta o dono escolher o grupo de botões:

| Imagem | Opção                                                               |
| ------ | ------------------------------------------------------------------- |
| `d1`   | Pausar largo e um X vermelho, como em Extensões; a que recomendamos |
| `d2`   | Cancelar tudo e Pausar, por escrito e do mesmo tamanho              |
| `d3`   | os dois só com ícone, na linha de cima da gaveta                    |

`d1p` é pausado, e o sufixo `l` é o tema claro. O X cancela tudo, então pede confirmação. O resto é igual nas três:

- `dd`: as linhas se arrastam pela mesma alça de Categorias.
- `dm`: o menu leva o capítulo ou a série inteira ao início ou ao fim da fila, ou cancela.
- `dv`, `dh`: o vazio da gaveta e o da Library, com uma carinha sorteada a cada vez. `df` tem as listas, uma para cada
  caso. Hoje a Library vazia mostra um ícone (`LibraryEmptyStates.kt`).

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
