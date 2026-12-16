package eu.kanade.tachiyomi.feature.reader.novel.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.feature.reader.shared.ReaderError

@Immutable
data class NovelReaderUiState(
    val isLoading: Boolean = true,
    val title: String = "",
    val chapterTitle: String = "",
    val text: String = "",
    val initialOffset: Long = 0L,
    val hasPreviousChapter: Boolean = false,
    val hasNextChapter: Boolean = false,
    val error: ReaderError? = null,
)

fun NovelReaderUiState.reduce(event: NovelReaderEvent): NovelReaderUiState =
    when (event) {
        NovelReaderEvent.Loading -> {
            copy(
                isLoading = true,
                error = null,
                text = "",
                initialOffset = 0L,
                hasPreviousChapter = false,
                hasNextChapter = false,
            )
        }

        is NovelReaderEvent.ChapterLoaded -> {
            copy(
                isLoading = false,
                error = null,
                title = event.title,
                chapterTitle = event.chapterTitle,
                text = event.text,
                initialOffset = event.initialOffset,
                hasPreviousChapter = event.hasPreviousChapter,
                hasNextChapter = event.hasNextChapter,
            )
        }

        is NovelReaderEvent.LoadFailed -> {
            copy(isLoading = false, error = event.error, text = "")
        }

        is NovelReaderEvent.OffsetShown -> {
            this
        }

        NovelReaderEvent.EndReached,
        NovelReaderEvent.ContentFitsViewport,
        NovelReaderEvent.PauseRequested,
        NovelReaderEvent.PreviousChapterRequested,
        NovelReaderEvent.NextChapterRequested,
        -> {
            this
        }
    }
