# Recentes, Histórico e Atualizações

Cobre o antigo §4.3 (Recentes, Histórico e Atualizações, `:feature:recents`). As regras de histórico
e do worker de atualização estão em [library.md](library.md).

## Behavior

### Recentes, Histórico e Atualizações

Referência: `feat/novel-support:ui/recents/*`, `master:ui/manga/chapter/*`,
`master:data/library/LibraryUpdateJob.kt`.

- **Recentes agrupados:** seções por período/data com obras recentes; filtros de opções do J2K
  (`show_dls_in_recents`, `show_rem_history_in_recents`, `show_read_in_all_recents`,
  `show_title_first_in_recents`, `show_updated_time`) e chip de tipo Todos/Mangá/Novel quando há
  novel (preferência `recents_content_type`). Toque abre detalhes; toque em capítulo recente abre
  leitor; swipe remove do histórico quando aplicável.
- **Recentes sem agrupar:** lista plana na ordem de leitura/recente; mesmo chip de tipo e opções.
- **Histórico:** lista cronológica de capítulos lidos, com agrupamento por data, filtro de tipo e
  swipe para remover; estado vazio; toque reabre o capítulo.
- **Atualizações:** agrupadas por data de atualização, mostrando capítulos novos por obra e
  contagem; estado "sem atualizações"; toque abre detalhes/capítulo novo. O worker de atualização
  grava os dados usados por esta tela e dispara notificação opcional.
- **Barra de modos:** os chips Agrupado, Todos, Histórico, Atualizações e Próximos mudam só a lista.
  Título, busca, botões, linhas de chips e recolhimento do título são da página e não mudam. A lista
  anterior fica até a nova carregar, por no máximo 400 ms, e as duas se cruzam num fade; depois
  disso aparece o carregamento. Um modo já aberto volta na hora, com a rolagem em que estava.
- **Botões da página:** fila de downloads, opções de exibição e o menu "...", iguais em todos os
  modos. Atualizar a biblioteca é puxar a lista para baixo ou o primeiro item do menu.

### Próximos: calendário de lançamentos previstos

Pedido do owner; não existe no J2K. O calendário só usa datas que a biblioteca já tem: não acessa a
rede nem muda o schema.

- **Mês no topo:** o mês atual e os dois seguintes, com botões de mês anterior e próximo. Hoje tem
  contorno; dia com previsão tem fundo tonal e um ponto por lançamento, até três. Tocar num dia
  marcado mostra só ele na lista; tocar de novo, ou em "Ver o mês", volta ao mês inteiro.
- **Lista:** agrupada por dia, com capa, título, próximo capítulo quando dá para calcular, ritmo
  (semanal, a cada 2 semanas, mensal, irregular) e a etiqueta "Previsto". Obras regulares vêm antes
  das irregulares. Tocar abre os detalhes.
- **Filtros:** a busca e o chip de tipo valem também aqui. Puxar para baixo atualiza a biblioteca.
- **Largura a partir de 600 dp:** o calendário fica ao lado da lista.
- **Locale:** o primeiro dia da semana, os nomes e o fuso são os do aparelho. Voltar à tela num
  outro dia recalcula tudo.

#### Regra de previsão

`ReleasePredictor` (`:core:domain`) é uma função pura. Recebe o status e as datas dos capítulos de
uma obra e devolve as próximas datas, ou nada.

## Edge cases

- **Atualização em segundo plano:** configuração de intervalo e restrições na fase E; a tela
  funciona mesmo sem atualização automática habilitada.
- Histórico vazio mostra estado vazio; Atualizações sem dados mostra "sem atualizações" (acima).
- O chip de tipo Todos/Mangá/Novel só aparece quando há novel (acima). Em Próximos ele também fica
  enquanto um tipo está escolhido, para haver como voltar a Todos.
- Em Próximos o calendário fica visível também sem nenhuma previsão e enquanto carrega. Um texto
  pequeno embaixo explica o que falta, ou diz que o mês não tem previsão.
- Uma mudança na biblioteca com Próximos fora da tela só é lida quando ele volta a aparecer.
