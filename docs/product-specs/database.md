---
id: database
type: spec
status: active
scope: core/database
updated: 2026-12-18
---

# Banco SQLDelight

Cobre o antigo §9 (Dados, módulos e dependências) na parte §9.1 (Banco SQLDelight). As preferências
(§9.2) estão em [preferences.md](preferences.md), o backup (§9.3) em
[backup-restore.md](backup-restore.md) e as dependências (§9.4) em
[modules-and-dependencies.md](modules-and-dependencies.md).

## Behavior

### Banco SQLDelight (§9.1)

Próxima migração: `3.sqm` (schema atual v3 → v4), depois incrementais na ordem (`4.sqm`…). A
verificação de migrações do SQLDelight e testes de migração (`LibraryMigrationTest` ampliado) são
obrigatórios em toda mudança; o schema completo também precisa pós-migrar de v1/v2 para a versão
nova.

- **`work`:** adicionar `last_update INTEGER NOT NULL DEFAULT 0`, `initialized INTEGER AS
  kotlin.Boolean NOT NULL DEFAULT 0`, `hide_title INTEGER AS kotlin.Boolean NOT NULL DEFAULT 0`
  (mapeia `hideTitle`), `filtered_scanlators TEXT`, `scanlator_priority TEXT`, `smart_merge_mode
  INTEGER NOT NULL DEFAULT 0`, `preferred_tracker INTEGER NOT NULL DEFAULT 0`, `update_strategy
  INTEGER NOT NULL DEFAULT 0`, `memo TEXT NOT NULL DEFAULT '{}'`, `content_type_locked INTEGER AS
  kotlin.Boolean NOT NULL DEFAULT 0`. `kind` continua `MANGA`/`NOVEL` (mapeia `contentType` 0/1 do
  backup; `ContentType` do J2K é 0=mangá, 1=novel).
- **`chapter`:** adicionar `scanlator TEXT`, `bookmark_color INTEGER NOT NULL DEFAULT 0`,
  `blacklisted INTEGER AS kotlin.Boolean NOT NULL DEFAULT 0`, `date_fetch INTEGER NOT NULL DEFAULT
  0`, `date_upload INTEGER NOT NULL DEFAULT 0`, `pages_left INTEGER NOT NULL DEFAULT 0`,
  `chapter_number REAL`, `memo TEXT NOT NULL DEFAULT '{}'`. `position` continua o `last_page_read`
  do J2K (deslocamento de caracteres em novel); `bookmarked` continua `bookmark`; `source_order`
  continua `source_order`.
- **`category`:** adicionar `update_last_run INTEGER NOT NULL DEFAULT 0`; `parent_name` já existe
  (J2K usa `parent_id` no banco e `parentName` no backup; importar/exportar converte por nome) e
  `manga_sort`/`tracker_status`/`update_interval`/ `date_added`/`date_modified`/flags já existem;
  `kind` mapeia `content_type` das categorias.
- **Novas tabelas:**
  - `merged_member (id INTEGER PRIMARY KEY AUTOINCREMENT, merge_id INTEGER NOT NULL REFERENCES
    work(id) ON DELETE CASCADE, work_id INTEGER NOT NULL REFERENCES work(id) ON DELETE CASCADE,
    priority INTEGER NOT NULL DEFAULT 0, is_info INTEGER AS kotlin.Boolean NOT NULL DEFAULT 0,
    get_chapter_updates INTEGER AS kotlin.Boolean NOT NULL DEFAULT 1, UNIQUE(merge_id, work_id))`,
    índice por `work_id`.
  - `highlight (id INTEGER PRIMARY KEY AUTOINCREMENT, work_id INTEGER NOT NULL REFERENCES work(id)
    ON DELETE CASCADE, chapter_path TEXT NOT NULL, start INTEGER NOT NULL, end INTEGER NOT NULL,
    text TEXT NOT NULL, color INTEGER NOT NULL DEFAULT 0, note TEXT, date_created INTEGER NOT NULL
    DEFAULT 0, FOREIGN KEY(work_id, chapter_path) REFERENCES chapter(work_id, path) ON DELETE
    CASCADE)`; índices por `work_id` e `chapter_path`.
  - `novel_plugin_storage (plugin_id TEXT NOT NULL, key TEXT NOT NULL, value TEXT NOT NULL, expires
    INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(plugin_id, key))`.
  - `search_metadata (work_id INTEGER NOT NULL PRIMARY KEY REFERENCES work(id) ON DELETE CASCADE,
    uploader TEXT, extra TEXT NOT NULL, indexed_extra TEXT, extra_version INTEGER NOT NULL
    DEFAULT 0)`, índices por `uploader` e `indexed_extra`.
- Índices adicionais: histórico por `last_read DESC`; tracking por `work_id`; obras por
  `source_id,path` já existente.
- Repositórios em `:core:data` expõem operações atômicas para biblioteca, categorias, capítulos,
  histórico, tracking, merge, destaques, plugin storage, busca de obras, estatísticas e snapshots de
  backup. Nenhuma query SQL em features.

## Edge cases

- O schema completo pós-migra de v1/v2 para a versão nova, além de v3 → v4 (acima).
- Exclusão de obra apaga em cascata membros de merge, destaques e `search_metadata` (`ON DELETE
  CASCADE`, acima).

## Acceptance criteria

- Toda mudança de schema passa na verificação de migrações do SQLDelight e nos testes de migração
  (`LibraryMigrationTest` ampliado), acima; `verifyMainTachiDatabaseMigration` verde faz parte do
  critério de pronto global em [quality-and-closing.md](quality-and-closing.md) (§13.3).

## Differences from J2K

- O banco é SQLDelight (`tachi.db`), não o `tachiyomi.db` do J2K; o mapeamento de nomes de colunas
  (`position` = `last_page_read`, `bookmarked` = `bookmark`, `parent_name` em vez de `parent_id`)
  está acima.
- Demais divergências: `docs/references/j2k-divergences.md`.
