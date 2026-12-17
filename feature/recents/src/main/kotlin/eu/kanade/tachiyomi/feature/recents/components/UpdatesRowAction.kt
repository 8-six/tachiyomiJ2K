package eu.kanade.tachiyomi.feature.recents.components

internal sealed interface UpdatesRowAction {
    data object OpenWork : UpdatesRowAction

    data class OpenChapter(
        val chapterPath: String,
    ) : UpdatesRowAction

    data object ToggleExpanded : UpdatesRowAction
}
