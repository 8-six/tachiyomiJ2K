package eu.kanade.tachiyomi.feature.library.duplicates

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DuplicatesViewModelTest {
    @Test
    fun `the page loads until the first read`() =
        runTest {
            withViewModel(testScheduler) { _, viewModel ->
                assertTrue(viewModel.state.value.isLoading)
            }
        }

    @Test
    fun `works with the same title group together, others stay out`() =
        runTest {
            withViewModel(testScheduler) { database, viewModel ->
                database.insertWork(sourceId = 2L, path = "/b", title = "berserk ")
                database.insertWork(sourceId = 1L, path = "/a", title = "Berserk")
                database.insertWork(sourceId = 1L, path = "/v", title = "Vagabond")
                database.insertWork(sourceId = 3L, path = "/n", title = "Berserk", kind = MediaKind.NOVEL)

                viewModel.refresh()

                val state = viewModel.state.value

                assertFalse(state.isLoading)
                assertEquals(1, state.groups.size)
                assertEquals(
                    listOf("/a", "/b"),
                    state.groups
                        .single()
                        .entries
                        .map { entry -> entry.key.path },
                )
            }
        }

    @Test
    fun `refreshing after a migration drops a group that is no longer duplicated`() =
        runTest {
            withViewModel(testScheduler) { database, viewModel ->
                database.insertWork(sourceId = 1L, path = "/a", title = "Berserk")
                val second = database.insertWork(sourceId = 2L, path = "/b", title = "Berserk")

                viewModel.refresh()
                assertEquals(1, viewModel.state.value.groups.size)

                database.libraryQueries.updateWorkFavorite(favorite = false, id = second)
                viewModel.refresh()

                assertTrue(
                    viewModel.state.value.groups
                        .isEmpty(),
                )
            }
        }

    private suspend fun withViewModel(
        scheduler: TestCoroutineScheduler,
        block: suspend (TachiDatabase, DuplicatesViewModel) -> Unit,
    ) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)
            val library = LibraryRepository(database, StandardTestDispatcher(scheduler))

            block(database, DuplicatesViewModel(library))
        }
    }

    private fun TachiDatabase.insertWork(
        sourceId: Long,
        path: String,
        title: String,
        kind: MediaKind = MediaKind.MANGA,
    ): Long {
        libraryQueries.insertWork(
            source_id = sourceId,
            path = path,
            title = title,
            kind = kind.name,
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

        return libraryQueries
            .workByKey(sourceId, path)
            .executeAsOne()
            .id
    }
}
