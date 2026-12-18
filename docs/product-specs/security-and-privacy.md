---
id: security-and-privacy
type: spec
status: active
scope: repo
updated: 2026-12-18
---

# Segurança, bloqueio e privacidade

Cobre o antigo §6.6 (Segurança e bloqueio) e o §10 (Requisitos transversais) na parte §10.1
(Segurança e privacidade). As opções em Configurações → Segurança e privacidade estão em
[settings.md](settings.md) (§4.9); o incógnito na sessão de leitura em
[reading-session.md](reading-session.md) (§6.2).

## Behavior

### Segurança e bloqueio (§6.6)

- `use_biometrics` + `lock_after`: `BiometricPrompt` aceita `BIOMETRIC_WEAK` ou `DEVICE_CREDENTIAL`,
  como `SecureActivityDelegate`/`AuthenticatorUtil` do J2K; sem biometria/credencial cadastrada
  mostra orientação; bloqueio aplica sobre o grafo de navegação sem perder a tela/posição e restaura
  a rota atual ao desbloquear.
- `secure_screen_v2` (`Values.SecureScreenMode`: ALWAYS, INCOGNITO, NEVER) usa `FLAG_SECURE`
  conforme o J2K; `hide_notification_content` esconde conteúdo em notificações quando bloqueado;
  `last_unlock` decide o tempo ocioso de `lock_after`.
- Incógnito global/por extensão: comportamento em §6.2; cookies/sessões WebView ficam isolados e
  limpáveis, nunca entram em backup ou log.

### Segurança e privacidade (§10.1)

- Nunca logar tokens, cookies, senhas, URLs com credenciais ou conteúdo de backup privado.
  Preferências privadas e tokens de tracker ficam no armazenamento privado do app; WebView limpa
  dados sob demanda nas configurações.
- Importação de arquivo/DB usa leitura limitada/validada; nada fora do diretório do app é apagado;
  backup/DB legado são somente leitura. Downloads escrevem apenas em `DownloadStorage` válido (File
  interno ou árvore SAF autorizada).
- WebView só captura cookies/sessão para origem autorizada; links externos pedem confirmação quando
  o J2K pede; deep links validam parâmetros antes de abrir rotas/leitores.
- Permissões: sem `MANAGE_EXTERNAL_STORAGE`, sem telemetria; usar SAF para pastas
  locais/download/backup, POST_NOTIFICATIONS para notificações, biometria para lock,
  INTERNET/ACCESS_NETWORK_STATE já existentes.

## Edge cases

- Aparelho sem biometria ou credencial cadastrada: mostra orientação (acima).
- Desbloqueio restaura a rota atual sem perder tela ou posição (acima).

## Acceptance criteria

O critério de saída da Fase E (bloqueio/incógnito; aparelho cobre lock) está em
[quality-and-closing.md](quality-and-closing.md) (§11).

## Differences from J2K

- Sem telemetria e sem `MANAGE_EXTERNAL_STORAGE` (acima); Firebase Analytics e Crashlytics ficam
  fora ([overview.md](overview.md), §1.4).
- Demais divergências: `docs/references/j2k-divergences.md`.
