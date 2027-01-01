package eu.kanade.tachiyomi.feature.reader.novel.state

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.novel.document.LinkTarget
import eu.kanade.tachiyomi.core.novel.highlight.NovelHighlightColor
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NovelTextToolsViewModelTest {
    private val main = MainDispatcherExtension()
    private val texts = mapOf("/c1" to "One fine day.", "/c2" to "Two dogs ran.", "/c3" to "Three cats slept.")
    private val html = mapOf("/c3" to "<p>Three</p><p id='cats'>cats slept.</p>")

    @Before
    fun setUp() {
        main.start()
    }

    @After
    fun tearDown() {
        main.stop()
    }

    @Test
    fun `a selection saved as a highlight is stored, edited and deleted`() =
        runTest(main.testDispatcher) {
            withReader { viewModel, store ->
                viewModel.onEvent(NovelReaderToolEvent.SelectionStarted(chapterPath = "/c1", offset = 5))
                viewModel.onEvent(NovelReaderToolEvent.SelectionExtended(offset = 9))
                viewModel.onEvent(NovelReaderToolEvent.HighlightRequested(NovelHighlightColor.BLUE, note = " why "))
                advanceUntilIdle()

                val saved = store.saved.single()

                assertEquals("fine day", saved.text)
                assertEquals(4 to 12, saved.start to saved.end)
                assertEquals(NovelHighlightColor.BLUE.ordinal, saved.color)
                assertEquals("why", saved.note)
                assertNull(viewModel.state.value.tools.selection)
                assertEquals(listOf(saved), viewModel.state.value.tools.highlights)

                viewModel.onEvent(
                    NovelReaderToolEvent
                        .HighlightEdited(id = checkNotNull(saved.id), NovelHighlightColor.PINK, note = ""),
                )
                advanceUntilIdle()

                assertEquals(NovelHighlightColor.PINK.ordinal, store.saved.single().color)
                assertNull(store.saved.single().note)

                viewModel.onEvent(NovelReaderToolEvent.HighlightDeleted(id = checkNotNull(saved.id)))
                advanceUntilIdle()

                assertTrue(store.saved.isEmpty())
                assertTrue(
                    viewModel.state.value.tools.highlights
                        .isEmpty(),
                )
            }
        }

    @Test
    fun `the contents list every chapter and open one outside the window at its start`() =
        runTest(main.testDispatcher) {
            withReader { viewModel, _ ->
                assertEquals(
                    listOf("/c1", "/c2", "/c3"),
                    viewModel.state.value.tools.contents
                        .map { it.chapterPath },
                )

                viewModel.onEvent(NovelReaderToolEvent.ContentsEntrySelected(chapterPath = "/c3"))
                advanceUntilIdle()

                assertEquals("/c3", viewModel.state.value.currentChapterPath)
                assertEquals(0L, viewModel.state.value.offset)
                assertEquals(NovelToolSheet.NONE, viewModel.state.value.tools.sheet)
            }
        }

    @Test
    fun `a chapter is bookmarked from the contents with its colour and back`() =
        runTest(main.testDispatcher) {
            withReader { viewModel, _ ->
                viewModel.onEvent(NovelReaderEvent.BookmarkToggled(path = "/c2", color = 3))
                advanceUntilIdle()

                val marked = viewModel.state.value.tools.contents

                assertEquals(listOf(false, true, false), marked.map { it.isBookmarked })
                assertEquals(3, marked[1].bookmarkColor)
                assertFalse(viewModel.state.value.isChapterBookmarked)

                viewModel.onEvent(NovelReaderEvent.BookmarkToggled(path = "/c2"))
                advanceUntilIdle()

                assertTrue(
                    viewModel.state.value.tools.contents
                        .none { it.isBookmarked },
                )
            }
        }

    @Test
    fun `a second tap on a bookmark right after the first one undoes it`() =
        runTest(main.testDispatcher) {
            withReader { viewModel, _ ->
                viewModel.onEvent(NovelReaderEvent.BookmarkToggled(path = "/c2"))
                viewModel.onEvent(NovelReaderEvent.BookmarkToggled(path = "/c2"))
                advanceUntilIdle()

                assertTrue(
                    viewModel.state.value.tools.contents
                        .none { it.isBookmarked },
                )
            }
        }

    @Test
    fun `a chapter read to its end is marked read in the contents`() =
        runTest(main.testDispatcher) {
            withReader { viewModel, _ ->
                viewModel.onEvent(NovelReaderEvent.EndReached)
                viewModel.onEvent(NovelReaderEvent.NextChapterRequested)
                advanceUntilIdle()

                assertEquals(
                    listOf(true, false, false),
                    viewModel.state.value.tools.contents
                        .map { it.isRead },
                )
            }
        }

    @Test
    fun `a highlight in another chapter opens that chapter at the highlight`() =
        runTest(main.testDispatcher) {
            withReader { viewModel, store ->
                viewModel.onEvent(NovelReaderToolEvent.ContentsEntrySelected(chapterPath = "/c2"))
                advanceUntilIdle()
                viewModel.onEvent(NovelReaderToolEvent.SelectionStarted(chapterPath = "/c2", offset = 5))
                viewModel.onEvent(NovelReaderToolEvent.HighlightRequested(NovelHighlightColor.GREEN))
                advanceUntilIdle()
                viewModel.onEvent(NovelReaderToolEvent.ContentsEntrySelected(chapterPath = "/c1"))
                advanceUntilIdle()

                viewModel.onEvent(NovelReaderToolEvent.HighlightOpened(id = checkNotNull(store.saved.single().id)))
                advanceUntilIdle()

                assertEquals("/c2", viewModel.state.value.currentChapterPath)
                assertEquals(4L, viewModel.state.value.offset)
                assertEquals(
                    4L,
                    viewModel.state.value.jump
                        ?.offset,
                )
            }
        }

    @Test
    fun `a link to a chapter outside the window opens it at the anchor`() =
        runTest(main.testDispatcher) {
            withReader { viewModel, _ ->
                viewModel.onEvent(
                    NovelReaderToolEvent.LinkTapped(chapterPath = "/c1", target = LinkTarget.Relative("c3#cats")),
                )
                advanceUntilIdle()

                val state = viewModel.state.value
                val shown = state.chapters.single()

                assertEquals("/c3", state.currentChapterPath)
                assertEquals(shown.text.indexOf("cats").toLong(), state.offset)
                assertNull(state.tools.popup)
            }
        }

    @Test
    fun `the highlights export as Markdown under their chapter names`() =
        runTest(main.testDispatcher) {
            withReader { viewModel, _ ->
                viewModel.onEvent(NovelReaderToolEvent.SelectionStarted(chapterPath = "/c1", offset = 5))
                viewModel.onEvent(NovelReaderToolEvent.HighlightRequested(NovelHighlightColor.YELLOW, note = "Nice"))
                advanceUntilIdle()

                assertEquals(
                    listOf("# Work", "", "## Chapter 1", "", "> fine", "", "Nice", "").joinToString(separator = "\n"),
                    viewModel.state.value.highlightsMarkdown(),
                )
                assertEquals("Work.md", viewModel.state.value.highlightsFileName())
            }
        }

    private fun TestScope.withReader(block: (NovelReaderViewModel, InMemoryHighlightStore) -> Unit) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)
            val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
            val store = InMemoryHighlightStore()

            seedChapters(database = database, workId = insertNovelWork(database), paths = listOf("/c1", "/c2", "/c3"))

            val viewModel =
                NovelReaderViewModel(
                    key = WorkKey(sourceId = 7L, path = "/work"),
                    startChapterPath = "/c1",
                    services =
                        novelServices(
                            database = database,
                            library = library,
                            content = RecordingContentLoader(textsByChapter = texts, htmlByChapter = html),
                            highlights = store,
                        ),
                )

            advanceUntilIdle()
            block(viewModel, store)
        }
    }
}
