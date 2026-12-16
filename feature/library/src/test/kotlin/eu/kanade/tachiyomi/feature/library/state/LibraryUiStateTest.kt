package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LibraryUiStateTest {
    private val row =
        LibraryRow(
            key = WorkKey(sourceId = 1L, path = "/a"),
            title = "A",
            kind = MediaKind.MANGA,
            readCount = 1,
            totalCount = 2,
        )

    @Test
    fun `loaded entries end the loading state`() {
        val state = LibraryUiState().reduce(LibraryEvent.EntriesLoaded(listOf(row)))

        assertEquals(LibraryUiState(isLoading = false, rows = listOf(row)), state)
    }

    @Test
    fun `resuming keeps loading and rows unchanged`() {
        val loading = LibraryUiState()
        val loaded = loading.reduce(LibraryEvent.EntriesLoaded(listOf(row)))

        val resumedLoading = loading.reduce(LibraryEvent.Resumed)
        val resumedLoaded = loaded.reduce(LibraryEvent.Resumed)

        assertEquals(loading, resumedLoading)
        assertEquals(loaded, resumedLoaded)
    }

    @Test
    fun `an import runs until it finishes and the result stays until dismissed`() {
        val done = LibraryImportStatus.Done(works = 1, chapters = 2, skipped = 0)
        val running = LibraryUiState().reduce(LibraryEvent.ImportPicked("content://x"))
        val finished = running.reduce(LibraryEvent.ImportFinished(done))

        assertEquals(LibraryImportStatus.Running, running.importStatus)
        assertEquals(done, finished.importStatus)
        assertEquals(LibraryImportStatus.Idle, finished.reduce(LibraryEvent.ImportStatusDismissed).importStatus)
    }
}
