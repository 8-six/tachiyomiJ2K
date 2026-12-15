package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import eu.kanade.tachiyomi.feature.reader.shared.ReaderError

@Immutable
data class MangaReaderUiState(
    val isLoading: Boolean = true,
    val title: String = "",
    val chapterTitle: String = "",
    val pages: List<String> = emptyList(),
    val bitmap: ImageBitmap? = null,
    val currentPage: Int = 0,
    val hasPreviousChapter: Boolean = false,
    val hasNextChapter: Boolean = false,
    val error: ReaderError? = null,
)

fun MangaReaderUiState.reduce(event: MangaReaderEvent): MangaReaderUiState =
    when (event) {
        MangaReaderEvent.Loading -> {
            copy(
                isLoading = true,
                error = null,
                pages = emptyList(),
                bitmap = null,
                currentPage = 0,
                hasPreviousChapter = false,
                hasNextChapter = false,
            )
        }

        is MangaReaderEvent.ChapterLoaded -> {
            copy(
                isLoading = false,
                error = null,
                title = event.title,
                chapterTitle = event.chapterTitle,
                pages = event.pages,
                bitmap = null,
                currentPage = event.page,
                hasPreviousChapter = event.hasPreviousChapter,
                hasNextChapter = event.hasNextChapter,
            )
        }

        is MangaReaderEvent.PageLoaded -> {
            if (event.index == currentPage) copy(bitmap = event.bitmap) else this
        }

        is MangaReaderEvent.LoadFailed -> {
            copy(isLoading = false, error = event.error, pages = emptyList(), bitmap = null)
        }

        is MangaReaderEvent.PageShown -> {
            if (pages.isEmpty()) {
                this
            } else {
                val page = event.index.coerceIn(minimumValue = 0, maximumValue = pages.lastIndex)

                if (page == currentPage) this else copy(currentPage = page, bitmap = null)
            }
        }

        is MangaReaderEvent.PagePrefetchRequested,
        MangaReaderEvent.PauseRequested,
        MangaReaderEvent.PreviousChapterRequested,
        MangaReaderEvent.NextChapterRequested,
        -> {
            this
        }
    }
