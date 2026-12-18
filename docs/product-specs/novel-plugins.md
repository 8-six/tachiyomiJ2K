---
id: novel-plugins
type: spec
status: active
scope: source-novel-plugins
updated: 2026-12-18
---

# Plugins LNReader e runtime

Cobre o antigo §5.3 (Plugins LNReader e runtime). A UI de plugins e repositórios está em
[extensions.md](extensions.md) (§4.7) e o uso no leitor em [novel-reader.md](novel-reader.md)
(§4.5.2).

## Behavior

### Plugins LNReader e runtime (§5.3)

- O backend D-68 (`NovelPluginManager`, `NovelRuntimePool`, `NovelPluginSource`,
  `FileNovelPluginStorage`, `NovelReaderScript`, `NovelWebviewFetcher`, registro `lnreader:<id>`) é
  a base. A migração porta o que falta de `feat/novel-support:novel/*` e `ui/setting`:
  - filtros/hierarquia e `pluginSettings` (Text/Switch/Select/CheckboxGroup) expostos na
    configuração da fonte e aplicados na busca/browse, com sugestões quando o contrato expõe
    (`NovelPluginFilters`/`NovelPluginSettings` da branch adaptados a `SourceRegistry`/preferências
    da fonte);
  - storage persistente em `novel_plugin_storage` com expiração/chaves reservadas e storage em
    memória para sessão;
  - `fetchViaWebview`/captura de sessão de login (`localStorage`/`sessionStorage`/cookies) para
    origem verificada, com os limites de `NovelWebSession` (mesma origem, 16 KiB e 256 chaves por
    storage, snapshot ≤200000 caracteres) gravados no storage do plugin; credenciais/cookies nunca
    em log nem backup;
  - transformação de capítulo por `NovelReaderScript` com erro tipado e fallback para o HTML
    original; `:core:novel` concentra documento/parser/EPUB/destaques/estilos e
    `:feature:reader:novel` consome; `:source-novel-plugins` fornece páginas/texto e mantém os
    limites de tamanho, timeout/cancelamento da D-68 e a regra R8 `kotlin.UByteArray`.

## Edge cases

### Contrato de rede (§5.3)

- Contrato de rede: mantém o já entregue em D-68 (cliente OkHttp/DoH do app, timeout e cancelamento
  do host, corpo binário preservado, respostas inválidas/vazias como erro tipado, nunca capítulo
  vazio publicado no cache).

Outros casos acima: script de leitor com erro cai no HTML original; sessão capturada só para origem
verificada e dentro dos limites de `NovelWebSession`.

## Acceptance criteria

O critério de saída da Fase D (extensões/plugins/repos, WebView/sessão) está em
[quality-and-closing.md](quality-and-closing.md) (§11). Os testes de plugins usam MockWebServer
(§10.3).

## Differences from J2K

- Nenhuma além das registradas em `docs/references/j2k-divergences.md` (inclusive D-68).
