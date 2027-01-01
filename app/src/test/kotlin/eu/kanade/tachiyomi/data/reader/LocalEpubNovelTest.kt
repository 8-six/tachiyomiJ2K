@file:Suppress("TrimMultilineRawString", "MaxLineLength", "MissingUseCall") // Literal XHTML; test-local streams.

package eu.kanade.tachiyomi.data.reader

import android.app.Application
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.download.DownloadLayout
import eu.kanade.tachiyomi.core.download.FileDownloadStorage
import eu.kanade.tachiyomi.core.download.OfflineChapterReader
import eu.kanade.tachiyomi.core.novel.text.NovelImageBlock
import eu.kanade.tachiyomi.data.browse.SourceCatalogAdapter
import eu.kanade.tachiyomi.data.local.LocalNovelKindRepair
import eu.kanade.tachiyomi.data.source.UnstoredSourceEntries
import eu.kanade.tachiyomi.domain.catalog.CatalogSection
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.NovelChapterContent
import eu.kanade.tachiyomi.feature.reader.shared.ReaderNetworkStatus
import eu.kanade.tachiyomi.source.local.EpubBook
import eu.kanade.tachiyomi.source.local.LocalRoots
import eu.kanade.tachiyomi.source.local.LocalSource
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.ui.navigation.EntryRoute
import eu.kanade.tachiyomi.ui.navigation.NovelReaderRoute
import eu.kanade.tachiyomi.ui.navigation.readerRoute
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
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
import java.io.File
import java.nio.charset.Charset
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.io.path.createTempDirectory

/**
 * Local EPUB books as tools write them, read the way the app reads them: listed by the local source, kept with the
 * kind its catalog gives, and each section loaded as text. A folder of books opened as a manga showed every chapter
 * as empty, because the comic reader found no images in the sections.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class LocalEpubNovelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val root = createTempDirectory(prefix = "local-epub").toFile()
    private val roots = LocalRoots { listOf(root) }
    private lateinit var database: TachiDatabase
    private lateinit var library: LibraryRepository

    @Before
    fun setUp() {
        val application = RuntimeEnvironment.getApplication() as Application

        database = TachiDatabase(AndroidSqliteDriver(TachiDatabase.Schema, application, null))
        library = LibraryRepository(database, dispatcher)
        writeEpub(File(root, "Real/book.epub"), realBook())
        writeEpub(File(root, "Tiny/tiny.epub"), tinyBook())
    }

    @After
    fun tearDown() {
        root.deleteRecursively()
    }

    @Test
    fun `a folder of epub books is a novel in the local catalog`() =
        runTest {
            val catalog =
                SourceCatalogAdapter(source = localSource(), isConfigurable = false, ioDispatcher = dispatcher)
            val kinds = catalog.page(section = CatalogSection.Popular, page = 1, filters = emptyList()).items

            assertEquals(listOf(MediaKind.NOVEL, MediaKind.NOVEL), kinds.map { item -> item.kind })
        }

    @Test
    fun `every section of a full epub from the local source reads as text`() =
        runTest {
            val chapters = localSource().getChapterList(manga("Real")).reversed()

            assertEquals(CHAPTERS, chapters.size)
            chapters.forEachIndexed { index, chapter ->
                val text = readyText(WorkKey(sourceId = LocalSource.ID, path = "Real"), chapter.url)

                assertTrue(text.startsWith("Chapter ${index + 1}\n\nParagraph 1 of chapter ${index + 1}."))
                assertTrue(text.endsWith("Paragraph $PARAGRAPHS of chapter ${index + 1}."))
            }
        }

    @Test
    fun `reading every section of a local epub opens the archive once`() =
        runTest {
            var opens = 0
            val images = createTempDirectory(prefix = "local-epub-images").toFile()
            val content =
                LocalReaderContent(
                    roots = roots,
                    ioDispatcher = dispatcher,
                    images = NovelLocalImages(root = images),
                    books =
                        EpubBookCache { file ->
                            opens += 1
                            EpubBook.open(file)
                        },
                )

            try {
                val chapters = localSource().getChapterList(manga("Real"))

                chapters.forEach { chapter ->
                    assertTrue(content.novelChapter(chapter.url) is ChapterContentResult.Ready)
                }

                assertEquals(CHAPTERS, chapters.size)
                assertEquals(1, opens)
            } finally {
                images.deleteRecursively()
            }
        }

    @Test
    fun `a short epub with no images is a novel whose section reads as text`() =
        runTest {
            val chapter = localSource().getChapterList(manga("Tiny")).single()

            assertEquals("Hello, tiny book.", readyText(WorkKey(sourceId = LocalSource.ID, path = "Tiny"), chapter.url))
        }

    @Test
    fun `a cover page opens with its picture and an old encoding keeps its accents in the html`() =
        runTest {
            writeEpub(File(root, "Old/old.epub"), oldBook(), Charsets.ISO_8859_1)

            val (cover, text) =
                localSource().getChapterList(manga("Old")).reversed().map { chapter ->
                    ready(path = "Old", chapterPath = chapter.url)
                }

            assertEquals(NovelImageBlock.OBJECT.toString(), cover.text)
            assertEquals(setOf("cover.png"), cover.localImages.keys)
            assertTrue(checkNotNull(cover.html).contains("""<img src="cover.png">"""))
            assertTrue(text.text.startsWith("Olá, coração.\n\n"))
            assertTrue(checkNotNull(text.html).contains("Olá, coração."))
        }

    @Test
    fun `a book saved as a manga before becomes a novel that opens as text and keeps its progress`() =
        runTest {
            val chapter = localSource().getChapterList(manga("Tiny")).single()
            val queries = database.libraryQueries
            val key = WorkKey(sourceId = LocalSource.ID, path = "Tiny")

            writeComic(File(root, "Comic/chapter 1.cbz"))
            storeAsManga(path = "Tiny", chapterPath = chapter.url)
            storeAsManga(path = "Comic", chapterPath = "Comic/chapter 1.cbz")
            queries.insertCategory(
                name = "Shelf",
                kind = MediaKind.MANGA.name,
                sort_order = 0,
                flags = 0,
                manga_sort = null,
                parent_name = null,
                tracker_status = 0,
                update_interval = 0,
                date_added = 0,
                date_modified = 0,
            )
            queries.insertWorkCategoryWithPosition(
                work_id = queries.workByKey(source_id = LocalSource.ID, path = "Tiny").executeAsOne().id,
                category_id = queries.categoryByNameKind(name = "Shelf", kind = MediaKind.MANGA.name).executeAsOne().id,
                position = 2,
            )

            val repair = repair()

            assertEquals(1, repair.repair())
            assertEquals(0, repair.repair())

            val work = checkNotNull(library.getWork(key))

            assertEquals(MediaKind.NOVEL, work.work.kind)
            assertTrue(work.chapters.single().isRead)
            assertEquals(
                NovelReaderRoute(sourceId = LocalSource.ID, path = "Tiny", chapterPath = chapter.url),
                readerRoute(
                    route = EntryRoute(sourceId = LocalSource.ID, path = "Tiny"),
                    chapterPath = chapter.url,
                    kind = work.work.kind,
                ),
            )
            assertEquals("Hello, tiny book.", readyText(key = key, chapterPath = chapter.url))
            val isSaved =
                library.saveProgress(
                    key = key,
                    chapterPath = chapter.url,
                    position = ReadingPosition.Text(5),
                    read = true,
                )

            assertTrue(isSaved)
            val workId = queries.workByKey(source_id = LocalSource.ID, path = "Tiny").executeAsOne().id

            assertEquals(
                listOf(MediaKind.NOVEL.name to 2L),
                queries.categoriesByWork(work_id = workId).executeAsList().map { row -> row.kind to row.position },
            )
            assertEquals(
                MediaKind.MANGA.name,
                queries.workByKey(source_id = LocalSource.ID, path = "Comic").executeAsOne().kind,
            )
        }

    private fun TestScope.repair(): LocalNovelKindRepair =
        LocalNovelKindRepair(
            editing = LibraryEditingRepository(database, dispatcher),
            localRoots = roots,
            ioDispatcher = dispatcher,
            scope = backgroundScope,
        )

    private fun storeAsManga(
        path: String,
        chapterPath: String,
    ) {
        val queries = database.libraryQueries

        queries.insertWork(
            source_id = LocalSource.ID,
            path = path,
            title = path,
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
        queries.insertChapter(
            work_id = queries.workByKey(source_id = LocalSource.ID, path = path).executeAsOne().id,
            path = chapterPath,
            title = chapterPath,
            source_order = 0,
            position = 0,
            read = true,
            bookmarked = false,
        )
    }

    private fun writeComic(file: File) {
        check(file.parentFile?.mkdirs() == true)

        ZipOutputStream(file.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("001.png"))
            zip.write(byteArrayOf(0))
            zip.closeEntry()
        }
    }

    private suspend fun readyText(
        key: WorkKey,
        chapterPath: String,
    ): String = ready(path = key.path, chapterPath = chapterPath).text

    private suspend fun ready(
        path: String,
        chapterPath: String,
    ): NovelChapterContent =
        when (
            val result =
                loader().novelChapter(
                    key = WorkKey(sourceId = LocalSource.ID, path = path),
                    chapterPath = chapterPath,
                )
        ) {
            is ChapterContentResult.Ready -> result.content
            is ChapterContentResult.Failed -> throw AssertionError("$chapterPath failed with ${result.reason}")
        }

    private fun localSource(): LocalSource = LocalSource(roots = roots, ioDispatcher = dispatcher)

    private fun manga(url: String): SManga = SManga.create().apply { this.url = url }

    private fun loader(): AppReaderContentLoader {
        val application = RuntimeEnvironment.getApplication() as Application

        return AppReaderContentLoader(
            entries = UnstoredSourceEntries,
            sourcesReady = {},
            application = application,
            localRoots = roots,
            sources = SourceRegistry(),
            library = library,
            offlineReader =
                OfflineChapterReader(
                    storage = FileDownloadStorage(File(application.filesDir, "downloads")),
                    layout = DownloadLayout(),
                ),
            diskCache = testReaderDiskCache(application),
            networkStatus = ReaderNetworkStatus { true },
            ioDispatcher = dispatcher,
        )
    }

    private fun writeEpub(
        file: File,
        entries: Map<String, String>,
        charset: Charset = Charsets.UTF_8,
    ) {
        check(file.parentFile?.mkdirs() == true)

        ZipOutputStream(file.outputStream()).use { zip ->
            val all = mapOf("mimetype" to "application/epub+zip", "META-INF/container.xml" to CONTAINER) + entries

            for ((name, text) in all) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(text.toByteArray(charset))
                zip.closeEntry()
            }
        }
    }

    // Sections in a Text folder beside the package, one file name with a space that the package percent-encodes.
    private fun realBook(): Map<String, String> {
        val hrefs = (1..CHAPTERS).map { number -> "Text/chapter%20$number.xhtml" }
        val items =
            hrefs.mapIndexed { index, href ->
                """<item id="c$index" href="$href" media-type="application/xhtml+xml"/>"""
            }

        val navPoints = hrefs.mapIndexed { index, href -> """<li><a href="$href">Chapter ${index + 1}</a></li>""" }
        val ncxPoints =
            hrefs.mapIndexed { index, href ->
                """<navPoint id="p$index"><navLabel><text>Chapter ${index + 1}</text></navLabel>""" +
                    """<content src="$href"/></navPoint>"""
            }

        val sections = (1..CHAPTERS).associate { number -> "OEBPS/Text/chapter $number.xhtml" to chapterXhtml(number) }

        return mapOf(
            "OEBPS/content.opf" to
                """<?xml version="1.0" encoding="UTF-8"?>
<package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="uid">
<metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:identifier id="uid">urn:uuid:1</dc:identifier>
<dc:title>Real Book</dc:title><dc:language>en</dc:language></metadata>
<manifest><item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>
<item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>
<item id="css" href="Styles/style.css" media-type="text/css"/>${items.joinToString("")}</manifest>
<spine toc="ncx">${items.indices.joinToString("") { index -> """<itemref idref="c$index"/>""" }}</spine>
</package>""",
            "OEBPS/nav.xhtml" to
                """<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE html>
<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops"><head><title>Contents</title></head>
<body><nav epub:type="toc"><ol>${navPoints.joinToString("")}</ol></nav></body></html>
""",
            "OEBPS/toc.ncx" to
                """<?xml version="1.0" encoding="UTF-8"?>
<ncx xmlns="http://www.daisy.org/z3986/2005/ncx/" version="2005-1"><navMap>${ncxPoints.joinToString("")}</navMap></ncx>
""",
            "OEBPS/Styles/style.css" to "p { text-indent: 1em; }",
        ) + sections
    }

    private fun tinyBook(): Map<String, String> =
        mapOf(
            "OEBPS/content.opf" to
                """<?xml version="1.0" encoding="UTF-8"?>
<package xmlns="http://www.idpf.org/2007/opf" version="3.0">
<metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>Tiny</dc:title></metadata>
<manifest><item id="c1" href="c1.xhtml" media-type="application/xhtml+xml"/></manifest>
<spine><itemref idref="c1"/></spine></package>""",
            "OEBPS/c1.xhtml" to
                """<?xml version="1.0" encoding="UTF-8"?>
<html xmlns="http://www.w3.org/1999/xhtml"><head><title>One</title></head>
<body><p>Hello, tiny book.</p></body></html>""",
        )

    // As older tools write a book: the cover drawn by an SVG, and text in Latin-1.
    private fun oldBook(): Map<String, String> =
        mapOf(
            "OEBPS/content.opf" to
                """<?xml version="1.0" encoding="UTF-8"?>
<package xmlns="http://www.idpf.org/2007/opf" version="2.0">
<metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>Old</dc:title></metadata>
<manifest><item id="c1" href="c1.xhtml" media-type="application/xhtml+xml"/>
<item id="c2" href="c2.xhtml" media-type="application/xhtml+xml"/>
<item id="i1" href="cover.png" media-type="image/png"/></manifest>
<spine><itemref idref="c1"/><itemref idref="c2"/></spine></package>""",
            "OEBPS/cover.png" to "picture",
            "OEBPS/c1.xhtml" to
                """<?xml version="1.0" encoding="ISO-8859-1"?>
<html xmlns="http://www.w3.org/1999/xhtml"><head><title>Cover</title></head>
<body><div><svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" viewBox="0 0 6 8">
<image width="6" height="8" xlink:href="cover.png"/></svg></div></body></html>""",
            "OEBPS/c2.xhtml" to
                """<?xml version="1.0" encoding="ISO-8859-1"?>
<html xmlns="http://www.w3.org/1999/xhtml"><head><title>One</title></head>
<body><p>Olá, coração.</p><p>${"Uma frase da história. ".repeat(PARAGRAPHS)}</p></body></html>""",
        )

    private fun chapterXhtml(number: Int): String =
        """<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE html>
<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops" xml:lang="en" lang="en">
<head><meta charset="UTF-8"/><title>Chapter $number</title>
<link rel="stylesheet" type="text/css" href="../Styles/style.css"/></head>
<body><section epub:type="chapter"><h1>Chapter $number</h1>
${(1..PARAGRAPHS).joinToString("\n") { index -> "<p>Paragraph $index of chapter $number.</p>" }}
</section></body></html>"""

    private companion object {
        const val CHAPTERS = 3
        const val PARAGRAPHS = 25
        const val CONTAINER =
            """<?xml version="1.0" encoding="UTF-8"?>
<container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles>
<rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>
"""
    }
}
