package eu.kanade.tachiyomi.core.data

data class RestoreSummary(
    val restoredWorks: Int,
    val restoredCategories: Int,
    val restoredChapters: Int,
    val restoredHistoryEntries: Int,
    val restoredTracks: Int,
    val ignored: List<RestoreIssue>,
    val restoredHighlights: Int = 0,
    val restoredMergedMembers: Int = 0,
)
