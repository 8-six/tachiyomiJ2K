package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.ui.graphics.ImageBitmap
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.session.ContentOrigin
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** J2K's page long press as the reader runs it: the sheet, save, share, set as cover and what each reports. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MangaReaderPageActionsTest {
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
    fun `a long press opens the actions of a loaded page only`() =
        reader { fixture ->
            val viewModel = fixture.open()

            viewModel.onEvent(MangaReaderEvent.PageLongPressed(LongPressedPages(page = 2)))
            assertNull(viewModel.state.value.pageActions.sheet)

            viewModel.onEvent(MangaReaderEvent.PageLongPressed(LongPressedPages(page = 0, second = 2)))

            assertEquals(LongPressedPages(page = 0), viewModel.state.value.pageActions.sheet)
        }

    @Test
    fun `with reader_long_tap off a long press needs the menu shown`() =
        reader { fixture ->
            fixture.store.put("reader_long_tap", false)

            val viewModel = fixture.open()

            viewModel.onEvent(MangaReaderEvent.PageLongPressed(LongPressedPages(page = 0)))
            assertNull(viewModel.state.value.pageActions.sheet)

            viewModel.onEvent(MangaReaderEvent.MenuVisibilityChanged(isVisible = true))
            viewModel.onEvent(MangaReaderEvent.PageLongPressed(LongPressedPages(page = 0)))

            assertEquals(LongPressedPages(page = 0), viewModel.state.value.pageActions.sheet)
        }

    @Test
    fun `saving a page exports its bytes with the work and chapter titles`() =
        reader { fixture ->
            val viewModel = fixture.open()

            viewModel.onEvent(MangaReaderEvent.PageLongPressed(LongPressedPages(page = 0)))
            viewModel.onEvent(MangaReaderEvent.PageActionChosen(PageAction.SAVE))
            advanceUntilIdle()

            val saved = fixture.export.saved.single()

            assertNull(viewModel.state.value.pageActions.sheet)
            assertEquals(PageActionMessage.SAVED, viewModel.state.value.pageActions.message)
            assertEquals("Work", saved.workTitle)
            assertEquals("Chapter 1", saved.chapterTitle)
            assertEquals(1, saved.first.number)
            assertArrayEquals(fixture.content.bytesOf("0"), saved.first.bytes)
            assertNull(saved.second)

            viewModel.onEvent(MangaReaderEvent.PageActionMessageShown)

            assertNull(viewModel.state.value.pageActions.message)
        }

    @Test
    fun `combined pages keep the spread layout and the reader background`() =
        reader { fixture ->
            fixture.store.put("pref_reader_theme_key", 1)

            val viewModel = fixture.open()

            viewModel.onEvent(MangaReaderEvent.PageShown(1))
            advanceUntilIdle()
            viewModel.onEvent(
                MangaReaderEvent.PageLongPressed(LongPressedPages(page = 1, second = 0, isPageOnLeft = false)),
            )
            viewModel.onEvent(MangaReaderEvent.PageActionChosen(PageAction.SAVE_COMBINED))
            advanceUntilIdle()

            val saved = fixture.export.saved.single()

            assertEquals(2, saved.first.number)
            assertEquals(1, saved.second?.number)
            assertEquals(false, saved.isFirstOnLeft)
            assertEquals(ReaderBackground.BLACK.joinColor, saved.background)
        }

    @Test
    fun `a page that cannot be read or written reports the save as failed`() =
        reader { fixture ->
            fixture.content.unreadable += "0"

            val viewModel = fixture.open()

            viewModel.onEvent(MangaReaderEvent.PageLongPressed(LongPressedPages(page = 0)))
            viewModel.onEvent(MangaReaderEvent.PageActionChosen(PageAction.SAVE))
            advanceUntilIdle()

            assertTrue(fixture.export.saved.isEmpty())
            assertEquals(PageActionMessage.SAVE_FAILED, viewModel.state.value.pageActions.message)
        }

    @Test
    fun `a refused write reports the save as failed`() =
        reader(export = RecordingPageExport(isSaved = false)) { fixture ->
            val viewModel = fixture.open()

            viewModel.onEvent(MangaReaderEvent.PageLongPressed(LongPressedPages(page = 0)))
            viewModel.onEvent(MangaReaderEvent.PageActionChosen(PageAction.SAVE))
            advanceUntilIdle()

            assertEquals(PageActionMessage.SAVE_FAILED, viewModel.state.value.pageActions.message)
        }

    @Test
    fun `sharing a page hands the share sheet its uri and J2K's text parts`() =
        reader { fixture ->
            val viewModel = fixture.open()

            viewModel.onEvent(MangaReaderEvent.PageLongPressed(LongPressedPages(page = 0)))
            viewModel.onEvent(MangaReaderEvent.PageActionChosen(PageAction.SHARE))
            advanceUntilIdle()

            assertEquals(
                PageShare(
                    uri = "content://pages/shared.jpg",
                    workTitle = "Work",
                    chapterTitle = "Chapter 1",
                    chapterNumber = "1.5",
                    pageNumbers = listOf(1),
                ),
                viewModel.state.value.pageActions.share,
            )

            viewModel.onEvent(MangaReaderEvent.PageShareHandled)

            assertNull(viewModel.state.value.pageActions.share)
        }

    @Test
    fun `a share that cannot be written reports it and opens no share sheet`() =
        reader(export = RecordingPageExport(sharedUri = null)) { fixture ->
            val viewModel = fixture.open()

            viewModel.onEvent(MangaReaderEvent.PageLongPressed(LongPressedPages(page = 0)))
            viewModel.onEvent(MangaReaderEvent.PageActionChosen(PageAction.SHARE))
            advanceUntilIdle()

            assertNull(viewModel.state.value.pageActions.share)
            assertEquals(PageActionMessage.SHARE_FAILED, viewModel.state.value.pageActions.message)
        }

    @Test
    fun `set as cover asks first and a confirmed page becomes the custom cover`() =
        reader { fixture ->
            val viewModel = fixture.open()

            viewModel.onEvent(MangaReaderEvent.PageLongPressed(LongPressedPages(page = 0)))
            viewModel.onEvent(MangaReaderEvent.PageActionChosen(PageAction.SET_COVER))
            advanceUntilIdle()

            assertEquals(0, viewModel.state.value.pageActions.coverPage)
            assertNull(fixture.cover())

            viewModel.onEvent(MangaReaderEvent.CoverConfirmed)
            advanceUntilIdle()

            assertNull(viewModel.state.value.pageActions.coverPage)
            assertEquals(PageActionMessage.COVER_UPDATED, viewModel.state.value.pageActions.message)
            assertArrayEquals(fixture.content.bytesOf("0"), fixture.cover())
        }

    @Test
    fun `a dismissed cover question keeps the cover`() =
        reader { fixture ->
            val viewModel = fixture.open()

            viewModel.onEvent(MangaReaderEvent.PageLongPressed(LongPressedPages(page = 0)))
            viewModel.onEvent(MangaReaderEvent.PageActionChosen(PageAction.SET_COVER))
            viewModel.onEvent(MangaReaderEvent.CoverPromptDismissed)
            advanceUntilIdle()

            assertNull(viewModel.state.value.pageActions.coverPage)
            assertNull(viewModel.state.value.pageActions.message)
            assertNull(fixture.cover())
        }

    @Test
    fun `a work outside the library is asked to be added before its cover changes`() =
        reader(isFavorite = false) { fixture ->
            val viewModel = fixture.open()

            viewModel.onEvent(MangaReaderEvent.PageLongPressed(LongPressedPages(page = 0)))
            viewModel.onEvent(MangaReaderEvent.PageActionChosen(PageAction.SET_COVER))
            viewModel.onEvent(MangaReaderEvent.CoverConfirmed)
            advanceUntilIdle()

            assertEquals(PageActionMessage.COVER_NOT_IN_LIBRARY, viewModel.state.value.pageActions.message)
            assertNull(fixture.cover())
        }

    @Test
    fun `an unreadable page fails the cover`() =
        reader { fixture ->
            fixture.content.unreadable += "0"

            val viewModel = fixture.open()

            viewModel.onEvent(MangaReaderEvent.PageLongPressed(LongPressedPages(page = 0)))
            viewModel.onEvent(MangaReaderEvent.PageActionChosen(PageAction.SET_COVER))
            viewModel.onEvent(MangaReaderEvent.CoverConfirmed)
            advanceUntilIdle()

            assertEquals(PageActionMessage.COVER_FAILED, viewModel.state.value.pageActions.message)
        }

    @Test
    fun `the second page of a spread is the one its own actions use`() =
        reader { fixture ->
            val viewModel = fixture.open()

            viewModel.onEvent(MangaReaderEvent.PageShown(1))
            advanceUntilIdle()
            viewModel.onEvent(MangaReaderEvent.PageLongPressed(LongPressedPages(page = 0, second = 1)))
            viewModel.onEvent(MangaReaderEvent.PageActionChosen(PageAction.SHARE_SECOND))
            advanceUntilIdle()

            val share = viewModel.state.value.pageActions.share
            val shared = fixture.export.shared.single()

            assertEquals(listOf(2), share?.pageNumbers)
            assertEquals(2, shared.first.number)
        }

    private fun reader(
        isFavorite: Boolean = true,
        export: RecordingPageExport = RecordingPageExport(),
        block: suspend TestScope.(Fixture) -> Unit,
    ) = runTest(main.testDispatcher) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)
            val queries = database.libraryQueries

            queries.insertWork(
                source_id = key.sourceId,
                path = key.path,
                title = "Work",
                kind = "MANGA",
                favorite = isFavorite,
                artist = null,
                author = null,
                description = null,
                status = 0,
                thumbnail_url = null,
                date_added = 0,
                chapter_flags = 0,
                viewer_flags = 0,
            )

            val workId = queries.workByKey(key.sourceId, key.path).executeAsOne().id

            queries.insertChapter(
                work_id = workId,
                path = "/c1",
                title = "Chapter 1",
                source_order = 0,
                position = 0,
                read = false,
                bookmarked = false,
            )
            queries.updateChapterFromSource(
                title = "Chapter 1",
                scanlator = null,
                chapter_number = 1.5,
                date_upload = 0,
                source_order = 0,
                memo = "{}",
                work_id = workId,
                path = "/c1",
            )

            block(Fixture(scope = this, database = database, export = export))
        }
    }

    private inner class Fixture(
        private val scope: TestScope,
        private val database: TachiDatabase,
        val export: RecordingPageExport,
    ) {
        val store = FakePreferenceStore()
        val content = BytePages()

        fun open(): MangaReaderViewModel {
            val services =
                scope.readerServices(
                    database = database,
                    library = LibraryRepository(database, StandardTestDispatcher(scope.testScheduler)),
                    content = content,
                    preferences = testPreferences(store),
                    pageExport = export,
                )
            val viewModel = MangaReaderViewModel(key = key, startChapterPath = "/c1", services = services)

            scope.advanceUntilIdle()

            return viewModel
        }

        fun cover(): ByteArray? =
            database.libraryQueries
                .customCoverByWorkKey(source_id = key.sourceId, path = key.path)
                .executeAsOneOrNull()
                ?.cover
    }

    /** Three pages whose bytes name the page; a page in [unreadable] decodes but cannot be read as bytes. */
    private class BytePages : ReaderContentLoader {
        val unreadable = mutableSetOf<String>()

        fun bytesOf(name: String): ByteArray = "page $name".encodeToByteArray()

        override suspend fun mangaPageNames(
            key: WorkKey,
            chapterPath: String,
        ): ChapterContentResult<List<String>> = ChapterContentResult.Ready(listOf("0", "1", "2"))

        override suspend fun mangaPage(
            key: WorkKey,
            chapterPath: String,
            name: String,
        ): ChapterContentResult<ImageBitmap> = ChapterContentResult.Ready(ImageBitmap(width = 2, height = 3))

        override suspend fun mangaPageBytes(
            key: WorkKey,
            chapterPath: String,
            name: String,
        ): ChapterContentResult<ByteArray> =
            if (name in unreadable) {
                ChapterContentResult.Failed(ChapterContentFailure.UNREADABLE)
            } else {
                ChapterContentResult.Ready(bytesOf(name))
            }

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
}
