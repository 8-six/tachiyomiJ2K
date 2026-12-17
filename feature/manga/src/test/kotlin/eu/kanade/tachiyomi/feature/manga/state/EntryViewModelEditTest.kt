package eu.kanade.tachiyomi.feature.manga.state

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.WorkCustomEditing
import eu.kanade.tachiyomi.core.data.WorkCustomInfo
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
class EntryViewModelEditTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val key = WorkKey(sourceId = 1L, path = "/blue")
    private val files = mutableMapOf<String, CoverFile>()

    @Test
    fun `the editor opens with the source values and saving shows the edited title`() =
        runTest(main.testDispatcher) {
            withEntry(this) { viewModel, _ ->
                viewModel.onEditEvent(EntryEditEvent.Opened)
                advanceUntilIdle()

                val opened = checkNotNull(viewModel.state.value.edit)

                assertEquals("Blue Period", opened.current.title)
                assertEquals(listOf("Drama"), opened.source.genres)
                assertEquals("cover://blue", opened.coverModel)

                viewModel.onEditEvent(EntryEditEvent.Saved(opened.current.copy(title = "Ao", genres = listOf("Art"))))
                advanceUntilIdle()

                assertNull(viewModel.state.value.edit)
                assertEquals("Ao", viewModel.state.value.title)

                viewModel.onEditEvent(EntryEditEvent.Opened)
                advanceUntilIdle()

                assertEquals(
                    "Ao",
                    checkNotNull(viewModel.state.value.edit).current.title,
                )
                assertEquals(
                    "Blue Period",
                    checkNotNull(viewModel.state.value.edit).source.title,
                )
                assertEquals(
                    listOf("Art"),
                    checkNotNull(viewModel.state.value.edit).current.genres,
                )
            }
        }

    @Test
    fun `a picked cover waits for save and a large one is refused`() =
        runTest(main.testDispatcher) {
            val picture = byteArrayOf(1, 2, 3)

            files["content://big"] = CoverFile.TooLarge
            files["content://small"] = CoverFile.Read(picture)

            withEntry(this) { viewModel, editing ->
                viewModel.onEditEvent(EntryEditEvent.Opened)
                advanceUntilIdle()
                viewModel.onEditEvent(EntryEditEvent.CoverPicked("content://big"))
                advanceUntilIdle()

                assertEquals(
                    CoverProblem.TOO_LARGE,
                    checkNotNull(viewModel.state.value.edit).coverProblem,
                )
                assertEquals(
                    CoverChange.Keep,
                    checkNotNull(viewModel.state.value.edit).cover,
                )

                viewModel.onEditEvent(EntryEditEvent.CoverPicked("content://small"))
                advanceUntilIdle()

                assertNull(
                    checkNotNull(viewModel.state.value.edit).coverProblem,
                )
                assertInstanceOf(
                    CoverChange.Replace::class.java,
                    checkNotNull(viewModel.state.value.edit).cover,
                )
                assertNull(editing.cover(key))

                viewModel.onEditEvent(
                    EntryEditEvent.Saved(
                        checkNotNull(viewModel.state.value.edit)
                            .current,
                    ),
                )
                advanceUntilIdle()

                assertArrayEquals(picture, editing.cover(key))
            }
        }

    @Test
    fun `reset drops the stored cover on save and dismiss keeps it`() =
        runTest(main.testDispatcher) {
            withEntry(this) { viewModel, editing ->
                editing.edit(
                    key = key,
                    info = WorkCustomInfo(),
                    cover = CoverChange.Replace(byteArrayOf(9)),
                )
                viewModel.onEditEvent(EntryEditEvent.Opened)
                advanceUntilIdle()

                assertTrue(
                    checkNotNull(viewModel.state.value.edit)
                        .isCoverResettable,
                )

                viewModel.onEditEvent(EntryEditEvent.CoverReset)
                viewModel.onEditEvent(EntryEditEvent.Dismissed)
                advanceUntilIdle()

                assertArrayEquals(byteArrayOf(9), editing.cover(key))

                viewModel.onEditEvent(EntryEditEvent.Opened)
                advanceUntilIdle()
                viewModel.onEditEvent(EntryEditEvent.CoverReset)

                assertFalse(
                    checkNotNull(viewModel.state.value.edit)
                        .isCoverResettable,
                )

                viewModel.onEditEvent(
                    EntryEditEvent.Saved(
                        checkNotNull(viewModel.state.value.edit)
                            .current,
                    ),
                )
                advanceUntilIdle()

                assertNull(editing.cover(key))
            }
        }

    private suspend fun withEntry(
        scope: TestScope,
        block: suspend (EntryViewModel, WorkCustomEditing) -> Unit,
    ) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)
            val dispatcher = StandardTestDispatcher(scope.testScheduler)
            val queries = database.libraryQueries

            queries.insertWork(
                source_id = key.sourceId,
                path = key.path,
                title = "Blue Period",
                kind = MediaKind.MANGA.name,
                favorite = true,
                artist = null,
                author = "Tsubasa Yamaguchi",
                description = null,
                status = 1L,
                thumbnail_url = "cover://blue",
                date_added = 0L,
                chapter_flags = 0L,
                viewer_flags = 0L,
            )
            val workId = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOne().id

            queries.insertWorkGenre(work_id = workId, position = 0L, name = "Drama")

            val editing = LibraryEditingRepository(database = database, ioDispatcher = dispatcher).custom
            val viewModel =
                EntryViewModel(
                    key = key,
                    library = LibraryRepository(database, dispatcher),
                    editing = editing,
                    coverReader = { uri -> files.getValue(uri) },
                )

            scope.advanceUntilIdle()
            block(viewModel, editing)
        }
    }
}
