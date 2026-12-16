package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.feature.reader.shared.ReaderError

sealed interface NovelReaderEvent {
    data object Loading : NovelReaderEvent

    data class ChapterLoaded(
        val title: String,
        val chapterTitle: String,
        val text: String,
        val initialOffset: Long,
        val hasPreviousChapter: Boolean,
        val hasNextChapter: Boolean,
    ) : NovelReaderEvent

    data class LoadFailed(
        val error: ReaderError,
    ) : NovelReaderEvent

    data class OffsetShown(
        val offset: Long,
    ) : NovelReaderEvent

    data object EndReached : NovelReaderEvent

    data object ContentFitsViewport : NovelReaderEvent

    data object PauseRequested : NovelReaderEvent

    data object PreviousChapterRequested : NovelReaderEvent

    data object NextChapterRequested : NovelReaderEvent
}
