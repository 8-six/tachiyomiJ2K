package eu.kanade.tachiyomi.core.backup

data class BackupRestoreReport(
    val restoredWorks: Int,
    val restoredCategories: Int,
    val restoredChapters: Int,
    val restoredHistoryEntries: Int,
    val restoredTracks: Int,
    val ignored: List<BackupIgnoredItem>,
)
