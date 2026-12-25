package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChapterItem
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChaptersSheet

/** The sheet open over the reader: the chapter list or the settings. */
@Composable
internal fun MangaReaderSheets(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
) {
    if (state.isChapterListVisible) MangaReaderChapters(state = state, onEvent = onEvent)

    if (state.isSettingsSheetVisible) {
        MangaReaderSettingsSheet(
            viewerFlags = state.viewerFlags,
            settings = state.settings,
            lutProblem = state.lutProblem,
            onEvent = onEvent,
        )
    }
}

@Composable
private fun MangaReaderChapters(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
) {
    ReaderChaptersSheet(
        chapters = remember(state.chapterList) { state.chapterList.map { chapter -> chapter.toReaderItem() } },
        currentPath = state.currentChapterPath,
        onPick = { path -> onEvent(MangaReaderEvent.ChapterPicked(path)) },
        onBookmark = { path, color ->
            onEvent(
                if (color == null) {
                    MangaReaderEvent.ChapterBookmarkToggled(path)
                } else {
                    MangaReaderEvent.ChapterBookmarkColored(path = path, color = color)
                },
            )
        },
        onDismiss = { onEvent(MangaReaderEvent.ChapterListVisibilityChanged(isVisible = false)) },
    )
}

private fun Chapter.toReaderItem(): ReaderChapterItem =
    ReaderChapterItem(
        path = path,
        title = title,
        scanlator = scanlator,
        dateUpload = dateUpload,
        isRead = isRead,
        isBookmarked = isBookmarked,
        bookmarkColor = bookmarkColor,
    )
