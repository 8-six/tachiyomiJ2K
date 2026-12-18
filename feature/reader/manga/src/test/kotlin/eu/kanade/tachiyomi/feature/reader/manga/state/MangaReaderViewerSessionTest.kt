package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.ui.graphics.ImageBitmap
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.session.ContentOrigin
import eu.kanade.tachiyomi.domain.session.ProgressSnapshot
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
import eu.kanade.tachiyomi.feature.reader.shared.ReaderDownloads
import eu.kanade.tachiyomi.feature.reader.shared.ReaderExitProgress
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** The reader session as the viewer drives it: settings, series choices, transitions, taps and saved progress. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MangaReaderViewerSessionTest {
    private val main = MainDispatcherExtension()
    private val key = WorkKey(sourceId = 7L, path = "/work")

    @Before
    fun setUp() {
        main.start()
    }

    @After
    fun tearDown() {
        main.stop()
    }

    @Test
    fun `the work's own mode wins over the default and a series choice is stored`() =
        session(chapters = listOf(Seed(path = "/c1", title = "Chapter 1", number = 1.0))) { fixture ->
            fixture.store.put("pref_default_reading_mode_key", ReadingMode.LEFT_TO_RIGHT.flagValue)
            fixture.database.libraryQueries.updateWorkViewerFlags(viewer_flags = 4L, id = fixture.workId)

            val viewModel = fixture.open("/c1")

            assertEquals(ReadingMode.LEFT_TO_RIGHT.flagValue, viewModel.state.value.settings.defaultReadingMode)
            assertEquals(ReadingMode.WEBTOON, viewModel.state.value.readingMode)

            viewModel.onEvent(MangaReaderEvent.ReadingModeSelected(ReadingMode.VERTICAL))
            viewModel.onEvent(MangaReaderEvent.OrientationSelected(ReaderOrientation.LANDSCAPE))
            advanceUntilIdle()

            assertEquals(ReadingMode.VERTICAL, viewModel.state.value.readingMode)
            assertEquals(
                (ReaderOrientation.LANDSCAPE.flagValue or ReadingMode.VERTICAL.flagValue).toLong(),
                fixture.database.libraryQueries
                    .workByKey(7L, "/work")
                    .executeAsOne()
                    .viewer_flags,
            )
        }

    @Test
    fun `colour settings open from J2K's keys and each change is stored`() =
        session(chapters = listOf(Seed(path = "/c1", title = "Chapter 1", number = 1.0))) { fixture ->
            fixture.store.put("pref_custom_brightness_key", true)
            fixture.store.put("custom_brightness_value", -40)
            fixture.store.put("color_filter_mode", ColorFilterMode.SCREEN.prefValue)

            val viewModel = fixture.open("/c1")

            assertEquals(true, viewModel.state.value.settings.isCustomBrightness)
            assertEquals(-40, viewModel.state.value.settings.customBrightness)
            assertEquals(ColorFilterMode.SCREEN, viewModel.state.value.settings.colorFilterMode)

            viewModel.onEvent(MangaReaderEvent.ColorSettingChanged(ColorSettingChange.Brightness(value = 30)))
            viewModel.onEvent(MangaReaderEvent.ColorSettingChanged(ColorSettingChange.ColorFilterEnabled(true)))
            viewModel.onEvent(MangaReaderEvent.ColorSettingChanged(ColorSettingChange.FilterColor(FILTER_ARGB)))
            viewModel.onEvent(MangaReaderEvent.ColorSettingChanged(ColorSettingChange.Grayscale(true)))
            advanceUntilIdle()

            val saved = fixture.store.raw()

            assertEquals(30, viewModel.state.value.settings.customBrightness)
            assertEquals(
                0.3f,
                viewModel.state.value.settings
                    .windowBrightness(),
            )
            assertEquals(30, saved["custom_brightness_value"])
            assertEquals(true, saved["pref_color_filter_key"])
            assertEquals(FILTER_ARGB, saved["color_filter_value"])
            assertEquals(true, saved["pref_grayscale"])
        }

    @Test
    fun `transitions name both chapters and count the missing ones`() =
        session(
            chapters =
                listOf(
                    Seed(path = "/c1", title = "Chapter 1", number = 1.0),
                    Seed(path = "/c4", title = "Chapter 4", number = 4.0),
                ),
        ) { fixture ->
            val viewModel = fixture.open("/c1")
            val state = viewModel.state.value

            assertEquals(
                ChapterTransition(
                    side = TransitionSide.NEXT,
                    fromTitle = "Chapter 1",
                    toTitle = "Chapter 4",
                    missingChapters = 2,
                ),
                state.nextTransition,
            )
            assertEquals(
                ChapterTransition(
                    side = TransitionSide.PREVIOUS,
                    fromTitle = "Chapter 1",
                    toTitle = null,
                    missingChapters = 0,
                ),
                state.previousTransition,
            )
        }

    @Test
    fun `moving past the next transition opens the next chapter and a middle tap toggles the menu`() =
        session(
            chapters =
                listOf(
                    Seed(path = "/c1", title = "Chapter 1", number = 1.0),
                    Seed(path = "/c2", title = "Chapter 2", number = 2.0),
                ),
        ) { fixture ->
            val viewModel = fixture.open("/c1")

            viewModel.onEvent(MangaReaderEvent.Tapped(x = 0.5f, y = 0.5f))

            assertTrue(viewModel.state.value.isMenuVisible)

            viewModel.onEvent(MangaReaderEvent.TransitionShown(TransitionSide.NEXT))
            viewModel.onEvent(MangaReaderEvent.ActionRequested(ReaderAction.NEXT))
            advanceUntilIdle()

            assertEquals("Chapter 2", viewModel.state.value.chapterTitle)
            assertEquals(0, viewModel.state.value.currentPage)
        }

    @Test
    fun `skipping read chapters follows the library setting`() =
        session(
            chapters =
                listOf(
                    Seed(path = "/c1", title = "Chapter 1", number = 1.0),
                    Seed(path = "/c2", title = "Chapter 2", number = 2.0, isRead = true),
                    Seed(path = "/c3", title = "Chapter 3", number = 3.0),
                ),
        ) { fixture ->
            fixture.store.put("skip_read", true)

            val viewModel = fixture.open("/c1")

            viewModel.onEvent(MangaReaderEvent.NextChapterRequested)
            advanceUntilIdle()

            assertEquals("Chapter 3", viewModel.state.value.chapterTitle)
        }

    @Test
    fun `leaving on the last shown page saves the chapter as read`() =
        session(chapters = listOf(Seed(path = "/c1", title = "Chapter 1", number = 1.0))) { fixture ->
            val saved = mutableListOf<ProgressSnapshot>()
            val viewModel = fixture.open("/c1", exitProgress = { _, progress, _ -> saved += progress })

            viewModel.onEvent(MangaReaderEvent.PageShown(2))
            advanceUntilIdle()
            viewModel.onEvent(MangaReaderEvent.PauseRequested)

            assertEquals(
                listOf(ProgressSnapshot(chapterPath = "/c1", position = ReadingPosition.Page(2L), isRead = true)),
                saved,
            )
        }

    @Test
    fun `a chapter read to its end is reported once for its downloads`() =
        session(
            chapters =
                listOf(
                    Seed(path = "/c1", title = "Chapter 1", number = 1.0),
                    Seed(path = "/c2", title = "Chapter 2", number = 2.0, isRead = true),
                ),
        ) { fixture ->
            val downloads = RecordingReaderDownloads()
            val viewModel = fixture.open("/c1", downloads = downloads)

            viewModel.onEvent(MangaReaderEvent.PageShown(1))
            advanceUntilIdle()

            assertEquals(emptyList<String>(), downloads.read)

            viewModel.onEvent(MangaReaderEvent.PageShown(2))
            advanceUntilIdle()
            viewModel.onEvent(MangaReaderEvent.PageShown(1))
            advanceUntilIdle()

            assertEquals(listOf("/c1"), downloads.read)

            val reread = RecordingReaderDownloads()
            val again = fixture.open("/c2", downloads = reread)

            again.onEvent(MangaReaderEvent.PageShown(2))
            advanceUntilIdle()

            assertEquals(emptyList<String>(), reread.read)
        }

    @Test
    fun `an opened chapter is reported for download ahead`() =
        session(
            chapters =
                listOf(
                    Seed(path = "/c1", title = "Chapter 1", number = 1.0),
                    Seed(path = "/c2", title = "Chapter 2", number = 2.0),
                ),
        ) { fixture ->
            val downloads = RecordingReaderDownloads()

            fixture.open("/c1", downloads = downloads)

            assertEquals(listOf("/c1"), downloads.opened)
        }

    private data class Seed(
        val path: String,
        val title: String,
        val number: Double,
        val isRead: Boolean = false,
    )

    private inner class Fixture(
        val scope: TestScope,
        val database: TachiDatabase,
        val workId: Long,
    ) {
        val store = FakePreferenceStore()
        private val library = LibraryRepository(database, StandardTestDispatcher(scope.testScheduler))

        fun open(
            chapterPath: String,
            exitProgress: ReaderExitProgress = ReaderExitProgress { _, _, _ -> },
            downloads: ReaderDownloads = RecordingReaderDownloads(),
        ): MangaReaderViewModel {
            val services =
                scope.readerServices(
                    database = database,
                    library = library,
                    content = ThreePageContent(),
                    preferences = testPreferences(store),
                    exitProgress = exitProgress,
                    downloads = downloads,
                )
            val viewModel = MangaReaderViewModel(key = key, startChapterPath = chapterPath, services = services)

            scope.advanceUntilIdle()

            return viewModel
        }
    }

    private fun session(
        chapters: List<Seed>,
        block: suspend TestScope.(Fixture) -> Unit,
    ) = runTest(main.testDispatcher) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)
            val queries = database.libraryQueries

            queries.insertWork(
                source_id = 7L,
                path = "/work",
                title = "Work",
                kind = "MANGA",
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

            val workId = queries.workByKey(7L, "/work").executeAsOne().id

            chapters.forEachIndexed { index, seed ->
                val order = (chapters.size - index).toLong()

                queries.insertChapter(
                    work_id = workId,
                    path = seed.path,
                    title = seed.title,
                    source_order = order,
                    position = 0,
                    read = seed.isRead,
                    bookmarked = false,
                )
                queries.updateChapterFromSource(
                    title = seed.title,
                    scanlator = null,
                    chapter_number = seed.number,
                    date_upload = 0,
                    source_order = order,
                    work_id = workId,
                    path = seed.path,
                )
            }

            block(Fixture(scope = this, database = database, workId = workId))
        }
    }

    private class ThreePageContent : ReaderContentLoader {
        override suspend fun mangaPageNames(
            key: WorkKey,
            chapterPath: String,
        ): ChapterContentResult<List<String>> = ChapterContentResult.Ready(listOf("0", "1", "2"))

        override suspend fun mangaPage(
            key: WorkKey,
            chapterPath: String,
            name: String,
        ): ChapterContentResult<ImageBitmap> = ChapterContentResult.Ready(ImageBitmap(width = 2, height = 3))

        override suspend fun prefetchMangaPage(
            key: WorkKey,
            chapterPath: String,
            name: String,
        ) = Unit

        override suspend fun isChapterDownloaded(
            key: WorkKey,
            chapterPath: String,
        ): Boolean = false

        override suspend fun isNetworkAvailable(key: WorkKey): Boolean = true

        override suspend fun prefetchMangaChapter(
            key: WorkKey,
            chapterPath: String,
            origin: ContentOrigin,
        ): Boolean = false

        override suspend fun prefetchNovelChapter(
            key: WorkKey,
            chapterPath: String,
            origin: ContentOrigin,
        ): Boolean = false

        override suspend fun novelText(
            key: WorkKey,
            chapterPath: String,
        ): ChapterContentResult<String> = ChapterContentResult.Failed(ChapterContentFailure.EMPTY)
    }

    private companion object {
        const val FILTER_ARGB = 0x80FF8000.toInt()
    }
}
