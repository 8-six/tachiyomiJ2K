package eu.kanade.tachiyomi.feature.reader.novel.state

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.WorkKey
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

/** The continuous window, reading mode switches and settings persistence of the view model. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NovelReaderModesTest {
    private val main = MainDispatcherExtension()
    private val key = WorkKey(sourceId = 7L, path = "/work")
    private val texts = (1..5).associate { index -> "/c$index" to "Chapter $index text. ".repeat(10) }

    @Before
    fun setUp() {
        main.start()
    }

    @After
    fun tearDown() {
        main.stop()
    }

    private suspend fun withReader(
        scope: TestScope,
        mode: NovelReadingMode,
        store: FakePreferenceStore = FakePreferenceStore(),
        block: suspend (NovelReaderViewModel, LibraryRepository, RecordingContentLoader) -> Unit,
    ) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)
            val library = LibraryRepository(database, StandardTestDispatcher(scope.testScheduler))
            val content = RecordingContentLoader(textsByChapter = texts)

            seedChapters(database = database, workId = insertNovelWork(database), paths = texts.keys.toList())

            val viewModel =
                NovelReaderViewModel(
                    key = key,
                    startChapterPath = "/c2",
                    services =
                        scope.novelServices(
                            database = database,
                            library = library,
                            content = content,
                            preferences = testPreferences(store, mode),
                        ),
                )

            scope.advanceUntilIdle()
            block(viewModel, library, content)
        }
    }

    private suspend fun LibraryRepository.chapter(path: String) =
        checkNotNull(getWork(WorkKey(sourceId = 7L, path = "/work"))).chapters.first { chapter -> chapter.path == path }

    @Test
    fun `the continuous mode appends the next chapter at the end`() =
        runTest(main.testDispatcher) {
            withReader(this, NovelReadingMode.CONTINUOUS) { viewModel, _, content ->
                assertEquals(
                    listOf("/c2"),
                    viewModel.state.value.chapters
                        .map { it.path },
                )

                viewModel.onEvent(NovelReaderEvent.EndReached)
                advanceUntilIdle()

                assertEquals(
                    listOf("/c2", "/c3"),
                    viewModel.state.value.chapters
                        .map { it.path },
                )
                assertEquals(listOf("/c2", "/c3"), content.novelTextRequests)
                assertEquals("/c2", viewModel.state.value.currentChapterPath)
            }
        }

    @Test
    fun `scrolling into the next chapter marks the left one read and drops far chapters`() =
        runTest(main.testDispatcher) {
            withReader(this, NovelReadingMode.CONTINUOUS) { viewModel, library, _ ->
                viewModel.onEvent(NovelReaderEvent.StartReached)
                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.ContentFitsViewport)
                advanceUntilIdle()
                assertEquals(
                    listOf("/c1", "/c2", "/c3"),
                    viewModel.state.value.chapters
                        .map { it.path },
                )

                viewModel.onEvent(NovelReaderEvent.OffsetShown(offset = 4L, chapterPath = "/c3"))
                advanceUntilIdle()
                // Appending without reaching the end keeps the position of the new current chapter.
                viewModel.onEvent(NovelReaderEvent.ContentFitsViewport)
                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.ContentFitsViewport)
                advanceUntilIdle()

                val state = viewModel.state.value

                assertEquals("/c3", state.currentChapterPath)
                assertEquals(4L, state.offset)
                assertTrue(state.hasPreviousChapter)
                assertEquals(listOf("/c2", "/c3", "/c4", "/c5"), state.chapters.map { it.path })
                assertTrue(library.chapter("/c2").isRead)
                assertEquals(ReadingPosition.Text(4L), library.chapter("/c3").position)
            }
        }

    @Test
    fun `the chapter mode loads one chapter at a time`() =
        runTest(main.testDispatcher) {
            withReader(this, NovelReadingMode.CHAPTER) { viewModel, _, content ->
                viewModel.onEvent(NovelReaderEvent.EndReached)
                viewModel.onEvent(NovelReaderEvent.StartReached)
                advanceUntilIdle()

                assertEquals(
                    listOf("/c2"),
                    viewModel.state.value.chapters
                        .map { it.path },
                )
                assertEquals(listOf("/c2"), content.novelTextRequests)

                viewModel.onEvent(NovelReaderEvent.NextChapterRequested)
                advanceUntilIdle()

                assertEquals(
                    listOf("/c3"),
                    viewModel.state.value.chapters
                        .map { it.path },
                )
            }
        }

    @Test
    fun `switching to the paged mode keeps the position without marking the chapter read`() =
        runTest(main.testDispatcher) {
            val store = FakePreferenceStore()

            withReader(this, NovelReadingMode.CONTINUOUS, store) { viewModel, library, _ ->
                viewModel.onEvent(NovelReaderEvent.OffsetShown(offset = 30L))
                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.ReadingModeSelected(NovelReadingMode.PAGED))
                advanceUntilIdle()

                val state = viewModel.state.value

                assertEquals(NovelReadingMode.PAGED, state.settings.readingMode)
                assertEquals(listOf("/c2"), state.chapters.map { it.path })
                assertEquals(NovelJump(chapterPath = "/c2", offset = 30L, id = 2L), state.jump)
                assertFalse(library.chapter("/c2").isRead)
                assertEquals(ReadingPosition.Text(30L), library.chapter("/c2").position)
                assertEquals(2, store.raw()["novel_reading_mode_7_/work"])
                assertEquals(0, store.raw()["novel_reading_mode"])

                viewModel.onEvent(NovelReaderEvent.ReadingModeSelected(null))
                advanceUntilIdle()

                assertNull(store.raw()["novel_reading_mode_7_/work"])
            }
        }

    @Test
    fun `changed settings are stored`() =
        runTest(main.testDispatcher) {
            val store = FakePreferenceStore()

            withReader(this, NovelReadingMode.PAGED, store) { viewModel, _, _ ->
                viewModel.onEvent(
                    NovelReaderEvent.SettingsChanged(
                        viewModel.state.value.settings
                            .copy(theme = NovelReaderTheme.SEPIA, isPageAnimated = false),
                    ),
                )
                advanceUntilIdle()

                assertEquals(NovelReaderTheme.SEPIA.preferenceValue, store.raw()["novel_theme"])
                assertEquals(false, store.raw()["novel_page_animation"])
                assertEquals(NovelReadingMode.PAGED, viewModel.state.value.settings.readingMode)
            }
        }
}
