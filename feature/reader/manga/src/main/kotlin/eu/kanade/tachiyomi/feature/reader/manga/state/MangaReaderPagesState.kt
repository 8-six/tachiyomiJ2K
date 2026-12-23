package eu.kanade.tachiyomi.feature.reader.manga.state

/**
 * What the pages draw from, without what only the bars, sheets and overlays show, so a change of those leaves the
 * pages as they are.
 */
internal fun MangaReaderUiState.forPages(): MangaReaderUiState =
    copy(
        flash = null,
        flashCount = 0,
        chapterList = emptyList(),
        isChapterListVisible = false,
        isSettingsSheetVisible = false,
        lutProblem = null,
        pageActions = PageActionsState(),
    )
