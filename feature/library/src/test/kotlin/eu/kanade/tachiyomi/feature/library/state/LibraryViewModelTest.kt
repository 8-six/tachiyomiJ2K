package eu.kanade.tachiyomi.feature.library.state

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `resuming reloads entries added to the database while the screen stayed open`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val firstWorkId = insertWork(database = database, sourceId = 1L, path = "/a", title = "A")

                insertChapter(database = database, workId = firstWorkId, path = "/a1", title = "Chapter 1")

                val dispatcher = StandardTestDispatcher(testScheduler)
                val viewModel =
                    LibraryViewModel(
                        preferences = fakePreferences(),
                        library = library,
                        categories = CategoryRepository(database = database, ioDispatcher = dispatcher),
                        importer = unusedImporter,
                        defaultDispatcher = dispatcher,
                    )

                advanceUntilIdle()

                assertEquals(
                    listOf(
                        LibraryRow(
                            key = WorkKey(sourceId = 1L, path = "/a"),
                            title = "A",
                            kind = MediaKind.MANGA,
                            readCount = 0,
                            totalCount = 1,
                        ),
                    ),
                    viewModel.state.value.rows,
                )
                assertFalse(viewModel.state.value.isLoading)

                val secondWorkId = insertWork(database = database, sourceId = 2L, path = "/b", title = "B")

                insertChapter(database = database, workId = secondWorkId, path = "/b1", title = "Chapter 1")

                viewModel.onEvent(LibraryEvent.Resumed)
                advanceUntilIdle()

                assertEquals(
                    listOf(
                        LibraryRow(
                            key = WorkKey(sourceId = 1L, path = "/a"),
                            title = "A",
                            kind = MediaKind.MANGA,
                            readCount = 0,
                            totalCount = 1,
                        ),
                        LibraryRow(
                            key = WorkKey(sourceId = 2L, path = "/b"),
                            title = "B",
                            kind = MediaKind.MANGA,
                            readCount = 0,
                            totalCount = 1,
                        ),
                    ),
                    viewModel.state.value.rows,
                )
            }
        }

    @Test
    fun `resuming drops an entry unfavorited while the screen stayed open`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertWork(database = database, sourceId = 1L, path = "/a", title = "A")

                insertChapter(database = database, workId = workId, path = "/a1", title = "Chapter 1")

                val dispatcher = StandardTestDispatcher(testScheduler)
                val viewModel =
                    LibraryViewModel(
                        preferences = fakePreferences(),
                        library = library,
                        categories = CategoryRepository(database = database, ioDispatcher = dispatcher),
                        importer = unusedImporter,
                        defaultDispatcher = dispatcher,
                    )

                advanceUntilIdle()

                database.libraryQueries.updateWorkFavorite(favorite = false, id = workId)
                viewModel.onEvent(LibraryEvent.Resumed)
                advanceUntilIdle()

                assertEquals(emptyList<LibraryRow>(), viewModel.state.value.rows)
                assertFalse(viewModel.state.value.isLoading)
            }
        }

    private fun insertWork(
        database: TachiDatabase,
        sourceId: Long,
        path: String,
        title: String,
    ): Long {
        database.libraryQueries.insertWork(
            source_id = sourceId,
            path = path,
            title = title,
            kind = MediaKind.MANGA.name,
            favorite = true,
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

    private fun insertChapter(
        database: TachiDatabase,
        workId: Long,
        path: String,
        title: String,
    ) {
        database.libraryQueries.insertChapter(
            work_id = workId,
            path = path,
            title = title,
            source_order = 0L,
            position = 0,
            read = false,
            bookmarked = false,
        )
    }

    private fun fakePreferences(): Preferences =
        Preferences(
            store = FakePreferenceStore(),
            defaults = PreferenceDefaults(isDynamicColorAvailable = false),
        )

    private companion object {
        val unusedImporter = LibraryBackupImporter { Result.failure(IllegalStateException("unused")) }
    }
}
