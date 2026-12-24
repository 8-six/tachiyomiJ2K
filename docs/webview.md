# WebView

Cobre o antigo §4.12 (WebView, `:feature:webview`). A captura de sessão dos plugins LNReader está em
[novel-plugins.md](novel-plugins.md) e a rede em [network.md](network.md).

## Behavior

### WebView

Referência: `master:ui/webview/WebViewActivity.kt`, `master:ui/webview/BaseWebViewActivity.kt`,
`feat/novel-support:ui/webview/NovelWebSession.kt`.

## Edge cases

- Erro de página mostra retry (acima).
- Captura de sessão só para a origem verificada e dentro dos limites de `NovelWebSession`; cookies
  nunca vão para logs, histórico ou backup (acima).
