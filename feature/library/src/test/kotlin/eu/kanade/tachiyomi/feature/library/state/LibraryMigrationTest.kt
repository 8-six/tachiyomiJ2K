package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryDetails
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.LibrarySource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LibraryMigrationTest {
    private val online = WorkKey(sourceId = 1L, path = "/frieren")
    private val local = WorkKey(sourceId = 0L, path = "/scans")
    private val state =
        LibraryUiState(
            isLoading = false,
            content =
                LibraryContentData(
                    entries = listOf(entry(online, isLocal = false), entry(local, isLocal = true)),
                ),
        )

    @Test
    fun `picked online works can migrate`() {
        assertEquals(listOf(online), state.copy(selectedKeys = setOf(online)).migrationKeys)
    }

    @Test
    fun `local works are skipped as J2K does`() {
        assertEquals(listOf(online), state.copy(selectedKeys = setOf(online, local)).migrationKeys)
        assertEquals(emptyList<WorkKey>(), state.copy(selectedKeys = setOf(local)).migrationKeys)
        assertEquals(emptyList<WorkKey>(), state.migrationKeys)
    }

    @Test
    fun `a pick whose work left the library cannot`() {
        val gone = WorkKey(sourceId = 1L, path = "/gone")

        assertEquals(emptyList<WorkKey>(), state.copy(selectedKeys = setOf(gone)).migrationKeys)
    }

    private fun entry(
        key: WorkKey,
        isLocal: Boolean,
    ): LibraryEntry =
        LibraryEntry(
            work = Work(key = key, title = key.path, kind = MediaKind.MANGA, isFavorite = true),
            chapters = emptyList(),
            details = LibraryDetails(source = LibrarySource(name = "Source", isLocal = isLocal)),
        )
}
