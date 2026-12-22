---
id: recents
type: spec
status: active
scope: feature/recents
updated: 2026-12-22
---

# Recentes, Histórico e Atualizações

Cobre o antigo §4.3 (Recentes, Histórico e Atualizações, `:feature:recents`). As regras de histórico
e do worker de atualização estão em [library.md](library.md) (§6.1).

## Behavior

### Recentes, Histórico e Atualizações (§4.3)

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
  contagem; estado "sem atualizações"; toque abre
  detalhes/capítulo novo. O worker de atualização grava os dados usados por esta tela e dispara
  notificação opcional (§6.1).
- **Barra de modos:** os chips Agrupado, Todos, Histórico, Atualizações e Próximos mudam só a lista.
  Título, busca, botões, linhas de chips e recolhimento do título são da página e não mudam. A lista
  anterior fica até a nova carregar, por no máximo 400 ms, e as duas se cruzam num fade; depois disso
  aparece o carregamento. Um modo já aberto volta na hora, com a rolagem em que estava.
- **Botões da página:** fila de downloads, opções de exibição e o menu "...", iguais em todos os modos.
  Atualizar a biblioteca é puxar a lista para baixo ou o primeiro item do menu.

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

1. **Obras:** favoritas com status em andamento ou desconhecido, porque muitas fontes não informam
   status. O status editado pelo usuário vale mais que o da fonte. Completas, licenciadas,
   encerradas, canceladas e em hiato ficam de fora.
2. **Dias de lançamento:** o dia local da data de envio de cada capítulo dos últimos 400 dias.
   Vários capítulos no mesmo dia contam uma vez. Datas zeradas, negativas ou futuras são ignoradas. O
   mesmo número publicado por outro grupo em até 60 dias não conta como lançamento novo.
3. **Sem data de envio:** quando faltam datas de envio, vale a data em que uma atualização da
   biblioteca achou o capítulo, só para capítulos achados depois de a obra entrar na biblioteca. A
   previsão fica sempre como irregular.
4. **Mínimo:** quatro dias de lançamento.
5. **Intervalo:** a mediana dos últimos oito intervalos entre dias de lançamento. Acima de 62 dias
   não há previsão.
6. **Próxima data:** último lançamento mais o intervalo. Uma obra atrasada avança por intervalos
   inteiros até hoje ou depois, então uma obra semanal mantém o dia da semana.
7. **Obra parada:** sai do calendário quando o silêncio passa de três intervalos e de 14 dias.
8. **Regular ou irregular:** regular exige ao menos quatro intervalos, 75% deles a no máximo um
   quinto do intervalo (mínimo de um dia) da mediana, e no máximo um lançamento perdido.
9. **Repetição:** obra regular com intervalo de cinco dias ou mais repete até o fim do último mês do
   calendário. As irregulares e as mais frequentes mostram só a próxima data.
10. **Número:** o inteiro seguinte ao maior número do último dia de lançamento, somando nas
    repetições a mediana de capítulos por lançamento. Fica de fora quando o último dia não tem número
    ou não passa do anterior.

## Edge cases

- **Atualização em segundo plano:** configuração de intervalo e restrições na fase E; a tela
  funciona mesmo sem atualização automática habilitada.
- Histórico vazio mostra estado vazio; Atualizações sem dados mostra "sem atualizações" (acima).
- O chip de tipo Todos/Mangá/Novel só aparece quando há novel (acima). Em Próximos ele também fica
  enquanto um tipo está escolhido, para haver como voltar a Todos.
- Em Próximos o calendário fica visível também sem nenhuma previsão e enquanto carrega. Um texto
  pequeno embaixo explica o que falta, ou diz que o mês não tem previsão.
- Uma mudança na biblioteca com Próximos fora da tela só é lida quando ele volta a aparecer.

## Acceptance criteria

O critério de saída da Fase B (Recentes/Histórico/Atualizações, worker de update/notificações,
aparelho abrindo histórico/recentes) está em [quality-and-closing.md](quality-and-closing.md) (§11).

Próximos: cada passo da regra de previsão tem teste em `ReleasePredictorTest`; a consulta, em
`RecentsRepositoryTest`; filtros, mudança de dia e atualização, em `UpcomingViewModelTest`; tela,
estados e textos para leitor de tela, em `UpcomingContentTest`. A troca de modo, em
`RecentsScreenTest`, `RecentsPageTest` e `TachiNavDisplayTest`.

## Differences from J2K

- Nenhuma além das registradas em `docs/references/j2k-divergences.md`.
