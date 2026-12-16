package eu.kanade.tachiyomi.core.backup

data class BackupRestoreReport(
    val restoredWorks: Int,
    val restoredCategories: Int,
    val restoredChapters: Int,
    val restoredHistoryEntries: Int,
    val restoredTracks: Int,
    val ignored: List<BackupIgnoredItem>,
    val restoredHighlights: Int = 0,
    val restoredMergedMembers: Int = 0,
    val restoredPreferences: Int = 0,
    val restoredSourcePreferences: Int = 0,
)
