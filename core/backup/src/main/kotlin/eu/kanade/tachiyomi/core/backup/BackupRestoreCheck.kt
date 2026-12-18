package eu.kanade.tachiyomi.core.backup

/** What the restore dialog lists before the user confirms, as J2K's `BackupFileValidator.Results`. */
data class BackupRestoreCheck(
    val missingSources: List<String> = emptyList(),
    val missingTrackers: List<String> = emptyList(),
)
