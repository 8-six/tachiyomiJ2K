# Plugins LNReader e runtime

Cobre o antigo §5.3 (Plugins LNReader e runtime). A UI de plugins e repositórios está em
[extensions.md](extensions.md) e o uso no leitor em [novel-reader.md](novel-reader.md).

## Behavior

### Plugins LNReader e runtime

## Edge cases

### Contrato de rede

- Contrato de rede: cliente OkHttp/DoH do app, timeout e cancelamento do host, corpo binário
  preservado, respostas inválidas/vazias como erro tipado, nunca capítulo vazio publicado no cache).

Outros casos acima: script de leitor com erro cai no HTML original; sessão capturada só para origem
verificada e dentro dos limites de `NovelWebSession`.
