@file:Suppress("MissingUseCall", "OVERRIDE_DEPRECATION", "MultilineRawStringIndentation") // MockWebServer; Source.lang.

package eu.kanade.tachiyomi.data.reader

import android.app.Application
import android.graphics.Bitmap
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.download.DownloadLayout
import eu.kanade.tachiyomi.core.download.FileDownloadStorage
import eu.kanade.tachiyomi.core.download.OfflineChapterReader
import eu.kanade.tachiyomi.core.novel.text.NovelImageBlock
import eu.kanade.tachiyomi.data.local.AppLocalRoots
import eu.kanade.tachiyomi.data.source.SourceEntries
import eu.kanade.tachiyomi.data.source.UnstoredSourceEntries
import eu.kanade.tachiyomi.domain.session.ContentOrigin
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.extension.novel.NovelTextSource
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.NovelChapterContent
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
import eu.kanade.tachiyomi.feature.reader.shared.ReaderNetworkStatus
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.local.LocalRoots
import eu.kanade.tachiyomi.source.local.LocalSource
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.Headers
import okhttp3.OkHttpClient
import okhttp3.Response
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@Suppress("LargeClass") // Loader regressions share the MockWebServer route fixture and download helpers.
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AppReaderContentLoaderTest {
    private val server = MockWebServer()
    private val routes = mutableMapOf<String, () -> MockResponse>()
    private val requests = mutableListOf<RecordedRequest>()
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var baseUrl: String
    private lateinit var client: OkHttpClient
    private lateinit var driver: SqlDriver
    private lateinit var library: LibraryRepository

    @Before
    fun setUp() {
        val application = RuntimeEnvironment.getApplication() as Application

        driver = AndroidSqliteDriver(TachiDatabase.Schema, application, null)
        library = LibraryRepository(TachiDatabase(driver), testDispatcher)
        server.dispatcher =
            object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val path = request.url.encodedPath

                    synchronized(requests) { requests += request }

                    val route = synchronized(routes) { routes[path] }

                    return route?.invoke() ?: MockResponse.Builder().code(404).build()
                }
            }

        server.start()
        baseUrl = server.url("/").toString().removeSuffix("/")
        client = OkHttpClient()
    }

    @After
    fun tearDown() {
        server.close()
        driver.close()
    }

    @Test
    fun `missing source fails all reader content requests`() =
        runTest {
            val loader = loader()
            val key = WorkKey(sourceId = 42L, path = "work")
            val expected = ChapterContentResult.Failed(ChapterContentFailure.SOURCE_MISSING)

            assertEquals(expected, loader.mangaPageNames(key = key, chapterPath = "/chapter"))
            assertEquals(expected, loader.mangaPage(key = key, chapterPath = "/chapter", name = "0"))
            assertEquals(expected, loader.novelText(key = key, chapterPath = "/chapter"))
        }

    @Test
    fun `a novel chapter keeps the html its text came from`() =
        runTest {
            val html = "<h1>One</h1><p>Two <b>three</b></p>"
            val novel = TestNovelSource { html }
            val loader = loader(registry(novel))
            val key = WorkKey(sourceId = novel.id, path = "work")

            assertEquals(
                ChapterContentResult.Ready(NovelChapterContent(text = "One\n\nTwo three", html = html)),
                loader.novelChapter(key = key, chapterPath = "/chapter"),
            )
            assertEquals(
                ChapterContentResult.Ready("One\n\nTwo three"),
                loader.novelText(key = key, chapterPath = "/chapter"),
            )
            assertEquals(1, novel.textCalls)
        }

    @Test
    fun `a source gets the chapter as it was stored, not only its path`() =
        runTest {
            val stored =
                object : SourceEntries by UnstoredSourceEntries {
                    override suspend fun chapter(
                        key: WorkKey,
                        chapterPath: String,
                    ): SChapter =
                        SChapter.create().apply { memo = buildJsonObject { put(key = "slug", value = "work-1a2b") } }
                }

            val novel = TestNovelSource { chapter -> "<p>${chapter.memo["slug"]}</p>" }
            val result =
                loader(sources = registry(novel), entries = stored)
                    .novelText(key = WorkKey(novel.id, "work"), chapterPath = "/chapter")

            assertEquals(ChapterContentResult.Ready("\"work-1a2b\""), result)
        }

    @Test
    fun `a novel chapter with only a picture opens`() =
        runTest {
            val novel = TestNovelSource { """<div><img src="https://example.org/map.png"></div>""" }
            val result = loader(registry(novel)).novelChapter(key = WorkKey(novel.id, "work"), chapterPath = "/map")

            assertEquals(NovelImageBlock.OBJECT.toString(), ready(result).text)
        }

    @Test
    fun `a source that times out by itself fails the chapter`() =
        runTest {
            val novel = TestNovelSource { withTimeout(0) { "<p>late</p>" } }
            val result = loader(registry(novel)).novelChapter(key = WorkKey(novel.id, "work"), chapterPath = "/slow")

            assertEquals(ChapterContentResult.Failed(ChapterContentFailure.TIMEOUT), result)
        }

    @Test
    fun `a damaged page of a local archive is unreadable and does not throw`() =
        runTest {
            val application = RuntimeEnvironment.getApplication() as Application
            val archive = checkNotNull(application.getExternalFilesDir(null)).resolve("local/damaged/chapter.cbz")

            check(archive.parentFile?.mkdirs() == true)

            try {
                archive.writeBytes(damagedArchive(page = "page.png"))

                assertEquals(
                    ChapterContentResult.Failed(ChapterContentFailure.UNREADABLE),
                    loader().mangaPageBytes(
                        key = WorkKey(sourceId = LocalSource.ID, path = "damaged"),
                        chapterPath = "damaged/chapter.cbz",
                        name = "page.png",
                    ),
                )
            } finally {
                archive.parentFile?.deleteRecursively()
            }
        }

    @Test
    fun `remote sources of the wrong kind are rejected`() =
        runTest {
            val novel = TestNovelSource { "<p>text</p>" }
            val http = TestHttpSource(baseUrl, client) { emptyList() }
            val loader = loader(registry(novel, http))

            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.UNSUPPORTED_SOURCE),
                loader.mangaPageNames(key = WorkKey(novel.id, "work"), chapterPath = "/chapter"),
            )
            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.UNSUPPORTED_SOURCE),
                loader.mangaPage(key = WorkKey(novel.id, "work"), chapterPath = "/chapter", name = "0"),
            )
            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.UNSUPPORTED_SOURCE),
                loader.novelText(key = WorkKey(http.id, "work"), chapterPath = "/chapter"),
            )
        }

    @Test
    fun `local pages can be listed and decoded one at a time`() =
        runTest {
            val application = RuntimeEnvironment.getApplication() as Application
            val root = checkNotNull(application.getExternalFilesDir(null)).resolve("local")
            val chapter = root.resolve("reader-test/chapter")
            val imageFile = chapter.resolve("page.png")
            val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
            val loader: ReaderContentLoader = loader()
            val key = WorkKey(sourceId = 0L, path = "reader-test")

            check(chapter.mkdirs())

            try {
                imageFile.outputStream().use { stream ->
                    check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream))
                }

                val names = loader.mangaPageNames(key = key, chapterPath = "reader-test/chapter")
                val page = loader.mangaPage(key = key, chapterPath = "reader-test/chapter", name = "page.png")
                val absent = loader.mangaPage(key = key, chapterPath = "reader-test/chapter", name = "absent.png")

                assertEquals(ChapterContentResult.Ready(listOf("page.png")), names)
                assertTrue(page is ChapterContentResult.Ready)
                assertEquals(ChapterContentResult.Failed(ChapterContentFailure.FILE_NOT_FOUND), absent)
            } finally {
                bitmap.recycle()
                imageFile.delete()
                chapter.delete()
                chapter.parentFile?.delete()
            }
        }

    @Test
    fun `remote chapter pages download once and decode with source headers`() =
        runTest {
            val firstImage = pngBytes(width = 2, height = 3)
            val secondImage = pngBytes(width = 4, height = 2)

            textRoute(
                path = "/chapter/c1",
                text =
                    """
                    /page/1|
                    /page/2|/img/2.png
                    """.trimIndent(),
            )
            textRoute(path = "/page/1", text = "$baseUrl/img/1.png")
            bytesRoute(path = "/img/1.png", bytes = firstImage)
            bytesRoute(path = "/img/2.png", bytes = secondImage)

            val source = TestHttpSource(baseUrl, client, parseLines(baseUrl))
            val loader = loader(registry(source))
            val key = WorkKey(sourceId = source.id, path = "/work")

            assertEquals(
                ChapterContentResult.Ready(listOf("0", "1")),
                loader.mangaPageNames(key = key, chapterPath = "/chapter/c1"),
            )
            assertEquals(
                ChapterContentResult.Ready(listOf("0", "1")),
                loader.mangaPageNames(key = key, chapterPath = "/chapter/c1"),
            )

            val first = ready(loader.mangaPage(key = key, chapterPath = "/chapter/c1", name = "0"))

            assertEquals(2, first.width)
            assertEquals(3, first.height)
            assertEquals(2, ready(loader.mangaPage(key = key, chapterPath = "/chapter/c1", name = "0")).width)

            val second = ready(loader.mangaPage(key = key, chapterPath = "/chapter/c1", name = "1"))

            assertEquals(4, second.width)
            assertEquals(2, second.height)

            assertEquals(1, count("/chapter/c1"))
            assertEquals(1, count("/page/1"))
            assertEquals(0, count("/page/2"))
            assertEquals(1, count("/img/1.png"))
            assertEquals(1, count("/img/2.png"))
            assertEquals(TEST_USER_AGENT, lastRequest("/chapter/c1").headers["User-Agent"])
            assertEquals(TEST_USER_AGENT, lastRequest("/page/1").headers["User-Agent"])
            assertEquals(TEST_USER_AGENT, lastRequest("/img/1.png").headers["User-Agent"])
        }

    @Test
    fun `prefetch warms page bytes so the page request downloads only once`() =
        runTest {
            textRoute(path = "/chapter/c1", text = "/page/1|/img/1.png")
            textRoute(path = "/page/1", text = "$baseUrl/img/1.png")
            bytesRoute(path = "/img/1.png", bytes = pngBytes(width = 2, height = 3))

            val source = TestHttpSource(baseUrl, client, parseLines(baseUrl))
            val loader = loader(registry(source))
            val key = WorkKey(sourceId = source.id, path = "/work")

            assertEquals(
                ChapterContentResult.Ready(listOf("0")),
                loader.mangaPageNames(key = key, chapterPath = "/chapter/c1"),
            )
            loader.prefetchMangaPage(key = key, chapterPath = "/chapter/c1", name = "0")
            val page = ready(loader.mangaPage(key = key, chapterPath = "/chapter/c1", name = "0"))

            assertEquals(2, page.width)
            assertEquals(3, page.height)
            assertEquals(1, count("/img/1.png"))

            loader.prefetchMangaPage(key = key, chapterPath = "/chapter/c1", name = "99")
        }

    @Test
    fun `empty and oversized page lists are rejected before caching`() =
        runTest {
            val empty = TestHttpSource(baseUrl, client) { emptyList() }

            textRoute(path = "/chapter/empty", text = "")
            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.EMPTY),
                loader(registry(empty)).mangaPageNames(
                    key = WorkKey(empty.id, "/work"),
                    chapterPath = "/chapter/empty",
                ),
            )

            val oversized =
                TestHttpSource(baseUrl, client) {
                    List(RemoteReaderContent.MAX_PAGES_PER_CHAPTER + 1) { index -> Page(url = "/p$index") }
                }

            textRoute(path = "/chapter/large", text = "")
            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.TOO_LARGE),
                loader(registry(oversized)).mangaPageNames(
                    key = WorkKey(oversized.id, "/work"),
                    chapterPath = "/chapter/large",
                ),
            )
        }

    @Test
    fun `page list and page fetch failures map to their errors`() =
        runTest {
            route("/chapter/fail") { MockResponse.Builder().code(500).build() }
            route("/chapter/limited") { MockResponse.Builder().code(429).build() }
            textRoute(
                path = "/chapter/pages",
                text =
                    """
                    /page/missing-url|
                    /page/broken|
                    /page/missing-image|/img/missing.png
                    /page/bad|/img/bad.png
                    """.trimIndent(),
            )
            textRoute(path = "/page/missing-url", text = "  ")
            route("/page/broken") { MockResponse.Builder().code(500).build() }
            route("/img/missing.png") { MockResponse.Builder().code(500).build() }
            bytesRoute(path = "/img/bad.png", bytes = ByteArray(0))

            val source = TestHttpSource(baseUrl, client, parseLines(baseUrl))
            val loader = loader(registry(source))
            val key = WorkKey(source.id, "/work")

            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.SOURCE_ERROR, detail = "HTTP 500"),
                loader.mangaPageNames(key = key, chapterPath = "/chapter/fail"),
            )
            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.RATE_LIMITED),
                loader.mangaPageNames(key = key, chapterPath = "/chapter/limited"),
            )
            assertEquals(
                ChapterContentResult.Ready(listOf("0", "1", "2", "3")),
                loader.mangaPageNames(key = key, chapterPath = "/chapter/pages"),
            )
            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.PAGE_MISSING),
                loader.mangaPage(key = key, chapterPath = "/chapter/pages", name = "99"),
            )
            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.PAGE_MISSING),
                loader.mangaPage(key = key, chapterPath = "/chapter/pages", name = "page"),
            )
            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.PAGE_MISSING),
                loader.mangaPage(key = key, chapterPath = "/chapter/pages", name = "0"),
            )
            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.SOURCE_ERROR, detail = "HTTP 500"),
                loader.mangaPage(key = key, chapterPath = "/chapter/pages", name = "1"),
            )
            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.SOURCE_ERROR, detail = "HTTP 500"),
                loader.mangaPage(key = key, chapterPath = "/chapter/pages", name = "2"),
            )
            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.UNREADABLE),
                loader.mangaPage(key = key, chapterPath = "/chapter/pages", name = "3"),
            )
        }

    @Test
    fun `page larger than the limit is rejected`() =
        runTest {
            textRoute(path = "/chapter/large", text = "/page/large|/img/large.png")
            bytesRoute(
                path = "/img/large.png",
                bytes = ByteArray((RemoteReaderContent.MAX_PAGE_BYTES + 1).toInt()),
            )

            val source = TestHttpSource(baseUrl, client, parseLines(baseUrl))
            val loader = loader(registry(source))
            val key = WorkKey(source.id, "/work")

            assertEquals(
                ChapterContentResult.Ready(listOf("0")),
                loader.mangaPageNames(key = key, chapterPath = "/chapter/large"),
            )
            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.TOO_LARGE),
                loader.mangaPage(key = key, chapterPath = "/chapter/large", name = "0"),
            )
        }

    @Test
    fun `remote novel text extracts paragraphs and caches the chapter`() =
        runTest {
            val source =
                TestNovelSource { chapter ->
                    when (chapter.url) {
                        "/empty" -> "<html><body> <div> </div></body></html>"
                        "/fail" -> error("plugin failure")
                        else -> "<html><body><h2>Title</h2><p>First</p><p> Second </p></body></html>"
                    }
                }

            val loader = loader(registry(source))
            val key = WorkKey(source.id, "/novel")

            val expectedText =
                """
                Title

                First

                Second
                """.trimIndent()

            assertEquals(
                ChapterContentResult.Ready(expectedText),
                loader.novelText(key = key, chapterPath = "/chapter/1"),
            )
            assertEquals(
                ChapterContentResult.Ready(expectedText),
                loader.novelText(key = key, chapterPath = "/chapter/1"),
            )
            assertEquals(1, source.textCalls)
            assertEquals("/chapter/1", source.lastChapterUrl)
            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.EMPTY),
                loader.novelText(key = key, chapterPath = "/empty"),
            )
            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.SOURCE_ERROR, detail = "plugin failure"),
                loader.novelText(key = key, chapterPath = "/fail"),
            )
        }

    @Test
    fun `prefetching a remote manga chapter warms names and first page for the next open`() =
        runTest {
            textRoute(path = "/chapter/c2", text = "/page/1")
            textRoute(path = "/page/1", text = "$baseUrl/img/1.png")
            bytesRoute(path = "/img/1.png", bytes = pngBytes(width = 2, height = 3))

            val source = TestHttpSource(baseUrl, client, parseLines(baseUrl))
            val loader = loader(registry(source))
            val key = WorkKey(sourceId = source.id, path = "/work")
            val chapterPath = "/chapter/c2"

            assertTrue(
                loader.prefetchMangaChapter(key = key, chapterPath = chapterPath, origin = ContentOrigin.NETWORK),
            )
            assertEquals(1, count("/chapter/c2"))
            assertEquals(1, count("/page/1"))
            assertEquals(1, count("/img/1.png"))

            assertEquals(
                ChapterContentResult.Ready(listOf("0")),
                loader.mangaPageNames(key = key, chapterPath = chapterPath),
            )
            val page = ready(loader.mangaPage(key = key, chapterPath = chapterPath, name = "0"))

            assertEquals(2, page.width)
            assertEquals(3, page.height)
            assertEquals(1, count("/chapter/c2"))
            assertEquals(1, count("/page/1"))
            assertEquals(1, count("/img/1.png"))
        }

    @Test
    fun `prefetching a remote novel chapter reuses its text on open`() =
        runTest {
            val source = TestNovelSource { "<html><body><p>First</p></body></html>" }
            val loader = loader(registry(source))
            val key = WorkKey(source.id, "/novel")
            val chapterPath = "/chapter/1"

            assertTrue(
                loader.prefetchNovelChapter(key = key, chapterPath = chapterPath, origin = ContentOrigin.NETWORK),
            )
            assertEquals(ChapterContentResult.Ready("First"), loader.novelText(key = key, chapterPath = chapterPath))
            assertEquals(1, source.textCalls)
            assertTrue(
                loader.prefetchNovelChapter(key = key, chapterPath = chapterPath, origin = ContentOrigin.NETWORK),
            )
            assertEquals(1, source.textCalls)
        }

    @Test
    fun `prefetching a broken downloaded manga chapter fails without using the network`() =
        runTest {
            val application = RuntimeEnvironment.getApplication() as Application
            val source = TestHttpSource(baseUrl, client, parseLines(baseUrl))
            val loader = loader(registry(source))
            val key = WorkKey(sourceId = source.id, path = "/work/broken")
            val chapterPath = "/chapter/broken"

            textRoute(path = chapterPath, text = "/page/1|/img/1.png")
            seedWork(key = key, workTitle = "Broken Work", chapterPath = chapterPath, chapterTitle = "Chapter 2")

            try {
                check(File(application.filesDir, "downloads/Reader test/Broken Work/Chapter 2").mkdirs())

                assertFalse(
                    loader
                        .prefetchMangaChapter(key = key, chapterPath = chapterPath, origin = ContentOrigin.DOWNLOADED),
                )
                assertEquals(0, count(chapterPath))

                assertEquals(
                    ChapterContentResult.Failed(ChapterContentFailure.UNREADABLE),
                    loader.mangaPageNames(key = key, chapterPath = chapterPath),
                )
                assertEquals(0, count(chapterPath))
            } finally {
                clearDownloads(application = application)
            }
        }

    @Test
    fun `prefetching a downloaded manga chapter reads only the download`() =
        runTest {
            val application = RuntimeEnvironment.getApplication() as Application
            val source = TestHttpSource(baseUrl, client, parseLines(baseUrl))
            val loader = loader(registry(source))
            val key = WorkKey(sourceId = source.id, path = "/work/downloaded")
            val chapterPath = "/chapter/downloaded"

            seedWork(key = key, workTitle = "Downloaded Work", chapterPath = chapterPath, chapterTitle = "Chapter 2")
            writeDownloaded(
                application = application,
                path = "Reader test/Downloaded Work/Chapter 2/001.png",
                bytes = pngBytes(width = 2, height = 3),
            )

            try {
                assertTrue(loader.isChapterDownloaded(key = key, chapterPath = chapterPath))
                assertFalse(loader.isChapterDownloaded(key = key, chapterPath = "/chapter/missing"))
                assertTrue(
                    loader
                        .prefetchMangaChapter(key = key, chapterPath = chapterPath, origin = ContentOrigin.DOWNLOADED),
                )
                assertEquals(
                    ChapterContentResult.Ready(listOf("001.png")),
                    loader.mangaPageNames(key = key, chapterPath = chapterPath),
                )

                val page = ready(loader.mangaPage(key = key, chapterPath = chapterPath, name = "001.png"))

                assertEquals(2, page.width)
                assertEquals(3, page.height)
                assertEquals(0, count(chapterPath))
            } finally {
                clearDownloads(application = application)
            }
        }

    @Test
    fun `prefetching a broken downloaded novel chapter fails without using the network`() =
        runTest {
            val application = RuntimeEnvironment.getApplication() as Application
            val source = TestNovelSource { "<p>Network text</p>" }
            val loader = loader(registry(source))
            val key = WorkKey(sourceId = source.id, path = "/novel/broken")
            val chapterPath = "/chapter/broken"

            seedWork(
                key = key,
                workTitle = "Broken Novel",
                chapterPath = chapterPath,
                chapterTitle = "Chapter 2",
                kind = MediaKind.NOVEL,
            )
            writeDownloaded(
                application = application,
                path = "Novel test/Broken Novel/Chapter 2/content.html",
                bytes = ByteArray(0),
            )

            try {
                assertFalse(
                    loader
                        .prefetchNovelChapter(key = key, chapterPath = chapterPath, origin = ContentOrigin.DOWNLOADED),
                )
                assertEquals(0, source.textCalls)
            } finally {
                clearDownloads(application = application)
            }
        }

    @Test
    fun `network availability follows the status except for local source chapters`() =
        runTest {
            val remoteKey = WorkKey(sourceId = 42L, path = "/work")
            val localKey = WorkKey(sourceId = LocalSource.ID, path = "local-work")

            assertFalse(loader(isNetworkAvailable = false).isNetworkAvailable(remoteKey))
            assertTrue(loader(isNetworkAvailable = true).isNetworkAvailable(remoteKey))
            assertTrue(loader(isNetworkAvailable = false).isNetworkAvailable(localKey))
        }

    @Test
    fun `local source prefetch reads local files instead of a remote source`() =
        runTest {
            val application = RuntimeEnvironment.getApplication() as Application
            val root = checkNotNull(application.getExternalFilesDir(null)).resolve("local")
            val chapterPath = "prefetch-test/chapter"
            val chapter = root.resolve(chapterPath)
            val imageFile = chapter.resolve("page.png")
            val bitmap = Bitmap.createBitmap(2, 3, Bitmap.Config.ARGB_8888)
            val loader = loader()
            val key = WorkKey(sourceId = LocalSource.ID, path = "prefetch-test")

            check(chapter.mkdirs())

            try {
                imageFile.outputStream().use { stream ->
                    check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream))
                }

                assertTrue(
                    loader.prefetchMangaChapter(key = key, chapterPath = chapterPath, origin = ContentOrigin.NETWORK),
                )
                assertEquals(
                    ChapterContentResult.Ready(listOf("page.png")),
                    loader.mangaPageNames(key = key, chapterPath = chapterPath),
                )
                assertEquals(2, ready(loader.mangaPage(key = key, chapterPath = chapterPath, name = "page.png")).width)
            } finally {
                bitmap.recycle()
                imageFile.delete()
                chapter.delete()
                chapter.parentFile?.delete()
            }
        }

    @Test
    fun `local source prefetch warms the novel text cache from an epub`() =
        runTest {
            val application = RuntimeEnvironment.getApplication() as Application
            val root = checkNotNull(application.getExternalFilesDir(null)).resolve("local")
            val directory = root.resolve("prefetch-novel")
            val book = directory.resolve("book.epub")
            val key = WorkKey(sourceId = LocalSource.ID, path = "prefetch-novel")
            val chapterPath = "prefetch-novel/book.epub#OEBPS/s0.xhtml"
            val loader = loader()

            check(directory.mkdirs())

            try {
                book.writeBytes(epubBytes(sectionBody = "<p>Local prefetched text</p>"))

                assertTrue(
                    loader.prefetchNovelChapter(key = key, chapterPath = chapterPath, origin = ContentOrigin.NETWORK),
                )
                assertTrue(book.delete())
                assertEquals(
                    ChapterContentResult.Ready("Local prefetched text"),
                    loader.novelText(key = key, chapterPath = chapterPath),
                )
            } finally {
                book.delete()
                directory.delete()
            }
        }

    @Test
    fun `local epub sections load on demand with their images from inside the book`() =
        runTest {
            val application = RuntimeEnvironment.getApplication() as Application
            val root = checkNotNull(application.getExternalFilesDir(null)).resolve("local")
            val directory = root.resolve("epub-images")
            val book = directory.resolve("book.epub")
            val key = WorkKey(sourceId = LocalSource.ID, path = "epub-images")
            val chapterPath = "epub-images/book.epub#OEBPS/s0.xhtml"

            check(directory.mkdirs())

            try {
                book.writeBytes(
                    epubBytes(
                        sectionBody = """<p>Pictured</p><img src="img/a.png"><img src="../outside.png">""",
                        extra = mapOf("OEBPS/img/a.png" to byteArrayOf(7, 8), "outside.png" to byteArrayOf(9)),
                    ),
                )

                val chapter = ready(loader().novelChapter(key = key, chapterPath = chapterPath))
                val copy = File(chapter.localImages.getValue("img/a.png").removePrefix("file://"))

                assertEquals("Pictured", chapter.text)
                assertEquals(setOf("img/a.png", "../outside.png"), chapter.localImages.keys)
                assertEquals(listOf<Byte>(7, 8), copy.readBytes().toList())
            } finally {
                directory.deleteRecursively()
            }
        }

    @Test
    fun `page warm-up never reaches the network while offline`() =
        runTest {
            textRoute(path = "/chapter/c1", text = "/page/1|/img/1.png")
            bytesRoute(path = "/img/1.png", bytes = pngBytes(width = 2, height = 3))

            val source = TestHttpSource(baseUrl, client, parseLines(baseUrl))
            val loader = loader(registry(source), isNetworkAvailable = false)

            loader
                .prefetchMangaPage(
                    key = WorkKey(sourceId = source.id, path = "/work"),
                    chapterPath = "/chapter/c1",
                    name = "0",
                )

            assertEquals(0, count("/chapter/c1"))
            assertEquals(0, count("/img/1.png"))
        }

    @Test
    fun `network prefetched names do not override a downloaded artifact that exists`() =
        runTest {
            val application = RuntimeEnvironment.getApplication() as Application

            textRoute(path = "/chapter/c2", text = "/page/1")
            textRoute(path = "/page/1", text = "$baseUrl/img/1.png")
            bytesRoute(path = "/img/1.png", bytes = pngBytes(width = 2, height = 3))

            val source = TestHttpSource(baseUrl, client, parseLines(baseUrl))
            val loader = loader(registry(source))
            val key = WorkKey(sourceId = source.id, path = "/work/downloaded-later")
            val chapterPath = "/chapter/c2"

            seedWork(
                key = key,
                workTitle = "Downloaded Later",
                chapterPath = chapterPath,
                chapterTitle = "Chapter 2",
            )

            try {
                assertTrue(
                    loader.prefetchMangaChapter(key = key, chapterPath = chapterPath, origin = ContentOrigin.NETWORK),
                )
                writeDownloaded(
                    application = application,
                    path = "Reader test/Downloaded Later/Chapter 2/001.png",
                    bytes = pngBytes(width = 4, height = 2),
                )

                assertEquals(
                    ChapterContentResult.Ready(listOf("001.png")),
                    loader.mangaPageNames(key = key, chapterPath = chapterPath),
                )
                val page = ready(loader.mangaPage(key = key, chapterPath = chapterPath, name = "001.png"))

                assertEquals(4, page.width)
                assertEquals(2, page.height)
                assertEquals(1, count(chapterPath))
            } finally {
                clearDownloads(application = application)
            }
        }

    @Test
    fun `downloaded names fall back to network after the artifact is removed`() =
        runTest {
            val application = RuntimeEnvironment.getApplication() as Application

            textRoute(path = "/chapter/c2", text = "/page/1")
            textRoute(path = "/page/1", text = "$baseUrl/img/1.png")
            bytesRoute(path = "/img/1.png", bytes = pngBytes(width = 2, height = 3))

            val source = TestHttpSource(baseUrl, client, parseLines(baseUrl))
            val loader = loader(registry(source))
            val key = WorkKey(sourceId = source.id, path = "/work/removed-download")
            val chapterPath = "/chapter/c2"

            seedWork(
                key = key,
                workTitle = "Removed Download",
                chapterPath = chapterPath,
                chapterTitle = "Chapter 2",
            )
            writeDownloaded(
                application = application,
                path = "Reader test/Removed Download/Chapter 2/001.png",
                bytes = pngBytes(width = 2, height = 3),
            )

            try {
                assertTrue(
                    loader
                        .prefetchMangaChapter(key = key, chapterPath = chapterPath, origin = ContentOrigin.DOWNLOADED),
                )
                assertEquals(
                    ChapterContentResult.Ready(listOf("001.png")),
                    loader.mangaPageNames(key = key, chapterPath = chapterPath),
                )

                clearDownloads(application = application)

                assertEquals(
                    ChapterContentResult.Ready(listOf("0")),
                    loader.mangaPageNames(key = key, chapterPath = chapterPath),
                )
                assertEquals(1, count(chapterPath))
            } finally {
                clearDownloads(application = application)
            }
        }

    @Test
    fun `network novel prefetch ignores downloaded text for the same chapter`() =
        runTest {
            val application = RuntimeEnvironment.getApplication() as Application
            val source = TestNovelSource { "<p>Network text</p>" }
            val loader = loader(registry(source))
            val key = WorkKey(sourceId = source.id, path = "/novel/downloaded-vs-network")
            val chapterPath = "/chapter/1"

            seedWork(
                key = key,
                workTitle = "Downloaded Novel",
                chapterPath = chapterPath,
                chapterTitle = "Chapter 1",
                kind = MediaKind.NOVEL,
            )
            writeDownloaded(
                application = application,
                path = "Novel test/Downloaded Novel/Chapter 1/content.html",
                bytes = "<html><body><p>Downloaded text</p></body></html>".toByteArray(),
            )

            try {
                assertTrue(
                    loader
                        .prefetchNovelChapter(key = key, chapterPath = chapterPath, origin = ContentOrigin.DOWNLOADED),
                )
                assertEquals(
                    ChapterContentResult.Ready("Downloaded text"),
                    loader.novelText(key = key, chapterPath = chapterPath),
                )
                assertEquals(0, source.textCalls)

                assertTrue(
                    loader.prefetchNovelChapter(key = key, chapterPath = chapterPath, origin = ContentOrigin.NETWORK),
                )
                assertEquals(1, source.textCalls)
                assertEquals(
                    ChapterContentResult.Ready("Downloaded text"),
                    loader.novelText(key = key, chapterPath = chapterPath),
                )

                clearDownloads(application = application)

                assertEquals(
                    ChapterContentResult.Ready("Network text"),
                    loader.novelText(key = key, chapterPath = chapterPath),
                )
                assertEquals(1, source.textCalls)
            } finally {
                clearDownloads(application = application)
            }
        }

    private fun <T> ready(result: ChapterContentResult<T>): T =
        when (result) {
            is ChapterContentResult.Ready -> result.content
            is ChapterContentResult.Failed -> throw AssertionError("Expected ready content but got ${result.reason}")
        }

    private fun loader(
        sources: SourceRegistry = SourceRegistry(),
        isNetworkAvailable: Boolean = true,
        entries: SourceEntries = UnstoredSourceEntries,
    ): AppReaderContentLoader {
        val application = RuntimeEnvironment.getApplication() as Application

        return AppReaderContentLoader(
            entries = entries,
            sourcesReady = {},
            application = application,
            localRoots = LocalRoots { AppLocalRoots.diskDirectories(application) },
            sources = sources,
            library = library,
            offlineReader =
                OfflineChapterReader(
                    storage = FileDownloadStorage(File(application.filesDir, "downloads")),
                    layout = DownloadLayout(),
                ),
            diskCache = testReaderDiskCache(application),
            networkStatus = ReaderNetworkStatus { isNetworkAvailable },
            ioDispatcher = testDispatcher,
        )
    }

    private suspend fun seedWork(
        key: WorkKey,
        workTitle: String,
        chapterPath: String,
        chapterTitle: String,
        kind: MediaKind = MediaKind.MANGA,
    ) {
        library.restoreMissing(
            listOf(
                WorkChapters(
                    work = Work(key = key, title = workTitle, kind = kind, isFavorite = true),
                    chapters =
                        listOf(
                            Chapter(
                                path = chapterPath,
                                title = chapterTitle,
                                sourceOrder = 0L,
                                position = ReadingPosition.Page(0),
                                isRead = false,
                                isBookmarked = false,
                            ),
                        ),
                ),
            ),
        )
    }

    private fun writeDownloaded(
        application: Application,
        path: String,
        bytes: ByteArray,
    ) {
        val file = File(File(application.filesDir, "downloads"), path)

        check(file.parentFile?.mkdirs() == true || file.parentFile?.isDirectory == true)
        file.writeBytes(bytes)
    }

    private fun clearDownloads(application: Application) {
        File(application.filesDir, "downloads").deleteRecursively()
    }

    private fun registry(vararg sources: Source): SourceRegistry =
        SourceRegistry().apply { replace("test", sources.toList()) }

    private fun route(
        path: String,
        response: () -> MockResponse,
    ) {
        synchronized(routes) { routes[path] = response }
    }

    private fun textRoute(
        path: String,
        text: String,
    ) {
        val body = text.toByteArray()

        route(path) {
            MockResponse.Builder().body(Buffer().write(body)).build()
        }
    }

    private fun bytesRoute(
        path: String,
        bytes: ByteArray,
    ) {
        route(path) {
            MockResponse
                .Builder()
                .addHeader(name = "Content-Type", value = "image/png")
                .body(Buffer().write(bytes))
                .build()
        }
    }

    private fun parseLines(baseUrl: String): (Response) -> List<Page> =
        { response ->
            val pages =
                response
                    .body
                    .string()
                    .lineSequence()
                    .filter { it.isNotBlank() }
                    .map { line ->
                        val parts = line.split('|')
                        val image = parts.getOrNull(1)?.takeIf { it.isNotEmpty() }?.let { resolve(baseUrl, it) }

                        Page(url = resolve(baseUrl, parts[0]), imageUrl = image)
                    }

            pages.toList()
        }

    private fun resolve(
        baseUrl: String,
        path: String,
    ): String = if (path.startsWith("http")) path else baseUrl + path

    private fun count(path: String): Int = synchronized(requests) { requests.count { it.url.encodedPath == path } }

    private fun lastRequest(path: String): RecordedRequest =
        synchronized(requests) { requests.last { it.url.encodedPath == path } }

    private fun pngBytes(
        width: Int,
        height: Int,
    ): ByteArray {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val output = ByteArrayOutputStream()

        try {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
        } finally {
            bitmap.recycle()
        }

        return output.toByteArray()
    }

    // The entry is listed, but the start of its compressed data is not a block any inflater accepts.
    private fun damagedArchive(page: String): ByteArray {
        val output = ByteArrayOutputStream()

        ZipOutputStream(output).use { zip ->
            zip.putNextEntry(ZipEntry(page))
            zip.write(ByteArray(4_096) { index -> index.toByte() })
            zip.closeEntry()
        }

        val headerBytes = 30 + page.length

        return output.toByteArray().also { bytes ->
            bytes.fill(element = -1, fromIndex = headerBytes, toIndex = headerBytes + 16)
        }
    }

    private fun epubBytes(
        sectionBody: String,
        extra: Map<String, ByteArray> = emptyMap(),
    ): ByteArray {
        val output = ByteArrayOutputStream()

        ZipOutputStream(output).use { zip ->
            fun put(
                name: String,
                content: String,
            ) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray())
                zip.closeEntry()
            }

            put(
                name = "META-INF/container.xml",
                content =
                    """<?xml version="1.0"?><container xmlns="urn:oasis:names:tc:opendocument:xmlns:container">""" +
                        """<rootfiles><rootfile full-path="OEBPS/content.opf" """ +
                        """media-type="application/oebps-package+xml"/></rootfiles></container>""",
            )
            put(
                name = "OEBPS/content.opf",
                content =
                    """<package xmlns="http://www.idpf.org/2007/opf" version="3.0">""" +
                        """<metadata xmlns:dc="http://purl.org/dc/elements/1.1/">""" +
                        """<dc:title>Book</dc:title><dc:language>en</dc:language></metadata>""" +
                        """<manifest><item id="s0" href="s0.xhtml" """ +
                        """media-type="application/xhtml+xml"/></manifest>""" +
                        """<spine><itemref idref="s0"/></spine></package>""",
            )
            put(
                name = "OEBPS/s0.xhtml",
                content = """<html><body>$sectionBody</body></html>""",
            )

            for ((name, bytes) in extra) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }

        return output.toByteArray()
    }

    private class TestHttpSource(
        override val baseUrl: String,
        private val httpClient: OkHttpClient,
        private val parsePages: (Response) -> List<Page>,
    ) : HttpSource() {
        override val name: String = "Reader test"
        override val lang: String = "en"
        override val supportsLatest: Boolean = true

        override val client: OkHttpClient
            get() = httpClient

        override fun headersBuilder(): Headers.Builder =
            Headers.Builder().add(name = "User-Agent", value = TEST_USER_AGENT)

        override fun pageListParse(response: Response): List<Page> = parsePages(response)

        override fun imageUrlParse(response: Response): String = response.body.string().trim()
    }

    private class TestNovelSource(
        private val respond: suspend (SChapter) -> String,
    ) : Source,
        NovelTextSource {
        var textCalls: Int = 0
            private set
        var lastChapterUrl: String? = null
            private set

        override val id: Long = NOVEL_SOURCE_ID
        override val name: String = "Novel test"
        override val lang: String = "en"
        override val supportsLatest: Boolean = true

        override suspend fun getPopularManga(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getSearchManga(
            page: Int,
            query: String,
            filters: FilterList,
        ): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getChapterText(chapter: SChapter): String {
            textCalls += 1
            lastChapterUrl = chapter.url

            return respond(chapter)
        }

        private companion object {
            const val NOVEL_SOURCE_ID = 9_001L
        }
    }

    private companion object {
        const val TEST_USER_AGENT = "Tachi Reader Test"
    }
}
