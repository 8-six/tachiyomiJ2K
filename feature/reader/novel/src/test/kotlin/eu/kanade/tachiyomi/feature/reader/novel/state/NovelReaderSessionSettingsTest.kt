package eu.kanade.tachiyomi.feature.reader.novel.state

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.Chapter
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.track.TrackProgressSync
import eu.kanade.tachiyomi.feature.reader.shared.ReaderHistory
import eu.kanade.tachiyomi.feature.reader.shared.ReaderOrientation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** The session side of R6b: what is saved for incognito, the percent left, the series rotation and imported fonts. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NovelReaderSessionSettingsTest {
    private val main = MainDispatcherExtension()
    private val key = WorkKey(sourceId = 7L, path = "/work")
    private val text = "First chapter."

    @Before
    fun setUp() {
        main.start()
    }

    @After
    fun tearDown() {
        main.stop()
    }

    @Test
    fun `the line the reading stops at is saved once the debounce is over`() =
        withReader { reader ->
            advanceUntilIdle()
            reader.viewModel.onEvent(NovelReaderEvent.OffsetShown(offset = 4L))
            runCurrent()
            reader.viewModel.onEvent(NovelReaderEvent.OffsetShown(offset = 9L))
            advanceUntilIdle()

            assertEquals(9L, reader.chapterRow().position)
        }

    @Test
    fun `progress is saved with the percent left of the chapter`() =
        withReader { reader ->
            reader.viewModel.onEvent(NovelReaderEvent.OffsetShown(5L))
            advanceUntilIdle()

            val row = reader.chapterRow()

            assertEquals(5L, row.position)
            // 5 of 14 characters read is 35 %, so 65 % is left, the value J2K keeps in pages_left.
            assertEquals(65L, row.pages_left)
        }

    @Test
    fun `a chapter read goes into the history when the reader pauses`() {
        val read = mutableListOf<String>()

        withReader(history = { _, chapterPath, _, _ -> read += chapterPath }) { reader ->
            reader.viewModel.onEvent(NovelReaderEvent.PauseRequested)

            assertEquals(listOf("/c1"), read)
        }
    }

    @Test
    fun `incognito keeps no progress, no read state and no percent left`() =
        withReader(tracking = Incognito) { reader ->
            reader.viewModel.onEvent(NovelReaderEvent.OffsetShown(5L))
            advanceUntilIdle()
            reader.viewModel.onEvent(NovelReaderEvent.EndReached)
            advanceUntilIdle()
            reader.viewModel.onEvent(NovelReaderEvent.PauseRequested)
            advanceUntilIdle()

            val chapter = checkNotNull(reader.library.getWork(key)).chapters.single()
            val row = reader.chapterRow()

            assertEquals(ReadingPosition.Text(0L), chapter.position)
            assertFalse(chapter.isRead)
            assertEquals(0L, row.pages_left)
        }

    @Test
    fun `the series rotation goes into the work's viewer flags and comes back on the next session`() =
        withReader { reader ->
            val state = reader.viewModel.state.value

            assertNull(state.settings.seriesOrientation)

            reader.viewModel.onEvent(
                NovelReaderEvent.SettingsChanged(state.settings.copy(seriesOrientation = ReaderOrientation.LANDSCAPE)),
            )
            advanceUntilIdle()

            val flags = checkNotNull(reader.library.getWorkMetadata(key)).viewerFlags

            assertEquals(ReaderOrientation.LANDSCAPE, ReaderOrientation.fromFlag(flags))

            val reopened = reader.open()

            advanceUntilIdle()

            assertEquals(ReaderOrientation.LANDSCAPE, reopened.state.value.settings.orientation)
        }

    @Test
    fun `an imported font is chosen and stored, and removing it goes back to the bundled font`() =
        withReader(fonts = InMemoryFontFiles(failures = mapOf("Broken.ttf" to NovelFontProblem.NOT_A_FONT))) { reader ->
            val viewModel = reader.viewModel

            viewModel.onEvent(NovelFontEvent.FontImportRequested("content://picker/Broken.ttf"))
            advanceUntilIdle()

            assertEquals(NovelFontProblem.NOT_A_FONT, viewModel.state.value.fonts.problem)

            viewModel.onEvent(NovelFontEvent.FontImportRequested("content://picker/Book_Face.ttf"))
            advanceUntilIdle()

            val imported = viewModel.state.value

            assertEquals(listOf("Book_Face.ttf"), imported.fonts.fonts.map(NovelImportedFont::name))
            assertNull(imported.fonts.problem)
            assertEquals("Book Face", imported.importedFont?.displayName)
            assertEquals("file:Book_Face.ttf", reader.preferences.novelFont().get())

            viewModel.onEvent(NovelFontEvent.FontDeleteRequested("Book_Face.ttf"))
            advanceUntilIdle()

            assertEquals(emptyList<NovelImportedFont>(), viewModel.state.value.fonts.fonts)
            assertNull(viewModel.state.value.settings.importedFont)
            assertEquals("default", reader.preferences.novelFont().get())
        }

    private class Reader(
        val database: TachiDatabase,
        val library: LibraryRepository,
        val preferences: Preferences,
        val open: () -> NovelReaderViewModel,
    ) {
        val viewModel = open()

        fun chapterRow(): Chapter {
            val queries = database.libraryQueries
            val work = queries.workByKey(7L, "/work").executeAsOne()

            return queries.chapterByKey(work.id, "/c1").executeAsOne()
        }
    }

    private fun withReader(
        tracking: TrackProgressSync = NoTracking,
        fonts: NovelFontFiles = InMemoryFontFiles(),
        history: ReaderHistory = ReaderHistory { _, _, _, _ -> },
        block: suspend TestScope.(Reader) -> Unit,
    ) = runTest(main.testDispatcher) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)
            val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
            val preferences = testPreferences()

            insertChapter(
                database = database,
                workId = insertNovelWork(database),
                path = "/c1",
                title = "One",
                sourceOrder = 0L,
            )

            val reader =
                Reader(database = database, library = library, preferences = preferences) {
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services =
                            novelServices(
                                database = database,
                                library = library,
                                content = RecordingContentLoader(textsByChapter = mapOf("/c1" to text)),
                                preferences = preferences,
                                tracking = tracking,
                                fonts = fonts,
                                history = history,
                            ),
                    )
                }

            advanceUntilIdle()
            block(reader)
        }
    }

    /** An incognito session of a work without trackers: J2K keeps none of its progress. */
    private object Incognito : TrackProgressSync by NoTracking {
        override suspend fun isProgressKept(key: WorkKey): Boolean = false
    }
}
