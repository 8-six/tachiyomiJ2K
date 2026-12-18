package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.TrackingRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.feature.manga.state.FakeSuggestionSearch.Companion.suggestion
import eu.kanade.tachiyomi.feature.manga.state.FakeTrackerSuggestions.Companion.recommendation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class EntryLibraryIndexTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val index =
        EntryLibraryIndex(
            keys = setOf(WorkKey(sourceId = 1L, path = "/a")),
            titles = setOf("kiminitodoke"),
            mediaIds = mapOf(2 to setOf(42L)),
        )

    @Test
    fun `a source's work is in the library by its key alone`() {
        assertTrue(index.holds(suggestion("/a")))
        assertFalse(index.holds(suggestion("/a", sourceId = 2L)))
        assertFalse(index.holds(suggestion("/b")))
    }

    @Test
    fun `a tracker's entry is in the library by that tracker's id or by its title`() {
        assertTrue(index.holds(recommendation("Unknown", trackerId = 2, mediaId = 42L)))
        assertFalse(index.holds(recommendation("Unknown", trackerId = 1, mediaId = 42L)))
        assertTrue(index.holds(recommendation("Kimi ni Todoke!", trackerId = 1, mediaId = 7L)))
        assertFalse(index.holds(recommendation("Kimi ni Todoke 2", trackerId = 1, mediaId = 7L)))
    }

    @Test
    fun `marking keeps the order and sets the flag of each card`() {
        val marked = index.mark(listOf(suggestion("/b"), suggestion("/a")))

        assertEquals(listOf("/b", "/a"), marked.paths())
        assertEquals(listOf(false, true), marked.map { item -> item.isInLibrary })
    }

    @Test
    fun `the index reads the library's works, titles and tracked ids`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                insertFavorite(path = "/a", title = "Kimi ni Todoke")
                val workId = queries.workByKey(source_id = key.sourceId, path = "/a").executeAsOne().id

                queries.insertTracking(
                    work_id = workId,
                    sync_id = 2L,
                    library_id = 0L,
                    media_id = 42L,
                    tracking_url = "",
                    title = "Kimi ni Todoke",
                    last_chapter_read = 0.0,
                    total_chapters = 0L,
                    score = 0.0,
                    status = 0L,
                    started_reading_date = 0L,
                    finished_reading_date = 0L,
                    is_private = false,
                )

                val read =
                    EntryLibraryIndexSource(library = library, tracking = TrackingRepository(database, dispatcher))
                        .index()
                        .first()

                assertEquals(setOf(key, WorkKey(sourceId = key.sourceId, path = "/a")), read.keys)
                assertEquals(setOf("blueperiod", "kiminitodoke"), read.titles)
                assertEquals(mapOf(2 to setOf(42L)), read.mediaIds)
            }
        }
}
