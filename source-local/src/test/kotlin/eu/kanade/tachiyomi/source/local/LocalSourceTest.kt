@file:Suppress(
    "BooleanPropertyNaming",
    "CascadingCallWrapping",
    "LongParameterList",
    "MissingUseCall",
    "NamedArguments",
    "ReplaceSafeCallChainWithRun",
    "StringShouldBeRawString",
    "TrimMultilineRawString",
    "UnnamedParameterUse",
    "UseDataClass",
    "MaxLineLength",
) // Fixtures favor short positional calls and literal archive text over detekt style rules; streams are test-local.

package eu.kanade.tachiyomi.source.local

import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.util.concurrent.TimeUnit

private const val NOW = 1_700_000_000_000L

@Suppress("DEPRECATION") // Tests read fields that are deprecated in the ABI but still used by the host.
class LocalSourceTest {
    private fun TestScope.source(
        vararg roots: File,
        novelOverride: (SManga) -> Boolean? = { null },
    ) = LocalSource(
        roots = LocalRoots { roots.toList() },
        ioDispatcher = StandardTestDispatcher(testScheduler),
        clock = { NOW },
        novelOverride = novelOverride,
    )

    private fun manga(url: String) =
        SManga.create().apply {
            this.url = url
            title = url
        }

    private fun File.title(name: String) = File(this, name).apply { mkdirs() }

    private fun File.chapterDir(
        title: String,
        chapter: String,
        vararg pages: String,
    ) = File(title(title), chapter).apply {
        mkdirs()
        pages.forEach { File(this, it).writeBytes(PNG_BYTES) }
    }

    @Test
    fun `the source keeps the J2K identity`(
        @TempDir root: File,
    ) = runTest {
        val source = source(root)

        assertEquals(0L, source.id)
        assertEquals("Local source", source.name)
        assertEquals("other", source.lang)
        assertTrue(source.supportsLatest)
    }

    @Test
    fun `popular lists title folders by name and skips hidden folders and files`(
        @TempDir root: File,
    ) = runTest {
        root.title("beta")
        root.title("Alpha")
        root.title(".hidden")
        File(root, "file.txt").writeText("x")

        val page = source(root).getPopularManga(1)

        assertEquals(listOf("Alpha", "beta"), page.mangas.map { it.title })
        assertEquals(listOf("Alpha", "beta"), page.mangas.map { it.url })
        assertFalse(page.hasNextPage)
    }

    @Test
    fun `search matches the title without case`(
        @TempDir root: File,
    ) = runTest {
        root.title("One Piece")
        root.title("Bleach")

        val page = source(root).getSearchManga(1, "piece", FilterList())

        assertEquals(listOf("One Piece"), page.mangas.map { it.title })
    }

    @Test
    fun `search honors the order filter`(
        @TempDir root: File,
    ) = runTest {
        root.title("a").setLastModified(NOW - 3000)
        root.title("b").setLastModified(NOW - 1000)
        root.title("c").setLastModified(NOW - 2000)
        val source = source(root)
        val order = source.getFilterList()[0] as Filter.Sort

        order.state = Filter.Sort.Selection(0, false)
        val byTitle = source.getSearchManga(1, "", FilterList(order)).mangas.map { it.title }

        order.state = Filter.Sort.Selection(1, true)
        val byDate = source.getSearchManga(1, "", FilterList(order)).mangas.map { it.title }

        assertEquals(listOf("c", "b", "a"), byTitle)
        assertEquals(listOf("a", "c", "b"), byDate)
    }

    @Test
    fun `latest lists titles changed in the last seven days newest first`(
        @TempDir root: File,
    ) = runTest {
        root.title("old").setLastModified(NOW - TimeUnit.DAYS.toMillis(8))
        root.title("recent").setLastModified(NOW - TimeUnit.DAYS.toMillis(1))
        root.title("newest").setLastModified(NOW - 1000)

        val page = source(root).getLatestUpdates(1)

        assertEquals(listOf("newest", "recent"), page.mangas.map { it.title })
    }

    @Test
    fun `a title in two roots is listed once from the first root`(
        @TempDir first: File,
        @TempDir second: File,
    ) = runTest {
        first.chapterDir("Same", "Ch 1", "1.png")
        second.chapterDir("Same", "Ch 2", "1.png")
        second.title("Other")

        val source = source(first, second)

        assertEquals(listOf("Other", "Same"), source.getPopularManga(1).mangas.map { it.title })
        assertEquals(listOf("Ch 1", "Ch 2"), source.getChapterList(manga("Same")).map { it.name }.sorted())
    }

    @Test
    fun `cover dot jpg is the thumbnail`(
        @TempDir root: File,
    ) = runTest {
        File(root.title("Title"), "cover.jpg").writeBytes(PNG_BYTES)

        val manga = source(root).getPopularManga(1).mangas.single()

        assertEquals(File(root, "Title/cover.jpg").absolutePath, manga.thumbnail_url)
    }

    @Test
    fun `the cover of the oldest chapter is copied when the title has none`(
        @TempDir root: File,
    ) = runTest {
        root.chapterDir("Title", "Ch 1", "2.png", "1.png")

        val manga = source(root).getPopularManga(1).mangas.single()

        assertEquals(File(root, "Title/cover.jpg").absolutePath, manga.thumbnail_url)
        assertEquals(PNG_BYTES.toList(), File(root, "Title/cover.jpg").readBytes().toList())
    }

    @Test
    fun `details come from the json file and keep the rest of the manga`(
        @TempDir root: File,
    ) = runTest {
        File(root.title("Title"), "details.json").writeText(
            """{"title":"Real","author":"Ann","genre":["A","B"],"status":2,"lang":"ja","extra":1}""",
        )
        val input = manga("Title").apply { artist = "Bob" }

        val manga = source(root).getMangaDetails(input)

        assertEquals("Real", manga.title)
        assertEquals("Ann", manga.author)
        assertEquals("Bob", manga.artist)
        assertEquals("A, B", manga.genre)
        assertEquals(listOf("A", "B"), manga.genres)
        assertEquals(SManga.COMPLETED, manga.status)
        assertEquals("Title", manga.url)
    }

    @Test
    fun `a details file that cannot be parsed leaves the manga as it is`(
        @TempDir root: File,
    ) = runTest {
        File(root.title("Title"), "details.json").writeText("{broken")
        val input = manga("Title")

        val manga = source(root).getMangaDetails(input)

        assertEquals("Title", manga.title)
    }

    @Test
    fun `the language comes from the details file and defaults to other`(
        @TempDir root: File,
    ) = runTest {
        File(root.title("A"), "info.json").writeText("""{"lang":"ja"}""")
        root.title("B")
        val source = source(root)

        assertEquals("ja", source.getMangaLang(manga("A")))
        assertEquals("other", source.getMangaLang(manga("B")))
    }

    @Test
    fun `chapters from folders and archives are listed newest first by number`(
        @TempDir root: File,
    ) = runTest {
        root.chapterDir("T", "Chapter 2", "1.png")
        root.chapterDir("T", "Chapter 10", "1.png")
        writeZip(File(root, "T/Chapter 1.cbz"), "1.png")
        writeZip(File(root, "T/Chapter 3.zip"), "1.png")
        File(root, "T/notes.txt").writeText("x")
        writeRar(File(root, "T/Chapter 4.cbr"), "1.png")

        val chapters = source(root).getChapterList(manga("T"))

        assertEquals(listOf("Chapter 10", "Chapter 4", "Chapter 3", "Chapter 2", "Chapter 1"), chapters.map { it.name })
        assertEquals(listOf(10f, 4f, 3f, 2f, 1f), chapters.map { it.chapter_number })
        assertEquals("T/Chapter 10", chapters.first().url)
        assertEquals("T/Chapter 1.cbz", chapters.last().url)
    }

    @Test
    fun `chapters with the same number are ordered by name in natural order descending`(
        @TempDir root: File,
    ) = runTest {
        root.chapterDir("T", "Extra a", "1.png")
        root.chapterDir("T", "Extra b", "1.png")
        root.chapterDir("T", "Extra c", "1.png")

        val chapters = source(root).getChapterList(manga("T"))

        assertEquals(listOf("Extra c", "Extra b", "Extra a"), chapters.map { it.name })
    }

    @Test
    fun `ComicInfo in a CBZ sets title number and translator`(
        @TempDir root: File,
    ) = runTest {
        val xml = "<ComicInfo><Title>Pilot</Title><Number>7</Number><Translator>Team</Translator></ComicInfo>"

        writeZip(File(root, "T/file.cbz"), mapOf("1.png" to PNG_BYTES, "sub/comicinfo.XML" to xml.toByteArray()))
        File(root, "T/Folder").mkdirs()
        File(root, "T/Folder/ComicInfo.xml").writeText("<ComicInfo><Number>1</Number></ComicInfo>")

        val chapters = source(root).getChapterList(manga("T"))

        val cbz = chapters.first { it.url.endsWith("file.cbz") }

        assertEquals("Pilot", cbz.name)
        assertEquals(7f, cbz.chapter_number)
        assertEquals("Team", cbz.scanlator)
        assertEquals(1f, chapters.first { it.url.endsWith("Folder") }.chapter_number)
    }

    @Test
    fun `a corrupt archive is still a chapter and has no pages`(
        @TempDir root: File,
    ) = runTest {
        File(root.title("T"), "Chapter 1.cbz").writeText("not a zip")
        val source = source(root)

        val chapters = source.getChapterList(manga("T"))

        assertEquals(listOf("Chapter 1"), chapters.map { it.name })
        assertEquals(emptyList<Any>(), source.getPageList(chapters.single()))
        assertEquals(emptyList<Any>(), source.getPopularManga(1).mangas.filter { it.thumbnail_url != null })
    }

    @Test
    fun `a folder of EPUB books is a novel with one chapter per section`(
        @TempDir root: File,
    ) = runTest {
        realWorldEpub(File(root, "Real/book.epub"))
        minimalEpub(File(root, "Tiny/tiny.epub"))
        writeZip(File(root, "Comic/1.cbz"), "1.png")
        val source = source(root)
        val chapters = source.getChapterList(manga("Real")).reversed()

        assertTrue(source.isNovel(manga("Real")))
        assertTrue(source.isNovel(manga("Tiny")))
        assertFalse(source.isNovel(manga("Comic")))
        assertEquals(listOf("Chapter 1", "Chapter 2", "Chapter 3"), chapters.map { it.name })
        assertEquals("OEBPS/Text/chapter 1.xhtml", source.resolve(chapters.first())?.section)
        assertEquals("OEBPS/c1.xhtml", source.resolve(source.getChapterList(manga("Tiny")).single())?.section)
    }

    @Test
    fun `only a title whose chapter files are all EPUB books is an EPUB title`(
        @TempDir root: File,
    ) = runTest {
        minimalEpub(File(root, "Book/tiny.epub"))
        comicEpub(File(root, "Comic/Vol 1.epub"), pages = 2, title = "Volume One", publisher = "Press")
        minimalEpub(File(root, "Mixed/tiny.epub"))
        writeZip(File(root, "Mixed/1.cbz"), "1.png")
        writeZip(File(root, "Zip/1.cbz"), "1.png")
        root.title("Empty")
        val source = source(root)

        assertTrue(source.isEpub(manga("Book")))
        assertTrue(source.isEpub(manga("Comic")))
        assertFalse(source.isEpub(manga("Mixed")))
        assertFalse(source.isEpub(manga("Zip")))
        assertFalse(source.isEpub(manga("Empty")))
    }

    @Test
    fun `a comic EPUB takes its chapter data from the package document`(
        @TempDir root: File,
    ) = runTest {
        comicEpub(File(root, "T/Vol 1.epub"), pages = 2, title = "Volume One", publisher = "Press")

        val chapter = source(root).getChapterList(manga("T")).single()

        assertEquals("Volume One", chapter.name)
        assertEquals("Press", chapter.scanlator)
        assertEquals("T/Vol 1.epub", chapter.url)
    }

    @Test
    fun `a novel whose book cannot be read keeps its chapters by failing`(
        @TempDir root: File,
    ) {
        val sections = listOf(EpubSection("Start", "<p>${text()}</p>"))
        val first = File(root, "N/b1.epub")
        val second = File(root, "N/b2.epub")

        writeEpub(first, title = "Book 1", sections = sections)
        writeEpub(second, title = "Book 2", sections = sections)

        runTest { assertEquals(2, source(root).getChapterList(manga("N")).size) }

        val whole = second.readBytes()

        second.writeBytes(whole.copyOf(whole.size / 2))
        assertThrows<IOException> { runTest { source(root).getChapterList(manga("N")) } }

        second.writeBytes(whole)
        first.writeBytes(byteArrayOf(1, 2, 3))
        assertThrows<IOException> { runTest { source(root).getChapterList(manga("N")) } }
    }

    @Test
    fun `a folder of text EPUB books is a novel with one chapter per section`(
        @TempDir root: File,
    ) = runTest {
        val sections = listOf(EpubSection("Start", "<p>${text()}</p>"), EpubSection("End", "<p>${text()}</p>"))

        writeEpub(File(root, "N/b1.epub"), title = "Book 1", sections = sections)
        writeEpub(File(root, "N/b2.epub"), title = "Book 2", sections = sections)

        val chapters = source(root).getChapterList(manga("N"))

        assertEquals(listOf("End", "Start", "End", "Start"), chapters.map { it.name })
        assertEquals(listOf(4f, 3f, 2f, 1f), chapters.map { it.chapter_number })
        assertEquals("N/b2.epub#OEBPS/s1.xhtml", chapters.first().url)
        assertEquals(listOf("Book 2", "Book 2", "Book 1", "Book 1"), chapters.map { it.scanlator })
    }

    @Test
    fun `a section missing from the table of contents gets a numbered name`(
        @TempDir root: File,
    ) = runTest {
        val emptyNav = "<html><body><nav epub:type=\"toc\"><ol></ol></nav></body></html>"

        writeEpub(
            File(root, "N/b.epub"),
            sections = listOf(EpubSection("Start", "<p>${text()}</p>")),
            extra = mapOf("OEBPS/nav.xhtml" to emptyNav.toByteArray()),
        )
        val source =
            LocalSource(
                roots = { listOf(root) },
                ioDispatcher = StandardTestDispatcher(testScheduler),
                strings = LocalSourceStrings(novelSection = { "Part $it" }),
            )

        val names = source.getChapterList(manga("N")).map { it.name }

        assertEquals(listOf("Part 1"), names)
    }

    @Test
    fun `a novel details come from the book and the host can override the type`(
        @TempDir root: File,
    ) = runTest {
        writeEpub(File(root, "N/b.epub"), title = "Real Title", creators = listOf("Ann", "Bob"), description = "About")

        val listed = source(root).getPopularManga(1).mangas.single()
        val asComic = source(root, novelOverride = { false }).getChapterList(manga("N"))

        assertEquals("Real Title", listed.title)
        assertEquals("N", listed.url)
        assertEquals("Ann, Bob", listed.author)
        assertEquals("About", listed.description)
        assertEquals(listOf("N/b.epub"), asComic.map { it.url })
    }

    @Test
    fun `pages of a chapter are its images in natural order`(
        @TempDir root: File,
    ) = runTest {
        root.chapterDir("T", "Ch 1", "10.png", "2.png", "1.png")
        writeZip(File(root, "T/Ch 2.cbz"), "b2.png", "b10.png")
        val source = source(root)
        val chapters = source.getChapterList(manga("T")).associateBy { it.name }

        assertEquals(listOf("1.png", "2.png", "10.png"), source.getPageList(chapters.getValue("Ch 1")).map { it.url })
        assertEquals(listOf("b2.png", "b10.png"), source.getPageList(chapters.getValue("Ch 2")).map { it.url })
        assertEquals(listOf(0, 1), source.getPageList(chapters.getValue("Ch 2")).map { it.index })
    }

    @Test
    fun `a chapter file with a hash in its name resolves`(
        @TempDir root: File,
    ) = runTest {
        writeZip(File(root, "T/Vol #1.cbz"), "1.png")
        writeEpub(File(root, "N/a#b.epub"))
        val source = source(root)
        val comic = source.getChapterList(manga("T")).single()
        val novel = source.getChapterList(manga("N")).first()

        assertEquals(LocalChapterRef(LocalFormat.Zip(File(root, "T/Vol #1.cbz")), null), source.resolve(comic))
        assertEquals(
            LocalChapterRef(LocalFormat.Epub(File(root, "N/a#b.epub")), "OEBPS/s0.xhtml"),
            source.resolve(novel),
        )
    }

    @Test
    fun `a section path that holds a hash still resolves to its book`(
        @TempDir root: File,
    ) {
        writeEpub(File(root, "N/b.epub"))

        val ref = LocalRoots { listOf(root) }.resolveChapter("N/b.epub#OEBPS/a#1.xhtml")

        assertEquals(LocalChapterRef(LocalFormat.Epub(File(root, "N/b.epub")), "OEBPS/a#1.xhtml"), ref)
    }

    @Test
    fun `a novel chapter list ignores files that are not EPUB books`(
        @TempDir root: File,
    ) = runTest {
        writeEpub(File(root, "N/b.epub"), title = "Book")
        writeZip(File(root, "N/extra.cbz"), "1.png")
        root.chapterDir("N", "Folder", "1.png")

        val chapters = source(root, novelOverride = { true }).getChapterList(manga("N"))

        assertEquals(listOf("N/b.epub#OEBPS/s0.xhtml"), chapters.map { it.url })
        assertNull(chapters.single().scanlator)
    }

    @Test
    fun `books with a hash in their names do not make the title a single book`(
        @TempDir root: File,
    ) = runTest {
        writeEpub(File(root, "N/Vol #1.epub"), title = "Book 1")
        writeEpub(File(root, "N/Vol #2.epub"), title = "Book 2")

        val listed = source(root, novelOverride = { false }).getPopularManga(1).mangas.single()

        assertEquals("N", listed.title)
    }

    @Test
    fun `latest keeps a title when only a later root has a recent copy`(
        @TempDir first: File,
        @TempDir second: File,
    ) = runTest {
        first.title("Same").setLastModified(NOW - TimeUnit.DAYS.toMillis(30))
        second.title("Same").setLastModified(NOW - 1000)

        val page = source(first, second).getLatestUpdates(1)

        assertEquals(listOf("Same"), page.mangas.map { it.title })
    }

    @Test
    fun `a title with a cover and no EPUB is listed without reading its chapters`(
        @TempDir root: File,
    ) = runTest {
        File(root.title("T"), "cover.jpg").writeBytes(PNG_BYTES)
        writeZip(File(root, "T/Ch 1.cbz"), "1.png")
        var reads = 0

        val page =
            source(
                root,
                novelOverride = {
                    reads++
                    null
                },
            ).getPopularManga(1)

        assertEquals(File(root, "T/cover.jpg").absolutePath, page.mangas.single().thumbnail_url)
        assertEquals(0, reads)
    }

    @Test
    fun `an invalid EPUB date does not break the chapter list`(
        @TempDir root: File,
    ) = runTest {
        comicEpub(File(root, "T/Vol 1.epub"), pages = 1, title = "One")
        writeEpub(File(root, "T/Vol 2.epub"), date = "+999999999-12-31T00:00:00Z")

        val names = source(root, novelOverride = { false }).getChapterList(manga("T")).map { it.name }

        assertEquals(listOf("Book", "One"), names.sorted())
    }

    @Test
    fun `a chapter url that leaves the root does not resolve`(
        @TempDir root: File,
        @TempDir outside: File,
    ) = runTest {
        writeZip(File(outside, "evil.cbz"), "1.png")
        val source = source(File(root, "library").apply { mkdirs() })
        val chapter = SChapter.create().apply { url = "../../" + outside.name + "/evil.cbz" }

        assertNull(source.resolve(chapter))
        assertEquals(emptyList<Any>(), source.getPageList(chapter))
    }

    @Test
    fun `a manga url that leaves the root lists nothing and reads nothing`(
        @TempDir root: File,
        @TempDir outside: File,
    ) = runTest {
        File(outside, "details.json").writeText("""{"title":"Leaked"}""")
        outside.chapterDir("x", "Ch 1", "1.png")
        val library = File(root, "library").apply { mkdirs() }
        val source = source(library)
        val url = "../" + outside.name

        assertEquals(emptyList<Any>(), source.getChapterList(manga(url)))
        assertEquals(url, source.getMangaDetails(manga(url)).title)
        assertFalse(source.updateMangaInfo(manga(url), null))
        assertNull(source.updateCover(manga(url), PNG_BYTES.inputStream()))
    }

    @Test
    fun `a symlinked title folder that points outside the root is not listed`(
        @TempDir root: File,
        @TempDir outside: File,
    ) = runTest {
        outside.chapterDir("x", "Ch 1", "1.png")
        Files.createSymbolicLink(File(root, "Link").toPath(), File(outside, "x").toPath())
        root.title("Real")

        val titles = source(root).getPopularManga(1).mangas.map { it.title }

        assertEquals(listOf("Real"), titles)
    }

    @Test
    fun `details written by updateMangaInfo are read back`(
        @TempDir root: File,
    ) = runTest {
        root.title("T")
        val source = source(root)
        val edited =
            manga("T").apply {
                title = "New"
                author = "Ann"
                genre = "A, B"
                status = SManga.ONGOING
            }

        val written = source.updateMangaInfo(edited, "ja")
        val read = source.getMangaDetails(manga("T"))

        assertTrue(written)
        assertEquals("New", read.title)
        assertEquals("Ann", read.author)
        assertEquals(listOf("A", "B"), read.genres)
        assertEquals(SManga.ONGOING, read.status)
        assertEquals("ja", source.getMangaLang(manga("T")))
    }

    @Test
    fun `updateMangaInfo rewrites the existing json file`(
        @TempDir root: File,
    ) = runTest {
        File(root.title("T"), "details.json").writeText("""{"title":"Old"}""")

        source(root).updateMangaInfo(manga("T").apply { title = "New" }, null)

        assertEquals(listOf("details.json"), File(root, "T").list()?.toList())
        assertTrue(File(root, "T/details.json").readText().contains("New"))
    }

    @Test
    fun `updateCover stores the image as cover dot jpg and points the manga at it`(
        @TempDir root: File,
    ) = runTest {
        root.title("T")
        val manga = manga("T")

        val cover = source(root).updateCover(manga, PNG_BYTES.inputStream())

        assertEquals(File(root, "T/cover.jpg"), cover)
        assertEquals(cover?.absolutePath, manga.thumbnail_url)
        assertEquals(PNG_BYTES.toList(), cover?.readBytes()?.toList())
    }

    @Test
    fun `updateCover keeps the existing cover file name`(
        @TempDir root: File,
    ) = runTest {
        File(root.title("T"), "cover.png").writeBytes(ByteArray(1))

        val cover = source(root).updateCover(manga("T"), PNG_BYTES.inputStream())

        assertEquals(File(root, "T/cover.png"), cover)
        assertEquals(listOf("cover.png"), File(root, "T").list()?.toList())
    }
}
