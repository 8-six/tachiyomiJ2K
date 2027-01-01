package eu.kanade.tachiyomi.feature.reader.novel.state

import androidx.compose.ui.graphics.ImageBitmap
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.WorkCustomInfo
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.session.ContentOrigin
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.NovelChapterContent
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
import eu.kanade.tachiyomi.feature.reader.shared.ReaderError
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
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

@Suppress("LargeClass") // Preload and navigation regressions share the database fixture.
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
                        ): ChapterContentResult<String> {
                            textRequests += chapterPath

                            return ChapterContentResult.Ready(
                                if (chapterPath == "/c1") "First chapter." else "Second chapter.",
                            )
                        }
                    }

                val downloads = RecordingReaderDownloads()
                val viewModel =
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services =
                            novelServices(
                                database = database,
                                library = library,
                                content = content,
                                downloads = downloads,
                            ),
                    )

                advanceUntilIdle()

                assertEquals(listOf("/c1"), textRequests)
                assertEquals(listOf("/c1"), downloads.opened)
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
                // Each opened chapter is reported, so the app can queue the chapters ahead of it.
                assertEquals(listOf("/c1", "/c2"), downloads.opened)

                viewModel.onEvent(NovelReaderEvent.OffsetShown(3L))
                viewModel.onEvent(NovelReaderEvent.PreviousChapterEndRequested)
                advanceUntilIdle()

                assertEquals("Chapter 1", viewModel.state.value.chapterTitle)
                assertEquals("First chapter.".length.toLong(), viewModel.state.value.offset)
            }
        }

    @Test
    fun `a chapter that fails can be left for the next one`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))

                seedChapters(
                    database = database,
                    workId = insertNovelWork(database = database),
                    paths = listOf("/c1", "/c2"),
                )

                val content =
                    object : ReaderContentLoader by RecordingContentLoader() {
                        override suspend fun novelChapter(
                            key: WorkKey,
                            chapterPath: String,
                        ): ChapterContentResult<NovelChapterContent> =
                            if (chapterPath == "/c1") {
                                ChapterContentResult.Failed(ChapterContentFailure.EMPTY)
                            } else {
                                ChapterContentResult.Ready(NovelChapterContent(text = "Second chapter."))
                            }
                    }

                val viewModel =
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = novelServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                assertEquals(ReaderError.CONTENT_EMPTY, viewModel.state.value.error)
                assertEquals("/c1", viewModel.state.value.currentChapterPath)

                viewModel.onEvent(NovelReaderEvent.NextChapterRequested)
                advanceUntilIdle()

                assertNull(viewModel.state.value.error)
                assertEquals("Second chapter.", viewModel.state.value.text)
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
                        ): ChapterContentResult<String> = ChapterContentResult.Failed(ChapterContentFailure.NETWORK)
                    }

                val viewModel =
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = novelServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()

                assertFalse(viewModel.state.value.isLoading)
                assertEquals(ReaderError.CONTENT_NETWORK, viewModel.state.value.error)
                assertEquals("", viewModel.state.value.text)
            }
        }

    @Test
    fun `a failed chapter keeps the user's own title and what the source said`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertNovelWork(database = database)

                insertChapter(database = database, workId = workId, path = "/c1", title = "Chapter 1", sourceOrder = 0L)

                val content =
                    object : ReaderContentLoader by RecordingContentLoader() {
                        override suspend fun novelChapter(
                            key: WorkKey,
                            chapterPath: String,
                        ): ChapterContentResult<NovelChapterContent> =
                            ChapterContentResult.Failed(
                                reason = ChapterContentFailure.SOURCE_ERROR,
                                detail = "HTTP error 500",
                            )
                    }

                val services = novelServices(database = database, library = library, content = content)

                services.editing.custom.edit(key = key, info = WorkCustomInfo(title = "My title"))

                val viewModel = NovelReaderViewModel(key = key, startChapterPath = "/c1", services = services)

                advanceUntilIdle()

                val state = viewModel.state.value

                assertEquals(ReaderError.CONTENT_SOURCE_ERROR, state.error)
                assertEquals("HTTP error 500", state.errorDetail)
                assertEquals("My title", state.title)
                assertEquals("Chapter 1", state.chapterTitle)
            }
        }

    @Test
    fun `reload loads the open chapter again with its new text`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertNovelWork(database = database)

                insertChapter(database = database, workId = workId, path = "/c1", title = "Chapter 1", sourceOrder = 1L)

                var calls = 0
                val content =
                    object : ReaderContentLoader by RecordingContentLoader() {
                        override suspend fun novelChapter(
                            key: WorkKey,
                            chapterPath: String,
                        ): ChapterContentResult<NovelChapterContent> {
                            calls += 1

                            return ChapterContentResult.Ready(NovelChapterContent(text = "Text $calls"))
                        }
                    }

                val viewModel =
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = novelServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.ReloadRequested)
                advanceUntilIdle()

                assertEquals("Text 2", viewModel.state.value.text)
                assertEquals("/c1", viewModel.state.value.currentChapterPath)
            }
        }

    @Test
    fun `retry after a timeout loads the chapter again`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertNovelWork(database = database)

                insertChapter(database = database, workId = workId, path = "/c1", title = "Chapter 1", sourceOrder = 1L)

                var calls = 0
                val content =
                    object : ReaderContentLoader by RecordingContentLoader() {
                        override suspend fun novelChapter(
                            key: WorkKey,
                            chapterPath: String,
                        ): ChapterContentResult<NovelChapterContent> {
                            calls += 1

                            return if (calls == 1) {
                                ChapterContentResult.Failed(ChapterContentFailure.TIMEOUT)
                            } else {
                                ChapterContentResult.Ready(NovelChapterContent(text = "Back again"))
                            }
                        }
                    }

                val viewModel =
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = novelServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()

                assertEquals(ReaderError.CONTENT_TIMEOUT, viewModel.state.value.error)

                viewModel.onEvent(NovelReaderEvent.RetryRequested)
                advanceUntilIdle()

                assertEquals(2, calls)
                assertNull(viewModel.state.value.error)
                assertEquals("Back again", viewModel.state.value.text)
            }
        }

    @Test
    fun `below the novel preload trigger does not prefetch the next chapter`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertNovelWork(database = database)

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content = RecordingContentLoader(textsByChapter = mapOf("/c1" to "x".repeat(100)))
                val viewModel =
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = novelServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.OffsetShown(79L))
                advanceUntilIdle()

                assertTrue(content.novelPrefetchCalls.isEmpty())
                assertEquals(0, content.chapterDownloadedChecks)
                assertEquals(0, content.networkAvailableChecks)
            }
        }

    @Test
    fun `downloaded next novel chapter prefetches from downloads even offline`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertNovelWork(database = database)

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content =
                    RecordingContentLoader(textsByChapter = mapOf("/c1" to "x".repeat(100))).apply {
                        isDownloaded = true
                        isOnline = false
                    }

                val viewModel =
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = novelServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.OffsetShown(80L))
                advanceUntilIdle()

                assertEquals(listOf("/c2" to ContentOrigin.DOWNLOADED), content.novelPrefetchCalls)
            }
        }

    @Test
    fun `online novel chapter that is not downloaded prefetches from the network`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertNovelWork(database = database)

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content = RecordingContentLoader(textsByChapter = mapOf("/c1" to "x".repeat(100)))
                val viewModel =
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = novelServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.OffsetShown(80L))
                advanceUntilIdle()

                assertEquals(listOf("/c2" to ContentOrigin.NETWORK), content.novelPrefetchCalls)
            }
        }

    @Test
    fun `offline novel chapter that is not downloaded skips prefetching`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertNovelWork(database = database)

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content =
                    RecordingContentLoader(textsByChapter = mapOf("/c1" to "x".repeat(100))).apply {
                        isOnline = false
                    }

                val viewModel =
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = novelServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.OffsetShown(80L))
                advanceUntilIdle()

                assertTrue(content.novelPrefetchCalls.isEmpty())
                assertEquals(1, content.chapterDownloadedChecks)
                assertEquals(1, content.networkAvailableChecks)
            }
        }

    @Test
    fun `novel prefetches at eighty percent`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertNovelWork(database = database)

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content = RecordingContentLoader(textsByChapter = mapOf("/c1" to "x".repeat(100)))
                val viewModel =
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = novelServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.OffsetShown(79L))
                advanceUntilIdle()
                assertTrue(content.novelPrefetchCalls.isEmpty())

                viewModel.onEvent(NovelReaderEvent.OffsetShown(80L))
                advanceUntilIdle()

                assertEquals(listOf("/c2" to ContentOrigin.NETWORK), content.novelPrefetchCalls)
            }
        }

    @Test
    fun `novel end reached prefetches the next chapter even below the percentage`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertNovelWork(database = database)

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content = RecordingContentLoader(textsByChapter = mapOf("/c1" to "x".repeat(100)))
                val viewModel =
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = novelServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.OffsetShown(0L))
                advanceUntilIdle()
                assertTrue(content.novelPrefetchCalls.isEmpty())

                viewModel.onEvent(NovelReaderEvent.EndReached)
                advanceUntilIdle()

                assertEquals(listOf("/c2" to ContentOrigin.NETWORK), content.novelPrefetchCalls)
            }
        }

    @Test
    fun `content that fits the viewport prefetches next chapter without marking read`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertNovelWork(database = database)

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content = RecordingContentLoader(textsByChapter = mapOf("/c1" to "short"))
                val viewModel =
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = novelServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.ContentFitsViewport)
                advanceUntilIdle()

                assertEquals(listOf("/c2" to ContentOrigin.NETWORK), content.novelPrefetchCalls)

                val chapter = checkNotNull(library.getWork(key)).chapters.first { it.path == "/c1" }

                assertEquals(ReadingPosition.Text(0L), chapter.position)
                assertFalse(chapter.isRead)
            }
        }

    @Test
    fun `loading and loaded next novel chapter are not prefetched twice`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertNovelWork(database = database)
                val gate = CompletableDeferred<Boolean>()
                var cancelled = 0
                var completed = 0

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content =
                    RecordingContentLoader(
                        textsByChapter = mapOf("/c1" to "x".repeat(100)),
                        prefetchNovelResult = {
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
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = novelServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.EndReached)
                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.EndReached)
                advanceUntilIdle()

                assertEquals(1, content.novelPrefetchCalls.size)
                assertEquals(1, content.chapterDownloadedChecks)
                assertEquals(1, content.networkAvailableChecks)
                assertEquals(0, cancelled)
                assertEquals(0, completed)

                gate.complete(true)
                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.EndReached)
                advanceUntilIdle()

                assertEquals(1, content.novelPrefetchCalls.size)
                assertEquals(1, content.chapterDownloadedChecks)
                assertEquals(1, content.networkAvailableChecks)
                assertEquals(0, cancelled)
                assertEquals(1, completed)
            }
        }

    @Test
    fun `failed novel preload is throttled and retried after progress advances`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertNovelWork(database = database)
                var attempts = 0

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content =
                    RecordingContentLoader(
                        textsByChapter = mapOf("/c1" to "x".repeat(100)),
                        prefetchNovelResult = {
                            attempts += 1
                            attempts >= 2
                        },
                    )
                val viewModel =
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = novelServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.OffsetShown(80L))
                advanceUntilIdle()
                assertEquals(1, content.novelPrefetchCalls.size)

                viewModel.onEvent(NovelReaderEvent.OffsetShown(80L))
                advanceUntilIdle()
                assertEquals(1, content.novelPrefetchCalls.size)

                viewModel.onEvent(NovelReaderEvent.OffsetShown(85L))
                advanceUntilIdle()
                assertEquals(2, content.novelPrefetchCalls.size)
                assertEquals(2, content.chapterDownloadedChecks)
                assertEquals(2, content.networkAvailableChecks)

                viewModel.onEvent(NovelReaderEvent.OffsetShown(85L))
                advanceUntilIdle()
                assertEquals(2, content.novelPrefetchCalls.size)
            }
        }

    @Test
    fun `throwing novel preload fails softly and can be retried`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertNovelWork(database = database)
                var attempts = 0

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content =
                    RecordingContentLoader(
                        textsByChapter = mapOf("/c1" to "x".repeat(100)),
                        prefetchNovelResult = {
                            attempts += 1

                            if (attempts == 1) error("preload failed") else true
                        },
                    )
                val viewModel =
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = novelServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.OffsetShown(80L))
                advanceUntilIdle()
                assertEquals(1, content.novelPrefetchCalls.size)

                viewModel.onEvent(NovelReaderEvent.OffsetShown(80L))
                advanceUntilIdle()
                assertEquals(1, content.novelPrefetchCalls.size)

                viewModel.onEvent(NovelReaderEvent.OffsetShown(85L))
                advanceUntilIdle()
                assertEquals(2, content.novelPrefetchCalls.size)

                viewModel.onEvent(NovelReaderEvent.OffsetShown(85L))
                advanceUntilIdle()
                assertEquals(2, content.novelPrefetchCalls.size)
                assertEquals(2, content.chapterDownloadedChecks)
                assertEquals(2, content.networkAvailableChecks)
            }
        }

    @Test
    fun `failed end transition preload retries after leaving and re-entering the end`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertNovelWork(database = database)
                var attempts = 0

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content =
                    RecordingContentLoader(
                        textsByChapter = mapOf("/c1" to "x".repeat(100)),
                        prefetchNovelResult = {
                            attempts += 1
                            attempts >= 2
                        },
                    )
                val viewModel =
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = novelServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.EndReached)
                advanceUntilIdle()
                assertEquals(1, content.novelPrefetchCalls.size)

                viewModel.onEvent(NovelReaderEvent.EndReached)
                advanceUntilIdle()
                assertEquals(1, content.novelPrefetchCalls.size)

                viewModel.onEvent(NovelReaderEvent.OffsetShown(0L))
                advanceUntilIdle()
                assertEquals(1, content.novelPrefetchCalls.size)

                viewModel.onEvent(NovelReaderEvent.EndReached)
                advanceUntilIdle()
                assertEquals(2, content.novelPrefetchCalls.size)
                assertEquals(2, content.chapterDownloadedChecks)
                assertEquals(2, content.networkAvailableChecks)
            }
        }

    @Test
    fun `preload recovers after network becomes available on a later trigger`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertNovelWork(database = database)

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content =
                    RecordingContentLoader(textsByChapter = mapOf("/c1" to "x".repeat(100))).apply {
                        isOnline = false
                    }

                val viewModel =
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = novelServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.OffsetShown(80L))
                advanceUntilIdle()

                assertTrue(content.novelPrefetchCalls.isEmpty())
                assertEquals(1, content.chapterDownloadedChecks)
                assertEquals(1, content.networkAvailableChecks)

                content.isOnline = true
                viewModel.onEvent(NovelReaderEvent.OffsetShown(80L))
                advanceUntilIdle()

                assertEquals(listOf("/c2" to ContentOrigin.NETWORK), content.novelPrefetchCalls)
                assertEquals(2, content.chapterDownloadedChecks)
                assertEquals(2, content.networkAvailableChecks)
            }
        }

    @Test
    fun `stale downloaded fact refreshes to the network on a transition-edge retry`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertNovelWork(database = database)
                var attempts = 0

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content =
                    RecordingContentLoader(
                        textsByChapter = mapOf("/c1" to "x".repeat(100)),
                        prefetchNovelResult = {
                            attempts += 1
                            attempts >= 2
                        },
                    ).apply {
                        isDownloaded = true
                        isOnline = false
                    }

                val viewModel =
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = novelServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.EndReached)
                advanceUntilIdle()

                assertEquals(listOf("/c2" to ContentOrigin.DOWNLOADED), content.novelPrefetchCalls)
                assertEquals(1, content.chapterDownloadedChecks)
                assertEquals(1, content.networkAvailableChecks)

                content.isDownloaded = false
                content.isOnline = true
                viewModel.onEvent(NovelReaderEvent.OffsetShown(0L))
                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.EndReached)
                advanceUntilIdle()

                assertEquals(
                    listOf("/c2" to ContentOrigin.DOWNLOADED, "/c2" to ContentOrigin.NETWORK),
                    content.novelPrefetchCalls,
                )
                assertEquals(2, content.chapterDownloadedChecks)
                assertEquals(2, content.networkAvailableChecks)
            }
        }

    @Test
    fun `near-end trigger supersedes a pending decision query`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertNovelWork(database = database)
                var queryCalls = 0
                val pending = CompletableDeferred<Boolean>()

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2"))
                val content =
                    RecordingContentLoader(
                        textsByChapter = mapOf("/c1" to "x".repeat(100)),
                        chapterDownloadedResult = { _ ->
                            queryCalls += 1

                            if (queryCalls == 1) pending.await() else false
                        },
                    )
                val viewModel =
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = novelServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.OffsetShown(10L))
                advanceUntilIdle()

                assertEquals(0, queryCalls)

                viewModel.onEvent(NovelReaderEvent.OffsetShown(80L))
                advanceUntilIdle()

                assertEquals(1, queryCalls)
                assertTrue(content.novelPrefetchCalls.isEmpty())

                viewModel.onEvent(NovelReaderEvent.OffsetShown(90L))
                advanceUntilIdle()

                assertEquals(2, queryCalls)
                assertEquals(listOf("/c2" to ContentOrigin.NETWORK), content.novelPrefetchCalls)
            }
        }

    @Test
    fun `moving novel chapter cancels a delayed preload and resets the target`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertNovelWork(database = database)
                val gate = CompletableDeferred<Boolean>()
                val cancelled = mutableListOf<String>()

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2", "/c3"))
                val content =
                    RecordingContentLoader(
                        textsByChapter =
                            mapOf(
                                "/c1" to "x".repeat(100),
                                "/c2" to "y".repeat(100),
                            ),
                        prefetchNovelResult = { chapterPath ->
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
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = novelServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.EndReached)
                advanceUntilIdle()
                assertEquals(listOf("/c2" to ContentOrigin.NETWORK), content.novelPrefetchCalls)

                viewModel.onEvent(NovelReaderEvent.NextChapterRequested)
                advanceUntilIdle()

                assertEquals(listOf("/c2"), cancelled)
                assertEquals("Chapter 2", viewModel.state.value.chapterTitle)

                viewModel.onEvent(NovelReaderEvent.EndReached)
                advanceUntilIdle()

                assertEquals(
                    listOf("/c2" to ContentOrigin.NETWORK, "/c3" to ContentOrigin.NETWORK),
                    content.novelPrefetchCalls,
                )
            }
        }

    @Test
    fun `switching to a preloaded novel chapter does not prefetch the old target again`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, StandardTestDispatcher(testScheduler))
                val workId = insertNovelWork(database = database)

                seedChapters(database = database, workId = workId, paths = listOf("/c1", "/c2", "/c3"))
                val content =
                    RecordingContentLoader(
                        textsByChapter =
                            mapOf(
                                "/c1" to "x".repeat(100),
                                "/c2" to "y".repeat(100),
                            ),
                    )
                val viewModel =
                    NovelReaderViewModel(
                        key = key,
                        startChapterPath = "/c1",
                        services = novelServices(database = database, library = library, content = content),
                    )

                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.EndReached)
                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.NextChapterRequested)
                advanceUntilIdle()
                viewModel.onEvent(NovelReaderEvent.EndReached)
                advanceUntilIdle()

                assertEquals(
                    listOf("/c2" to ContentOrigin.NETWORK, "/c3" to ContentOrigin.NETWORK),
                    content.novelPrefetchCalls,
                )
                assertEquals(1, content.novelPrefetchCalls.count { pair -> pair.first == "/c2" })
            }
        }
}
