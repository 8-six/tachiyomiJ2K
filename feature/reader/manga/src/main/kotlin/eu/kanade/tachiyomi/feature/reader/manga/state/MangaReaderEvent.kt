package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.ui.graphics.ImageBitmap
import eu.kanade.tachiyomi.feature.reader.shared.ReaderError

sealed interface MangaReaderEvent {
    data object Loading : MangaReaderEvent

    data class ChapterLoaded(
        val title: String,
        val chapterTitle: String,
        val pages: List<String>,
        val page: Int,
        val hasPreviousChapter: Boolean,
        val hasNextChapter: Boolean,
    ) : MangaReaderEvent

    data class PageLoaded(
        val index: Int,
        val bitmap: ImageBitmap,
    ) : MangaReaderEvent

    data class LoadFailed(
        val error: ReaderError,
    ) : MangaReaderEvent

    data class PageShown(
        val index: Int,
    ) : MangaReaderEvent

    data class PagePrefetchRequested(
        val index: Int,
    ) : MangaReaderEvent

    data object PauseRequested : MangaReaderEvent

    data object PreviousChapterRequested : MangaReaderEvent

    data object NextChapterRequested : MangaReaderEvent
}
