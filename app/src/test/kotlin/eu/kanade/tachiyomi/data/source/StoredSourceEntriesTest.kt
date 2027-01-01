package eu.kanade.tachiyomi.data.source

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.BrowsedWork
import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.update.SourceChapterSync
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.data.library.update.toSourceChapter
import eu.kanade.tachiyomi.data.library.update.toUpdateDetails
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.model.UpdateStrategy
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StoredSourceEntriesTest {
    private val driver = openDriver()
    private val database = TachiDatabase(driver)
    private val dispatcher = UnconfinedTestDispatcher()
    private val key = WorkKey(sourceId = 1L, path = "/series/hunter")
    private val entries =
        StoredSourceEntries(
            library = LibraryRepository(database, dispatcher),
            chapters = ChapterRepository(database = database, ioDispatcher = dispatcher),
        )

    @AfterEach
    fun close() {
        driver.close()
    }

    // Asura Scans throws "Refresh Chapter List" for a chapter without the slug it listed it with.
    @Test
    fun `an extension gets back the memo it filled when it listed the work`() =
        runTest {
            val sync = SourceChapterSync(database, dispatcher)
            val listed =
                SChapter.create().apply {
                    url = "/series/hunter/chapter/165"
                    name = "Chapter 165"
                    number = "165"
                    scanlators = listOf("Asura")
                    memo = slug("mangaSlug")
                }

            val details =
                SManga.create().apply {
                    title = "Hunter"
                    memo = slug("slug")
                }

            LibraryEditingRepository(database, dispatcher)
                .storeBrowsedWorks(listOf(BrowsedWork(key = key, title = "Hunter", kind = MediaKind.MANGA)))
            sync.updateDetails(key = key, details = details.toUpdateDetails(), refreshCover = true)
            sync.syncChapters(key = key, chapters = listOf(listed.toSourceChapter()), fetchedAt = 1L)

            val chapter = entries.chapter(key = key, chapterPath = listed.url)

            assertEquals(slug("mangaSlug"), chapter.memo)
            assertEquals(listed.name, chapter.name)
            assertEquals("165", chapter.number)
            assertEquals(listOf("Asura"), chapter.scanlators)
            assertEquals(slug("slug"), entries.work(key).memo)
        }

    @Suppress("DEPRECATION") // Older extensions read genre.
    @Test
    fun `an extension gets the stored details and the update strategy it chose`() =
        runTest {
            val sync = SourceChapterSync(database, dispatcher)
            val sent =
                SManga.create().apply {
                    title = "Hunter"
                    author = "Author"
                    artist = "Artist"
                    description = "Text"
                    genre = "Action, Drama"
                    status = SManga.COMPLETED
                    thumbnail_url = "https://cover/1"
                    update_strategy = UpdateStrategy.ONLY_FETCH_ONCE
                }

            LibraryEditingRepository(database, dispatcher)
                .storeBrowsedWorks(listOf(BrowsedWork(key = key, title = "Listed", kind = MediaKind.MANGA)))
            sync.updateDetails(key = key, details = sent.toUpdateDetails(), refreshCover = true)

            val work = entries.work(key)

            assertEquals("Hunter", work.title)
            assertEquals("Author", work.author)
            assertEquals("Artist", work.artist)
            assertEquals("Text", work.description)
            assertEquals("Action, Drama", work.genre)
            assertEquals(SManga.COMPLETED, work.status)
            assertEquals("https://cover/1", work.thumbnail_url)
            assertEquals(UpdateStrategy.ONLY_FETCH_ONCE, work.update_strategy)
        }

    @Test
    fun `what is not stored carries only its path`() =
        runTest {
            val chapter = entries.chapter(key = key, chapterPath = "/c1")

            assertEquals("/c1", chapter.url)
            assertTrue(chapter.memo.isEmpty())
            assertEquals(key.path, entries.work(key).url)
        }

    private fun slug(name: String): JsonObject = buildJsonObject { put(key = name, value = "hunter-1a2b3c4d") }

    // Another class loader of the test run may have taken the driver's registration.
    private fun openDriver(): JdbcSqliteDriver {
        Class.forName("org.sqlite.JDBC")

        return JdbcSqliteDriver(url = JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema)
    }
}
