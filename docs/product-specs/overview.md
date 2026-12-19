---
id: overview
type: spec
status: active
scope: repo
updated: 2026-12-18
---

# Visão geral do produto

Especificação: migração completa da UI e dos recursos do TachiyomiJ2K para o Tachi.

Este arquivo reúne as partes transversais do antigo `SPEC.md` (cabeçalho, contexto, produto,
catálogo, adiados e apêndice). As áreas de produto ficam nos outros arquivos de
`docs/product-specs/`, e [spec-index.md](spec-index.md) mapeia cada número de seção antigo (§N.N)
para o arquivo e o título novos. Referências a `SPEC.md` no texto abaixo passam a valer para este
conjunto de arquivos. Caminhos antigos citados no texto: `TODO.md` e `docs/continuation.md` viraram
o plano ativo em `docs/exec-plans/active/`; `docs/j2k-divergences.md` e `docs/performance.md` ficam
em `docs/references/`.

## Behavior

### Cabeçalho (§0)

- **Status:** em execução. A Fase A foi publicada em `next`; o andamento e a ordem das fases estão
  em `TODO.md` (fonte de verdade do progresso).
- **Data:** 2026-12-16.
- **Owner:** dono do repositório `8-six/tachiyomiJ2K` (branch `next`, projeto Tachi).
- **Como usar:** este arquivo é prescritivo. Um implementador sem acesso à conversa constrói cada
  tarefa a partir deste texto, de `AGENTS.md`, de `TODO.md` e do código de referência do J2K.
  Atualize a especificação no mesmo commit que mudar um comportamento, um nome ou um critério de
  aceite. Registre decisões e medições no journal local
  `.agents/docs/journals/2026-12-16__ui-migration-spec.md` ou em um journal novo da mesma pasta
  (pasta privada, não versionada; veja §0.1).
- **Histórico concluído:** as specs, changelogs e divergências do backend 00–07 e o TODO antigo
  ficam nos artefatos locais não versionados em `.agents/docs/done/SPEC_DONE.md` e
  `.agents/docs/done/TODO_DONE.md`; se não existirem no clone, use o histórico do Git, este SPEC e
  `TODO.md`.
- **Divergências canônicas:** `docs/j2k-divergences.md`. A numeração continua a partir do maior
  `D-xx` existente; não reutilize IDs. Trabalhos em paralelo reservam faixas distintas e reconciliam
  os IDs no merge.
- **Fontes J2K de referência:** remoto `https://github.com/8-six/tachiyomiJ2K` (`git clone
  https://github.com/8-six/tachiyomiJ2K.git`; o Tachi vive no branch `next`).
  - `master` em `0378bb1e7` (2026-12-13): app J2K estável
    (https://github.com/8-six/tachiyomiJ2K/tree/master).
  - `feat/novel-support` em `b4069e6d2` (2026-12-14): 25 commits com novel, plugins LNReader, leitor
    de texto e extras (https://github.com/8-six/tachiyomiJ2K/tree/feat/novel-support).
  - `feat/reader-foundation` em `ca4febbae`: ancestral de `next`; o backend já cobre 43 commits
    dessa branch, sem código pendente.
  - Use somente leitura na referência (`git show <branch>:<path>`, clone separado ou worktree
    `--detach`). Não altere nem faça checkout no worktree de referência durante o trabalho do
    `next`.
  - Onde `master` e `feat/novel-support` divergem em comportamento de novel, `feat/novel-support`
    vence. Fora de novel, `master` é a referência.

### Contexto para um agente novo em outra máquina (§0.1)

Esta seção permite retomar a migração sem o histórico de conversa do ambiente original.

- **Repositório e branch:** clone `https://github.com/8-six/tachiyomiJ2K.git` (HTTPS; use SSH se
  configurado) e trabalhe no branch `next`. O Tachi e o J2K de referência estão no mesmo remoto:
  `next` contém o projeto novo; `master` e `feat/novel-support` são a referência somente leitura
  (URLs e commits em §0). O `TODO.md` é a fonte de verdade do estado; não presuma que o `next`
  público já contenha as fatias ainda em andamento listadas nele.
- **Documentos e regras:** leia, nesta ordem, `AGENTS.md` (regras obrigatórias de arquitetura,
  estilo, subagents, commits, verificação e limites), este `SPEC.md`, `TODO.md`,
  `docs/continuation.md` (estado das frentes interrompidas e retomada), `docs/j2k-divergences.md` e
  as skills relevantes em `.agents/skills/`. `CHANGELOG.md` guarda o histórico curto de mudanças. A
  pasta `.agents/docs/` (journals, `done/` e notas privadas) é local, ignorada pelo Git e nunca deve
  ser commitada; no clone público ela pode não existir.
- **Ambiente de build:** JDK 21 (`JAVA_HOME`), Android SDK com compileSdk/targetSdk 37 e minSdk 29
  (`ANDROID_HOME` ou `local.properties` local, nunca commitado), Gradle wrapper do repositório e
  `GRADLE_USER_HOME`. Não use KSP/kapt, não inclua Firebase, não altere `RELEASES_ENABLED`, não
  porte Conductor/XML de layout/Injekt/Storio/RxJava e não use contas ou tokens reais. Todo segredo
  (keystore, propriedades de assinatura, tokens) fica fora do repositório.
- **Fluxo de trabalho:**
  1. Escolha uma tarefa de `TODO.md` respeitando `Needs`, status e prioridade por fase; crie um
     worktree/branch a partir de `origin/next` (`git worktree add ../tachi-next-<tarefa> -b
     <tipo>/<nome-curto> origin/next`). Um escritor por worktree; worktrees de outros agentes não
     são tocados.
  2. Leia as skills aplicáveis e implemente a fatia com testes direcionados. Para mudanças de
     código, um revisor de contexto limpo deve aprovar antes do commit; o orquestrador registra
     decisões, riscos e medições em `TODO.md`, `CHANGELOG.md`, `docs/j2k-divergences.md` e no
     journal local, se existir.
  3. Commits usam Conventional Commits (assunto imperativo, minúsculo, ≤72 caracteres, sem corpo),
     identidade `Mauricio Braz <165234226+8-six@users.noreply.github.com>`, sem `Co-authored-by`.
     Nunca commite `.agents/docs/`, `local.properties` ou segredos. Só faça push em `next` com o
     gate verde e autorização explícita do owner registrada em `TODO.md`/journal.
  4. Atualize `TODO.md` (status permitidos: `pendente`, `em execução`, `bloqueado`, `verificado`),
     `CHANGELOG.md` curto e `docs/j2k-divergences.md` (novo `D-xx`) na mesma entrega. Em paralelo,
     reserve faixas de IDs de divergência distintas e reconcilie-as no merge.
- **Comandos de verificação (raiz do repositório):**
  - Formatação e gate completo: `./gradlew ktlintFormat` e `./gradlew ktlintFormat quality unitTest`
    (use `--max-workers=3`; reduza se faltar memória).
  - Estabilidade Compose (comando separado, com relatórios habilitados): `./gradlew
    checkComposeStability -Ptachi.composeReports=true`.
  - APK debug: `./gradlew :app:assembleDebug`.
  - Testes/qualidade direcionados: `./gradlew :<módulo>:quality :<módulo>:unitTest`.
  - Baselines Roborazzi (quando houver mudança visual): `./gradlew :<módulo>:recordRoborazziDebug
    -Proborazzi.test.verify=false -Proborazzi.test.record=true` e depois rode `unitTest` com
    `roborazzi.test.verify=true`.
  - Markdown/config: `dprint check` (ou `dprint fmt`) e `./gradlew ktlintFormat`; hooks opcionais:
    `prek run --all-files`.
  - Validação em aparelho (tarefas de UI): siga o roteiro do `TODO.md`/journal no dispositivo
    designado; nunca use dados de conta real.
- **Estado nesta atualização (2026-12-16):** Fase A publicada em `next` (`d0e861f2c`); `next`
  recebeu a integração das fatias aprovadas B1/B2a (Biblioteca: domínio, estado e ViewModel) e
  C6a/C6b (motor/worker/notificações de Downloads), além da publicação de `SPEC.md`/`TODO.md` na
  raiz (`07fa143fa`). Os subagents de B2b (UI da Biblioteca), B4 (Recentes/Histórico/Atualizações) e
  C1 (`:core:novel`) foram interrompidos a pedido do owner em 2026-12-16; nenhum está ativo e as
  alterações não commitadas ficaram apenas nos worktrees locais da máquina original. Consulte
  `docs/continuation.md` para o estado exato, lacunas e próximos passos, e `TODO.md` para o estado
  atual e a próxima tarefa. O marco de cada fase só é publicado quando todas as tarefas com `Needs`
  e o `Done when` do marco estiverem verdes.

### Usuário e objetivo (§1.1)

- **Usuário:** quem já usa o TachiyomiJ2K/Tachi para ler mangá e novel de extensões Tachiyomi,
  plugins LNReader, arquivos locais e capítulos baixados, em telefone ou tablet Android.
- **Objetivo:** entregar a paridade funcional completa com `master` mais o código já implementado em
  `feat/novel-support`, mantendo a identidade, a arquitetura e o toolchain do branch `next`. A UI
  reproduz as ideias, os fluxos e a organização do J2K com componentes Material 3 e Compose; o
  backend existente é reaproveitado e estendido onde necessário.
- **Escopo entregue ao final:** Biblioteca, Recentes/Atualizações/Histórico, Detalhes, leitores de
  mangá e novel, Navegar (fontes, busca global, extensões, plugins, pastas locais via SAF,
  repositórios), Downloads e exportação EPUB, Migração completa e merge de fontes, Configurações,
  backup/restauração total, nove trackers, segurança/bloqueio, WebView, Estatísticas, Mais/Sobre,
  widgets, atalhos, updater in-app e telas de debug/avançado.

### Ambiente suportado (§1.3)

- O mesmo do `AGENTS.md`: minSdk 29, compileSdk 37, targetSdk 37, Kotlin 2.5, JDK 21, Compose/M3,
  Navigation 3, Metro, SQLDelight. Builds: debug `eu.kanade.tachiyomi.debug`, nightly
  `eu.kanade.tachiyomi.nightly`, release `eu.kanade.tachiyomi`; assinatura e updater seguem o
  repositório do fork (§5.5). O nome visível continua **Tachi**.
- Idiomas: inglês em `values/strings.xml` e português do Brasil em `values-pt-rBR/strings.xml`. Os
  outros 73 locales do J2K não entram nesta migração. Strings existentes do J2K são copiadas com o
  texto original; strings novas entram em inglês e pt-BR.
- Formatos: telefone retrato/paisagem, tablet com trilho lateral, font scale 1,3 e 2,0, tema claro,
  escuro e AMOLED, barra de navegação do sistema. Leitores respeitam rotação e redução de animação
  do sistema.

### Catálogo de recursos (§7)

Tabela de rastreabilidade; cada recurso é detalhado em §4–§6 e implementado pelas tarefas do
`.agents/docs/TODO.md` (§8).

| Recurso                                                        | Referência J2K                                           | Requisito principal | Fase       |
| -------------------------------------------------------------- | -------------------------------------------------------- | ------------------- | ---------- |
| Shell, navegação, aba Novel, importação legada                 | `ui/main`, `ui/library/NovelLibraryController`           | §2, §4.1            | A          |
| Biblioteca grade/lista, filtros, categorias, badges, drag/bulk | `ui/library/*`                                           | §4.2, §6.1          | B          |
| Recentes/Histórico/Atualizações + update worker                | `ui/recents/*`, `data/library/*`                         | §4.3, §6.1          | B          |
| Detalhes de obra, capítulos, sugestões, edição/capa            | `ui/manga/*`, `ui/category/*`                            | §4.4                | C          |
| Leitor mangá completo                                          | `ui/reader/*`, `data/preference/*`                       | §4.5.1, §6.2        | C          |
| Leitor novel nativo + EPUB local + exportação                  | `feat/novel-support:ui/reader/novel/*`, `novel/*`        | §4.5.2, §6.2, §6.3  | C          |
| Downloads e exportação EPUB                                    | `ui/download/*`, `data/download/*`, `NovelEpub*`         | §4.8, §6.3          | C          |
| Navegar, busca global, filtros, pastas SAF, settings de fonte  | `ui/source/*`, `sourceLocal`                             | §4.6, §5.1          | D          |
| Extensões/plugins/repos/Shizuku                                | `ui/extension/*`, `ui/source/browse/repos/*`             | §4.7, §5.1–5.3      | D          |
| Migração completa + merge (`MergedSource`)                     | `ui/migration/*`, `source/online/all/MergedSource.kt`    | §4.4, §6.4          | D          |
| WebView/login/Cloudflare sessão                                | `ui/webview/*`, `NovelWebSession`                        | §4.12, §5.3         | D          |
| Configurações completas + busca + debug                        | `ui/setting/*`                                           | §4.9                | E          |
| Backup/restauração e automático                                | `data/backup/*`                                          | §4.9, §6.5          | A/E        |
| Bloqueio biométrico/segurança/incógnito                        | `ui/security/*`, `pref_*`                                | §4.9, §6.6          | E          |
| Nove trackers + tracking UI                                    | `data/track/*`, `ui/manga/track/*`, `ui/setting/track/*` | §4.10, §5.4, §6.5   | E          |
| Mais/Sobre/Estatísticas                                        | `ui/more/*`, `ui/more/stats/*`                           | §4.11               | F          |
| Widgets, atalhos, deep links                                   | `appwidget/*`, `MangaShortcutManager`                    | §4.14, §6.7         | F          |
| Updater in-app                                                 | `data/updater/*`                                         | §4.13, §5.5         | F          |
| Acessibilidade, desempenho e baseline                          | regras `AGENTS.md`, `docs/performance.md`                | §10                 | contínua/F |

### Mapa de arquivos J2K de referência (§13.1)

- **Master:**
  `app/src/main/java/eu/kanade/tachiyomi/ui/{library,recents,manga,reader,source,extension,download,migration,more,setting,security,webview}/*`,
  `data/{preference,backup,database,track,download,library,updater,cache}/*`,
  `app/src/main/res/layout|menu|xml|values/*`, `app/src/main/java/eu/kanade/tachiyomi/source/*`,
  `app/src/main/java/eu/kanade/tachiyomi/extension/*`.
- **Novel-support:** adiciona `novel/{document,epub,highlight,plugin,runtime,text}/*`,
  `ui/reader/novel/*`, `ui/library/NovelLibraryController.kt`, `ui/source/ContentTypeFilterItem.kt`,
  `ui/webview/NovelWebSession.kt`, `data/backup/models/BackupHighlight.kt`,
  `data/database/tables/{HighlightTable,NovelPluginStorageTable}.kt`, `docs/novel-support-plan.md` e
  `docs/novel-extensions-plan.md` (plano futuro não implementado), além das alterações de
  `LibraryController`, `MangaDetailsController`, trackers e strings.
- **Backend já entregue:** `.agents/docs/done/SPEC_DONE.md` e código atual dos módulos `core/*`,
  `feature/*`, `source-*`, `app/src/main/kotlin/eu/kanade/tachiyomi/data/*`; não reimplementar
  leitura offline/cache/prefetch/plugins sem necessidade.

### Strings e dados legados (§13.2)

- Copiar textos J2K usados em cada tela de `master:app/src/main/res/values/strings.xml` e
  `feat/novel-support:app/src/main/res/values/strings.xml` para `values/strings.xml`; copiar as
  traduções correspondentes de `values-pt-rBR/strings.xml` do J2K; manter strings existentes do
  `next` usadas por backend/notificações. Conflito de nome com texto diferente: a tela migrada usa a
  chave/texto J2K, e a chave antiga do `next` é mantida com prefixo próprio se ainda usada.
- Preferências: copiar nomes/defaults de
  `master:data/preference/{PreferenceKeys.kt,PreferencesHelper.kt}` e `feat/novel-support`
  (incluindo chaves inline `novel_*`, `recents_content_type`, `novels_tab`, `novel_plugin_repos`,
  `extension_repos`, `disabled_repos`, `extension_repo_metadata`, `app_language`, etc.). Conversões
  de backup do J2K: `library_sorting_mode` int ↔ string serializada, chaves Long do Mihon para Int
  do J2K e `extension_installer` String ↔ Int.
- Banco legado: `tachiyomi.db` v29/v30; tabelas `mangas`, `chapters`, `categories`,
  `mangas_categories`, `history`, `manga_sync`, `merged_manga`, `highlights` (v30),
  `novel_plugin_storage` (v30), `search_metadata`. A importação mapeia os campos usados pelo app
  novo e relata o restante como ignorado; IDs de fonte e URLs são preservados.

## Edge cases

### Perguntas abertas (§12.2)

Nenhuma pergunta bloqueante restante após as rodadas de grilling de 2026-12-16. A execução só começa
após a aprovação explícita deste `SPEC.md` e do `.agents/docs/TODO.md` pelo owner; qualquer mudança
de comportamento durante a implementação volta ao owner antes de virar decisão, e dúvidas locais
seguem `AGENTS.md` e os skills.

## Acceptance criteria

### Princípios testáveis (§1.2)

1. **Paridade de comportamento:** toda tela e todo fluxo listado em §4, §5, §6 e §7 existe, usa os
   textos migrados do J2K e cumpre o critério de aceite da fase. Diferenças de UI claras do J2K são
   corrigidas e registradas em `docs/j2k-divergences.md`.
2. **Arquitetura única do `next`:** código novo usa Compose, Material 3, Navigation 3, Metro,
   SQLDelight, coroutines e Flux/StateFlow. Não entra código novo com XML de layout, Conductor,
   Injekt, Storio ou RxJava. Views customizadas existem apenas atrás de `AndroidView`/Canvas em
   componentes Kotlin próprios quando a fidelidade ou o desempenho exigirem (§3.3).
3. **Dados preservados:** importar backup ou banco legado não altera nem apaga o arquivo de origem;
   a escrita no banco novo roda em transação; entradas inválidas geram relatório de itens ignorados,
   nunca falha silenciosa.
4. **Compatibilidade de chaves e backup:** as chaves de preferência e os números de campo protobuf
   do J2K são preservados. Um backup exportado pelo app novo restaura no app novo e no J2K; um
   backup do J2K restaura no app novo com relatório.
5. **Sem telemetria Firebase:** Analytics e Crashlytics ficam fora do app. Logs locais e telas de
   debug continuam.
6. **Validação em aparelho:** toda tarefa que altera UI ou comportamento de leitor é validada no
   Moto G53 antes do commit, com evidência no journal; nenhum teste usa conta, token ou dado real de
   usuário.

Os critérios de saída por fase e o critério de pronto global estão em
[quality-and-closing.md](quality-and-closing.md) (§11, §13.3).

## Differences from J2K

### Não-objetivos (§1.4)

- Firebase Analytics e Crashlytics (excluídos por decisão do owner).
- Fases futuras ainda não implementadas de `feat/novel-support:docs/novel-extensions-plan.md`
  (perfil CSS avançado de plugins, editor de CSS/JS/regras do usuário, recursos offline futuros e
  acessibilidade planejada) — ver §12.
- Traduções para os 73 locales além de inglês e pt-BR.
- Habilitar releases (`RELEASES_ENABLED`) ou publicar artefatos; o fluxo de CI e assinatura
  existente não muda.
- Portar mecanismos internos do J2K substituídos pelo `next`: Conductor, XML de layout, Storio,
  Injekt, RxJava, UniFile.

### Adiado (§12.1)

- Firebase Analytics/Crashlytics (excluído).
- Fases futuras de `feat/novel-support:docs/novel-extensions-plan.md` (perfil CSS avançado, editor
  de CSS/JS/regras do usuário, fases de recursos offline/a11y ainda não codificadas na branch) —
  registrar como spec futura se o owner pedir.
- Traduções para os outros 73 locales; apenas inglês e pt-BR.
- Validação real com contas de tracker/Cloudflare e aparelho A54: opcional; testes automatizados
  usam fixtures e servidores falsos. Ativar releases/CI de release fica fora desta migração.
- Fontes externas/arquivos de exemplo privados: usar fixtures sintéticos e fontes/plugins públicos;
  nunca dados reais.

Cada divergência pontual de comportamento tem uma entrada `D-xx` em
`docs/references/j2k-divergences.md`.
