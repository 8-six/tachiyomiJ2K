# Segurança, bloqueio e privacidade

Cobre o antigo §6.6 (Segurança e bloqueio) e o §10 (Requisitos transversais) na parte §10.1
(Segurança e privacidade). As opções em Configurações → Segurança e privacidade estão em
[settings.md](settings.md); o incógnito na sessão de leitura em
[reading-session.md](reading-session.md).

## Behavior

### Segurança e bloqueio

- `use_biometrics` + `lock_after`: `BiometricPrompt` aceita `BIOMETRIC_WEAK` ou `DEVICE_CREDENTIAL`,
  como `SecureActivityDelegate`/`AuthenticatorUtil` do J2K; sem biometria/credencial cadastrada
  mostra orientação; bloqueio aplica sobre o grafo de navegação sem perder a tela/posição e restaura
  a rota atual ao desbloquear.
- `secure_screen_v2` (`Values.SecureScreenMode`: ALWAYS, INCOGNITO, NEVER) usa `FLAG_SECURE`
  conforme o J2K; `hide_notification_content` esconde conteúdo em notificações quando bloqueado;
  `last_unlock` decide o tempo ocioso de `lock_after`.
- Incógnito global/por extensão: comportamento em [reading-session.md](reading-session.md);
  cookies/sessões WebView ficam isolados e limpáveis, nunca entram em backup ou log.

### Segurança e privacidade

## Edge cases

- Aparelho sem biometria ou credencial cadastrada: mostra orientação (acima).
- Desbloqueio restaura a rota atual sem perder tela ou posição (acima).
