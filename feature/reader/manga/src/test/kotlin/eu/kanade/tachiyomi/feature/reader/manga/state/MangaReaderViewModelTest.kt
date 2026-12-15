package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.ui.graphics.ImageBitmap
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
import eu.kanade.tachiyomi.feature.reader.shared.ReaderError
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MangaReaderViewModelTest {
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
    fun `changing page cancels the in-flight page request`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertWork(database = database, kind = MediaKind.MANGA)

                insertChapter(database = database, workId = workId, path = "/c1", title = "Chapter 1", sourceOrder = 0L)

                val pages = mutableMapOf<String, CompletableDeferred<ChapterContentResult<ImageBitmap>>>()
                val cancelled = mutableListOf<String>()
                val content =
                    object : ReaderContentLoader {
                        override suspend fun mangaPageNames(
                            key: WorkKey,
                            chapterPath: String,
                        ): ChapterContentResult<List<String>> = ChapterContentResult.Ready(listOf("0", "1"))

                        override suspend fun mangaPage(
                            key: WorkKey,
                            chapterPath: String,
                            name: String,
                        ): ChapterContentResult<ImageBitmap> {
                            val deferred = pages.getOrPut(name) { CompletableDeferred() }
                            var isCompleted = false

                            return try {
                                val result = deferred.await()

                                isCompleted = true

                                result
                            } finally {
                                if (!isCompleted) cancelled += name
                            }
                        }

                        override suspend fun prefetchMangaPage(
                            key: WorkKey,
                            chapterPath: String,
                            name: String,
                        ) = Unit

                        override suspend fun novelText(
                            key: WorkKey,
                            chapterPath: String,
                        ): ChapterContentResult<String> = ChapterContentResult.Failed(ChapterContentFailure.EMPTY)
                    }

                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        library = library,
                        content = content,
                    ) { _, _, _ -> }

                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(0))
                runCurrent()

                assertTrue(pages.containsKey("0"))

                viewModel.onEvent(MangaReaderEvent.PageShown(1))
                runCurrent()

                val secondPage = ImageBitmap(width = 4, height = 5)

                pages.getValue("1").complete(ChapterContentResult.Ready(secondPage))
                advanceUntilIdle()

                assertEquals(listOf("0"), cancelled)
                assertEquals(1, viewModel.state.value.currentPage)
                assertSame(secondPage, viewModel.state.value.bitmap)
                assertNull(viewModel.state.value.error)
            }
        }

    @Test
    fun `a late page result cannot replace the current page`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertWork(database = database, kind = MediaKind.MANGA)

                insertChapter(database = database, workId = workId, path = "/c1", title = "Chapter 1", sourceOrder = 0L)

                val continuations = mutableMapOf<String, Continuation<ChapterContentResult<ImageBitmap>>>()
                val content =
                    object : ReaderContentLoader {
                        override suspend fun mangaPageNames(
                            key: WorkKey,
                            chapterPath: String,
                        ): ChapterContentResult<List<String>> = ChapterContentResult.Ready(listOf("0", "1"))

                        override suspend fun mangaPage(
                            key: WorkKey,
                            chapterPath: String,
                            name: String,
                        ): ChapterContentResult<ImageBitmap> =
                            suspendCoroutine { continuation -> continuations[name] = continuation }

                        override suspend fun prefetchMangaPage(
                            key: WorkKey,
                            chapterPath: String,
                            name: String,
                        ) = Unit

                        override suspend fun novelText(
                            key: WorkKey,
                            chapterPath: String,
                        ): ChapterContentResult<String> = ChapterContentResult.Failed(ChapterContentFailure.EMPTY)
                    }

                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        library = library,
                        content = content,
                    ) { _, _, _ -> }

                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(0))
                runCurrent()
                viewModel.onEvent(MangaReaderEvent.PageShown(1))
                runCurrent()

                val first = ImageBitmap(width = 2, height = 3)
                val second = ImageBitmap(width = 4, height = 5)

                continuations.getValue("0").resume(ChapterContentResult.Ready(first))
                runCurrent()

                assertEquals(1, viewModel.state.value.currentPage)
                assertNull(viewModel.state.value.bitmap)

                continuations.getValue("1").resume(ChapterContentResult.Ready(second))
                runCurrent()

                assertSame(second, viewModel.state.value.bitmap)
            }
        }

    @Test
    fun `page load failure keeps the error and chapter bar disabled`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertWork(database = database, kind = MediaKind.MANGA)

                insertChapter(database = database, workId = workId, path = "/c1", title = "Chapter 1", sourceOrder = 0L)

                val content =
                    object : ReaderContentLoader {
                        override suspend fun mangaPageNames(
                            key: WorkKey,
                            chapterPath: String,
                        ): ChapterContentResult<List<String>> = ChapterContentResult.Ready(listOf("0"))

                        override suspend fun mangaPage(
                            key: WorkKey,
                            chapterPath: String,
                            name: String,
                        ): ChapterContentResult<ImageBitmap> =
                            ChapterContentResult.Failed(ChapterContentFailure.NETWORK)

                        override suspend fun prefetchMangaPage(
                            key: WorkKey,
                            chapterPath: String,
                            name: String,
                        ) = Unit

                        override suspend fun novelText(
                            key: WorkKey,
                            chapterPath: String,
                        ): ChapterContentResult<String> = ChapterContentResult.Failed(ChapterContentFailure.EMPTY)
                    }

                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        library = library,
                        content = content,
                    ) { _, _, _ -> }

                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(0))
                advanceUntilIdle()

                assertFalse(viewModel.state.value.isLoading)
                assertEquals(ReaderError.CONTENT_NETWORK, viewModel.state.value.error)
                assertNull(viewModel.state.value.bitmap)
            }
        }

    @Test
    fun `a shown page prefetches the next page and a gesture can prefetch another target`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertWork(database = database, kind = MediaKind.MANGA)

                insertChapter(database = database, workId = workId, path = "/c1", title = "Chapter 1", sourceOrder = 0L)

                val page = ImageBitmap(width = 2, height = 3)
                val pageRequests = mutableListOf<String>()
                val prefetchRequests = mutableListOf<String>()
                val content =
                    object : ReaderContentLoader {
                        override suspend fun mangaPageNames(
                            key: WorkKey,
                            chapterPath: String,
                        ): ChapterContentResult<List<String>> = ChapterContentResult.Ready(listOf("0", "1", "2"))

                        override suspend fun mangaPage(
                            key: WorkKey,
                            chapterPath: String,
                            name: String,
                        ): ChapterContentResult<ImageBitmap> {
                            pageRequests += name

                            return ChapterContentResult.Ready(page)
                        }

                        override suspend fun prefetchMangaPage(
                            key: WorkKey,
                            chapterPath: String,
                            name: String,
                        ) {
                            prefetchRequests += name
                        }

                        override suspend fun novelText(
                            key: WorkKey,
                            chapterPath: String,
                        ): ChapterContentResult<String> = ChapterContentResult.Failed(ChapterContentFailure.EMPTY)
                    }

                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        library = library,
                        content = content,
                    ) { _, _, _ -> }

                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(0))
                advanceUntilIdle()

                assertEquals(listOf("0"), pageRequests)
                assertEquals(listOf("1"), prefetchRequests)

                viewModel.onEvent(MangaReaderEvent.PagePrefetchRequested(2))
                advanceUntilIdle()

                assertEquals(0, viewModel.state.value.currentPage)
                assertEquals(listOf("1", "2"), prefetchRequests)
            }
        }

    @Test
    fun `moving chapter cancels an in-flight prefetch and loads the next chapter`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertWork(database = database, kind = MediaKind.MANGA)

                insertChapter(database = database, workId = workId, path = "/c2", title = "Chapter 2", sourceOrder = 0L)
                insertChapter(database = database, workId = workId, path = "/c1", title = "Chapter 1", sourceOrder = 1L)

                val prefetch = CompletableDeferred<Unit>()
                val cancelledPrefetches = mutableListOf<String>()
                val content =
                    object : ReaderContentLoader {
                        override suspend fun mangaPageNames(
                            key: WorkKey,
                            chapterPath: String,
                        ): ChapterContentResult<List<String>> = ChapterContentResult.Ready(listOf("0", "1"))

                        override suspend fun mangaPage(
                            key: WorkKey,
                            chapterPath: String,
                            name: String,
                        ): ChapterContentResult<ImageBitmap> =
                            ChapterContentResult.Ready(ImageBitmap(width = 2, height = 3))

                        override suspend fun prefetchMangaPage(
                            key: WorkKey,
                            chapterPath: String,
                            name: String,
                        ) {
                            var isCompleted = false

                            try {
                                prefetch.await()
                                isCompleted = true
                            } finally {
                                if (!isCompleted) cancelledPrefetches += "$chapterPath:$name"
                            }
                        }

                        override suspend fun novelText(
                            key: WorkKey,
                            chapterPath: String,
                        ): ChapterContentResult<String> = ChapterContentResult.Failed(ChapterContentFailure.EMPTY)
                    }

                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        library = library,
                        content = content,
                    ) { _, _, _ -> }

                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(0))
                runCurrent()

                assertEquals("Chapter 1", viewModel.state.value.chapterTitle)

                viewModel.onEvent(MangaReaderEvent.NextChapterRequested)
                advanceUntilIdle()

                assertEquals(listOf("/c1:1"), cancelledPrefetches)
                assertEquals("Chapter 2", viewModel.state.value.chapterTitle)
                assertTrue(viewModel.state.value.hasPreviousChapter)
                assertFalse(viewModel.state.value.hasNextChapter)
            }
        }

    private fun insertWork(
        database: TachiDatabase,
        kind: MediaKind,
    ): Long {
        database.libraryQueries.insertWork(
            source_id = 7L,
            path = "/work",
            title = "Work",
            kind = kind.name,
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
