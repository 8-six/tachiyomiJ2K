package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class EntryUiStateTest {
    private val work =
        Work(
            key = WorkKey(sourceId = 1L, path = "/w"),
            title = "Blue Period",
            kind = MediaKind.MANGA,
            isFavorite = true,
        )
    private val newest = chapter(path = "/3", title = "Chapter 3", sourceOrder = 0L)
    private val middle = chapter(path = "/2", title = "Chapter 2", sourceOrder = 1L, isRead = true)
    private val oldest =
        chapter(path = "/1", title = "Chapter 1", sourceOrder = 2L, position = ReadingPosition.Page(4))

    @Test
    fun `loaded entry lists the newest chapter first with its progress`() {
        val state =
            EntryUiState()
                .reduce(EntryEvent.Loaded(WorkChapters(work = work, chapters = listOf(middle, newest, oldest))))

        assertEquals(
            EntryUiState(
                isLoading = false,
                title = "Blue Period",
                kind = MediaKind.MANGA,
                chapters =
                    listOf(
                        EntryChapterRow(path = "/3", title = "Chapter 3", isRead = false, position = 0),
                        EntryChapterRow(path = "/2", title = "Chapter 2", isRead = true, position = 0),
                        EntryChapterRow(path = "/1", title = "Chapter 1", isRead = false, position = 4),
                    ),
            ),
            state,
        )
    }

    @Test
    fun `missing entry and resume events update the state`() {
        val loaded =
            EntryUiState().reduce(EntryEvent.Loaded(WorkChapters(work = work, chapters = listOf(newest))))

        assertEquals(EntryUiState(isLoading = false, isMissing = true), loaded.reduce(EntryEvent.Missing))
        assertEquals(loaded, loaded.reduce(EntryEvent.Resumed))
        assertEquals(EntryUiState(), EntryUiState().reduce(EntryEvent.Resumed))
    }

    private fun chapter(
        path: String,
        title: String,
        sourceOrder: Long,
        isRead: Boolean = false,
        position: ReadingPosition = ReadingPosition.Page(0),
    ): Chapter =
        Chapter(
            path = path,
            title = title,
            sourceOrder = sourceOrder,
            position = position,
            isRead = isRead,
            isBookmarked = false,
        )
}
