---
id: more-and-about
type: spec
status: active
scope: feature/more
updated: 2026-12-18
---

# Mais, Sobre e Estatísticas

Cobre o antigo §4.11 (Mais, Sobre e Estatísticas, `:feature:more`) e a parte de estatísticas do §6.7
(Estatísticas e widgets). A parte de widgets do §6.7 está em
[widgets-shortcuts-deep-links.md](widgets-shortcuts-deep-links.md).

## Behavior

### Mais, Sobre e Estatísticas (§4.11)

Referência: `master:ui/more/*`, `master:ui/setting/SettingsMainController` (About),
`master:ui/more/stats/*`.

- **Mais:** menu/overlay do J2K com acesso a Estatísticas, Sobre, Configurações, atualizações e
  ações de overflow; comportamento de diálogo/sheet conforme tela.
- **Sobre:** versão/commit/build time, verificar atualizações (updater), novidades da versão, links
  do fork (GitHub, ajuda, tradução, doações/links conforme J2K), licenças OSS, créditos. Falha de
  rede mostra aviso e não bloqueia.
- **Estatísticas:** totais de obras/capítulos lidos, tempo de leitura, distribuição por
  status/fonte/gênero/tipo (mangá/novel), gráficos em Compose Canvas/M3 com os mesmos dados/filtros
  do J2K (sem MPAndroidChart); tela de detalhes de uma obra com tempo/capítulos lidos e histórico;
  estados vazio/carregando; período/filtros conforme `StatsDetailsController`.

### Estatísticas: dados (§6.7)

- Consultas de estatísticas agregadas no `:core:data` (contagens, tempo, status, fonte, gênero,
  tipo, período) reativas às mudanças de biblioteca/histórico; gráficos recebem dados prontos; sem
  lógica em composables.

## Edge cases

- Falha de rede em Sobre mostra aviso e não bloqueia (acima).
- Estatísticas têm estados vazio/carregando (acima).

## Acceptance criteria

O critério de saída da Fase F (Mais/Sobre/Estatísticas) está em
[quality-and-closing.md](quality-and-closing.md) (§11).

## Differences from J2K

- Gráficos em Compose Canvas/M3, sem MPAndroidChart (acima).
- Demais divergências: `docs/references/j2k-divergences.md`.
