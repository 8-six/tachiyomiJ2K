# Preferências

Cobre o antigo §9.2 (Preferências) e o primeiro item do §6.5 (Preferências e backup), sobre
`:core:preferences`. O restante do §6.5 (backup) está em [backup-restore.md](backup-restore.md). A
tela de Configurações está em [settings.md](settings.md).

## Behavior

### Preferências tipadas

- `:core:preferences` expõe preferências tipadas (`Boolean/Int/Long/Float/String/StringSet`) com
  leitura síncrona, escrita atômica via `SharedPreferences`/equivalente e `Flow` de mudanças;
  chaves/defaults copiados de `PreferenceKeys.kt`/`PreferencesHelper.kt` (master + novel-support),
  incluindo chaves privadas `__PRIVATE_` e chaves de fonte/plugin
  `sourcePreferences(preferenceKey())`.

### Preferências

## Edge cases

- `novel_font` restaurada apontando para uma fonte importada ausente cai no fallback padrão, porque
  as fontes em `files/fonts` não entram no backup (acima).
- Preferências privadas (`__PRIVATE_`) só entram no backup com o flag privado (acima).
