package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LongMethod") // Fixture setup and assertions share one database snapshot.
class LibraryDisplayMetadataTest {
    @Test
    fun `entries expose thumbnail urls and enrichment adds cover presence and category positions`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val firstId =
                    insertWork(
                        queries = queries,
                        path = "/first",
                        title = "First",
                        thumbnailUrl = "https://example.test/first.jpg",
                    )
                val secondId = insertWork(queries = queries, path = "/second", title = "Second", thumbnailUrl = null)
                val categoryId = queries.insertCategoryRow(name = "Reading", kind = MediaKind.MANGA, order = 1L)

                queries.insertWorkCategoryWithPosition(work_id = firstId, category_id = categoryId, position = 4L)
                queries.insertWorkCustomInfo(
                    work_id = firstId,
                    title = null,
                    artist = null,
                    author = null,
                    description = null,
                    status = null,
                    genres_overridden = 0L,
                    cover = byteArrayOf(1, 2, 3),
                )

                val library = LibraryRepository(database, dispatcher)
                val entries = library.getLibraryEntries()

                assertEquals(2, entries.size)
                val first = entries.single { entry -> entry.key.path == "/first" }
                val second = entries.single { entry -> entry.key.path == "/second" }

                assertEquals("https://example.test/first.jpg", first.details.cover.thumbnailUrl)
                assertNull(second.details.cover.thumbnailUrl)
                assertFalse(first.details.cover.hasCustomCover)
                assertNull(first.categoryPosition)

                val enriched = library.enrichDisplayMetadata(entries).associateBy { entry -> entry.key.path }

                assertTrue(
                    enriched
                        .getValue("/first")
                        .details
                        .cover
                        .hasCustomCover,
                )
                assertEquals(4, enriched.getValue("/first").categoryPosition)
                assertEquals(
                    3L,
                    enriched
                        .getValue("/first")
                        .details
                        .cover
                        .customCoverRevision,
                )
                assertEquals(
                    categoryId,
                    enriched
                        .getValue("/first")
                        .details
                        .category
                        ?.id,
                )
                assertFalse(
                    enriched
                        .getValue("/second")
                        .details
                        .cover
                        .hasCustomCover,
                )
                assertNull(enriched.getValue("/second").categoryPosition)
                assertEquals(secondId, enriched.getValue("/second").id)
            }
        }

    @Test
    fun `library categories are returned by kind with their stored order and sort override`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries

                queries.insertCategoryRow(name = "Later", kind = MediaKind.MANGA, order = 2L, mangaSort = 'g')
                queries.insertCategoryRow(name = "First", kind = MediaKind.MANGA, order = 1L)
                queries.insertCategoryRow(name = "Novels", kind = MediaKind.NOVEL, order = 0L)
                val categories = CategoryRepository(database, dispatcher)

                val manga = categories.getLibraryCategories(MediaKind.MANGA)
                val novels = categories.getLibraryCategories(MediaKind.NOVEL)
                val all = categories.getLibraryCategories()

                assertEquals(listOf("First", "Later"), manga.map { category -> category.name })
                assertEquals(listOf(1, 2), manga.map { category -> category.order })
                assertEquals(listOf(null, 'g'), manga.map { category -> category.mangaSort })
                assertEquals(listOf("Novels"), novels.map { category -> category.name })
                assertEquals(3, all.size)
            }
        }

    @Test
    fun `custom covers can be read when present absent and after an update`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val withCover =
                    insertWork(
                        queries = queries,
                        path = "/with-cover",
                        title = "With Cover",
                        thumbnailUrl = null,
                    )
                val withoutCover =
                    insertWork(
                        queries = queries,
                        path = "/without",
                        title = "Without",
                        thumbnailUrl = null,
                    )

                queries.insertWorkCustomInfo(
                    work_id = withCover,
                    title = null,
                    artist = null,
                    author = null,
                    description = null,
                    status = null,
                    genres_overridden = 0L,
                    cover = byteArrayOf(1, 2, 3),
                )
                val library = LibraryRepository(database, dispatcher)

                assertEquals(byteArrayOf(1, 2, 3).toList(), library.getCustomCover(withCover)?.toList())
                assertNull(library.getCustomCover(withoutCover))

                queries.insertWorkCustomInfo(
                    work_id = withCover,
                    title = null,
                    artist = null,
                    author = null,
                    description = null,
                    status = null,
                    genres_overridden = 0L,
                    cover = byteArrayOf(9, 8),
                )

                assertEquals(byteArrayOf(9, 8).toList(), library.getCustomCover(withCover)?.toList())
            }
        }

    private fun insertWork(
        queries: LibraryQueries,
        path: String,
        title: String,
        thumbnailUrl: String?,
    ): Long {
        queries.insertWork(
            source_id = 7L,
            path = path,
            title = title,
            kind = MediaKind.MANGA.name,
            favorite = true,
            artist = null,
            author = "Author",
            description = null,
            status = 0,
            thumbnail_url = thumbnailUrl,
            date_added = 0,
            chapter_flags = 0,
            viewer_flags = 0,
        )

        return queries.workByKey(source_id = 7L, path = path).executeAsOne().id
    }
}
