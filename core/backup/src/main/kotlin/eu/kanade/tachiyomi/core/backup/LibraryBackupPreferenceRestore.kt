package eu.kanade.tachiyomi.core.backup

internal class LibraryBackupPreferenceRestore(
    val restoredPreferences: Int,
    val restoredSourcePreferences: Int,
    val ignored: List<BackupIgnoredItem>,
    private val rollbackChanges: () -> Exception?,
) {
    fun rollback(): Exception? = rollbackChanges()
}
