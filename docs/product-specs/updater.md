---
id: updater
type: spec
status: active
scope: updater
updated: 2026-12-18
---

# Updater

Cobre o antigo §4.13 (Updater, `:updater`) e a parte de updater do §5.5 (Updater e rede). A rede
geral do §5.5 está em [network.md](network.md).

## Behavior

### Updater (§4.13)

- Porta `AppUpdateChecker`/`GithubRelease`/`AppDownloadInstallJob` como no J2K: `GITHUB_REPO =
  "8-six/tachiyomiJ2K"`, canais estável/nightly/beta (`check_for_nightly`/`check_for_betas`, release
  nightly e compare de commits), asset por ABI/universal (preferindo nomes `tachi-` do `next` quando
  existirem), diálogo com versão/notas e ações Baixar/Instalar/Ignorar; baixa com
  progresso/notificação, verifica e abre a instalação. `INCLUDE_UPDATER` fica ativo nos builds do
  app; os workflows de release/nightly continuam desligados no CI (`RELEASES_ENABLED` inalterado).
- Preferência de checagem automática em Geral; releases continuam desabilitados no CI até ativação
  explícita. Os testes estão em Acceptance criteria.

### Updater: integração (§5.5)

- Updater: API GitHub de `8-six/tachiyomiJ2K`, parsing de releases/assets como
  `AppUpdateChecker`/`GithubRelease`; downloads para cache do app e instalação via
  PackageInstaller/notification; sem telemetria. Usa cliente OkHttp do app.

## Edge cases

- Releases desabilitados no CI até ativação explícita: o updater continua ativo nos builds, mas
  `RELEASES_ENABLED` não muda (acima).

## Acceptance criteria

- Testes usam MockWebServer com JSON de releases/assets e não baixam APK real (§4.13).
- O critério de saída da Fase F (updater) está em [quality-and-closing.md](quality-and-closing.md)
  (§11).

## Differences from J2K

- O repositório é o do fork (`8-six/tachiyomiJ2K`) e os assets preferem os nomes `tachi-` do `next`
  (acima).
- Demais divergências: `docs/references/j2k-divergences.md`.
