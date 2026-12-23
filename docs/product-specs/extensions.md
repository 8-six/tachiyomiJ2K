---
id: extensions
type: spec
status: active
scope: feature/extensions
updated: 2026-12-18
---

# Extensões, plugins e repositórios

Cobre o antigo §4.7 (Extensões, plugins e repositórios, `:feature:extensions`), o §5 (Integrações
externas) nas partes §5.1 (Extensões Tachiyomi) e §5.2 (Instalação de extensões e Shizuku). O
runtime de plugins LNReader (§5.3) está em [novel-plugins.md](novel-plugins.md).

## Behavior

### Extensões, plugins e repositórios (§4.7)

Referência: `feat/novel-support:ui/extension/*`, `feat/novel-support:ui/source/browse/repos/*`,
`master:ui/webview/*`, backend existente em `:core:extension`/`:source-novel-plugins`.

- **Lista:** extensões Tachiyomi instaladas + plugins LNReader instalados, busca/filtro por idioma,
  tipo (Mangá/Novel/Todos), grupo por idioma/repositório, badge de atualização, ordenação
  (`installed_extensions_order`), ações de atualizar tudo, instalar/atualizar pacote via arquivo
  APK/JS quando aplicável, confiança/aviso de origem; estados vazio/carregando/erro; toque abre
  detalhes.
- **Detalhes:** nome, versão, fonte/idioma, autor, descrição, link do repositório, botões
  instalar/atualizar/remover, confiar/desconfiar, status de compatibilidade (matriz do backend),
  avisos de segurança.
- **Repositórios:** tela de repositórios com abas/segmento Extensões e Plugins LNReader; adicionar
  URL, editar, remover, ativar/desativar, ordenar, buscar índice, mostrar última
  verificação/versão/quantidade, validar JSON de extensão vs índice LNReader, exibir erro por
  repositório; `extension_repos`/`novel_plugin_repos` preservados nas preferências e no backup;
  repositórios de plugin compartilham o gerenciamento de plugins da branch novel.
- **Instalação:** usa o coordenador existente (`ExtensionInstallCoordinator`) com confirmação em
  notificação quando o Android exigir; cache de download/verificação de assinatura,
  rollback/recovery; modos PackageInstaller, Privado e Shizuku (§5.2); instalação de plugin LNReader
  em `files/novel-plugins/...` com limites de tamanho e avisos do D-68.
- **Cancelar:** o passo em andamento mostra um anel em volta do botão de cancelar, na linha e nos
  detalhes; o cabeçalho das atualizações troca "Atualizar tudo" por "Cancelar" enquanto uma delas
  roda. Uma extensão que já foi instalada quando o cancelamento chega é carregada mesmo assim.
- **Atualizações:** checagem manual e agendada pelo worker existente (`ExtensionUpdateScheduler`),
  notificação de updates e preferências de atualização automática; plugins LNReader usam o mesmo
  agendamento/fluxo e registro `lnreader:<id>`.

### Extensões Tachiyomi (§5.1)

- Mantém a ABI `eu.kanade.tachiyomi.source` afinada com o `source-api` do `next`; todas as extensões
  do J2K carregam pelo loader existente. A UI de extensões (§4.7) usa `ExtensionManager`,
  `SourceRegistry`, `ExtensionRepoStore`, `ExtensionUpdateScheduler` e `ExtensionInstallCoordinator`
  já entregues; adiciona os fluxos de UI e o modo Shizuku.

### Instalação de extensões e Shizuku (§5.2)

- Modos: `PACKAGE_INSTALLER` (0), `SHIZUKU` (1), `PRIVATE` (2), preservando constantes e chaves J2K
  (`use_shizuku`).
- Shizuku usa `dev.rikka.shizuku:api` e `:provider` na versão 13.1.5 do J2K, provider
  `rikka.shizuku.ShizukuProvider` com authority `${applicationId}.shizuku`, o AIDL/serviço do J2K e
  fallback para PackageInstaller quando Shizuku não está rodando/sem permissão; mensagens de erro do
  J2K. Testes JVM mockam o binder; validação em aparelho cobre os modos sem depender de Shizuku
  instalado.

## Edge cases

### Erros de extensões (§5.1)

- Erros de índice/repositório/rede seguem o mapeamento tipado existente e aparecem por
  repositório/fonte; nunca exibem stack trace ao usuário.

Outros casos acima: estados vazio/carregando/erro da lista; erro por repositório; fallback para
PackageInstaller quando Shizuku não está rodando ou sem permissão; confirmação em notificação quando
o Android exigir; rollback/recovery da instalação.

## Acceptance criteria

O critério de saída da Fase D (extensões/plugins/repos, Shizuku) está em
[quality-and-closing.md](quality-and-closing.md) (§11). Os testes JVM mockam o binder do Shizuku e a
validação em aparelho cobre os modos sem Shizuku instalado (§5.2, acima).

## Differences from J2K

- Nenhuma além das registradas em `docs/references/j2k-divergences.md` (inclusive D-68 citada
  acima).
