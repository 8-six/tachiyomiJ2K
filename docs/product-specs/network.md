---
id: network
type: spec
status: active
scope: core/network
updated: 2026-12-18
---

# Rede

Cobre a parte de rede geral do antigo §5.5 (Updater e rede). O updater está em
[updater.md](updater.md); a WebView em [webview.md](webview.md); as opções de rede em Configurações
→ Avançado em [settings.md](settings.md) (§4.9).

## Behavior

### Rede geral (§5.5)

- Rede geral: mantém `core:network` (OkHttp, DoH) e adiciona validação de origem/cookies para
  WebView; todo I/O fora da main thread; timeouts/cancelamento propagados; respostas limitadas;
  erros mapeados para mensagens do usuário. Configuração de rede (DoH, limpar dados) exposta em
  Configurações → Avançado.

O contrato de rede dos plugins LNReader (D-68) está em [novel-plugins.md](novel-plugins.md) (§5.3) e
a rede dos trackers em [tracking.md](tracking.md) (§5.4).

## Edge cases

- Timeouts e cancelamento são propagados; respostas são limitadas; erros viram mensagens do usuário
  (acima).

## Acceptance criteria

- Todo I/O de rede roda fora da main thread (acima); segurança de rede em
  [security-and-privacy.md](security-and-privacy.md) (§10.1).

## Differences from J2K

### FlareSolverr removido (§4.15)

- FlareSolverr foi retirado a pedido do owner (interceptor, ajustes e chaves `flaresolverr_*`); não
  volta (D-238). Fontes atrás de Cloudflare dependem da verificação no WebView. Decisão registrada
  em `docs/adr/0002-remove-flaresolverr.md`; a mesma nota está em [settings.md](settings.md).

- Demais divergências: `docs/references/j2k-divergences.md`.
