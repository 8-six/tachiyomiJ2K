package eu.kanade.tachiyomi.data.reader

import android.app.Application
import android.graphics.Bitmap
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import eu.kanade.tachiyomi.core.data.ChapterRecord
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.download.CbzArchive
import eu.kanade.tachiyomi.core.download.DownloadLayout
import eu.kanade.tachiyomi.core.download.FileDownloadStorage
import eu.kanade.tachiyomi.core.download.OfflineChapterReader
import eu.kanade.tachiyomi.core.novel.text.NovelImageBlock
import eu.kanade.tachiyomi.data.local.AppLocalRoots
import eu.kanade.tachiyomi.data.source.UnstoredSourceEntries
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.extension.novel.NovelTextSource
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.ReaderNetworkStatus
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.local.LocalRoots
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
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

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class OfflineReaderContentTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var application: Application
    private lateinit var driver: SqlDriver
    private lateinit var library: LibraryRepository
    private lateinit var downloadsRoot: File
    private lateinit var localStorage: File

    @Before
    @Suppress("MissingUseCall") // The test owns the driver and closes it in tearDown.
    fun setUp() {
        application = RuntimeEnvironment.getApplication() as Application
        driver = AndroidSqliteDriver(TachiDatabase.Schema, application, null)
        library = LibraryRepository(TachiDatabase(driver), testDispatcher)
        downloadsRoot = File(application.filesDir, "downloads")
        localStorage = File(application.filesDir, "local").apply { deleteRecursively() }
        downloadsRoot.deleteRecursively()
    }

    @After
    fun tearDown() {
        driver.close()
        downloadsRoot.deleteRecursively()
        localStorage.deleteRecursively()
    }

    @Test
    fun `downloaded manga directory is read before local source`() =
        runTest {
            val key = WorkKey(sourceId = LOCAL_SOURCE_ID, path = "offline-local")
            val chapterPath = "offline-local/chapter"

            seed(key = key, workTitle = "Offline Local", chapterPath = chapterPath, kind = MediaKind.MANGA)
            writeDownloaded(
                path = "Local source/Offline Local/Chapter 1/001.png",
                bytes = pngBytes(width = 2, height = 3),
            )
            val localPage = File(localStorage, "$chapterPath/local.png")

            check(localPage.parentFile?.mkdirs() == true)
            localPage.writeBytes(pngBytes(width = 5, height = 4))

            val loader = loader()

            assertEquals(
                ChapterContentResult.Ready(listOf("001.png")),
                loader.mangaPageNames(key = key, chapterPath = chapterPath),
            )

            val page = ready(loader.mangaPage(key = key, chapterPath = chapterPath, name = "001.png"))

            assertEquals(2, page.width)
            assertEquals(3, page.height)
            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.PAGE_MISSING),
                loader.mangaPage(key = key, chapterPath = chapterPath, name = "missing.png"),
            )
            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.PAGE_MISSING),
                loader.mangaPage(key = key, chapterPath = chapterPath, name = "local.png"),
            )
        }

    @Test
    fun `downloaded cbz is read before the remote source`() =
        runTest {
            val source = CountingHttpSource()
            val key = WorkKey(sourceId = source.id, path = "/work/cbz")
            val chapterPath = "/chapter/cbz"

            seed(key = key, workTitle = "Offline CBZ Work", chapterPath = chapterPath, kind = MediaKind.MANGA)
            writeDownloaded(
                path = "Counting Source/Offline CBZ Work/Chapter 1.cbz",
                bytes =
                    CbzArchive.encode(
                        mapOf(
                            "002.png" to pngBytes(width = 4, height = 2),
                            "001.png" to pngBytes(width = 2, height = 3),
                        ),
                    ),
            )

            val loader = loader(registry = registry(source))

            assertEquals(
                ChapterContentResult.Ready(listOf("001.png", "002.png")),
                loader.mangaPageNames(key = key, chapterPath = chapterPath),
            )
            assertEquals(2, ready(loader.mangaPage(key = key, chapterPath = chapterPath, name = "001.png")).width)
            assertEquals(4, ready(loader.mangaPage(key = key, chapterPath = chapterPath, name = "002.png")).width)

            loader.prefetchMangaPage(key = key, chapterPath = chapterPath, name = "0")

            assertEquals(0, source.pageListCalls)
        }

    @Test
    fun `a chapter saved under its group's name is read without the network`() =
        runTest {
            val source = CountingHttpSource()
            val key = WorkKey(sourceId = source.id, path = "/work/group")
            val chapterPath = "/chapter/group"

            seed(
                key = key,
                workTitle = "Group Work",
                chapterPath = chapterPath,
                kind = MediaKind.MANGA,
                scanlator = "Group",
            )
            writeDownloaded(
                path = "Counting Source/Group Work/Group_Chapter 1.cbz",
                bytes = CbzArchive.encode(mapOf("001.png" to pngBytes(width = 3, height = 2))),
            )

            val loader = loader(registry = registry(source))

            assertTrue(loader.isChapterDownloaded(key = key, chapterPath = chapterPath))
            assertEquals(
                ChapterContentResult.Ready(listOf("001.png")),
                loader.mangaPageNames(key = key, chapterPath = chapterPath),
            )
            assertEquals(3, ready(loader.mangaPage(key = key, chapterPath = chapterPath, name = "001.png")).width)
            assertEquals(0, source.pageListCalls)
        }

    @Test
    fun `page bytes for saving come unchanged from the download or the local folder`() =
        runTest {
            val source = CountingHttpSource()
            val key = WorkKey(sourceId = source.id, path = "/work/bytes")
            val localKey = WorkKey(sourceId = LOCAL_SOURCE_ID, path = "bytes-local")
            val downloaded = pngBytes(width = 3, height = 2)
            val local = pngBytes(width = 5, height = 4)

            seed(key = key, workTitle = "Bytes Work", chapterPath = "/chapter/bytes", kind = MediaKind.MANGA)
            writeDownloaded(
                path = "Counting Source/Bytes Work/Chapter 1.cbz",
                bytes = CbzArchive.encode(mapOf("001.png" to downloaded)),
            )
            File(localStorage, "bytes-local/chapter/001.png").apply {
                check(parentFile?.mkdirs() == true)
                writeBytes(local)
            }

            val loader = loader(registry = registry(source))
            val fromDownload = loader.mangaPageBytes(key = key, chapterPath = "/chapter/bytes", name = "001.png")
            val fromLocal = loader.mangaPageBytes(key = localKey, chapterPath = "bytes-local/chapter", name = "001.png")

            assertTrue(downloaded.contentEquals(ready(fromDownload)))
            assertTrue(local.contentEquals(ready(fromLocal)))
            assertEquals(0, source.pageListCalls)
        }

    @Test
    fun `prefetch of a non downloaded remote chapter queries the source`() =
        runTest {
            val source = CountingHttpSource()
            val key = WorkKey(sourceId = source.id, path = "/work/remote-prefetch")
            val chapterPath = "/chapter/remote-prefetch"
            val loader = loader(registry = registry(source))

            loader.prefetchMangaPage(key = key, chapterPath = chapterPath, name = "0")

            assertEquals(1, source.pageListCalls)
        }

    @Test
    fun `downloaded novel html and text documents produce reader text`() =
        runTest {
            val source = FakeSource(id = 8L, name = "Novel Source")
            val htmlKey = WorkKey(sourceId = source.id, path = "/novel/html")
            val textKey = WorkKey(sourceId = source.id, path = "/novel/text")

            seed(key = htmlKey, workTitle = "Offline Novel HTML", chapterPath = "/c1", kind = MediaKind.NOVEL)
            seed(key = textKey, workTitle = "Offline Novel Text", chapterPath = "/c2", kind = MediaKind.NOVEL)
            writeDownloaded(
                path = "Novel Source/Offline Novel HTML/Chapter 1/content.html",
                bytes = "<html><body><p>First</p><p> Second </p></body></html>".toByteArray(),
            )
            writeDownloaded(
                path = "Novel Source/Offline Novel Text/Chapter 1/content.txt",
                bytes = "Plain story\r\nsecond line\r\n".toByteArray(),
            )

            val loader = loader(registry = registry(source))

            assertEquals(
                ChapterContentResult.Ready("First\n\nSecond"),
                loader.novelText(key = htmlKey, chapterPath = "/c1"),
            )
            assertEquals(
                ChapterContentResult.Ready("Plain story\nsecond line"),
                loader.novelText(key = textKey, chapterPath = "/c2"),
            )
        }

    @Test
    fun `downloaded novel images load from the download folder without the network`() =
        runTest {
            val source = FakeSource(id = 8L, name = "Novel Source")
            val key = WorkKey(sourceId = source.id, path = "/novel/images")
            val remote = "https://example.org/art.png"
            val html = """<p>Words</p><img src="$remote" data-novel-local="image_001.png"><img src="gone.png">"""

            seed(key = key, workTitle = "Offline Novel Images", chapterPath = "/c1", kind = MediaKind.NOVEL)
            writeDownloaded(
                path = "Novel Source/Offline Novel Images/Chapter 1/content.html",
                bytes = html.toByteArray(),
            )
            writeDownloaded(
                path = "Novel Source/Offline Novel Images/Chapter 1/image_001.png",
                bytes = pngBytes(width = 2, height = 2),
            )

            val chapter = ready(loader(registry = registry(source)).novelChapter(key = key, chapterPath = "/c1"))
            val copy = File(chapter.localImages.getValue(remote).removePrefix("file://"))

            assertEquals(html, chapter.html)
            assertEquals(setOf(remote), chapter.localImages.keys)
            assertEquals(pngBytes(width = 2, height = 2).toList(), copy.readBytes().toList())
        }

    @Test
    fun `downloaded novel epub document produces reader text`() =
        runTest {
            val source = FakeSource(id = 9L, name = "Epub Source")
            val key = WorkKey(sourceId = source.id, path = "/novel/epub")

            seed(key = key, workTitle = "Offline Novel Epub", chapterPath = "/c1", kind = MediaKind.NOVEL)
            writeDownloaded(
                path = "Epub Source/Offline Novel Epub/Chapter 1/content.epub",
                bytes = epubBytes(),
            )

            val loader = loader(registry = registry(source))

            assertEquals(
                ChapterContentResult.Ready("First paragraph of the book\n\nSecond paragraph"),
                loader.novelText(key = key, chapterPath = "/c1"),
            )
        }

    @Test
    fun `downloaded novel epub keeps its formatting and shows its images offline`() =
        runTest {
            val source = FakeNovelSource(id = 16L, name = "Rich Epub Source")
            val key = WorkKey(sourceId = source.id, path = "/novel/rich-epub")
            val image = pngBytes(width = 3, height = 2)

            seed(key = key, workTitle = "Rich Epub", chapterPath = "/c1", kind = MediaKind.NOVEL)
            writeDownloaded(
                path = "Rich Epub Source/Rich Epub/Chapter 1/content.epub",
                bytes =
                    folderEpubBytes(
                        sections =
                            mapOf(
                                "Text/one.xhtml" to
                                    "<html><body><h2>Part one</h2><p>An <em>emphatic</em> start</p>" +
                                    """<img src="../Images/cover.png"/></body></html>""",
                                "two.xhtml" to
                                    """<html><body><p>Second <b>part</b></p><img src="Images/cover.png"/>""" +
                                    """<img src="https://example.invalid/remote.png"/></body></html>""",
                            ),
                        image = image,
                    ),
            )

            val chapter = ready(loader(registry = registry(source)).novelChapter(key = key, chapterPath = "/c1"))
            val html = checkNotNull(chapter.html)

            assertEquals(listOf("Part one", "An emphatic start", "Second part"), chapter.text.split("\n\n"))
            assertTrue(html.contains("<em>emphatic</em>"))
            assertTrue(html.contains("<b>part</b>"))
            assertEquals(2, Regex("<section>").findAll(html).count())
            assertTrue(html.contains("https://example.invalid/remote.png"))
            assertEquals(setOf("/OEBPS/Text/../Images/cover.png", "/OEBPS/Images/cover.png"), chapter.localImages.keys)
            chapter.localImages.values.forEach { uri ->
                assertEquals(image.toList(), File(uri.removePrefix("file://")).readBytes().toList())
            }

            assertEquals(0, source.textCalls)
        }

    @Test
    fun `downloaded novel chapters with only a picture open`() =
        runTest {
            val source = FakeNovelSource(id = 18L, name = "Picture Source")
            val html = WorkKey(sourceId = source.id, path = "/novel/html")
            val epub = WorkKey(sourceId = source.id, path = "/novel/epub")
            val image = pngBytes(width = 2, height = 2)
            val picture = """<html><body><img src="Images/cover.png"/></body></html>"""

            seed(key = html, workTitle = "Html", chapterPath = "/c1", kind = MediaKind.NOVEL)
            seed(key = epub, workTitle = "Epub", chapterPath = "/c1", kind = MediaKind.NOVEL)
            writeDownloaded(path = "Picture Source/Html/Chapter 1/content.html", bytes = picture.toByteArray())
            writeDownloaded(
                path = "Picture Source/Epub/Chapter 1/content.epub",
                bytes = folderEpubBytes(sections = mapOf("one.xhtml" to picture), image = image),
            )

            val loader = loader(registry = registry(source))

            for (key in listOf(html, epub)) {
                assertEquals(
                    ChapterContentResult.Ready(NovelImageBlock.OBJECT.toString()),
                    loader.novelText(key = key, chapterPath = "/c1"),
                )
            }

            assertEquals(0, source.textCalls)
        }

    @Test
    fun `downloaded novel epub with no spine sections returns empty`() =
        runTest {
            val source = FakeNovelSource(id = 15L, name = "Empty Spine Source")
            val key = WorkKey(sourceId = source.id, path = "/novel/empty-spine")
            val chapterPath = "/chapter/empty-spine"

            seed(key = key, workTitle = "Empty Spine", chapterPath = chapterPath, kind = MediaKind.NOVEL)
            writeDownloaded(
                path = "Empty Spine Source/Empty Spine/Chapter 1/content.epub",
                bytes = epubBytesWithSections(emptyList()),
            )

            val loader = loader(registry = registry(source))

            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.EMPTY),
                loader.novelText(key = key, chapterPath = chapterPath),
            )
            assertEquals(0, source.textCalls)
        }

    @Test
    fun `downloaded novel epub with sections past the text budget returns too large`() =
        runTest {
            val source = FakeNovelSource(id = 14L, name = "Too Large Epub Source")
            val key = WorkKey(sourceId = source.id, path = "/novel/too-large-epub")
            val chapterPath = "/chapter/too-large-epub"
            val sectionBody = "<html><body><p>${"a".repeat(EPUB_SECTION_BYTES)}</p></body></html>"
            val sectionCount = OfflineReaderContent.EPUB_TEXT_BUDGET_BYTES / EPUB_SECTION_BYTES + 1

            seed(key = key, workTitle = "Too Large Epub", chapterPath = chapterPath, kind = MediaKind.NOVEL)
            writeDownloaded(
                path = "Too Large Epub Source/Too Large Epub/Chapter 1/content.epub",
                bytes = epubBytesWithSections(List(sectionCount) { sectionBody }),
            )

            val loader = loader(registry = registry(source))

            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.TOO_LARGE),
                loader.novelText(key = key, chapterPath = chapterPath),
            )
            assertEquals(0, source.textCalls)
        }

    @Test
    fun `corrupt downloaded novel epub fails without falling back`() =
        runTest {
            val source = FakeNovelSource(id = 11L, name = "Broken Epub Source")
            val key = WorkKey(sourceId = source.id, path = "/novel/broken-epub")
            val chapterPath = "/chapter/broken-epub"

            seed(key = key, workTitle = "Broken Epub", chapterPath = chapterPath, kind = MediaKind.NOVEL)
            writeDownloaded(
                path = "Broken Epub Source/Broken Epub/Chapter 1/content.epub",
                bytes = "not a zip".toByteArray(),
            )

            val loader = loader(registry = registry(source))

            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.UNREADABLE),
                loader.novelText(key = key, chapterPath = chapterPath),
            )
            assertEquals(0, source.textCalls)
        }

    @Test
    fun `empty downloaded novel html fails without falling back`() =
        runTest {
            val source = FakeNovelSource(id = 12L, name = "Empty Html Source")
            val key = WorkKey(sourceId = source.id, path = "/novel/empty-html")
            val chapterPath = "/chapter/empty-html"

            seed(key = key, workTitle = "Empty Html", chapterPath = chapterPath, kind = MediaKind.NOVEL)
            writeDownloaded(
                path = "Empty Html Source/Empty Html/Chapter 1/content.html",
                bytes = ByteArray(0),
            )

            val loader = loader(registry = registry(source))

            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.EMPTY),
                loader.novelText(key = key, chapterPath = chapterPath),
            )
            assertEquals(0, source.textCalls)
        }

    @Test
    fun `downloaded novel epub with an unreadable section returns unreadable`() =
        runTest {
            val source = FakeNovelSource(id = 13L, name = "Broken Section Source")
            val key = WorkKey(sourceId = source.id, path = "/novel/broken-section")
            val chapterPath = "/chapter/broken-section"

            val body = "<html><body><p>${"a".repeat(OVERSIZED_SECTION)}</p></body></html>"

            seed(key = key, workTitle = "Broken Section", chapterPath = chapterPath, kind = MediaKind.NOVEL)
            writeDownloaded(
                path = "Broken Section Source/Broken Section/Chapter 1/content.epub",
                bytes = epubBytes(sectionBody = body),
            )

            val loader = loader(registry = registry(source))

            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.UNREADABLE),
                loader.novelText(key = key, chapterPath = chapterPath),
            )
            assertEquals(0, source.textCalls)
        }

    @Test
    fun `broken downloaded artifact fails without falling back to local source`() =
        runTest {
            val key = WorkKey(sourceId = LOCAL_SOURCE_ID, path = "reader-test")
            val chapterPath = "reader-test/chapter"
            val localPage = File(localStorage, "$chapterPath/page.png")

            seed(key = key, workTitle = "Offline Broken", chapterPath = chapterPath, kind = MediaKind.MANGA)
            check(File(downloadsRoot, "Local source/Offline Broken/Chapter 1").mkdirs())
            check(localPage.parentFile?.mkdirs() == true)
            localPage.writeBytes(pngBytes(width = 2, height = 3))

            val loader = loader()

            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.UNREADABLE),
                loader.mangaPageNames(key = key, chapterPath = chapterPath),
            )
        }

    @Test
    fun `unresolved source name falls back to the remote source error`() =
        runTest {
            val key = WorkKey(sourceId = 77_001L, path = "/work/unresolved")
            val chapterPath = "/chapter/unresolved"

            seed(key = key, workTitle = "Unresolved Work", chapterPath = chapterPath, kind = MediaKind.MANGA)
            writeDownloaded(
                path = "Missing Source/Unresolved Work/Chapter 1/001.png",
                bytes = pngBytes(width = 2, height = 2),
            )

            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.SOURCE_MISSING),
                loader().mangaPageNames(key = key, chapterPath = chapterPath),
            )
        }

    @Test
    fun `missing downloaded artifact falls back to remote source`() =
        runTest {
            val source = FakeSource(id = 10L, name = "Missing Source")
            val key = WorkKey(sourceId = source.id, path = "/work/missing")
            val chapterPath = "/chapter/missing"

            seed(key = key, workTitle = "No Download", chapterPath = chapterPath, kind = MediaKind.MANGA)

            val loader = loader(registry = registry(source))

            assertEquals(
                ChapterContentResult.Failed(ChapterContentFailure.UNSUPPORTED_SOURCE),
                loader.mangaPageNames(key = key, chapterPath = chapterPath),
            )
            assertTrue(downloadsRoot.listFiles().orEmpty().isEmpty())
        }

    private suspend fun seed(
        key: WorkKey,
        workTitle: String,
        chapterPath: String,
        kind: MediaKind,
        scanlator: String? = null,
    ) {
        val chapter =
            Chapter(
                path = chapterPath,
                title = "Chapter 1",
                sourceOrder = 0L,
                position = ReadingPosition.Page(0),
                isRead = false,
                isBookmarked = false,
            )
        val record =
            WorkRecord(
                work = Work(key = key, title = workTitle, kind = kind, isFavorite = true),
                chapters = listOf(chapter),
                chapterDetails = listOf(ChapterRecord(path = chapterPath, title = "Chapter 1", scanlator = scanlator)),
            )

        library.restore(LibraryState(works = listOf(record)))
    }

    private fun writeDownloaded(
        path: String,
        bytes: ByteArray,
    ) {
        val file = File(downloadsRoot, path)

        check(file.parentFile?.mkdirs() == true || file.parentFile?.isDirectory == true)
        file.writeBytes(bytes)
    }

    private fun loader(registry: SourceRegistry = SourceRegistry()): AppReaderContentLoader {
        val layout = DownloadLayout()

        return AppReaderContentLoader(
            entries = UnstoredSourceEntries,
            sourcesReady = {},
            application = application,
            localRoots = LocalRoots { AppLocalRoots.diskDirectories(application) },
            sources = registry,
            library = library,
            offlineReader =
                OfflineChapterReader(
                    storage = FileDownloadStorage(downloadsRoot),
                    layout = layout,
                ),
            diskCache = testReaderDiskCache(application),
            networkStatus = ReaderNetworkStatus { true },
            ioDispatcher = testDispatcher,
        )
    }

    private fun registry(vararg sources: Source): SourceRegistry =
        SourceRegistry().apply { replace("test", sources.toList()) }

    private fun <T> ready(result: ChapterContentResult<T>): T =
        when (result) {
            is ChapterContentResult.Ready -> result.content
            is ChapterContentResult.Failed -> throw AssertionError("Expected ready content but got ${result.reason}")
        }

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

    private fun epubBytes(sectionBody: String = DEFAULT_SECTION): ByteArray = epubBytesWithSections(listOf(sectionBody))

    private fun epubBytesWithSections(sectionBodies: List<String>): ByteArray {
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

            val manifestItems =
                sectionBodies.indices.joinToString(separator = "") { index ->
                    """<item id="s$index" href="s$index.xhtml" media-type="application/xhtml+xml"/>"""
                }

            val spineItems =
                sectionBodies.indices.joinToString(separator = "") { index ->
                    """<itemref idref="s$index"/>"""
                }

            val navItems =
                sectionBodies.indices.joinToString(separator = "") { index ->
                    """<li><a href="s$index.xhtml">Section $index</a></li>"""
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
                        """<dc:title>Book</dc:title></metadata>""" +
                        """<manifest><item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" """ +
                        """properties="nav"/>$manifestItems</manifest>""" +
                        """<spine>$spineItems</spine></package>""",
            )
            put(
                name = "OEBPS/nav.xhtml",
                content =
                    """<html><body><nav epub:type="toc"><ol>$navItems</ol></nav></body></html>""",
            )
            sectionBodies.forEachIndexed { index, body ->
                put(name = "OEBPS/s$index.xhtml", content = body)
            }
        }

        return output.toByteArray()
    }

    // Sections in their own folders under OEBPS, sharing one image in OEBPS/Images.
    private fun folderEpubBytes(
        sections: Map<String, String>,
        image: ByteArray,
    ): ByteArray {
        val output = ByteArrayOutputStream()
        val paths = sections.keys.toList()
        val manifest =
            paths.indices.joinToString(separator = "") { index ->
                """<item id="s$index" href="${paths[index]}" media-type="application/xhtml+xml"/>"""
            }

        val spine = paths.indices.joinToString(separator = "") { index -> """<itemref idref="s$index"/>""" }

        ZipOutputStream(output).use { zip ->
            fun put(
                name: String,
                content: ByteArray,
            ) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content)
                zip.closeEntry()
            }

            put(
                name = "META-INF/container.xml",
                content =
                    (
                        """<?xml version="1.0"?><container xmlns="urn:oasis:names:tc:opendocument:xmlns:container">""" +
                            """<rootfiles><rootfile full-path="OEBPS/content.opf" """ +
                            """media-type="application/oebps-package+xml"/></rootfiles></container>"""
                    ).toByteArray(),
            )
            put(
                name = "OEBPS/content.opf",
                content =
                    (
                        """<package xmlns="http://www.idpf.org/2007/opf" version="3.0"><metadata/>""" +
                            """<manifest>$manifest<item id="img" href="Images/cover.png" media-type="image/png"/>""" +
                            """</manifest><spine>$spine</spine></package>"""
                    ).toByteArray(),
            )
            sections.forEach { (path, body) -> put(name = "OEBPS/$path", content = body.toByteArray()) }
            put(name = "OEBPS/Images/cover.png", content = image)
        }

        return output.toByteArray()
    }

    private class FakeSource(
        override val id: Long,
        override val name: String,
    ) : Source {
        override val language: String = "en"
        override val supportsLatest: Boolean = true

        override suspend fun getPopularManga(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)

        override suspend fun getSearchManga(
            page: Int,
            query: String,
            filters: FilterList,
        ): MangasPage = MangasPage(emptyList(), false)
    }

    private class CountingHttpSource : HttpSource() {
        override val baseUrl: String = "https://example.invalid"
        override val name: String = "Counting Source"

        @Suppress("OVERRIDE_DEPRECATION") // Source.lang stays abstract in the extension ABI.
        override val lang: String = "en"
        override val supportsLatest: Boolean = true
        var pageListCalls: Int = 0
            private set

        override suspend fun getPageList(chapter: SChapter): List<Page> {
            pageListCalls += 1

            return emptyList()
        }
    }

    private class FakeNovelSource(
        override val id: Long,
        override val name: String,
    ) : Source,
        NovelTextSource {
        var textCalls: Int = 0
            private set

        override val language: String = "en"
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

            return "<p>Fallback</p>"
        }
    }

    private companion object {
        const val LOCAL_SOURCE_ID = 0L
        private const val EPUB_SECTION_BYTES = 1024 * 1024
        private const val OVERSIZED_SECTION = 16 * 1024 * 1024 + 1024
        private const val DEFAULT_SECTION =
            "<html><body><p>First paragraph of the book</p><p>Second paragraph</p></body></html>"
    }
}
