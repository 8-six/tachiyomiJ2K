---
id: backup-restore
type: spec
status: active
scope: core/backup
updated: 2026-12-18
---

# Backup, restauração e importação do banco legado

Cobre o antigo §6.5 (Preferências e backup), exceto o primeiro item, que está em
[preferences.md](preferences.md), e o §9.3 (Backup e formatos). A tela de backup em Configurações
está em [settings.md](settings.md) (§4.9) e o diálogo de importação legada em
[navigation-shell.md](navigation-shell.md) (§4.1).

## Behavior

### Formato protobuf (§6.5)

- Backup: protobuf J2K preservando os números de campo de `master`/`feat/novel-support`:
  - `Backup`: 1 `backupManga`, 2 `backupCategories`, 100 `backupBrokenSources`, 101 `backupSources`,
    104 `backupPreferences`, 105 `backupSourcePreferences`.
  - `BackupManga`: 1 `source`, 2 `url`, 3 `title`, 4 `artist`, 5 `author`, 6 `description`, 7
    `genre`, 8 `status`, 9 `thumbnailUrl`, 13 `dateAdded`, 14 `viewer`, 16 `chapters`, 17
    `categories`, 18 `tracking`, 100 `favorite`, 101 `chapterFlags`, 102 `brokenHistory`, 103
    `viewer_flags`, 104 `history`, 105 `updateStrategy`, 108 `excludedScanlators`, 112 `memo`, 602
    `customStatus`, 800 `customTitle`, 801 `customArtist`, 802 `customAuthor`, 804
    `customDescription`, 805 `customGenre`, 810 `mergedMembers`, 811 `scanlatorPriority`, 812
    `smartMergeMode`, 813 `preferredTracker`, 900 `contentType`, 901 `contentTypeLocked`, 902
    `highlights`.
  - `BackupChapter`: 1 `url`, 2 `name`, 3 `scanlator`, 4 `read`, 5 `bookmark`, 6 `lastPageRead`, 7
    `dateFetch`, 8 `dateUpload`, 9 `chapterNumber` (`Float`), 10 `sourceOrder`, 13 `memo`, 800
    `pagesLeft`, 801 `bookmarkColor`, 802 `blacklisted`.
  - `BackupCategory`: 1 `name`, 2 `order`, 100 `flags`, 800 `mangaSort`, 803 `parentName`, 804
    `trackerStatus`, 805 `updateInterval`, 806 `dateAdded`, 807 `dateModified`, 808 `contentType`.
  - `BackupTracking`: 1 `syncId`, 2 `libraryId`, 3 `mediaIdInt`, 4 `trackingUrl`, 5 `title`, 6
    `lastChapterRead`, 7 `totalChapters`, 8 `score`, 9 `status`, 10 `startedReadingDate`, 11
    `finishedReadingDate`, 12 `private`, 100 `mediaId`.
  - `BackupHistory`: 1 `url`, 2 `lastRead`, 3 `readDuration`; `BrokenBackupHistory`: 0 `url`, 1
    `lastRead`, 2 `readDuration`.
  - `BackupHighlight`: 1 `chapterUrl`, 2 `start`, 3 `end`, 4 `text`, 5 `color`, 6 `note`, 7
    `dateCreated`.
  - `BackupMergedMember`: 1 `source`, 2 `url`, 3 `title`, 4 `thumbnailUrl`, 5 `priority`, 6
    `isInfoManga`, 7 `getChapterUpdates`.
  - `BackupSource`: 1 `name`, 2 `sourceId`; `BrokenBackupSource`: 0 `name`, 1 `sourceId`;
    `BackupPreference`: 1 `key`, 2 `value` (valores tipados
    Int/Long/Float/String/Boolean/StringSet); `BackupSourcePreferences`: 1 `sourceKey`, 2 `prefs`.

### Arquivo, restauração e conversões (§6.5)

- Formato gzip `.tachibk`, nome `<applicationId>_yyyy-MM-dd_HH-mm.tachibk`
  (`Backup.getBackupFilename()`); a importação aceita `.tachibk`/`.proto.gz` com
  `Backup.filenameRegex` (prefixo do applicationId ou `tachiyomi`). Os casos ignorados no restore
  estão em Edge cases. Preserva as conversões do J2K: `library_sorting_mode` Int ↔ String
  (`LibrarySort`), chaves Long do Mihon para Int do J2K (`mihonLongToJ2kIntPreferenceKeys`) e
  `extension_installer` String ↔ Int (`PACKAGE_INSTALLER`/`SHIZUKU`/`PRIVATE`). Flags de backup
  (`BACKUP_ALL = 0x17F`) e restauração (`RESTORE_ALL = 0x1F`) de `BackupConst` e chaves de
  repositório (`extension_repos`, `extension_repo_metadata` em `EXTENSION_REPO_PREFERENCE_KEYS`)
  iguais ao J2K; prefs privadas (`__PRIVATE_`) só com o flag; storage de plugin/sessão
  WebView/cookies nunca entram.

### Backup automático (§6.5)

- Backup automático: grava em `<backup_directory>/automatic/`, com `Backup.getBackupFilename()`;
  antes de criar, lista arquivos que casam `Backup.filenameRegex`, ordena por nome decrescente,
  remove `drop(backup_slots - 1)` (default `backup_slots = 2`) e então cria o novo arquivo; backups
  manuais ficam fora de `automatic/` e não são removidos.

### Notificações e tarefas seguintes

- O backup criado oferece Compartilhar. A restauração mostra a obra atual (oculta quando o conteúdo
  das notificações é oculto) e oferece Parar, que desfaz tudo o que ela já tinha gravado.
- O resultado traz a duração, os itens restaurados e os ignorados; com itens ignorados, "Abrir
  registro" mostra `tachiyomi_restore.txt`, com o local e o motivo de cada um.
- Depois de restaurar as configurações do app, a verificação de extensões, a atualização da
  biblioteca e o backup automático são agendados de novo.
- Em aparelhos MIUI com a otimização desligada, um aviso aparece antes de criar ou restaurar.
- O esquema protobuf do arquivo tem uma página própria, com botão de copiar.

### Importação de banco legado (§6.5)

- Importação de banco legado: lê `tachiyomi.db` v29 (master) e v30 (novel-support) somente com
  SQLite aberto em leitura, mapeia para a versão atual de `tachi.db` (a partir da v4) em transação:
  obras/tipos/categorias/relações/capítulos (todos os campos relevantes), histórico, tracking,
  metadados customizados/capa, destaques (v30), membros de merge quando existirem; ignora
  entradas/tabelas desconhecidas com relatório; nunca modifica nem apaga `tachiyomi.db`; reexecutar
  é idempotente/relata conflitos. O banco novo usa `tachi.db` atual.

As tabelas legadas lidas estão em [overview.md](overview.md) (§13.2, Strings e dados legados).

### Backup e formatos (§9.3)

- `:core:backup` amplia os modelos protobuf para todos os campos de `Backup`, `BackupManga`,
  `BackupChapter`, `BackupCategory`, `BackupHistory`, `BackupTracking`,
  `BackupPreference`/`BackupSourcePreferences`, `BackupHighlight`, `BackupMergedMember`,
  `BackupSource` e valores tipados, preservando os `@ProtoNumber` listados em §6.5. Exportação gera
  `.tachibk` gzip; importação aceita `.tachibk`/`.proto.gz`, valida limites e produz
  `BackupRestoreReport`; backup schema/debug expõe formato e relatório. Backup automático grava em
  `<backup_directory>/automatic/` e retém `backup_slots` (default 2) ordenando por nome desc antes
  de criar o novo (§6.5). Sem criptografia extra além do formato J2K; o aviso de dados sensíveis
  permanece. Exportar/importar banco legado J2K é fluxo separado (§6.5).

## Edge cases

### Itens ignorados no restore (§6.5)

- Restore atômico por lotes com relatório de ignorados (`LegacyBackupDecoder`/`BackupRestoreReport`
  ampliados): fonte desconhecida, tipo inválido, duplicata, categoria inválida, histórico quebrado,
  tracking inválido.

Outros casos acima: backups manuais fora de `automatic/` nunca são removidos pela retenção; storage
de plugin, sessão WebView e cookies nunca entram no backup; reexecutar a importação legada é
idempotente e relata conflitos; tabelas e entradas desconhecidas do banco legado são ignoradas com
relatório.

## Acceptance criteria

- Um backup exportado pelo app novo restaura no app novo e no J2K; um backup do J2K restaura no app
  novo com relatório (princípios 3 e 4 de §1.2, em [overview.md](overview.md)).
- O critério de saída das Fases A (backup total, importador de banco v29/v30) e E
  (backup/restauração/automático) está em [quality-and-closing.md](quality-and-closing.md) (§11).

## Differences from J2K

- Sem criptografia extra além do formato J2K (§9.3, acima).
- A importação do banco legado `tachiyomi.db` não existe no J2K.
- Demais divergências: `docs/references/j2k-divergences.md`.
