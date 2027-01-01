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
import eu.kanade.tachiyomi.feature.reader.shared.ChapterTransition
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
import eu.kanade.tachiyomi.feature.reader.shared.ReaderDownloads
import eu.kanade.tachiyomi.feature.reader.shared.ReaderExitProgress
import eu.kanade.tachiyomi.feature.reader.shared.ReaderHistory
import eu.kanade.tachiyomi.feature.reader.shared.ReaderOrientation
import eu.kanade.tachiyomi.feature.reader.shared.TransitionSide
import eu.kanade.tachiyomi.feature.reader.shared.lut.CubeLutProblem
import eu.kanade.tachiyomi.feature.reader.shared.lut.ReaderLut
import eu.kanade.tachiyomi.feature.reader.shared.lut.ReaderLutFiles
import eu.kanade.tachiyomi.feature.reader.shared.lut.ReaderLutImport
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
    fun `the tap zones show once per viewer kind and again for each new viewer`() =
        session(chapters = listOf(Seed(path = "/c1", title = "Chapter 1", number = 1.0))) { fixture ->
            val first = fixture.open("/c1")

            assertEquals(true, first.state.value.isTapZonesShown)
            assertEquals(false, fixture.store.raw()["reader_navigation_overlay_new_user"])
            assertEquals(null, fixture.store.raw()["reader_navigation_overlay_new_user_webtoon"])

            first.onEvent(MangaReaderEvent.TapZonesDismissed)
            assertEquals(false, first.state.value.isTapZonesShown)

            val second = fixture.open("/c1")

            assertEquals(false, second.state.value.isTapZonesShown)

            second.onEvent(MangaReaderEvent.ReadingModeSelected(ReadingMode.WEBTOON))
            advanceUntilIdle()

            assertEquals(true, second.state.value.isTapZonesShown)
            assertEquals(false, fixture.store.raw()["reader_navigation_overlay_new_user_webtoon"])
        }

    @Test
    fun `a series from a long strip source opens as a webtoon and keeps that mode`() =
        session(chapters = listOf(Seed(path = "/c1", title = "Chapter 1", number = 1.0))) { fixture ->
            val viewModel = fixture.open("/c1", sourceName = "Toonily")

            assertEquals(ReadingMode.WEBTOON, viewModel.state.value.readingMode)
            assertEquals(
                ReadingMode.WEBTOON.flagValue.toLong(),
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
                    .brightness
                    .window,
            )
            assertEquals(30, saved["custom_brightness_value"])
            assertEquals(true, saved["pref_color_filter_key"])
            assertEquals(FILTER_ARGB, saved["color_filter_value"])
            assertEquals(true, saved["pref_grayscale"])
        }

    @Test
    fun `a LUT turned on is read once the reader opens`() =
        session(chapters = listOf(Seed(path = "/c1", title = "Chapter 1", number = 1.0))) { fixture ->
            val luts = FakeReaderLutFiles(saved = lut())

            fixture.store.put(key = "pref_reader_lut_enabled", value = true)
            fixture.store.put(key = "pref_reader_lut_name", value = "film.cube")

            val viewModel = fixture.open("/c1", luts = luts)

            assertEquals(luts.saved, viewModel.state.value.lut)
            assertEquals("film.cube", viewModel.state.value.settings.lutName)
            assertEquals(1, luts.loads)
        }

    @Test
    fun `a LUT is read only when it is turned on`() =
        session(chapters = listOf(Seed(path = "/c1", title = "Chapter 1", number = 1.0))) { fixture ->
            val luts = FakeReaderLutFiles(saved = lut())
            val viewModel = fixture.open("/c1", luts = luts)

            assertEquals(0, luts.loads)

            viewModel.onEvent(MangaReaderEvent.ColorSettingChanged(ColorSettingChange.LutEnabled(isEnabled = true)))
            advanceUntilIdle()

            assertEquals(luts.saved, viewModel.state.value.lut)
            assertEquals(true, fixture.store.raw()["pref_reader_lut_enabled"])
        }

    @Test
    fun `an imported LUT is applied, named and turned on`() =
        session(chapters = listOf(Seed(path = "/c1", title = "Chapter 1", number = 1.0))) { fixture ->
            val imported = lut()
            val luts = FakeReaderLutFiles(importResult = ReaderLutImport.Imported(name = "teal.cube", lut = imported))
            val viewModel = fixture.open("/c1", luts = luts)

            viewModel.onEvent(MangaReaderEvent.LutFileChosen("content://docs/teal.cube"))
            advanceUntilIdle()

            val saved = fixture.store.raw()

            assertEquals(listOf("content://docs/teal.cube"), luts.imports)
            assertEquals(imported, viewModel.state.value.lut)
            assertEquals(true, viewModel.state.value.settings.isLutEnabled)
            assertEquals("teal.cube", saved["pref_reader_lut_name"])
            assertEquals(true, saved["pref_reader_lut_enabled"])
        }

    @Test
    fun `a rejected file shows why and keeps the LUT in use`() =
        session(chapters = listOf(Seed(path = "/c1", title = "Chapter 1", number = 1.0))) { fixture ->
            val current = lut()
            val luts =
                FakeReaderLutFiles(saved = current, importResult = ReaderLutImport.Invalid(CubeLutProblem.BAD_ENTRY))

            fixture.store.put(key = "pref_reader_lut_enabled", value = true)
            fixture.store.put(key = "pref_reader_lut_name", value = "film.cube")

            val viewModel = fixture.open("/c1", luts = luts)

            viewModel.onEvent(MangaReaderEvent.LutFileChosen("content://docs/notes.txt"))
            advanceUntilIdle()

            assertEquals(CubeLutProblem.BAD_ENTRY, viewModel.state.value.lutProblem)
            assertEquals(current, viewModel.state.value.lut)
            assertEquals("film.cube", fixture.store.raw()["pref_reader_lut_name"])

            viewModel.onEvent(MangaReaderEvent.LutFileChosen("content://docs/notes.txt"))

            assertEquals(null, viewModel.state.value.lutProblem)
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
    fun `each chapter read goes into the history`() =
        session(
            chapters =
                listOf(
                    Seed(path = "/c1", title = "Chapter 1", number = 1.0),
                    Seed(path = "/c2", title = "Chapter 2", number = 2.0),
                ),
        ) { fixture ->
            val read = mutableListOf<String>()

            fixture.history = ReaderHistory { _, chapterPath, _, _ -> read += chapterPath }

            val viewModel = fixture.open("/c1")

            viewModel.onEvent(MangaReaderEvent.NextChapterRequested)
            advanceUntilIdle()
            viewModel.onEvent(MangaReaderEvent.PauseRequested)

            assertEquals(listOf("/c1", "/c2"), read)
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
    fun `a transition marks the chapter ahead only when its download state differs`() =
        session(
            chapters =
                listOf(
                    Seed(path = "/c1", title = "Chapter 1", number = 1.0),
                    Seed(path = "/c2", title = "Chapter 2", number = 2.0),
                    Seed(path = "/c3", title = "Chapter 3", number = 3.0),
                ),
        ) { fixture ->
            val downloads = RecordingReaderDownloads().apply { saved = setOf("/c2", "/c3") }
            val state = fixture.open("/c2", downloads = downloads).state.value

            assertEquals(false, state.previousTransition?.isTargetDownloaded)
            assertEquals(null, state.nextTransition?.isTargetDownloaded)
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

    @Test
    fun `a bookmark set in the reader stays in the chapter list after changing chapters`() =
        session(
            chapters =
                listOf(
                    Seed(path = "/c1", title = "Chapter 1", number = 1.0),
                    Seed(path = "/c2", title = "Chapter 2", number = 2.0),
                ),
        ) { fixture ->
            val viewModel = fixture.open("/c1")

            viewModel.onEvent(MangaReaderEvent.ChapterBookmarkToggled("/c1"))
            advanceUntilIdle()
            viewModel.onEvent(MangaReaderEvent.NextChapterRequested)
            advanceUntilIdle()

            assertEquals(
                listOf("/c1" to true, "/c2" to false),
                viewModel.state.value.chapterList
                    .map { chapter -> chapter.path to chapter.isBookmarked },
            )
        }

    private fun lut(): ReaderLut = ReaderLut(size = 2, texture = ImageBitmap(width = 4, height = 2))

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
        var history = ReaderHistory { _, _, _, _ -> }
        private val library = LibraryRepository(database, StandardTestDispatcher(scope.testScheduler))

        fun open(
            chapterPath: String,
            exitProgress: ReaderExitProgress = ReaderExitProgress { _, _, _ -> },
            downloads: ReaderDownloads = RecordingReaderDownloads(),
            luts: ReaderLutFiles = FakeReaderLutFiles(),
            sourceName: String? = null,
        ): MangaReaderViewModel {
            val services =
                scope.readerServices(
                    database = database,
                    library = library,
                    content = ThreePageContent(),
                    preferences = testPreferences(store),
                    exitProgress = exitProgress,
                    history = history,
                    downloads = downloads,
                    luts = luts,
                    sourceNames = ReaderSourceNames { sourceName },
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
                    memo = "{}",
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
