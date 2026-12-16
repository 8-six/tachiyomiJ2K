package eu.kanade.tachiyomi.core.backup

data class BackupDebugInfo(
    val format: String = Backup.FORMAT,
    val version: Int = Backup.VERSION,
    val backupFlags: Int = BackupConst.BACKUP_ALL,
    val restoreFlags: Int = BackupConst.RESTORE_ALL,
    val lastRestoreReport: BackupRestoreReport? = null,
    val schema: String = Backup.schema,
) {
    val report: BackupRestoreReport?
        get() = lastRestoreReport
}
