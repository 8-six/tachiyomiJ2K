package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.ui.graphics.ImageBitmap
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.session.ContentOrigin
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
import eu.kanade.tachiyomi.feature.reader.shared.ReaderError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FailedChapterTest {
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
    fun `a chapter with no pages can be left for the next one`() =
        reader(names = { path -> if (path == "/c1") failed() else ready() }) { viewModel ->
            advanceUntilIdle()
            viewModel.onEvent(MangaReaderEvent.NextChapterRequested)
            advanceUntilIdle()

            assertEquals("Chapter 2", viewModel.state.value.chapterTitle)
        }

    @Test
    fun `another chapter can be picked while the open one fails`() =
        reader(names = { path -> if (path == "/c1") failed() else ready() }) { viewModel ->
            advanceUntilIdle()
            viewModel.onEvent(MangaReaderEvent.ChapterPicked("/c2"))
            advanceUntilIdle()

            assertEquals("Chapter 2", viewModel.state.value.chapterTitle)
        }

    @Test
    fun `one broken page leaves the other pages of the chapter readable`() =
        reader(names = { ready() }) { viewModel ->
            advanceUntilIdle()
            viewModel.onEvent(MangaReaderEvent.PageShown(0))
            advanceUntilIdle()
            viewModel.onEvent(MangaReaderEvent.PageShown(1))
            advanceUntilIdle()

            assertNull(viewModel.state.value.error)
            assertEquals(3, viewModel.state.value.pages.size)
            assertEquals(mapOf(1 to ReaderError.CONTENT_UNREADABLE), viewModel.state.value.pageErrors)

            viewModel.onEvent(MangaReaderEvent.PageShown(2))
            advanceUntilIdle()

            assertNotNull(viewModel.state.value.bitmap)
        }

    @Test
    fun `a broken page is loaded again only when asked`() {
        var asked = 0
        var isRepaired = false

        reader(
            names = { ready() },
            page = { name ->
                if (name == "broken") asked++

                if (name == "broken" && !isRepaired) unreadable() else decoded()
            },
        ) { viewModel ->
            advanceUntilIdle()
            repeat(3) {
                viewModel.onEvent(MangaReaderEvent.PageShown(1))
                advanceUntilIdle()
            }

            val askedBefore = asked

            viewModel.onEvent(MangaReaderEvent.PageShown(1))
            advanceUntilIdle()
            assertEquals(askedBefore, asked)

            isRepaired = true
            viewModel.onEvent(MangaReaderEvent.PageRetryRequested(1))
            advanceUntilIdle()

            assertEquals(askedBefore + 1, asked)
            assertEquals(emptyMap<Int, ReaderError>(), viewModel.state.value.pageErrors)
            assertNotNull(viewModel.state.value.bitmap)
        }
    }

    private fun unreadable(): ChapterContentResult<ImageBitmap> =
        ChapterContentResult.Failed(ChapterContentFailure.UNREADABLE)

    private fun decoded(): ChapterContentResult<ImageBitmap> =
        ChapterContentResult.Ready(ImageBitmap(width = 2, height = 3))

    private fun failed() = ChapterContentResult.Failed(ChapterContentFailure.EMPTY)

    private fun ready() = ChapterContentResult.Ready(listOf("0", "broken", "2"))

    private fun reader(
        names: (String) -> ChapterContentResult<List<String>>,
        page: (String) -> ChapterContentResult<ImageBitmap> = { name ->
            if (name == "broken") unreadable() else decoded()
        },
        check: suspend TestScope.(MangaReaderViewModel) -> Unit,
    ) = runTest(main.testDispatcher) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)
            val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))

            insert(database)
            check(
                MangaReaderViewModel(
                    key = key,
                    startChapterPath = "/c1",
                    services =
                        readerServices(
                            database = database,
                            library = library,
                            content = Loader(names = names, page = page),
                        ),
                ),
            )
        }
    }

    private fun insert(database: TachiDatabase) {
        database.libraryQueries.insertWork(
            source_id = 7L,
            path = "/work",
            title = "Work",
            kind = MediaKind.MANGA.name,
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

        val workId =
            database.libraryQueries
                .workByKey(7L, "/work")
                .executeAsOne()
                .id

        listOf("/c1" to 1L, "/c2" to 0L).forEachIndexed { index, (path, order) ->
            database.libraryQueries.insertChapter(
                work_id = workId,
                path = path,
                title = "Chapter ${index + 1}",
                source_order = order,
                position = 0,
                read = false,
                bookmarked = false,
            )
        }
    }

    private class Loader(
        private val names: (String) -> ChapterContentResult<List<String>>,
        private val page: (String) -> ChapterContentResult<ImageBitmap>,
    ) : ReaderContentLoader {
        override suspend fun mangaPageNames(
            key: WorkKey,
            chapterPath: String,
        ) = names(chapterPath)

        override suspend fun mangaPage(
            key: WorkKey,
            chapterPath: String,
            name: String,
        ): ChapterContentResult<ImageBitmap> = page(name)

        override suspend fun prefetchMangaPage(
            key: WorkKey,
            chapterPath: String,
            name: String,
        ) = Unit

        override suspend fun novelText(
            key: WorkKey,
            chapterPath: String,
        ): ChapterContentResult<String> = ChapterContentResult.Failed(ChapterContentFailure.EMPTY)

        override suspend fun isChapterDownloaded(
            key: WorkKey,
            chapterPath: String,
        ): Boolean = false

        override suspend fun isNetworkAvailable(key: WorkKey): Boolean = true

        override suspend fun prefetchMangaChapter(
            key: WorkKey,
            chapterPath: String,
            origin: ContentOrigin,
        ): Boolean = true

        override suspend fun prefetchNovelChapter(
            key: WorkKey,
            chapterPath: String,
            origin: ContentOrigin,
        ): Boolean = true
    }
}
