# Handoff

Leia isto primeiro ao continuar o Tachi em outra sessão. Depois leia o [AGENTS.md](AGENTS.md).
Atualize este arquivo no mesmo commit de cada mudança: ele é o único registro do que falta.

Atualizado em 2026-12-24, 11h (Brasília).

## Como trabalhar

- Direto na branch `next`. Cada push nela publica o `tachi-nightly` em cerca de 6 minutos; o CI leva
  de 10 a 14. Um push novo cancela o nightly anterior ainda em andamento: espere ele sair.
- Checagem antes do push (decisão do dono): compilar e rodar os testes dos módulos alterados. Estilo
  e análise ficam com o CI. Se ele reprovar, corrija logo em seguida.
- Uma sessão corrige e um agente de QA testa no emulador (`work/qa`, workflows `qa-*`). Sem outros
  agentes.
- Escopo congelado. Só entram correções da lista abaixo; o que aparecer depois vira uma linha em
  "Pendências", salvo queda do app, perda de dados ou função que não abre.
- Responda em português. Commits com autor `8-six <8-six@users.noreply.github.com>`, só o assunto.
- Sem PR, sem force-push, sem apagar branch remota (o proxy recusa; o dono apaga).

## Estado ao parar (2026-12-24, 11h de Brasília)

A sessão anterior parou por falta de quota, logo depois do push que contém este arquivo. Primeiro:

1. Confira o CI e o Tachi Nightly do último commit da `next`. Antes do push rodaram só o ktlint e os
   testes de `:app`, `:feature:manga` e do leitor de mangá; detekt, Android Lint e a estabilidade do
   Compose não rodaram no conjunto final.
2. Veja se `work/details-reader` e `work/gaps` têm commits que a `next` não tem (`git log
   next..origin/work/gaps`). Os agentes receberam os itens 4 a 9 e pararam onde estavam: revise,
   teste e faça o merge do que estiver pronto; refaça o resto.
3. Nada das correções de hoje foi visto em um aparelho nem no emulador.

## Fazer agora, nesta ordem

Erros vistos nos vídeos do dono em 2026-12-24. Marque aqui o que entrar na `next`.

1. [x] Detalhes e capítulos em uma chamada só; antes as extensões novas falhavam com "must not be
       called concurrently" (`LibraryUpdateSource.together`).
2. [x] O que se lê volta a entrar no Histórico (`ReaderHistorySession`). O que foi lido antes não
       volta.
3. [x] Leitor paginado: página muito alta colada à direita; agora fica no centro.
4. [ ] Ao sair do leitor, a página de trás pula quando as barras do sistema voltam. Em
       `work/details-reader`.
5. [ ] Leitor todo branco enquanto carrega, no tema escuro: conferir se ainda acontece.
6. [ ] Capas do MangaDex não carregam em Navegar: falta usar o cliente e os cabeçalhos da fonte. Em
       `work/gaps`.
7. [ ] Aviso de erro ao atualizar fica tempo demais sobre a lista de capítulos. Em
       `work/details-reader`.
8. [ ] Navegar mostra letras em vez dos ícones das fontes até abrir a folha de extensões. Em
       `work/gaps`.
9. [ ] Busca na biblioteca vazia culpa filtros que não estão ligados. Em `work/gaps`.
10. [ ] QA final no nightly com tudo isso: MangaDex, uma fonte do Keiyoushi, ler um capítulo e ver
        Histórico, Continuar lendo e Estatísticas; download até o fim; Desfazer da marca de lido.

## Depois: quedas de quadro ocasionais

Causa ainda não confirmada. O QA mediu no emulador, no `8a2e4dda` compilado, sem contar a GPU
emulada:

- recomposição e medição ao chegar ou voltar de uma tela (até 121 ms ao voltar de Detalhes);
- a thread principal espera a CPU, ocupada pelos trabalhos em segundo plano, ao abrir Detalhes e ao
  sair do leitor;
- coleta de lixo junto com as travadas, ao virar página, trocar de aba e rolar;
- ícones vetoriais XML abertos na thread principal (10 a 18 ms);
- redimensionamento da janela quando as barras do leitor somem ou voltam (27 ms).

Próximo passo: descobrir quais métodos ocupam o segundo plano e quais mais alocam memória. Só um
aparelho com o build não depurável dá números válidos.

## Pendências

Conferir em um aparelho:

- Notificações no Android 13 ou mais novo: pedido de permissão e botões.
- Gestos: toque longo e segundo toque nas abas, deslizar entre categorias, folha do leitor deitado.
- Passagem para o próximo capítulo no fim da faixa longa; atalhos do launcher; exportar EPUB;
  migração automática; login nos rastreadores e WebView do Cloudflare com contas de teste.
- Dobráveis; teclado no modo anônimo.
- Layout da biblioteca com fonte grande (escala 2.0).

Limitações conhecidas:

- Séries que começaram a ser lidas sem as tags seguem no modo paginado: escolher "Faixa longa" uma
  vez em cada uma.
- MANGA Plus fora do escopo, a pedido do dono.
- Uma linha de Recentes pode continuar destacada ao voltar para ela.
- Faixa longa com fundo automático: o texto entre capítulos sai preto sobre preto.
- O rótulo do botão flutuante não segue a velocidade de animação escolhida.
- A folha aberta de Navegar fecha sem acompanhar o gesto de voltar.
- Páginas de mangá são decodificadas no tamanho original, o que gasta memória.
- Novel: o modo paginado monta o capítulo inteiro na thread principal, e o rolado desenha cada
  capítulo como um texto só.
- Downloads em pasta escolhida (SAF) não checam o espaço livre.
- O QA no emulador (`e2e/qa`, workflows `qa-*`) existe só na branch `work/qa`.

## Branches remotas

- Podem ser apagadas: `claude/beautiful-planck-dxnwio`, `work/audit-a`, `work/audit-b`,
  `work/browse`, `work/calendar`, `work/details`, `work/library`, `work/reader`, `work/settings`,
  `work/tracking`, `work/wide`.
- Depois dos itens 3 a 9: `work/details-reader`, `work/gaps`, `work/qa-shots`.
- Ficam: `next`, `master` (referência do J2K) e `work/qa`.

## Ambiente na nuvem

- `ANDROID_HOME=/opt/android-sdk`, 4 CPUs e 15 GB: uma compilação do Gradle por vez.
- `:core:extension`, `PrivateExtensionStoreTest`, falha só porque o container roda como root.
- O `dprint` não baixa os plugins: instale `@dprint/json`, `@dprint/markdown`, `@dprint/toml` e
  `dprint-plugin-yaml` do npm e passe os `.wasm` em `--plugins`.
- O repositório é público: nada de contas, chaves, prints ou vídeos do dono, nem títulos e capas de
  fontes reais.
