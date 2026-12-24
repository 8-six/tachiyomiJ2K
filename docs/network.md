# Rede

Cobre a parte de rede geral do antigo §5.5 (Updater e rede). O updater está em
[updater.md](updater.md); a WebView em [webview.md](webview.md); as opções de rede em Configurações
→ Avançado em [settings.md](settings.md).

## Behavior

### Rede geral

- Rede geral: mantém `core:network` (OkHttp, DoH) e adiciona validação de origem/cookies para
  WebView; todo I/O fora da main thread; timeouts/cancelamento propagados; respostas limitadas;
  erros mapeados para mensagens do usuário. Configuração de rede (DoH, limpar dados) exposta em
  Configurações → Avançado.

## Edge cases

- Timeouts e cancelamento são propagados; respostas são limitadas; erros viram mensagens do usuário
  (acima).
