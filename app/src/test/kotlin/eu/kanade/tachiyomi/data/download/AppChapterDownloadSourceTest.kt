@file:Suppress("MissingUseCall", "MultilineRawStringIndentation")

package eu.kanade.tachiyomi.data.download

import android.app.Application
import android.content.Context
import eu.kanade.tachiyomi.core.download.ChapterContentSource
import eu.kanade.tachiyomi.core.download.ChapterDownloadSource
import eu.kanade.tachiyomi.core.download.DownloadChapter
import eu.kanade.tachiyomi.core.download.DownloadFormat
import eu.kanade.tachiyomi.core.download.DownloadIndexStore
import eu.kanade.tachiyomi.core.download.DownloadLayout
import eu.kanade.tachiyomi.core.download.DownloadOptions
import eu.kanade.tachiyomi.core.download.DownloadOutcome
import eu.kanade.tachiyomi.core.download.DownloadQueue
import eu.kanade.tachiyomi.core.download.DownloadSource
import eu.kanade.tachiyomi.core.download.DownloadTarget
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.core.download.Downloader
import eu.kanade.tachiyomi.core.download.FileDownloadStorage
import eu.kanade.tachiyomi.core.download.OfflineChapterReader
import eu.kanade.tachiyomi.core.download.OfflineRead
import eu.kanade.tachiyomi.core.download.child
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.extension.novel.NovelTextSource
import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.Headers
import okhttp3.OkHttpClient
import okhttp3.Request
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
import org.robolectric.shadows.ShadowContentResolver
import java.io.File
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AppChapterDownloadSourceTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val server = MockWebServer()
    private val routes = mutableMapOf<String, () -> MockResponse>()
    private val requests = mutableListOf<RecordedRequest>()
    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var baseUrl: String
    private lateinit var client: OkHttpClient
    private lateinit var root: File
    private lateinit var storage: FileDownloadStorage
    private val layout = DownloadLayout()

    @Before
    fun setUp() {
        root = File(application.cacheDir, "download-source-test-${System.nanoTime()}")
        storage = FileDownloadStorage(root)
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
        root.deleteRecursively()
    }

    @Test
    fun `manga pages download through the source client and headers`() =
        runTest {
            val source = TestHttpSource(baseUrl = baseUrl, httpClient = client, parsePages = ::parsePages)
            val key = "manga"

            textRoute(path = "/chapter/c1", text = "/img/1.png\n/img/2.png")
            bytesRoute(path = "/img/1.png", bytes = "one".encodeToByteArray())
            bytesRoute(path = "/img/2.png", bytes = "two".encodeToByteArray())
            val target = target(sourceId = source.id, workPath = "/manga/1", chapterPath = "/chapter/c1", key = key)

            val outcome = downloader(registry(source)).download(target)

            assertTrue(outcome is DownloadOutcome.Downloaded)
            val chapterDir = layout.chapterDir(target.work, target.chapter)

            assertEquals("one", storage.readBytes(chapterDir.child("001.png"))?.decodeToString())
            assertEquals("two", storage.readBytes(chapterDir.child("002.png"))?.decodeToString())
            assertEquals(1, count("/chapter/c1"))
            assertEquals(1, count("/img/1.png"))
            assertEquals(1, count("/img/2.png"))
            assertEquals(TEST_USER_AGENT, lastRequest("/chapter/c1").headers["User-Agent"])
            assertEquals(TEST_USER_AGENT, lastRequest("/img/1.png").headers["User-Agent"])
        }

    @Test
    fun `manga pages can be saved as a cbz archive`() =
        runTest {
            val source = TestHttpSource(baseUrl = baseUrl, httpClient = client, parsePages = ::parsePages)

            textRoute(path = "/chapter/c1", text = "/img/1.png")
            bytesRoute(path = "/img/1.png", bytes = "one".encodeToByteArray())
            val target = target(sourceId = source.id, workPath = "/manga/1", chapterPath = "/chapter/c1", key = "cbz")
            val outcome = downloader(registry(source), format = DownloadFormat.CBZ).download(target)

            assertTrue(outcome is DownloadOutcome.Downloaded)
            val archive = layout.chapterArchive(target.work, target.chapter)

            assertTrue(storage.exists(archive))
            assertFalse(storage.exists(layout.chapterDir(target.work, target.chapter)))
        }

    @Test
    fun `manga page http failure fails the chapter`() =
        runTest {
            val source = TestHttpSource(baseUrl = baseUrl, httpClient = client, parsePages = ::parsePages)

            textRoute(path = "/chapter/c1", text = "/img/500.png")
            route(path = "/img/500.png") { MockResponse.Builder().code(500).build() }
            val target = target(sourceId = source.id, workPath = "/manga/1", chapterPath = "/chapter/c1", key = "http")

            val outcome = downloader(registry(source)).download(target)

            assertTrue(outcome is DownloadOutcome.Failed)
            assertTrue((outcome as DownloadOutcome.Failed).reason.contains("HTTP 500"))
            assertFalse(storage.exists(layout.chapterDir(target.work, target.chapter)))
        }

    @Test
    fun `manga page list parse failure becomes a failed chapter`() =
        runTest {
            val source =
                TestHttpSource(
                    baseUrl = baseUrl,
                    httpClient = client,
                    parsePages = { error("cannot parse pages") },
                )

            textRoute(path = "/chapter/c1", text = "ignored")
            val target = target(sourceId = source.id, workPath = "/manga/1", chapterPath = "/chapter/c1", key = "parse")

            val outcome = downloader(registry(source)).download(target)

            assertTrue(outcome is DownloadOutcome.Failed)
            assertTrue((outcome as DownloadOutcome.Failed).reason.contains("page list"))
        }

    @Test
    fun `missing source fails with no content source`() =
        runTest {
            val target = target(sourceId = 999L, workPath = "/manga/1", chapterPath = "/chapter/c1", key = "missing")

            val outcome = downloader(SourceRegistry()).download(target)

            assertEquals(DownloadOutcome.Failed("No content source"), outcome)
        }

    @Test
    fun `novel html localizes downloaded images and keeps failed images online`() =
        runTest {
            val source =
                TestNovelHttpSource(
                    baseUrl = baseUrl,
                    httpClient = client,
                    html =
                        """
                        <div><p>Hello</p>
                        <img data-src="/img/a.png">
                        <img src="/img/missing.png">
                        <img src="/img/a.png">
                        </div>
                        """.trimIndent(),
                )

            bytesRoute(path = "/img/a.png", bytes = "image".encodeToByteArray())
            route(path = "/img/missing.png") { MockResponse.Builder().code(404).build() }
            val target = target(sourceId = source.id, workPath = "/novel/1", chapterPath = "/chapter/n1", key = "novel")
            val outcome = downloader(registry(source)).download(target)

            assertTrue(outcome is DownloadOutcome.Downloaded)
            val chapterDir = layout.chapterDir(target.work, target.chapter)
            val html = checkNotNull(storage.readBytes(chapterDir.child("content.html"))).decodeToString()

            assertTrue(html.contains("""data-novel-local="image_001.png""""))
            assertTrue(html.contains("""data-novel-local="image_003.png""""))
            assertTrue(html.contains("/img/a.png"))
            assertFalse(html.contains("data-novel-local=\"image_002.png\""))
            assertFalse(html.contains("data-src"))
            assertEquals("image", storage.readBytes(chapterDir.child("image_001.png"))?.decodeToString())
            assertEquals("image", storage.readBytes(chapterDir.child("image_003.png"))?.decodeToString())
            assertFalse(storage.exists(chapterDir.child("image_002.png")))
            assertEquals(TEST_USER_AGENT, lastRequest("/img/a.png").headers["User-Agent"])
        }

    @Test
    fun `plain text novel chapter is saved as content html`() =
        runTest {
            val source = TestNovelHttpSource(baseUrl = baseUrl, httpClient = client, html = "Plain chapter text")
            val target = target(sourceId = source.id, workPath = "/novel/1", chapterPath = "/chapter/n1", key = "plain")
            val outcome = downloader(registry(source)).download(target)
            val chapterDir = layout.chapterDir(target.work, target.chapter)

            assertTrue(outcome is DownloadOutcome.Downloaded)
            assertEquals("Plain chapter text", storage.readBytes(chapterDir.child("content.html"))?.decodeToString())
            assertEquals(
                listOf("content.html"),
                storage.list(chapterDir).map { entry -> entry.name },
            )
        }

    @Test
    fun `manga download writes through saf storage selected from preferences`() =
        runTest {
            val authority = "eu.kanade.tachiyomi.test.docs"
            val providerRoot = File(application.cacheDir, "saf-provider-${System.nanoTime()}")
            val provider = FakeDocumentsProvider(context = application, root = providerRoot, authority = authority)
            val treeUri = provider.treeUri()

            ShadowContentResolver.registerProviderInternal(authority, provider)
            val preferences =
                Preferences(
                    AndroidPreferenceStore(
                        application.getSharedPreferences("saf-selector-${System.nanoTime()}", Context.MODE_PRIVATE),
                    ),
                    PreferenceDefaults(),
                ).apply {
                    downloadsDirectory().set(treeUri.toString())
                }

            val selected =
                selectDownloadStorage(application, preferences, hasPersistedGrant = { granted -> granted == treeUri })

            assertTrue(selected is SafDownloadStorage)
            val source = TestHttpSource(baseUrl = baseUrl, httpClient = client, parsePages = ::parsePages)

            textRoute(path = "/chapter/c1", text = "/img/1.png")
            bytesRoute(path = "/img/1.png", bytes = "one".encodeToByteArray())
            val target = target(sourceId = source.id, workPath = "/manga/1", chapterPath = "/chapter/c1", key = "saf")
            val helper =
                object : NetworkHelper(application) {
                    override val client: OkHttpClient = this@AppChapterDownloadSourceTest.client
                }

            val downloader =
                Downloader(
                    storage = selected,
                    layout = layout,
                    indexStore = DownloadIndexStore(),
                    queue = DownloadQueue(),
                    source =
                        AppChapterDownloadSource(
                            application = application,
                            sources = registry(source),
                            networkHelper = helper,
                            sourcesReady = {},
                            ioDispatcher = dispatcher,
                        ),
                )

            val outcome = downloader.download(target)

            assertTrue("outcome=$outcome", outcome is DownloadOutcome.Downloaded)
            val chapterDir = layout.chapterDir(target.work, target.chapter)

            assertEquals("one", selected.readBytes(chapterDir.child("001.png"))?.decodeToString())
            assertFalse(selected.exists(layout.tempDir(target.work, target.chapter)))
            providerRoot.deleteRecursively()
        }

    @Test
    fun `page with php url and jpeg mime is saved with jpg extension and readable offline`() =
        runTest {
            val source = TestHttpSource(baseUrl = baseUrl, httpClient = client, parsePages = ::parsePages)

            textRoute(path = "/chapter/c1", text = "/page.php?id=1")
            route(path = "/page.php") {
                MockResponse
                    .Builder()
                    .addHeader(name = "Content-Type", value = "image/jpeg")
                    .body(Buffer().write("jpeg".encodeToByteArray()))
                    .build()
            }

            val target = target(sourceId = source.id, workPath = "/manga/1", chapterPath = "/chapter/c1", key = "php")
            val outcome = downloader(registry(source)).download(target)

            assertTrue(outcome is DownloadOutcome.Downloaded)
            val chapterDir = layout.chapterDir(target.work, target.chapter)

            assertEquals("jpeg", storage.readBytes(chapterDir.child("001.jpg"))?.decodeToString())
            val offline = OfflineChapterReader(storage = storage, layout = layout).readManga(target)

            assertTrue(offline is OfflineRead.Ready)
        }

    @Test
    fun `unresolvable manga page fails the chapter without an artifact`() =
        runTest {
            val handlers =
                listOf<suspend (Page) -> String>(
                    { error("cannot resolve") },
                    { "" },
                )

            handlers.forEachIndexed { index, handler ->
                val source =
                    TestHttpSource(
                        baseUrl = baseUrl,
                        httpClient = client,
                        parsePages = { listOf(Page(url = "", imageUrl = null)) },
                        imageUrlHandler = handler,
                    )

                textRoute(path = "/chapter/bad$index", text = "ignored")
                val target =
                    target(
                        sourceId = source.id,
                        workPath = "/manga/bad$index",
                        chapterPath = "/chapter/bad$index",
                        key = "bad$index",
                    )
                val outcome = downloader(registry(source)).download(target)

                assertTrue("outcome=$outcome", outcome is DownloadOutcome.Failed)
                assertTrue((outcome as DownloadOutcome.Failed).reason.contains("Chapter 1"))
                assertFalse(storage.exists(layout.chapterDir(target.work, target.chapter)))
                assertFalse(storage.exists(layout.tempDir(target.work, target.chapter)))
            }
        }

    @Test
    fun `manga page falls back to getImageUrl`() =
        runTest {
            val source =
                TestHttpSource(
                    baseUrl = baseUrl,
                    httpClient = client,
                    parsePages = { listOf(Page(url = "", imageUrl = null)) },
                    imageUrlHandler = { "$baseUrl/img/fallback.png" },
                )

            textRoute(path = "/chapter/c1", text = "ignored")
            bytesRoute(path = "/img/fallback.png", bytes = "fallback".encodeToByteArray())
            val target =
                target(sourceId = source.id, workPath = "/manga/1", chapterPath = "/chapter/c1", key = "fallback")
            val outcome = downloader(registry(source)).download(target)

            assertTrue(outcome is DownloadOutcome.Downloaded)
            val chapterDir = layout.chapterDir(target.work, target.chapter)

            assertEquals("fallback", storage.readBytes(chapterDir.child("001.png"))?.decodeToString())
        }

    @Test
    fun `manga page with an address of its own still asks the source for its image`() =
        runTest {
            val source =
                TestHttpSource(
                    baseUrl = baseUrl,
                    httpClient = client,
                    parsePages = { listOf(Page(url = "$baseUrl/viewer/1", imageUrl = null)) },
                    imageUrlHandler = { "$baseUrl/img/1.png" },
                )

            textRoute(path = "/chapter/c1", text = "ignored")
            textRoute(path = "/viewer/1", text = "a web page")
            bytesRoute(path = "/img/1.png", bytes = "one".encodeToByteArray())
            val target = target(sourceId = source.id, workPath = "/manga/1", chapterPath = "/chapter/c1", key = "view")

            assertTrue(downloader(registry(source)).download(target) is DownloadOutcome.Downloaded)
            val chapterDir = layout.chapterDir(target.work, target.chapter)

            assertEquals("one", storage.readBytes(chapterDir.child("001.png"))?.decodeToString())
        }

    @Test
    fun `manga page downloads through the request its source builds`() =
        runTest {
            val source =
                TestHttpSource(
                    baseUrl = baseUrl,
                    httpClient = client,
                    parsePages = { listOf(Page(url = baseUrl, imageUrl = "/data/hash/1.png")) },
                    imageRequestHandler = { page -> GET(page.url + page.imageUrl) },
                )

            textRoute(path = "/chapter/c1", text = "ignored")
            bytesRoute(path = "/data/hash/1.png", bytes = "one".encodeToByteArray())
            val target = target(sourceId = source.id, workPath = "/manga/1", chapterPath = "/chapter/c1", key = "path")
            val outcome = downloader(registry(source)).download(target)

            assertTrue("outcome=$outcome", outcome is DownloadOutcome.Downloaded)
            val chapterDir = layout.chapterDir(target.work, target.chapter)

            assertEquals("one", storage.readBytes(chapterDir.child("001.png"))?.decodeToString())
        }

    @Test
    fun `unsupported source type fails with no content source`() =
        runTest {
            val unsupported =
                object : Source {
                    override val id: Long = 77L
                    override val name: String = "Unsupported"

                    @Suppress("OVERRIDE_DEPRECATION") // Source.lang stays abstract in the extension ABI.
                    override val lang: String = "en"
                    override val supportsLatest: Boolean = false

                    override suspend fun getPopularManga(page: Int): MangasPage = MangasPage(emptyList(), false)

                    override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)

                    override suspend fun getSearchManga(
                        page: Int,
                        query: String,
                        filters: FilterList,
                    ): MangasPage = MangasPage(emptyList(), false)
                }

            val target = target(sourceId = unsupported.id, workPath = "/manga/u", chapterPath = "/chapter/u", key = "u")

            val outcome = downloader(registry(unsupported)).download(target)

            assertEquals(DownloadOutcome.Failed("No content source"), outcome)
            assertFalse(storage.exists(layout.chapterDir(target.work, target.chapter)))
        }

    @Test
    fun `manga page larger than the byte cap fails the chapter`() =
        runTest {
            val source = TestHttpSource(baseUrl = baseUrl, httpClient = client, parsePages = ::parsePages)

            textRoute(path = "/chapter/c1", text = "/img/big.png")
            route(path = "/img/big.png") {
                MockResponse
                    .Builder()
                    .addHeader(name = "Content-Type", value = "image/png")
                    .body(Buffer().write(ByteArray(16 * 1024 * 1024 + 1)))
                    .build()
            }

            val target = target(sourceId = source.id, workPath = "/manga/big", chapterPath = "/chapter/c1", key = "big")
            val outcome = downloader(registry(source)).download(target)

            assertTrue(outcome is DownloadOutcome.Failed)
            assertTrue((outcome as DownloadOutcome.Failed).reason.contains("exceeds"))
            assertFalse(storage.exists(layout.chapterDir(target.work, target.chapter)))
        }

    @Test
    fun `novel download writes html and localized images through saf storage`() =
        runTest {
            val authority = "eu.kanade.tachiyomi.test.docs"
            val providerRoot = File(application.cacheDir, "saf-novel-${System.nanoTime()}")
            val provider = FakeDocumentsProvider(context = application, root = providerRoot, authority = authority)
            val treeUri = provider.treeUri()

            ShadowContentResolver.registerProviderInternal(authority, provider)
            val preferences =
                Preferences(
                    AndroidPreferenceStore(
                        application.getSharedPreferences("saf-novel-${System.nanoTime()}", Context.MODE_PRIVATE),
                    ),
                    PreferenceDefaults(),
                ).apply {
                    downloadsDirectory().set(treeUri.toString())
                }

            val selected =
                selectDownloadStorage(application, preferences, hasPersistedGrant = { granted -> granted == treeUri })

            assertTrue(selected is SafDownloadStorage)
            val source =
                TestNovelHttpSource(
                    baseUrl = baseUrl,
                    httpClient = client,
                    html = """<div><p>Hello</p><img src="/img/a.png"></div>""",
                )

            bytesRoute(path = "/img/a.png", bytes = "image".encodeToByteArray())
            val target =
                target(sourceId = source.id, workPath = "/novel/1", chapterPath = "/chapter/n1", key = "safnovel")
            val helper =
                object : NetworkHelper(application) {
                    override val client: OkHttpClient = this@AppChapterDownloadSourceTest.client
                }

            val downloader =
                Downloader(
                    storage = selected,
                    layout = layout,
                    indexStore = DownloadIndexStore(),
                    queue = DownloadQueue(),
                    source =
                        AppChapterDownloadSource(
                            application = application,
                            sources = registry(source),
                            networkHelper = helper,
                            sourcesReady = {},
                            ioDispatcher = dispatcher,
                        ),
                )

            val outcome = downloader.download(target)

            assertTrue("outcome=$outcome", outcome is DownloadOutcome.Downloaded)
            val chapterDir = layout.chapterDir(target.work, target.chapter)
            val html = checkNotNull(selected.readBytes(chapterDir.child("content.html"))).decodeToString()

            assertTrue(html.contains("""data-novel-local="image_001.png""""))
            assertEquals("image", selected.readBytes(chapterDir.child("image_001.png"))?.decodeToString())
            providerRoot.deleteRecursively()
        }

    @Test
    fun `novel image larger than the byte cap stays online`() =
        runTest {
            val source =
                TestNovelHttpSource(
                    baseUrl = baseUrl,
                    httpClient = client,
                    html = """<div><p>Hello</p><img src="/img/big.png"></div>""",
                )

            route(path = "/img/big.png") {
                MockResponse
                    .Builder()
                    .addHeader(name = "Content-Type", value = "image/png")
                    .body(Buffer().write(ByteArray(16 * 1024 * 1024 + 1)))
                    .build()
            }

            val target =
                target(sourceId = source.id, workPath = "/novel/big", chapterPath = "/chapter/n1", key = "bigimg")
            val outcome = downloader(registry(source)).download(target)

            assertTrue(outcome is DownloadOutcome.Downloaded)
            val chapterDir = layout.chapterDir(target.work, target.chapter)
            val html = checkNotNull(storage.readBytes(chapterDir.child("content.html"))).decodeToString()

            assertFalse(html.contains("data-novel-local"))
            assertTrue(html.contains("/img/big.png"))
            assertFalse(storage.exists(chapterDir.child("image_001.png")))
        }

    @Test
    fun `novel html larger than the byte cap fails before prefetching`() =
        runTest {
            val source =
                TestNovelHttpSource(
                    baseUrl = baseUrl,
                    httpClient = client,
                    html = "a".repeat(16 * 1024 * 1024 + 1),
                )
            val target =
                target(sourceId = source.id, workPath = "/novel/big", chapterPath = "/chapter/n1", key = "bightml")
            val outcome = downloader(registry(source)).download(target)

            assertTrue(outcome is DownloadOutcome.Failed)
            assertTrue((outcome as DownloadOutcome.Failed).reason.contains("exceeds"))
            assertFalse(storage.exists(layout.chapterDir(target.work, target.chapter)))
            assertTrue(File(application.cacheDir, "download-prefetch").listFiles().isNullOrEmpty())
        }

    @Test
    fun `novel image failures from client or headers stay online`() =
        runTest {
            listOf(true, false).forEachIndexed { index, isFailClient ->
                val source =
                    ThrowingNovelSource(
                        baseUrl = baseUrl,
                        httpClient = client,
                        isFailClient = isFailClient,
                        html = """<div><p>Hello</p><img src="/img/a.png"></div>""",
                    )
                val target =
                    target(
                        sourceId = source.id,
                        workPath = "/novel/throw$index",
                        chapterPath = "/chapter/n$index",
                        key = "throw$index",
                    )
                val outcome = downloader(registry(source)).download(target)

                assertTrue("outcome=$outcome", outcome is DownloadOutcome.Downloaded)
                val chapterDir = layout.chapterDir(target.work, target.chapter)
                val html = checkNotNull(storage.readBytes(chapterDir.child("content.html"))).decodeToString()

                assertFalse(html.contains("data-novel-local"))
                assertTrue(html.contains("/img/a.png"))
            }
        }

    @Test
    fun `distinct prefetched novel chapters with colliding string hashes do not overwrite each other`() =
        runTest {
            val source =
                TestNovelHttpSource(
                    baseUrl = baseUrl,
                    httpClient = client,
                    html = "",
                    chapterText = { chapter -> "Chapter ${chapter.url}" },
                )
            val helper =
                object : NetworkHelper(application) {
                    override val client: OkHttpClient = this@AppChapterDownloadSourceTest.client
                }

            val appSource =
                AppChapterDownloadSource(
                    application = application,
                    sources = registry(source),
                    networkHelper = helper,
                    sourcesReady = {},
                    ioDispatcher = dispatcher,
                )
            val first = target(sourceId = source.id, workPath = "/novel/1", chapterPath = "/Aa", key = "collideA")
            val second = target(sourceId = source.id, workPath = "/novel/1", chapterPath = "/BB", key = "collideB")

            assertEquals("/Aa".hashCode(), "/BB".hashCode())
            val firstContent = checkNotNull(appSource.resolveContent(first)) as ChapterContentSource.Novel
            val secondContent = checkNotNull(appSource.resolveContent(second)) as ChapterContentSource.Novel

            assertEquals(
                "Chapter /Aa",
                appSource.loadContent(firstContent.document.url, first).decodeToString(),
            )
            assertEquals(
                "Chapter /BB",
                appSource.loadContent(secondContent.document.url, second).decodeToString(),
            )
        }

    @Test
    fun `cancelled novel prefetch removes its cache directory`() =
        runTest {
            val source =
                TestNovelHttpSource(
                    baseUrl = baseUrl,
                    httpClient = client,
                    html = """<div><img src="/img/a.png"><img src="/img/slow.png"></div>""",
                )

            bytesRoute(path = "/img/a.png", bytes = "image".encodeToByteArray())
            route(path = "/img/slow.png") {
                MockResponse
                    .Builder()
                    .addHeader(name = "Content-Type", value = "image/png")
                    .headersDelay(5, TimeUnit.SECONDS)
                    .body(Buffer().write("slow".encodeToByteArray()))
                    .build()
            }

            val target =
                target(sourceId = source.id, workPath = "/novel/cancel", chapterPath = "/chapter/n1", key = "cancel")
            val helper =
                object : NetworkHelper(application) {
                    override val client: OkHttpClient = this@AppChapterDownloadSourceTest.client
                }

            val appSource =
                AppChapterDownloadSource(
                    application = application,
                    sources = registry(source),
                    networkHelper = helper,
                    sourcesReady = {},
                    ioDispatcher = dispatcher,
                )
            val prefetchRoot = File(application.cacheDir, "download-prefetch")
            val job = launch(dispatcher) { appSource.resolveContent(target) }

            assertTrue(waitForPrefetchedFile(prefetchRoot))
            job.cancelAndJoin()

            assertTrue(prefetchRoot.listFiles().isNullOrEmpty())
        }

    private fun waitForPrefetchedFile(prefetchRoot: File): Boolean {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)

        while (prefetchRoot.walkTopDown().none { file -> file.isFile } && System.nanoTime() < deadline) {
            Thread.sleep(10)
        }

        return prefetchRoot.walkTopDown().any { file -> file.isFile }
    }

    private fun downloader(
        registry: SourceRegistry,
        format: DownloadFormat = DownloadFormat.DIRECTORY,
    ): Downloader {
        val helper =
            object : NetworkHelper(application) {
                override val client: OkHttpClient = this@AppChapterDownloadSourceTest.client
            }

        val source: ChapterDownloadSource =
            AppChapterDownloadSource(
                application = application,
                sources = registry,
                networkHelper = helper,
                sourcesReady = {},
                ioDispatcher = dispatcher,
            )

        return Downloader(
            storage = storage,
            layout = layout,
            indexStore = DownloadIndexStore(),
            queue = DownloadQueue(),
            source = source,
            options = DownloadOptions(format = format),
        )
    }

    private fun target(
        sourceId: Long,
        workPath: String,
        chapterPath: String,
        key: String,
    ): DownloadTarget =
        DownloadTarget(
            work = DownloadWork(source = DownloadSource(sourceId, "Source"), path = workPath, title = "Title $key"),
            chapter = DownloadChapter(path = chapterPath, title = "Chapter 1", scanlator = null, sourceOrder = 1L),
        )

    private fun registry(vararg sources: Source): SourceRegistry =
        SourceRegistry().apply { replace("test", sources.toList()) }

    private fun parsePages(response: Response): List<Page> {
        val pages = mutableListOf<Page>()

        response.body
            .string()
            .lineSequence()
            .filter { it.isNotBlank() }
            .forEach { line ->
                val parts = line.split('|')
                val imageUrl = parts.getOrNull(1)?.takeIf { it.isNotEmpty() } ?: parts[0]

                pages += Page(url = resolve(parts[0]), imageUrl = resolve(imageUrl))
            }

        return pages
    }

    private fun resolve(path: String): String = if (path.startsWith("http")) path else baseUrl + path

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
        val body = text.encodeToByteArray()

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

    private fun count(path: String): Int =
        synchronized(requests) { requests.count { request -> request.url.encodedPath == path } }

    private fun lastRequest(path: String): RecordedRequest =
        synchronized(requests) { requests.last { request -> request.url.encodedPath == path } }

    private class TestHttpSource(
        override val baseUrl: String,
        private val httpClient: OkHttpClient,
        private val parsePages: (Response) -> List<Page>,
        private val imageUrlHandler: (suspend (Page) -> String)? = null,
        private val imageRequestHandler: ((Page) -> Request)? = null,
    ) : HttpSource() {
        override val name: String = "Download test"

        @Suppress("OVERRIDE_DEPRECATION") // Source.lang stays abstract in the extension ABI.
        override val lang: String = "en"
        override val supportsLatest: Boolean = true

        override val client: OkHttpClient
            get() = httpClient

        override fun headersBuilder(): Headers.Builder =
            Headers.Builder().add(name = "User-Agent", value = TEST_USER_AGENT)

        override fun pageListParse(response: Response): List<Page> = parsePages(response)

        override suspend fun getImageUrl(page: Page): String = imageUrlHandler?.invoke(page) ?: super.getImageUrl(page)

        override fun imageRequest(page: Page): Request = imageRequestHandler?.invoke(page) ?: super.imageRequest(page)
    }

    private class TestNovelHttpSource(
        override val baseUrl: String,
        private val httpClient: OkHttpClient,
        private val html: String,
        private val chapterText: ((SChapter) -> String)? = null,
    ) : HttpSource(),
        NovelTextSource {
        override val name: String = "Novel download test"

        @Suppress("OVERRIDE_DEPRECATION") // Source.lang stays abstract in the extension ABI.
        override val lang: String = "en"
        override val supportsLatest: Boolean = true

        override val client: OkHttpClient
            get() = httpClient

        override fun headersBuilder(): Headers.Builder =
            Headers.Builder().add(name = "User-Agent", value = TEST_USER_AGENT)

        override suspend fun getChapterText(chapter: SChapter): String = chapterText?.invoke(chapter) ?: html

        override suspend fun getPopularManga(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getSearchManga(
            page: Int,
            query: String,
            filters: FilterList,
        ): MangasPage = MangasPage(emptyList(), false)
    }

    private class ThrowingNovelSource(
        override val baseUrl: String,
        private val httpClient: OkHttpClient,
        private val isFailClient: Boolean,
        private val html: String,
    ) : HttpSource(),
        NovelTextSource {
        override val name: String = "Throwing novel"
        override val id: Long = if (isFailClient) 501L else 502L

        @Suppress("OVERRIDE_DEPRECATION") // Source.lang stays abstract in the extension ABI.
        override val lang: String = "en"
        override val supportsLatest: Boolean = true

        override val client: OkHttpClient
            get() = if (isFailClient) error("client failed") else httpClient

        override fun headersBuilder(): Headers.Builder =
            if (isFailClient) {
                Headers.Builder()
            } else {
                error("headers failed")
            }

        override suspend fun getChapterText(chapter: SChapter): String = html

        override suspend fun getPopularManga(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getSearchManga(
            page: Int,
            query: String,
            filters: FilterList,
        ): MangasPage = MangasPage(emptyList(), false)
    }

    private companion object {
        const val TEST_USER_AGENT = "Tachi Download Test"
    }
}
