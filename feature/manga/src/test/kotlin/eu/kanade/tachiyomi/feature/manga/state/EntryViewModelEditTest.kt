package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.data.WorkCustomEditing
import eu.kanade.tachiyomi.core.data.WorkCustomInfo
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
                viewModel.onEditEvent(EntryEditEvent.CoverUsedWhole)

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
        withFixture(scope) {
            insertGenre("Drama")
            // No chapters makes the screen refresh on open; a missing source leaves the stored details as they are.
            source.isInstalled = false
            files.putAll(this@EntryViewModelEditTest.files)
            block(viewModel(), editing.custom)
        }
    }
}
