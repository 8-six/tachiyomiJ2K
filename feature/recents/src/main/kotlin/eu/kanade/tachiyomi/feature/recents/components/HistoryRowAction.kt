package eu.kanade.tachiyomi.feature.recents.components

internal sealed interface HistoryRowAction {
    data object OpenWork : HistoryRowAction

    data class OpenChapter(
        val chapterPath: String,
    ) : HistoryRowAction

    data object Remove : HistoryRowAction

    data object ToggleExpanded : HistoryRowAction
}
