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
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.domain.library.LibraryScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelScopeTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `grouping and folding a scope leave the library's preferences alone`() =
        runTest(main.testDispatcher) {
            withLibrary { fixture ->
                val library = fixture.viewModel()
                val filtered = fixture.viewModel()

                filtered.onEvent(LibraryEvent.ScopeOpened(scope = LibraryScope(), query = ""))
                advanceUntilIdle()
                filtered.onEvent(LibraryEvent.GroupingChanged(LibraryGrouping.AUTHOR))
                filtered.onEvent(
                    LibraryEvent
                        .DynamicGroupCollapsedToggled(
                            checkNotNull(
                                filtered.state.value.sections
                                    .first()
                                    .collapseKey,
                            ),
                        ),
                )
                filtered.onEvent(LibraryEvent.CategorySelected(fixture.later))
                advanceUntilIdle()

                assertEquals(LibraryGrouping.AUTHOR, filtered.state.value.grouping)
                assertEquals(emptySet<String>(), filtered.state.value.collapsedDynamicGroups)
                assertEquals(LibraryGrouping.CATEGORY, library.state.value.grouping)
                assertEquals(null, library.state.value.selectedCategoryId)
            }
        }

    @Test
    fun `a scope keeps its grouping when the library reloads`() =
        runTest(main.testDispatcher) {
            withLibrary { fixture ->
                val filtered = fixture.viewModel()

                filtered.onEvent(LibraryEvent.ScopeOpened(scope = LibraryScope(), query = ""))
                advanceUntilIdle()
                filtered.onEvent(LibraryEvent.GroupingChanged(LibraryGrouping.AUTHOR))
                filtered.onEvent(LibraryEvent.Resumed)
                advanceUntilIdle()

                assertEquals(LibraryGrouping.AUTHOR, filtered.state.value.grouping)
            }
        }

    @Test
    fun `a scope opened before the library loads shows only its works`() =
        runTest(main.testDispatcher) {
            withLibrary { fixture ->
                val filtered = fixture.viewModel()

                filtered.onEvent(
                    LibraryEvent.ScopeOpened(
                        scope = LibraryScope(categoryIds = setOf(LibraryScope.NO_CATEGORY)),
                        query = "",
                    ),
                )
                advanceUntilIdle()

                assertEquals(listOf("loose"), filtered.state.value.titles())
            }
        }

    private fun TestScope.withLibrary(block: TestScope.(ScopeFixture) -> Unit) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            block(ScopeFixture(database = TachiDatabase(driver), testScope = this))
        }
    }

    private class ScopeFixture(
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
