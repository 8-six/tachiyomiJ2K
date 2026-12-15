package eu.kanade.tachiyomi.feature.reader.novel.state

import androidx.compose.ui.graphics.ImageBitmap
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
import eu.kanade.tachiyomi.feature.reader.shared.ReaderError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NovelReaderViewModelTest {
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
    fun `text and end progress save then next chapter loads`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertNovelWork(database = database)

                insertChapter(database = database, workId = workId, path = "/c2", title = "Chapter 2", sourceOrder = 0L)
                insertChapter(database = database, workId = workId, path = "/c1", title = "Chapter 1", sourceOrder = 1L)

                val textRequests = mutableListOf<String>()
                val content =
                    object : ReaderContentLoader {
                        override suspend fun mangaPageNames(
                            key: WorkKey,
                            chapterPath: String,
                        ): ChapterContentResult<List<String>> =
                            ChapterContentResult.Failed(ChapterContentFailure.UNSUPPORTED_SOURCE)

                        override suspend fun mangaPage(
                            key: WorkKey,
                            chapterPath: String,
                            name: String,
                        ): ChapterContentResult<ImageBitmap> =
                            ChapterContentResult.Failed(ChapterContentFailure.UNSUPPORTED_SOURCE)

                        override suspend fun prefetchMangaPage(
                            key: WorkKey,
                            chapterPath: String,
                            name: String,
                        ) = Unit

                        override suspend fun novelText(
                            key: WorkKey,
                            chapterPath: String,
                        ): ChapterContentResult<String> {
                            textRequests += chapterPath

                            return ChapterContentResult.Ready(
                                if (chapterPath == "/c1") "First chapter." else "Second chapter.",
                            )
                        }
                    }

                val viewModel =
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        library = library,
                        content = content,
                    ) { _, _, _ -> }

                advanceUntilIdle()

                assertEquals(listOf("/c1"), textRequests)
                assertEquals("Work", viewModel.state.value.title)
                assertEquals("Chapter 1", viewModel.state.value.chapterTitle)
                assertEquals("First chapter.", viewModel.state.value.text)
                assertFalse(viewModel.state.value.hasPreviousChapter)
                assertTrue(viewModel.state.value.hasNextChapter)

                viewModel.onEvent(NovelReaderEvent.OffsetShown(5L))
                advanceUntilIdle()

                val progressed = checkNotNull(library.getWork(key)).chapters.first { chapter -> chapter.path == "/c1" }

                assertEquals(ReadingPosition.Text(5L), progressed.position)
                assertFalse(progressed.isRead)

                viewModel.onEvent(NovelReaderEvent.EndReached)
                advanceUntilIdle()

                val finished = checkNotNull(library.getWork(key)).chapters.first { chapter -> chapter.path == "/c1" }

                assertEquals(ReadingPosition.Text("First chapter.".length.toLong()), finished.position)
                assertTrue(finished.isRead)

                viewModel.onEvent(NovelReaderEvent.NextChapterRequested)
                advanceUntilIdle()

                assertEquals("Chapter 2", viewModel.state.value.chapterTitle)
                assertEquals("Second chapter.", viewModel.state.value.text)
                assertTrue(viewModel.state.value.hasPreviousChapter)
                assertFalse(viewModel.state.value.hasNextChapter)
            }
        }

    @Test
    fun `failed text load keeps the error and chapter bar disabled`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertNovelWork(database = database)

                insertChapter(database = database, workId = workId, path = "/c1", title = "Chapter 1", sourceOrder = 1L)

                val content =
                    object : ReaderContentLoader {
                        override suspend fun mangaPageNames(
                            key: WorkKey,
                            chapterPath: String,
                        ): ChapterContentResult<List<String>> =
                            ChapterContentResult.Failed(ChapterContentFailure.UNSUPPORTED_SOURCE)

                        override suspend fun mangaPage(
                            key: WorkKey,
                            chapterPath: String,
                            name: String,
                        ): ChapterContentResult<ImageBitmap> =
                            ChapterContentResult.Failed(ChapterContentFailure.UNSUPPORTED_SOURCE)

                        override suspend fun prefetchMangaPage(
                            key: WorkKey,
                            chapterPath: String,
                            name: String,
                        ) = Unit

                        override suspend fun novelText(
                            key: WorkKey,
                            chapterPath: String,
                        ): ChapterContentResult<String> = ChapterContentResult.Failed(ChapterContentFailure.NETWORK)
                    }

                val viewModel =
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        library = library,
                        content = content,
                    ) { _, _, _ -> }

                advanceUntilIdle()

                assertFalse(viewModel.state.value.isLoading)
                assertEquals(ReaderError.CONTENT_NETWORK, viewModel.state.value.error)
                assertEquals("", viewModel.state.value.text)
            }
        }

    private fun insertNovelWork(database: TachiDatabase): Long {
        database.libraryQueries.insertWork(
            source_id = 7L,
            path = "/work",
            title = "Work",
            kind = MediaKind.NOVEL.name,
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

        return database.libraryQueries
            .workByKey(7L, "/work")
            .executeAsOne()
            .id
    }

    private fun insertChapter(
        database: TachiDatabase,
        workId: Long,
        path: String,
        title: String,
        sourceOrder: Long,
    ) {
        database.libraryQueries.insertChapter(
            work_id = workId,
            path = path,
            title = title,
            source_order = sourceOrder,
            position = 0,
            read = false,
            bookmarked = false,
        )
    }
}
