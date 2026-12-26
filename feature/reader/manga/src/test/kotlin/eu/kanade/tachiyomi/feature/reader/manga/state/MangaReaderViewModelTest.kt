package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.ui.graphics.ImageBitmap
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.WorkCustomInfo
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.session.ContentOrigin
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

@Suppress("LargeClass") // Preload, navigation and page-request regressions share the database fixture.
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

                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = readerServices(database = database, library = library, content = content),
                    )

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

                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = readerServices(database = database, library = library, content = content),
                    )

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

                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = readerServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(0))
                advanceUntilIdle()

                assertFalse(viewModel.state.value.isLoading)
                assertEquals(ReaderError.CONTENT_NETWORK, viewModel.state.value.error)
                assertNull(viewModel.state.value.bitmap)
            }
        }

    @Test
    fun `retry after a rate limit loads the chapter again`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertWork(database = database, kind = MediaKind.MANGA)

                insertChapter(database = database, workId = workId, path = "/c1", title = "Chapter 1", sourceOrder = 0L)

                var calls = 0
                val content =
                    object : ReaderContentLoader by RecordingContentLoader(pagesByChapter = emptyMap()) {
                        override suspend fun mangaPageNames(
                            key: WorkKey,
                            chapterPath: String,
                        ): ChapterContentResult<List<String>> {
                            calls += 1

                            return if (calls == 1) {
                                ChapterContentResult.Failed(ChapterContentFailure.RATE_LIMITED)
                            } else {
                                ChapterContentResult.Ready(listOf("0", "1"))
                            }
                        }
                    }

                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = readerServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()

                assertEquals(ReaderError.CONTENT_RATE_LIMITED, viewModel.state.value.error)
                // The bar names the work and the chapter that failed.
                assertEquals("Chapter 1", viewModel.state.value.chapterTitle)
                assertTrue(
                    viewModel.state.value.title
                        .isNotEmpty(),
                )

                viewModel.onEvent(MangaReaderEvent.RetryRequested)
                advanceUntilIdle()

                assertEquals(2, calls)
                assertNull(viewModel.state.value.error)
                assertEquals(listOf("0", "1"), viewModel.state.value.pages)
            }
        }

    @Test
    fun `a failed chapter keeps the user's own title and what the source said`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertWork(database = database, kind = MediaKind.MANGA)

                insertChapter(database = database, workId = workId, path = "/c1", title = "Chapter 1", sourceOrder = 0L)

                val content =
                    object : ReaderContentLoader by RecordingContentLoader(pagesByChapter = emptyMap()) {
                        override suspend fun mangaPageNames(
                            key: WorkKey,
                            chapterPath: String,
                        ): ChapterContentResult<List<String>> =
                            ChapterContentResult.Failed(
                                reason = ChapterContentFailure.SOURCE_ERROR,
                                detail = "HTTP error 500",
                            )
                    }

                val services = readerServices(database = database, library = library, content = content)

                services.editing.custom.edit(key = key, info = WorkCustomInfo(title = "My title"))

                val viewModel = MangaReaderViewModel(key = key, startChapterPath = "/c1", services = services)

                advanceUntilIdle()

                val state = viewModel.state.value

                assertEquals(ReaderError.CONTENT_SOURCE_ERROR, state.error)
                assertEquals("HTTP error 500", state.errorDetail)
                assertEquals("My title", state.title)
                assertEquals("Chapter 1", state.chapterTitle)
            }
        }

    @Test
    fun `coming back from the WebView retries a cloudflare failure once`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertWork(database = database, kind = MediaKind.MANGA)

                insertChapter(database = database, workId = workId, path = "/c1", title = "Chapter 1", sourceOrder = 0L)

                var calls = 0
                val content =
                    object : ReaderContentLoader by RecordingContentLoader(pagesByChapter = emptyMap()) {
                        override suspend fun mangaPageNames(
                            key: WorkKey,
                            chapterPath: String,
                        ): ChapterContentResult<List<String>> {
                            calls += 1

                            return ChapterContentResult.Failed(ChapterContentFailure.CLOUDFLARE)
                        }
                    }

                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = readerServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.Resumed)
                advanceUntilIdle()

                assertEquals(1, calls)
                assertEquals("/c1", viewModel.currentChapterPath)

                viewModel.onEvent(MangaReaderEvent.WebViewOpened)
                viewModel.onEvent(MangaReaderEvent.Resumed)
                advanceUntilIdle()
                // The retry failed too: the error stays and showing the reader again does not retry.
                viewModel.onEvent(MangaReaderEvent.Resumed)
                advanceUntilIdle()

                assertEquals(2, calls)
                assertEquals(ReaderError.CONTENT_CLOUDFLARE, viewModel.state.value.error)
            }
        }

    @Test
    fun `a shown page decodes its neighbor and warms the pages after it`() =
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
                        ): ChapterContentResult<List<String>> = ChapterContentResult.Ready(listOf("0", "1", "2", "3"))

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

                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = readerServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(0))
                advanceUntilIdle()

                assertEquals(listOf("0", "1"), pageRequests)
                // J2K's preload size defaults to 6, so the warm-up covers both pages after the decoded ones.
                assertEquals(listOf("2", "3"), prefetchRequests)

                viewModel.onEvent(MangaReaderEvent.PagePrefetchRequested(3))
                advanceUntilIdle()

                assertEquals(0, viewModel.state.value.currentPage)
                assertEquals(listOf("2", "3"), prefetchRequests)
            }
        }

    @Test
    fun `moving chapter cancels an in-flight page warm-up and loads the next chapter`() =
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
                        ): ChapterContentResult<List<String>> = ChapterContentResult.Ready(listOf("0", "1", "2"))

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

                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = readerServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(0))
                runCurrent()

                assertEquals("Chapter 1", viewModel.state.value.chapterTitle)

                viewModel.onEvent(MangaReaderEvent.NextChapterRequested)
                advanceUntilIdle()

                assertEquals(listOf("/c1:2"), cancelledPrefetches)
                assertEquals("Chapter 2", viewModel.state.value.chapterTitle)
                assertTrue(viewModel.state.value.hasPreviousChapter)
                assertFalse(viewModel.state.value.hasNextChapter)

                viewModel.onEvent(MangaReaderEvent.PreviousChapterEndRequested)
                advanceUntilIdle()

                assertEquals("Chapter 1", viewModel.state.value.chapterTitle)
                assertEquals(2, viewModel.state.value.currentPage)
            }
        }

    @Test
    fun `below the preload trigger does not prefetch the next chapter`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertWork(database = database, kind = MediaKind.MANGA)

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content =
                    RecordingContentLoader(
                        pagesByChapter = mapOf("/c1" to List(10) { index -> index.toString() }),
                    )
                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = readerServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(0))
                advanceUntilIdle()

                assertTrue(content.mangaPrefetchCalls.isEmpty())
                assertEquals(0, content.chapterDownloadedChecks)
                assertEquals(0, content.networkAvailableChecks)
            }
        }

    @Test
    fun `downloaded next chapter prefetches from downloads even offline`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertWork(database = database, kind = MediaKind.MANGA)

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content =
                    RecordingContentLoader(
                        pagesByChapter = mapOf("/c1" to listOf("0", "1", "2")),
                    ).apply {
                        isDownloaded = true
                        isOnline = false
                    }

                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = readerServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(2))
                advanceUntilIdle()

                assertEquals(listOf("/c2" to ContentOrigin.DOWNLOADED), content.mangaPrefetchCalls)
            }
        }

    @Test
    fun `online chapter that is not downloaded prefetches from the network`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertWork(database = database, kind = MediaKind.MANGA)

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content =
                    RecordingContentLoader(
                        pagesByChapter = mapOf("/c1" to listOf("0", "1", "2")),
                    )
                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = readerServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(2))
                advanceUntilIdle()

                assertEquals(listOf("/c2" to ContentOrigin.NETWORK), content.mangaPrefetchCalls)
            }
        }

    @Test
    fun `offline chapter that is not downloaded skips prefetching`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertWork(database = database, kind = MediaKind.MANGA)

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content =
                    RecordingContentLoader(
                        pagesByChapter = mapOf("/c1" to listOf("0", "1", "2")),
                    ).apply {
                        isOnline = false
                    }

                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = readerServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(2))
                advanceUntilIdle()

                assertTrue(content.mangaPrefetchCalls.isEmpty())
                assertEquals(1, content.chapterDownloadedChecks)
                assertEquals(1, content.networkAvailableChecks)
            }
        }

    @Test
    fun `short chapter prefetches on its last page transition`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertWork(database = database, kind = MediaKind.MANGA)

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content =
                    RecordingContentLoader(
                        pagesByChapter = mapOf("/c1" to listOf("0", "1", "2")),
                    )
                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = readerServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(1))
                advanceUntilIdle()
                assertTrue(content.mangaPrefetchCalls.isEmpty())

                viewModel.onEvent(MangaReaderEvent.PageShown(2))
                advanceUntilIdle()

                assertEquals(listOf("/c2" to ContentOrigin.NETWORK), content.mangaPrefetchCalls)
            }
        }

    @Test
    fun `longer chapter prefetches at eighty percent`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertWork(database = database, kind = MediaKind.MANGA)

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content =
                    RecordingContentLoader(
                        pagesByChapter = mapOf("/c1" to List(10) { index -> index.toString() }),
                    )
                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = readerServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(7))
                advanceUntilIdle()
                assertTrue(content.mangaPrefetchCalls.isEmpty())

                viewModel.onEvent(MangaReaderEvent.PageShown(8))
                advanceUntilIdle()

                assertEquals(listOf("/c2" to ContentOrigin.NETWORK), content.mangaPrefetchCalls)
            }
        }

    @Test
    fun `loading and loaded next chapter are not prefetched twice`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertWork(database = database, kind = MediaKind.MANGA)
                val gate = CompletableDeferred<Boolean>()
                var cancelled = 0
                var completed = 0

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content =
                    RecordingContentLoader(
                        pagesByChapter = mapOf("/c1" to listOf("0", "1", "2")),
                        prefetchMangaResult = {
                            var isFinished = false

                            try {
                                val isReady = gate.await()

                                isFinished = true
                                completed += 1

                                isReady
                            } finally {
                                if (!isFinished) cancelled += 1
                            }
                        },
                    )
                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = readerServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(2))
                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(2))
                advanceUntilIdle()

                assertEquals(1, content.mangaPrefetchCalls.size)
                assertEquals(1, content.chapterDownloadedChecks)
                assertEquals(1, content.networkAvailableChecks)
                assertEquals(0, cancelled)
                assertEquals(0, completed)

                gate.complete(true)
                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(2))
                advanceUntilIdle()

                assertEquals(1, content.mangaPrefetchCalls.size)
                assertEquals(1, content.chapterDownloadedChecks)
                assertEquals(1, content.networkAvailableChecks)
                assertEquals(0, cancelled)
                assertEquals(1, completed)
            }
        }

    @Test
    fun `failed transition preload retries after leaving and re-entering the last page`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertWork(database = database, kind = MediaKind.MANGA)
                var attempts = 0

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content =
                    RecordingContentLoader(
                        pagesByChapter = mapOf("/c1" to listOf("0", "1", "2")),
                        prefetchMangaResult = {
                            attempts += 1
                            attempts >= 2
                        },
                    )
                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = readerServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(2))
                advanceUntilIdle()
                assertEquals(1, content.mangaPrefetchCalls.size)

                viewModel.onEvent(MangaReaderEvent.PageShown(2))
                advanceUntilIdle()
                assertEquals(1, content.mangaPrefetchCalls.size)

                viewModel.onEvent(MangaReaderEvent.PageShown(1))
                advanceUntilIdle()
                assertEquals(1, content.mangaPrefetchCalls.size)

                viewModel.onEvent(MangaReaderEvent.PageShown(2))
                advanceUntilIdle()
                assertEquals(2, content.mangaPrefetchCalls.size)
                assertEquals(2, content.chapterDownloadedChecks)
                assertEquals(2, content.networkAvailableChecks)
            }
        }

    @Test
    fun `failed preload is throttled and retried after progress advances`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertWork(database = database, kind = MediaKind.MANGA)
                var attempts = 0

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content =
                    RecordingContentLoader(
                        pagesByChapter = mapOf("/c1" to List(20) { index -> index.toString() }),
                        prefetchMangaResult = {
                            attempts += 1
                            attempts >= 2
                        },
                    )
                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = readerServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(16))
                advanceUntilIdle()
                assertEquals(1, content.mangaPrefetchCalls.size)

                viewModel.onEvent(MangaReaderEvent.PageShown(16))
                advanceUntilIdle()
                assertEquals(1, content.mangaPrefetchCalls.size)

                viewModel.onEvent(MangaReaderEvent.PageShown(17))
                advanceUntilIdle()
                assertEquals(2, content.mangaPrefetchCalls.size)
                assertEquals(2, content.chapterDownloadedChecks)
                assertEquals(2, content.networkAvailableChecks)

                viewModel.onEvent(MangaReaderEvent.PageShown(17))
                advanceUntilIdle()
                assertEquals(2, content.mangaPrefetchCalls.size)
            }
        }

    @Test
    fun `throwing preload fails softly and can be retried`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertWork(database = database, kind = MediaKind.MANGA)
                var attempts = 0

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content =
                    RecordingContentLoader(
                        pagesByChapter = mapOf("/c1" to List(20) { index -> index.toString() }),
                        prefetchMangaResult = {
                            attempts += 1

                            if (attempts == 1) error("preload failed") else true
                        },
                    )
                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = readerServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(16))
                advanceUntilIdle()
                assertEquals(1, content.mangaPrefetchCalls.size)

                viewModel.onEvent(MangaReaderEvent.PageShown(16))
                advanceUntilIdle()
                assertEquals(1, content.mangaPrefetchCalls.size)

                viewModel.onEvent(MangaReaderEvent.PageShown(17))
                advanceUntilIdle()
                assertEquals(2, content.mangaPrefetchCalls.size)

                viewModel.onEvent(MangaReaderEvent.PageShown(17))
                advanceUntilIdle()
                assertEquals(2, content.mangaPrefetchCalls.size)
                assertEquals(2, content.chapterDownloadedChecks)
                assertEquals(2, content.networkAvailableChecks)
            }
        }

    @Test
    fun `moving chapter cancels a delayed preload and resets the target`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertWork(database = database, kind = MediaKind.MANGA)
                val gate = CompletableDeferred<Boolean>()
                val cancelled = mutableListOf<String>()

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2", "/c3"))
                val content =
                    RecordingContentLoader(
                        pagesByChapter = mapOf("/c1" to listOf("0", "1"), "/c2" to listOf("0", "1")),
                        prefetchMangaResult = { chapterPath ->
                            if (chapterPath == "/c2") {
                                var isCompleted = false

                                try {
                                    val isReady = gate.await()

                                    isCompleted = true

                                    isReady
                                } finally {
                                    if (!isCompleted) cancelled += chapterPath
                                }
                            } else {
                                true
                            }
                        },
                    )
                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = readerServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(1))
                advanceUntilIdle()
                assertEquals(listOf("/c2" to ContentOrigin.NETWORK), content.mangaPrefetchCalls)

                viewModel.onEvent(MangaReaderEvent.NextChapterRequested)
                advanceUntilIdle()

                assertEquals(listOf("/c2"), cancelled)
                assertEquals("Chapter 2", viewModel.state.value.chapterTitle)

                viewModel.onEvent(MangaReaderEvent.PageShown(1))
                advanceUntilIdle()

                assertEquals(
                    listOf("/c2" to ContentOrigin.NETWORK, "/c3" to ContentOrigin.NETWORK),
                    content.mangaPrefetchCalls,
                )
            }
        }

    @Test
    fun `stale preload result from an old chapter is ignored`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertWork(database = database, kind = MediaKind.MANGA)
                val continuations = mutableMapOf<String, Continuation<Boolean>>()

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2", "/c3"))
                val content =
                    RecordingContentLoader(
                        pagesByChapter = mapOf("/c1" to listOf("0", "1"), "/c2" to listOf("0", "1")),
                        prefetchMangaResult = { chapterPath ->
                            if (chapterPath == "/c2") {
                                suspendCoroutine { continuation -> continuations[chapterPath] = continuation }
                            } else {
                                true
                            }
                        },
                    )
                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = readerServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(1))
                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.NextChapterRequested)
                advanceUntilIdle()

                continuations.getValue("/c2").resume(true)
                runCurrent()
                viewModel.onEvent(MangaReaderEvent.PageShown(1))
                advanceUntilIdle()

                assertEquals(
                    listOf("/c2" to ContentOrigin.NETWORK, "/c3" to ContentOrigin.NETWORK),
                    content.mangaPrefetchCalls,
                )
            }
        }

    @Test
    fun `switching to a preloaded chapter does not prefetch the old target again`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertWork(database = database, kind = MediaKind.MANGA)

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2", "/c3"))
                val content =
                    RecordingContentLoader(
                        pagesByChapter =
                            mapOf(
                                "/c1" to listOf("0", "1"),
                                "/c2" to listOf("0", "1"),
                            ),
                    )
                val viewModel =
                    MangaReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = readerServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(1))
                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.NextChapterRequested)
                advanceUntilIdle()
                viewModel.onEvent(MangaReaderEvent.PageShown(1))
                advanceUntilIdle()

                assertEquals(
                    listOf("/c2" to ContentOrigin.NETWORK, "/c3" to ContentOrigin.NETWORK),
                    content.mangaPrefetchCalls,
                )
                assertEquals(1, content.mangaPrefetchCalls.count { pair -> pair.first == "/c2" })
            }
        }

    private fun seedChapters(
        database: TachiDatabase,
        workId: Long,
        paths: List<String>,
    ) {
        paths.forEachIndexed { index, path ->
            insertChapter(
                database = database,
                workId = workId,
                path = path,
                title = "Chapter ${index + 1}",
                sourceOrder = (paths.size - 1 - index).toLong(),
            )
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

    private class RecordingContentLoader(
        private val pagesByChapter: Map<String, List<String>>,
        private val prefetchMangaResult: suspend (String) -> Boolean = { true },
    ) : ReaderContentLoader {
        var isDownloaded: Boolean = false
        var isOnline: Boolean = true
        val mangaPrefetchCalls = mutableListOf<Pair<String, ContentOrigin>>()
        var chapterDownloadedChecks: Int = 0
            private set
        var networkAvailableChecks: Int = 0
            private set

        override suspend fun mangaPageNames(
            key: WorkKey,
            chapterPath: String,
        ): ChapterContentResult<List<String>> =
            ChapterContentResult.Ready(pagesByChapter[chapterPath] ?: listOf("0", "1"))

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

        override suspend fun novelText(
            key: WorkKey,
            chapterPath: String,
        ): ChapterContentResult<String> = ChapterContentResult.Failed(ChapterContentFailure.EMPTY)

        override suspend fun isChapterDownloaded(
            key: WorkKey,
            chapterPath: String,
        ): Boolean {
            chapterDownloadedChecks += 1

            return isDownloaded
        }

        override suspend fun isNetworkAvailable(key: WorkKey): Boolean {
            networkAvailableChecks += 1

            return isOnline
        }

        override suspend fun prefetchMangaChapter(
            key: WorkKey,
            chapterPath: String,
            origin: ContentOrigin,
        ): Boolean {
            mangaPrefetchCalls += chapterPath to origin

            return prefetchMangaResult(chapterPath)
        }

        override suspend fun prefetchNovelChapter(
            key: WorkKey,
            chapterPath: String,
            origin: ContentOrigin,
        ): Boolean = false
    }
}
