# Updater

Cobre o antigo §4.13 (Updater, `:updater`) e a parte de updater do §5.5 (Updater e rede). A rede
geral do §5.5 está em [network.md](network.md).

## Behavior

### Updater

- Porta `AppUpdateChecker`/`GithubRelease`/`AppDownloadInstallJob` como no J2K: `GITHUB_REPO =
  "8-six/tachiyomiJ2K"`, canais estável/nightly/beta (`check_for_nightly`/`check_for_betas`, release
  nightly e compare de commits), asset por ABI/universal (preferindo nomes `tachi-` do `next` quando
  existirem), diálogo com versão/notas e ações Baixar/Instalar/Ignorar; baixa com
  progresso/notificação, verifica e abre a instalação. `INCLUDE_UPDATER` fica ativo nos builds do
  app; os workflows de release/nightly continuam desligados no CI (`RELEASES_ENABLED` inalterado).
- Preferência de checagem automática em Geral; releases continuam desabilitados no CI até ativação
  explícita. Os testes estão em Acceptance criteria.

### Updater: integração

## Edge cases

- Releases desabilitados no CI até ativação explícita: o updater continua ativo nos builds, mas
  `RELEASES_ENABLED` não muda (acima).
