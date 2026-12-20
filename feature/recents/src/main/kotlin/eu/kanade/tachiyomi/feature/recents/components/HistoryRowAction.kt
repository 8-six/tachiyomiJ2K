package eu.kanade.tachiyomi.feature.recents.components

import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadAction

internal sealed interface HistoryRowAction {
    data object OpenWork : HistoryRowAction

    data class OpenChapter(
        val chapterPath: String,
    ) : HistoryRowAction

    data object Remove : HistoryRowAction

    data object Reset : HistoryRowAction

    data class ResetChapter(
        val chapterPath: String,
        val chapterTitle: String,
    ) : HistoryRowAction

    data object ToggleExpanded : HistoryRowAction

    data class Download(
        val chapterPath: String,
        val action: RecentsDownloadAction,
    ) : HistoryRowAction
}
