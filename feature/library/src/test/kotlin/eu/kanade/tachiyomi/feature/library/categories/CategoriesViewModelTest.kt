package eu.kanade.tachiyomi.feature.library.categories

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.feature.library.state.FakePreferenceStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
class CategoriesViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `the categories of manga and novels are listed once, in their saved order`() =
        runTest(main.testDispatcher) {
            withCategories(this) { viewModel ->
                viewModel.onEvent(CategoriesEvent.Created("Reading"))
                viewModel.onEvent(CategoriesEvent.Created("Later"))
                advanceUntilIdle()

                assertEquals(listOf("Reading", "Later"), viewModel.names())
                assertEquals(
                    listOf(2, 2),
                    viewModel.state.value.categories.items
                        .map { row -> row.ids.size },
                )
                assertFalse(viewModel.state.value.isLoading)
            }
        }

    @Test
    fun `a taken name keeps the old category and shows a notice`() =
        runTest(main.testDispatcher) {
            withCategories(this) { viewModel ->
                viewModel.onEvent(CategoriesEvent.Created("Reading"))
                viewModel.onEvent(CategoriesEvent.Created("Later"))
                advanceUntilIdle()

                val later = viewModel.idOf("Later")

                viewModel.onEvent(CategoriesEvent.Edited(id = later, name = " reading "))
                advanceUntilIdle()

                assertEquals(listOf("Reading", "Later"), viewModel.names())
                assertInstanceOf(CategoriesNotice.NameTaken::class.java, viewModel.state.value.notice)

                viewModel.onEvent(
                    CategoriesEvent.NoticeDismissed(
                        viewModel.state.value.notice!!
                            .id,
                    ),
                )
                viewModel.onEvent(CategoriesEvent.Edited(id = later, name = "  Someday "))
                advanceUntilIdle()

                assertEquals(listOf("Reading", "Someday"), viewModel.names())
                assertEquals(later, viewModel.idOf("Someday"))
                assertNull(viewModel.state.value.notice)
            }
        }

    @Test
    fun `undo brings a deleted category back with its id and place`() =
        runTest(main.testDispatcher) {
            withCategories(this) { viewModel ->
                listOf("Reading", "Later", "Done").forEach { name -> viewModel.onEvent(CategoriesEvent.Created(name)) }
                advanceUntilIdle()

                val later = viewModel.idOf("Later")

                viewModel.onEvent(CategoriesEvent.Deleted(setOf(later)))
                advanceUntilIdle()

                val notice = viewModel.state.value.notice

                assertEquals(listOf("Reading", "Done"), viewModel.names())
                assertInstanceOf(CategoriesNotice.Deleted::class.java, notice)

                viewModel.onEvent(CategoriesEvent.DeleteUndone(notice!!.id))
                advanceUntilIdle()

                assertEquals(listOf("Reading", "Later", "Done"), viewModel.names())
                assertEquals(later, viewModel.idOf("Later"))
                assertNull(viewModel.state.value.notice)
            }
        }

    @Test
    fun `a dismissed delete can no longer be undone`() =
        runTest(main.testDispatcher) {
            withCategories(this) { viewModel ->
                viewModel.onEvent(CategoriesEvent.Created("Reading"))
                advanceUntilIdle()
                viewModel.onEvent(CategoriesEvent.Deleted(setOf(viewModel.idOf("Reading"))))
                advanceUntilIdle()

                val noticeId =
                    viewModel.state.value.notice!!
                        .id

                viewModel.onEvent(CategoriesEvent.NoticeDismissed(noticeId))
                viewModel.onEvent(CategoriesEvent.DeleteUndone(noticeId))
                advanceUntilIdle()

                assertEquals(emptyList<String>(), viewModel.names())
                assertNull(viewModel.state.value.notice)
            }
        }

    @Test
    fun `reorder saves the new order`() =
        runTest(main.testDispatcher) {
            withCategories(this) { viewModel ->
                listOf("Reading", "Later", "Done").forEach { name -> viewModel.onEvent(CategoriesEvent.Created(name)) }
                advanceUntilIdle()

                val ids =
                    viewModel.state.value.categories.items
                        .map { row -> row.id }

                viewModel.onEvent(CategoriesEvent.Reordered(listOf(ids[2], ids[0], ids[1])))
                advanceUntilIdle()

                assertEquals(listOf("Done", "Reading", "Later"), viewModel.names())
            }
        }

    @Test
    fun `including a category turns download new chapters on for its rows`() =
        runTest(main.testDispatcher) {
            val store = FakePreferenceStore()

            withCategories(this, store) { viewModel ->
                viewModel.onEvent(CategoriesEvent.Created("Later"))
                advanceUntilIdle()
                viewModel.onEvent(
                    CategoriesEvent.Edited(
                        id = viewModel.idOf("Later"),
                        name = "Later",
                        flags = CategoryFlags(download = CategoryFlag.INCLUDED),
                    ),
                )
                advanceUntilIdle()

                val later = viewModel.rowsOf("Later")

                assertEquals(true, store.raw()["download_new"])
                assertEquals(
                    later.mapTo(mutableSetOf()) { id -> id.toString() },
                    store.raw()["download_new_categories"],
                )
                assertEquals(later, viewModel.state.value.rules.downloadIncluded)
            }
        }

    @Test
    fun `undo brings several deleted categories back at once`() =
        runTest(main.testDispatcher) {
            withCategories(this) { viewModel ->
                listOf("Reading", "Later", "Done").forEach { name -> viewModel.onEvent(CategoriesEvent.Created(name)) }
                advanceUntilIdle()
                viewModel.onEvent(
                    CategoriesEvent.Deleted(setOf(viewModel.idOf("Reading"), viewModel.idOf("Done"))),
                )
                advanceUntilIdle()

                val notice = assertInstanceOf(CategoriesNotice.Deleted::class.java, viewModel.state.value.notice)

                assertEquals(listOf("Later"), viewModel.names())
                assertEquals(2, notice.count)

                viewModel.onEvent(CategoriesEvent.DeleteUndone(notice.id))
                advanceUntilIdle()

                assertEquals(listOf("Reading", "Later", "Done"), viewModel.names())
            }
        }

    @Test
    fun `hiding a category keeps the rows of both kinds, and a new one is never hidden`() =
        runTest(main.testDispatcher) {
            val store = FakePreferenceStore()

            withCategories(this, store) { viewModel ->
                viewModel.onEvent(CategoriesEvent.Created("Later"))
                advanceUntilIdle()

                val later = viewModel.idOf("Later")

                viewModel.onEvent(CategoriesEvent.HiddenChanged(ids = setOf(later), isHidden = true))
                advanceUntilIdle()

                assertEquals(
                    viewModel.rowsOf("Later").mapTo(mutableSetOf()) { id -> id.toString() },
                    store.raw()["hidden_library_categories"],
                )

                viewModel.onEvent(CategoriesEvent.Deleted(setOf(later)))
                viewModel.onEvent(CategoriesEvent.Created("Someday"))
                advanceUntilIdle()

                assertFalse(viewModel.idOf("Someday") in viewModel.state.value.hiddenIds)
            }
        }

    @Test
    fun `the opening category and the one of new works are saved`() =
        runTest(main.testDispatcher) {
            val store = FakePreferenceStore()

            withCategories(this, store) { viewModel ->
                viewModel.onEvent(CategoriesEvent.OpeningPicked(3))
                viewModel.onEvent(CategoriesEvent.NewWorksPicked(0))
                advanceUntilIdle()

                assertEquals(3, store.raw()["library_opening_category"])
                assertEquals(0, store.raw()["default_category"])
                assertEquals(3, viewModel.state.value.openingId)
                assertEquals(0, viewModel.state.value.newWorksId)
            }
        }

    @Test
    fun `editing the boxes keeps the name and writes only the changed list`() =
        runTest(main.testDispatcher) {
            val store = FakePreferenceStore()

            store.put("pref_library_update_interval_key", 12)
            store.put("library_update_categories", setOf("99"))
            withCategories(this, store) { viewModel ->
                viewModel.onEvent(CategoriesEvent.Created("Reading"))
                advanceUntilIdle()

                val reading = viewModel.idOf("Reading")
                val flags =
                    viewModel.state.value.rules
                        .flagsFor(viewModel.rowsOf("Reading"))

                assertEquals(CategoryFlags(download = CategoryFlag.DEFAULT, update = CategoryFlag.DEFAULT), flags)

                viewModel.onEvent(
                    CategoriesEvent.Edited(reading, "Reading", flags.copy(update = CategoryFlag.EXCLUDED)),
                )
                advanceUntilIdle()

                assertEquals(listOf("Reading"), viewModel.names())
                assertEquals(
                    viewModel.rowsOf("Reading").mapTo(mutableSetOf()) { id -> id.toString() },
                    store.raw()["library_update_categories_exclude"],
                )
                assertEquals(setOf("99"), store.raw()["library_update_categories"])
                assertEquals(12, store.raw()["pref_library_update_interval_key"])
                assertNull(store.raw()["download_new_categories"])
            }
        }

    private fun CategoriesViewModel.names(): List<String> =
        state.value.categories.items
            .map { row -> row.name }

    private fun CategoriesViewModel.idOf(name: String): Long =
        state.value.categories.items
            .first { row -> row.name == name }
            .id

    private fun CategoriesViewModel.rowsOf(name: String): Set<Long> =
        state.value.categories.items
            .first { row -> row.name == name }
            .ids

    private suspend fun withCategories(
        scope: TestScope,
        store: FakePreferenceStore = FakePreferenceStore(),
        block: suspend (CategoriesViewModel) -> Unit,
    ) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)
            val dispatcher = StandardTestDispatcher(scope.testScheduler)
            val viewModel =
                CategoriesViewModel(
                    categories = CategoryRepository(database = database, ioDispatcher = dispatcher),
                    library = LibraryRepository(database = database, ioDispatcher = dispatcher),
                    editing = LibraryEditingRepository(database = database, ioDispatcher = dispatcher),
                    preferences =
                        Preferences(store = store, defaults = PreferenceDefaults(isDynamicColorAvailable = false)),
                )

            viewModel.onEvent(CategoriesEvent.Opened)
            scope.advanceUntilIdle()
            block(viewModel)
        }
    }
}
