package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BrowsedWorkStorageTest {
    private val key = WorkKey(sourceId = 7L, path = "/blue")

    @Test
    fun `a browsed work is stored outside the library with the source's title and cover`() =
        withRepositories { database, editing, library ->
            editing.storeBrowsedWorks(listOf(browsed(title = "Blue Period", cover = "https://c/blue.jpg")))

            val row = database.libraryQueries.workByKey(source_id = key.sourceId, path = key.path).executeAsOne()

            assertFalse(row.favorite)
            assertEquals("Blue Period", row.title)
            assertEquals("https://c/blue.jpg", row.thumbnail_url)
            assertEquals(MediaKind.MANGA.name, row.kind)
            assertTrue(library.getLibraryStream().first().isEmpty())
        }

    @Test
    fun `a work outside the library takes the new title and keeps its cover when the source sends none`() =
        withRepositories { database, editing, _ ->
            editing.storeBrowsedWorks(listOf(browsed(title = "Old", cover = "https://c/old.jpg")))
            editing.storeBrowsedWorks(listOf(browsed(title = "New", cover = null)))

            val row = database.libraryQueries.workByKey(source_id = key.sourceId, path = key.path).executeAsOne()

            assertEquals("New", row.title)
            assertEquals("https://c/old.jpg", row.thumbnail_url)
        }

    @Test
    fun `a library work keeps its own title and cover`() =
        withRepositories { database, editing, _ ->
            editing.storeBrowsedWorks(listOf(browsed(title = "Blue Period", cover = "https://c/blue.jpg")))
            editing.addToLibrary(Work(key = key, title = "Blue Period", kind = MediaKind.MANGA, isFavorite = false))
            editing.storeBrowsedWorks(listOf(browsed(title = "Renamed", cover = "https://c/other.jpg")))

            val row = database.libraryQueries.workByKey(source_id = key.sourceId, path = key.path).executeAsOne()

            assertTrue(row.favorite)
            assertEquals("Blue Period", row.title)
            assertEquals("https://c/blue.jpg", row.thumbnail_url)
        }

    @Test
    fun `a library work stored before memos gets one when it is listed again`() =
        withRepositories { database, editing, library ->
            val work = browsed(title = "Blue Period", cover = null)

            editing.storeBrowsedWorks(listOf(work))
            editing.addToLibrary(Work(key = key, title = "Blue Period", kind = MediaKind.MANGA, isFavorite = false))
            editing.storeBrowsedWorks(listOf(work.copy(memo = """{"slug":"a"}""")))

            assertEquals("""{"slug":"a"}""", library.getWorkMetadata(key)?.memo)
        }

    @Test
    fun `a browsed work keeps the newest memo of its extension until it joins the library`() =
        withRepositories { database, editing, _ ->
            val work = browsed(title = "Blue Period", cover = null)
            val memo = {
                database.libraryQueries
                    .workByKey(source_id = key.sourceId, path = key.path)
                    .executeAsOne()
                    .memo
            }

            editing.storeBrowsedWorks(listOf(work.copy(memo = """{"slug":"a"}""")))
            assertEquals("""{"slug":"a"}""", memo())

            editing.storeBrowsedWorks(listOf(work, work.copy(memo = """{"slug":"b"}"""), work))
            assertEquals("""{"slug":"b"}""", memo())

            editing.addToLibrary(Work(key = key, title = "Blue Period", kind = MediaKind.MANGA, isFavorite = false))
            editing.storeBrowsedWorks(listOf(work.copy(memo = """{"slug":"c"}""")))
            assertEquals("""{"slug":"b"}""", memo())
        }

    @Test
    fun `adding a browsed work puts it in the library`() =
        withRepositories { _, editing, library ->
            editing.storeBrowsedWorks(listOf(browsed(title = "Blue Period", cover = null)))
            editing.addToLibrary(Work(key = key, title = "Blue Period", kind = MediaKind.MANGA, isFavorite = false))

            assertEquals(listOf(key), library.getLibraryStream().first().map { work -> work.key })
        }

    @Test
    fun `a stored work of another kind and a blank title change nothing`() =
        withRepositories { database, editing, _ ->
            editing.storeBrowsedWorks(listOf(browsed(title = "Blue Period", cover = null)))
            editing.storeBrowsedWorks(
                listOf(
                    BrowsedWork(key = key, title = "Novel", kind = MediaKind.NOVEL),
                    browsed(title = " ", cover = "https://c/blank.jpg"),
                ),
            )

            val row = database.libraryQueries.workByKey(source_id = key.sourceId, path = key.path).executeAsOne()

            assertEquals("Blue Period", row.title)
            assertEquals(MediaKind.MANGA.name, row.kind)
            assertEquals(null, row.thumbnail_url)
        }

    private fun browsed(
        title: String,
        cover: String?,
    ): BrowsedWork = BrowsedWork(key = key, title = title, kind = MediaKind.MANGA, thumbnailUrl = cover)

    private fun withRepositories(
        block: suspend TestScope.(TachiDatabase, LibraryEditingRepository, LibraryRepository) -> Unit,
    ) = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)

        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)

            block(
                database,
                LibraryEditingRepository(database, dispatcher),
                LibraryRepository(database, dispatcher),
            )
        }
    }
}
