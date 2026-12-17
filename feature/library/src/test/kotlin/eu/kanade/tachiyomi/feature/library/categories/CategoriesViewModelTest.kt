package eu.kanade.tachiyomi.feature.library.categories

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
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
    fun `opening a kind lists its categories in their saved order`() =
        runTest(main.testDispatcher) {
            withCategories(this) { viewModel ->
                viewModel.onEvent(CategoriesEvent.Created("Reading"))
                viewModel.onEvent(CategoriesEvent.Created("Later"))
                viewModel.onEvent(CategoriesEvent.Opened(MediaKind.NOVEL))
                viewModel.onEvent(CategoriesEvent.Created("Novels"))
                advanceUntilIdle()

                assertEquals(listOf("Novels"), viewModel.names())
                assertFalse(viewModel.state.value.isLoading)

                viewModel.onEvent(CategoriesEvent.Opened(MediaKind.MANGA))
                advanceUntilIdle()

                assertEquals(listOf("Reading", "Later"), viewModel.names())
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

                viewModel.onEvent(CategoriesEvent.Renamed(id = later, name = " reading "))
                advanceUntilIdle()

                assertEquals(listOf("Reading", "Later"), viewModel.names())
                assertInstanceOf(CategoriesNotice.NameTaken::class.java, viewModel.state.value.notice)

                viewModel.onEvent(
                    CategoriesEvent.NoticeDismissed(
                        viewModel.state.value.notice!!
                            .id,
                    ),
                )
                viewModel.onEvent(CategoriesEvent.Renamed(id = later, name = "  Someday "))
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

                viewModel.onEvent(CategoriesEvent.Deleted(later))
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
                viewModel.onEvent(CategoriesEvent.Deleted(viewModel.idOf("Reading")))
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

    private fun CategoriesViewModel.names(): List<String> =
        state.value.categories.items
            .map { row -> row.name }

    private fun CategoriesViewModel.idOf(name: String): Long =
        state.value.categories.items
            .first { row -> row.name == name }
            .id

    private suspend fun withCategories(
        scope: TestScope,
        block: suspend (CategoriesViewModel) -> Unit,
    ) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)
            val dispatcher = StandardTestDispatcher(scope.testScheduler)
            val viewModel =
                CategoriesViewModel(
                    categories = CategoryRepository(database = database, ioDispatcher = dispatcher),
                    editing = LibraryEditingRepository(database = database, ioDispatcher = dispatcher),
                )

            viewModel.onEvent(CategoriesEvent.Opened(MediaKind.MANGA))
            scope.advanceUntilIdle()
            block(viewModel)
        }
    }
}
