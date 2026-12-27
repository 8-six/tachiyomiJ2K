package eu.kanade.tachiyomi.feature.recents.components

import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction

internal sealed interface UpdatesRowAction {
    data object OpenWork : UpdatesRowAction

    data class OpenChapter(
        val chapterPath: String,
    ) : UpdatesRowAction

    data object ToggleExpanded : UpdatesRowAction

    data class Download(
        val chapterPath: String,
        val action: ChapterDownloadAction,
    ) : UpdatesRowAction
}
