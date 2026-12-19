---
id: webview
type: spec
status: active
scope: feature/webview
updated: 2026-12-18
---

# WebView

Cobre o antigo §4.12 (WebView, `:feature:webview`). A captura de sessão dos plugins LNReader está em
[novel-plugins.md](novel-plugins.md) (§5.3) e a rede em [network.md](network.md) (§5.5).

## Behavior

### WebView (§4.12)

Referência: `master:ui/webview/WebViewActivity.kt`, `master:ui/webview/BaseWebViewActivity.kt`,
`feat/novel-support:ui/webview/NovelWebSession.kt`.

- Mantém `WebViewScreen` atual e amplia: título/barra, URL, progresso, erro de página com retry,
  ações de fechar, abrir no navegador, copiar link, recarregar; JavaScript e DOM storage ligados
  quando a origem exigir; limpeza de dados do WebView nas configurações.
- Fluxos de login/Cloudflare de extensões e plugins usam a mesma tela; captura
  cookies/localStorage/sessionStorage seguindo `NovelWebSession` (mesma origem, 16 KiB e 256 chaves
  por storage, snapshot ≤200000 caracteres) e a origem verificada; nunca expõe cookies em logs,
  histórico ou backup; repassa resultado ao chamador e fecha.
- Deep links/redirects de OAuth de tracker podem abrir a rota de login/WebView e voltar ao fluxo
  pendente.

## Edge cases

- Erro de página mostra retry (acima).
- Captura de sessão só para a origem verificada e dentro dos limites de `NovelWebSession`; cookies
  nunca vão para logs, histórico ou backup (acima).

## Acceptance criteria

O critério de saída da Fase D (WebView/sessão) está em
[quality-and-closing.md](quality-and-closing.md) (§11).

## Differences from J2K

- Sem FlareSolverr: sites atrás de Cloudflare dependem da verificação no WebView (D-238, ver
  [network.md](network.md)).
- Demais divergências: `docs/references/j2k-divergences.md`.
