package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryDetails
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.LibrarySource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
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
    fun `one picked online work can migrate`() {
        assertEquals(online, state.copy(selectedKeys = setOf(online)).migrationKey)
    }

    @Test
    fun `a local work, several works or none cannot`() {
        assertNull(state.copy(selectedKeys = setOf(local)).migrationKey)
        assertNull(state.copy(selectedKeys = setOf(online, local)).migrationKey)
        assertNull(state.migrationKey)
    }

    @Test
    fun `a pick whose work left the library cannot`() {
        assertNull(state.copy(selectedKeys = setOf(WorkKey(sourceId = 1L, path = "/gone"))).migrationKey)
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
