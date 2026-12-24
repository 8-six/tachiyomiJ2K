package eu.kanade.tachiyomi.feature.library.state

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelUpdateTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `pulling while every category shows updates the whole library`() =
        runTest(main.testDispatcher) {
            withLibrary { fixture ->
                val viewModel = fixture.viewModel()

                advanceUntilIdle()
                viewModel.onEvent(LibraryEvent.UpdateRequested)
                advanceUntilIdle()

                assertEquals(listOf(LibraryUpdateRequest()), fixture.updates.started)
                assertEquals(
                    LibraryNotice.UpdateStarted(id = 1L, name = null, isQueued = true),
                    viewModel.state.value.notice,
                )
            }
        }

    @Test
    fun `pulling on one category updates that category and names it`() =
        runTest(main.testDispatcher) {
            withLibrary { fixture ->
                fixture.store.put("show_all_categories", false)

                val viewModel = fixture.viewModel()

                advanceUntilIdle()
                viewModel.onEvent(LibraryEvent.CategorySelected(fixture.later))
                advanceUntilIdle()
                viewModel.onEvent(LibraryEvent.UpdateRequested)
                advanceUntilIdle()

                assertEquals(listOf(LibraryUpdateRequest(categoryId = fixture.later)), fixture.updates.started)
                assertEquals("Later", viewModel.updateNotice().name)
            }
        }

    @Test
    fun `a header refresh updates a stored category by id and the default one by its works`() =
        runTest(main.testDispatcher) {
            withLibrary { fixture ->
                val viewModel = fixture.viewModel()

                advanceUntilIdle()

                val sections = viewModel.state.value.sections
                val reading = sections.first { section -> section.title == "Reading" }.key
                val default = sections.first { section -> section.key == LibraryGroupKey.Category(null) }.key

                viewModel.onEvent(LibraryEvent.SectionUpdateRequested(section = reading, name = "Reading"))
                viewModel.onEvent(LibraryEvent.SectionUpdateRequested(section = default, name = "Default"))
                advanceUntilIdle()

                assertEquals(
                    listOf(
                        LibraryUpdateRequest(categoryId = fixture.reading),
                        LibraryUpdateRequest(keys = setOf(WorkKey(sourceId = 1L, path = "/loose"))),
                    ),
                    fixture.updates.started,
                )
                assertEquals("Default", viewModel.updateNotice().name)
            }
        }

    @Test
    fun `a dynamic group's refresh updates the works it shows`() =
        runTest(main.testDispatcher) {
            withLibrary { fixture ->
                val viewModel = fixture.viewModel()

                advanceUntilIdle()
                viewModel.onEvent(LibraryEvent.GroupingChanged(LibraryGrouping.AUTHOR))
                advanceUntilIdle()

                val group = LibraryGroupKey.Author("Ann")

                viewModel.onEvent(LibraryEvent.SectionUpdateRequested(section = group, name = "Ann"))
                viewModel.onEvent(LibraryEvent.SectionUpdateRequested(section = LibraryGroupKey.All, name = "All"))
                advanceUntilIdle()

                assertEquals(
                    listOf(
                        LibraryUpdateRequest(
                            keys = setOf(WorkKey(sourceId = 1L, path = "/one"), WorkKey(sourceId = 1L, path = "/two")),
                        ),
                    ),
                    fixture.updates.started,
                )
            }
        }

    @Test
    fun `a dropped update says it already waits and cancel stops a queued one`() =
        runTest(main.testDispatcher) {
            withLibrary { fixture ->
                val viewModel = fixture.viewModel()

                advanceUntilIdle()
                fixture.updates.isQueuing = false
                viewModel.onEvent(LibraryEvent.UpdateRequested)
                advanceUntilIdle()

                val dropped = viewModel.updateNotice()

                assertEquals(false, dropped.isCancellable)
                assertEquals(false, dropped.isUndoable)

                fixture.updates.isQueuing = true
                viewModel.onEvent(LibraryEvent.UpdateRequested)
                advanceUntilIdle()

                val queued = viewModel.updateNotice()

                assertEquals(true, queued.isCancellable)

                viewModel.onEvent(LibraryEvent.NoticeUndone(queued))
                advanceUntilIdle()

                assertEquals(1, fixture.updates.stops)
                assertNull(viewModel.state.value.notice)
                assertEquals(emptyList<Set<WorkKey>>(), fixture.downloads.deleted)
            }
        }

    private fun LibraryViewModel.updateNotice(): LibraryNotice.UpdateStarted =
        assertInstanceOf(LibraryNotice.UpdateStarted::class.java, state.value.notice)

    private fun TestScope.withLibrary(block: TestScope.(UpdateFixture) -> Unit) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            block(UpdateFixture(database = TachiDatabase(driver), testScope = this))
        }
    }

    private class UpdateFixture(
        private val database: TachiDatabase,
        testScope: TestScope,
    ) {
        private val dispatcher = StandardTestDispatcher(testScope.testScheduler)
        private val queries = database.libraryQueries
        val store = FakePreferenceStore().apply { put("last_used_category", -1) }
        val updates = FakeLibraryUpdateStarter()
        val downloads = FakeLibraryDownloads()
        val reading = createCategory(name = "Reading", order = 0L)
        val later = createCategory(name = "Later", order = 1L)

        init {
            queries.insertWorkCategory(work_id = insertWork(path = "/one", author = "Ann"), category_id = reading)
            queries.insertWorkCategory(work_id = insertWork(path = "/two", author = "Ann"), category_id = later)
            insertWork(path = "/loose", author = "Bo")
        }

        fun viewModel(): LibraryViewModel =
            LibraryViewModel(
                preferences = Preferences(store, PreferenceDefaults(isDynamicColorAvailable = false)),
                library = LibraryRepository(database, dispatcher),
                categories = CategoryRepository(database = database, ioDispatcher = dispatcher),
                editing = LibraryEditingRepository(database = database, ioDispatcher = dispatcher),
                importer = { Result.failure(IllegalStateException("unused")) },
                downloads = downloads,
                updates = updates,
                links = { null },
                tracking = FakeTrackProgressSync(),
                defaultDispatcher = dispatcher,
            )

        private fun insertWork(
            path: String,
            author: String,
        ): Long {
            queries.insertWork(
                source_id = 1L,
                path = path,
                title = path.removePrefix("/"),
                kind = MediaKind.MANGA.name,
                favorite = true,
                artist = null,
                author = author,
                description = null,
                status = 0L,
                thumbnail_url = null,
                date_added = 0,
                chapter_flags = 0,
                viewer_flags = 0,
            )

            return queries.workByKey(source_id = 1L, path = path).executeAsOne().id
        }

        private fun createCategory(
            name: String,
            order: Long,
        ): Long {
            queries.insertCategory(
                name = name,
                kind = MediaKind.MANGA.name,
                sort_order = order,
                flags = 0,
                manga_sort = null,
                parent_name = null,
                tracker_status = 0,
                update_interval = 0,
                date_added = 0,
                date_modified = 0,
            )

            return queries.categoryByNameKind(name = name, kind = MediaKind.MANGA.name).executeAsOne().id
        }
    }
}
