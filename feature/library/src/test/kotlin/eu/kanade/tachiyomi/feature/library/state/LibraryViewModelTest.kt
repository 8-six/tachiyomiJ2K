package eu.kanade.tachiyomi.feature.library.state

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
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
                        editing = LibraryEditingRepository(database = database, ioDispatcher = dispatcher),
                        importer = unusedImporter,
                        downloads = FakeLibraryDownloads(),
                        updates = FakeLibraryUpdateStarter(),
                        links = { null },
                        tracking = FakeTrackProgressSync(),
                        defaultDispatcher = dispatcher,
                    )

                advanceUntilIdle()

                assertEquals(listOf("A"), viewModel.state.value.titles())
                assertFalse(viewModel.state.value.isLoading)

                val secondWorkId = insertWork(database = database, sourceId = 2L, path = "/b", title = "B")

                insertChapter(database = database, workId = secondWorkId, path = "/b1", title = "Chapter 1")

                viewModel.onEvent(LibraryEvent.Resumed)
                advanceUntilIdle()

                assertEquals(listOf("A", "B"), viewModel.state.value.titles())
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
                        editing = LibraryEditingRepository(database = database, ioDispatcher = dispatcher),
                        importer = unusedImporter,
                        downloads = FakeLibraryDownloads(),
                        updates = FakeLibraryUpdateStarter(),
                        links = { null },
                        tracking = FakeTrackProgressSync(),
                        defaultDispatcher = dispatcher,
                    )

                advanceUntilIdle()

                database.libraryQueries.updateWorkFavorite(favorite = false, id = workId)
                viewModel.onEvent(LibraryEvent.Resumed)
                advanceUntilIdle()

                assertEquals(emptyList<String>(), viewModel.state.value.titles())
                assertFalse(viewModel.state.value.isLoading)
            }
        }

    @Test
    fun `a tap is answered while the library is still being read`() =
        runWithSlowReads { viewModel, reads, addWork ->
            addWork("B")
            viewModel.onEvent(LibraryEvent.Resumed)
            advanceUntilIdle()

            viewModel.onEvent(LibraryEvent.SearchQueryChanged("A"))
            advanceUntilIdle()

            assertEquals("A", viewModel.state.value.searchQuery)
            assertEquals(listOf("A"), viewModel.state.value.titles())

            settle(reads)

            // The read lands on the search typed meanwhile.
            assertEquals("A", viewModel.state.value.searchQuery)
        }

    @Test
    fun `a read that was under way does not undo a newer choice or a newer read`() =
        runWithSlowReads { viewModel, reads, addWork ->
            viewModel.onEvent(LibraryEvent.Resumed)
            advanceUntilIdle()

            val shown = viewModel.state.value.display
            val chosen = shown.copy(isCollapsedDynamicAtBottom = true)

            viewModel.onEvent(LibraryEvent.DisplaySettingsChanged(chosen))
            addWork("B")
            viewModel.onEvent(LibraryEvent.Resumed)
            advanceUntilIdle()
            settle(reads)

            assertTrue(viewModel.state.value.display.isCollapsedDynamicAtBottom)
            assertEquals(listOf("A", "B"), viewModel.state.value.titles())
        }

    // Every step of a read hops between the two schedulers, so they take turns until both are done.
    private fun TestScope.settle(reads: TestCoroutineScheduler) {
        repeat(SETTLE_TURNS) {
            advanceUntilIdle()
            reads.advanceUntilIdle()
        }

        advanceUntilIdle()
    }

    // A library with the work "A", loaded; after that its reads only run when [reads] is advanced.
    private fun runWithSlowReads(
        block: suspend TestScope.(
            viewModel: LibraryViewModel,
            reads: TestCoroutineScheduler,
            addWork: (String) -> Unit,
        ) -> Unit,
    ) = runTest(main.testDispatcher) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)
            val reads = TestCoroutineScheduler()
            val slow = StandardTestDispatcher(reads)
            val dispatcher = StandardTestDispatcher(testScheduler)
            var sourceId = 0L
            val addWork = { title: String ->
                val id = insertWork(database = database, sourceId = ++sourceId, path = "/$title", title = title)

                insertChapter(database = database, workId = id, path = "/$title-1", title = "Chapter 1")
            }

            addWork("A")
            val viewModel =
                LibraryViewModel(
                    preferences = fakePreferences(),
                    library = LibraryRepository(database, slow),
                    categories = CategoryRepository(database = database, ioDispatcher = slow),
                    editing = LibraryEditingRepository(database = database, ioDispatcher = dispatcher),
                    importer = unusedImporter,
                    downloads = FakeLibraryDownloads(),
                    updates = FakeLibraryUpdateStarter(),
                    links = { null },
                    tracking = FakeTrackProgressSync(),
                    defaultDispatcher = dispatcher,
                )

            settle(reads)
            assertEquals(listOf("A"), viewModel.state.value.titles())

            block(viewModel, reads, addWork)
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
        const val SETTLE_TURNS = 10
        val unusedImporter = LibraryBackupImporter { Result.failure(IllegalStateException("unused")) }
    }
}
