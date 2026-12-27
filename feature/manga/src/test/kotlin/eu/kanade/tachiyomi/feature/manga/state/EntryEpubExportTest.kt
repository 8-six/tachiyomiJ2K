package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

/** "Export as EPUB" on a novel's page: which chapters go in, the file creator request, progress and the result. */
@OptIn(ExperimentalCoroutinesApi::class)
class EntryEpubExportTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val downloaded = ChapterDownload(status = ChapterDownloadStatus.DOWNLOADED)

    @Test
    fun `the menu entry shows for a novel with a downloaded chapter only`() {
        val row = EntryChapterRow(path = "/1", title = "One", isRead = false, position = 0L)
        val novel = EntryUiState(kind = MediaKind.NOVEL, chapters = listOf(row.copy(download = downloaded)))

        assertTrue(novel.isEpubExportable)
        assertFalse(novel.copy(kind = MediaKind.MANGA).isEpubExportable)
        assertFalse(novel.copy(chapters = listOf(row)).isEpubExportable)
        assertFalse(novel.copy(isExportingEpub = true).isEpubExportable)
    }

    @Test
    fun `the selection action shows for a novel with a downloaded pick only`() {
        val row = EntryChapterRow(path = "/1", title = "One", isRead = false, position = 0L)
        val chapters = listOf(row.copy(download = downloaded), row.copy(path = "/2"))
        val novel =
            EntryUiState(kind = MediaKind.NOVEL, chapters = chapters, selection = EntrySelection(paths = setOf("/1")))

        assertTrue(novel.isSelectionEpubExportable)
        assertTrue(novel.copy(selection = EntrySelection(paths = setOf("/1", "/2"))).isSelectionEpubExportable)
        assertFalse(novel.copy(kind = MediaKind.MANGA).isSelectionEpubExportable)
        assertFalse(novel.copy(isExportingEpub = true).isSelectionEpubExportable)
        assertFalse(novel.copy(selection = EntrySelection(paths = setOf("/2"))).isSelectionEpubExportable)
        assertFalse(novel.copy(selection = EntrySelection()).isSelectionEpubExportable)
    }

    @Test
    fun `exporting asks for a file named after the work and writes every downloaded chapter`() =
        runTest(main.testDispatcher) {
            withNovel(this) {
                val viewModel = viewModel()
                val gate = CompletableDeferred<Unit>()

                epub.gate = gate
                epub.result = EntryEpubResult.Exported(chapters = 2, skipped = 0)
                viewModel.onWorkEvent(EntryEpubEvent.Opened)

                val request = viewModel.state.value.epubRequest

                assertEquals("Blue Period.epub", request?.fileName)
                assertEquals(setOf("/1", "/3"), request?.run { chapterPaths.toSet() })

                viewModel.onWorkEvent(EntryEpubEvent.TargetPicked("content://doc/1"))
                advanceUntilIdle()

                assertNull(viewModel.state.value.epubRequest)
                assertTrue(viewModel.state.value.isExportingEpub)

                gate.complete(Unit)
                advanceUntilIdle()

                assertFalse(viewModel.state.value.isExportingEpub)
                assertEquals("content://doc/1", epub.exports.single().second)
                assertEquals(EntryMessage.EpubExported(chapters = 2, skipped = 0), viewModel.state.value.message)
            }
        }

    @Test
    fun `while selecting only the picked downloaded chapters go into the book`() =
        runTest(main.testDispatcher) {
            withNovel(this) {
                val viewModel = viewModel()

                viewModel.onEvent(EntrySelectionEvent.LongPressed("/1"))
                viewModel.onEvent(EntrySelectionEvent.Toggled("/2"))
                viewModel.onWorkEvent(EntryEpubEvent.Opened)

                assertEquals(
                    listOf("/1"),
                    viewModel.state.value.epubRequest
                        ?.chapterPaths,
                )

                viewModel.onWorkEvent(EntryEpubEvent.TargetPicked("content://doc/3"))
                advanceUntilIdle()

                assertEquals(listOf("/1") to "content://doc/3", epub.exports.single())
                assertFalse(viewModel.state.value.selection.isActive)
            }
        }

    @Test
    fun `backing out of the file creator keeps the picks`() =
        runTest(main.testDispatcher) {
            withNovel(this) {
                val viewModel = viewModel()

                viewModel.onEvent(EntrySelectionEvent.LongPressed("/3"))
                viewModel.onWorkEvent(EntryEpubEvent.Opened)
                viewModel.onWorkEvent(EntryEpubEvent.TargetPicked(null))
                advanceUntilIdle()

                assertEquals(setOf("/3"), viewModel.state.value.selection.paths)
                assertTrue(viewModel.state.value.isSelectionEpubExportable)
                assertTrue(epub.exports.isEmpty())
            }
        }

    @Test
    fun `backing out of the file creator exports nothing`() =
        runTest(main.testDispatcher) {
            withNovel(this) {
                val viewModel = viewModel()

                viewModel.onWorkEvent(EntryEpubEvent.Opened)
                viewModel.onWorkEvent(EntryEpubEvent.TargetPicked(null))
                advanceUntilIdle()

                assertNull(viewModel.state.value.epubRequest)
                assertFalse(viewModel.state.value.isExportingEpub)
                assertTrue(epub.exports.isEmpty())
            }
        }

    @Test
    fun `nothing downloaded and a failed write each say so`() =
        runTest(main.testDispatcher) {
            withNovel(this) {
                val viewModel = viewModel()

                viewModel.onEvent(EntrySelectionEvent.LongPressed("/2"))
                viewModel.onWorkEvent(EntryEpubEvent.Opened)

                assertNull(viewModel.state.value.epubRequest)
                assertEquals(EntryMessage.EpubNothingToExport, viewModel.state.value.message)

                viewModel.onEvent(EntrySelectionEvent.Cleared)
                epub.result = EntryEpubResult.Failed("Disk full")
                viewModel.onWorkEvent(EntryEpubEvent.Opened)
                viewModel.onWorkEvent(EntryEpubEvent.TargetPicked("content://doc/2"))
                advanceUntilIdle()

                assertEquals(EntryMessage.EpubExportFailed("Disk full"), viewModel.state.value.message)
            }
        }

    // A novel with chapters 1 and 3 downloaded and 2 not.
    private suspend fun withNovel(
        scope: TestScope,
        block: suspend EntryFixture.() -> Unit,
    ) = withFixture(scope) {
        val workId = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOne().id

        queries.updateWorkKind(kind = MediaKind.NOVEL.name, id = workId)
        markInitialized()
        insertChapter(StoredChapter(path = "/1", sourceOrder = 2L))
        insertChapter(StoredChapter(path = "/2", sourceOrder = 1L))
        insertChapter(StoredChapter(path = "/3", sourceOrder = 0L))
        downloads.states.value = mapOf("/1" to downloaded, "/3" to downloaded)
        block()
    }
}
