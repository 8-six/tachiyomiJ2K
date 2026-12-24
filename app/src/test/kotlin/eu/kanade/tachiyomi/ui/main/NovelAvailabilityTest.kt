package eu.kanade.tachiyomi.ui.main

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NovelAvailabilityTest {
    @Test
    fun `combined availability is true when either novels exist or a plugin is installed`() =
        runTest {
            val inLibrary = MutableStateFlow(false)
            val hasPlugin = MutableStateFlow(false)
            val availability =
                novelAvailabilityFlow(
                    hasLibraryNovel = inLibrary,
                    hasInstalledPlugin = hasPlugin,
                )
            val emitted = mutableListOf<Boolean?>()
            val job = launch(UnconfinedTestDispatcher(testScheduler)) { availability.collect { emitted += it } }

            inLibrary.value = true
            hasPlugin.value = true
            inLibrary.value = false
            hasPlugin.value = false

            assertEquals(listOf(false, true, false), emitted)
            job.cancel()
        }

    @Test
    fun `a favorite novel work makes novels available`() =
        runTest {
            // Register SQLite JDBC in this classloader even when Robolectric tests ran earlier in the same worker.
            Class.forName("org.sqlite.JDBC")

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, UnconfinedTestDispatcher(testScheduler))
                val availability = library.favoriteNovelAvailability()

                assertFalse(availability.first())

                val novelId =
                    insertWork(
                        database = database,
                        sourceId = 1L,
                        path = "/novel",
                        kind = MediaKind.NOVEL,
                        favorite = true,
                    )

                assertTrue(availability.first())

                database.libraryQueries.updateWorkFavorite(favorite = false, id = novelId)
                assertFalse(availability.first())

                insertWork(
                    database = database,
                    sourceId = 2L,
                    path = "/manga",
                    kind = MediaKind.MANGA,
                    favorite = true,
                )

                assertFalse(availability.first())
            }
        }

    private fun insertWork(
        database: TachiDatabase,
        sourceId: Long,
        path: String,
        kind: MediaKind,
        favorite: Boolean,
    ): Long {
        database.libraryQueries.insertWork(
            source_id = sourceId,
            path = path,
            title = path,
            kind = kind.name,
            favorite = favorite,
            artist = null,
            author = null,
            description = null,
            status = 0,
            thumbnail_url = null,
            date_added = 0,
            chapter_flags = 0,
            viewer_flags = 0,
        )

        return database.libraryQueries
            .workByKey(sourceId, path)
            .executeAsOne()
            .id
    }
}
