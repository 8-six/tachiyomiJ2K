---
id: modules-and-dependencies
type: spec
status: active
scope: repo
updated: 2026-12-18
---

# Módulos e dependências

Cobre o antigo §2.3 (Módulos e direção de dependência) e o §9.4 (Dependências novas, sem KSP/kapt).

## Behavior

### Módulos e direção de dependência (§2.3)

Módulos existentes permanecem. Módulos novos só são criados com código, seguindo `AGENTS.md`.

| Módulo novo           | Conteúdo                                                                                                           | Depende de                                                                                         |
| --------------------- | ------------------------------------------------------------------------------------------------------------------ | -------------------------------------------------------------------------------------------------- |
| `:core:preferences`   | Preferências tipadas, chaves J2K, preferências por fonte/plugin, backup de preferências                            | Android/SharedPreferences; não depende de `:core:common`                                           |
| `:core:ui`            | Componentes Compose compartilhados, capa/Coil, paleta de capa, estados vazios/erro/carregando, sheets, busca, tabs | `:core:designsystem`, `:core:domain`                                                               |
| `:core:novel`         | Documento de capítulo novel, parser, EPUB/local, busca textual, destaque/notas, exportação EPUB, estilos/fontes    | `:core:domain`, `:core:download`                                                                   |
| `:core:track`         | Clientes e OAuth dos nove trackers, sincronização, metadados, recomendações                                        | `:core:domain`, `:core:network`, `:core:preferences`                                               |
| `:feature:recents`    | Recentes, Histórico e Atualizações                                                                                 | `:core:preferences`, `:core:ui`, `:core:data`                                                      |
| `:feature:browse`     | Navegar, fonte, busca global, pastas locais                                                                        | `:core:ui`, `:core:extension`, `:core:domain`, `:source-api`, `:source-local`                      |
| `:feature:extensions` | Extensões, plugins LNReader, repositórios, instalação/remoção                                                      | `:core:ui`, `:core:extension`, `:core:preferences`                                                 |
| `:feature:downloads`  | Fila e ações de download                                                                                           | `:core:ui`, `:core:download`, `:core:data`                                                         |
| `:feature:tracking`   | Login de tracker, sheets e tela de tracking                                                                        | `:core:ui`, `:core:track`, `:core:preferences`, `:feature:webview`                                 |
| `:feature:settings`   | Configurações e subseções                                                                                          | `:core:ui`, `:core:preferences`, `:core:backup`, `:core:novel`, `:core:track`, `:feature:tracking` |
| `:feature:more`       | Mais, Sobre, Estatísticas                                                                                          | `:core:ui`, `:core:data`, `:updater`                                                               |
| `:updater`            | Verificação e instalação de atualização do app                                                                     | `:core:network`, `:core:preferences`                                                               |

- `:feature:*` só depende de outra `:feature:*` para UI compartilhada: `:feature:manga` e
  `:feature:settings` dependem de `:feature:tracking`, que depende de `:feature:webview`; `:app`
  compõe rotas e bindings.
- Módulo novo só entra em `settings.gradle.kts` quando tem código; remova o `.gitkeep` e atualize a
  tabela de `AGENTS.md` no mesmo commit.
- `:app` contém `AppGraph`, `MainActivity`, `MainViewModel`, widgets Glance, deep links, receptor de
  instalação/atualização e bindings de todas as features.
- Widgets Glance ficam em `app/src/main/kotlin/eu/kanade/tachiyomi/appwidget/`; não criam módulo
  próprio.
- O layout de pastas por feature segue `screens/`, `components/`, `overlays/`, `state/` do
  `AGENTS.md`.

### Dependências novas, sem KSP/kapt (§9.4)

| Dependência                                                    | Motivo                                               | Onde                          |
| -------------------------------------------------------------- | ---------------------------------------------------- | ----------------------------- |
| `io.coil-kt.coil3:coil-compose`, `coil-network-okhttp`         | carregar capas/imagens com cache e cancelamento      | `:core:ui`, features          |
| `androidx.palette:palette-ktx`                                 | cores dominantes da capa para tema do J2K            | `:core:ui`                    |
| `androidx.glance:glance-appwidget`                             | widget de atualizações do J2K                        | `:app`                        |
| `androidx.biometric:biometric`                                 | bloqueio biométrico/credencial do dispositivo        | `:app`/`:feature:settings`    |
| `dev.rikka.shizuku:api`, `dev.rikka.shizuku:provider` (13.1.5) | modo Shizuku de instalação                           | `:app`/`:core:extension`      |
| `androidx.browser:browser`                                     | Custom Tabs para links externos                      | features/`:core:ui`           |
| `androidx.compose.material:material-icons-extended`            | ícones M3; copiar também vetores customizados do J2K | `:core:designsystem`/features |
| `com.google.android.gms:play-services-oss-licenses`            | tela de licenças OSS do Sobre                        | `:feature:more`               |

- Já existem: Compose/M3/Nav3, WorkManager, OkHttp/DoH, kotlinx.serialization/protobuf, SQLDelight,
  Metro, Jsoup, junrar, quickjs-kt, Robolectric/Roborazzi/JUnit. A lista do que não entra está em
  Differences from J2K.

## Edge cases

- Um módulo sem código não entra em `settings.gradle.kts` (acima).
- `:feature:*` só depende de outra `:feature:*` para UI compartilhada (acima).

## Acceptance criteria

- A tabela de módulos de `AGENTS.md` muda no mesmo commit que cria um módulo (acima).

## Differences from J2K

### Bibliotecas excluídas (§9.4)

- Não adicionar Firebase, Conductor, Storio, Injekt, RxJava, MPAndroidChart, Unifile, AppCompat ou
  bibliotecas que exijam KSP/kapt; o locale do app usa APIs de plataforma (locales por app +
  configuration override em 29–32) em vez do AppCompatDelegate do J2K.
