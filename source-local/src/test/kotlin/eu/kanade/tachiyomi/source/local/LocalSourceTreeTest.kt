@file:Suppress("DEPRECATION") // Tests read fields that are deprecated in the ABI but still used by the host.

package eu.kanade.tachiyomi.source.local

import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class LocalSourceTreeTest {
    @TempDir
    lateinit var base: File

    private lateinit var tree: File

    private lateinit var disk: File

    private lateinit var cache: FakeTreeCache

    @BeforeEach
    fun setUp() {
        tree = File(base, "tree").apply { mkdirs() }
        disk = File(base, "disk").apply { mkdirs() }
        cache = FakeTreeCache(File(base, "cache").apply { mkdirs() })
    }

    private fun TestScope.source() =
        LocalSource(
            roots =
                object : LocalRoots {
                    override fun directories() = listOf(disk)

                    override fun trees() = listOf(FakeTreeFile(staged = tree, cache = cache))
                },
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

    private fun manga(url: String) =
        SManga.create().apply {
            this.url = url
            title = url
        }

    private fun chapter(url: String) = SChapter.create().apply { this.url = url }

    private fun File.pages(
        path: String,
        vararg names: String,
    ) = File(this, path).apply {
        mkdirs()
        names.forEach { name -> File(this, name).writeBytes(PNG_BYTES) }
    }

    @Test
    fun `titles of a picked folder are listed with the disk folder as fallback`() =
        runTest {
            tree.pages("A/Ch 1", "1.png")
            disk.pages("A/Ch 2", "1.png")
            disk.pages("B/Ch 1", "1.png")

            val titles = source().getPopularManga(1).mangas.map { it.url }
            val chapters = source().getChapterList(manga("A")).map { it.url }

            assertEquals(listOf("A", "B"), titles)
            assertEquals(setOf("A/Ch 1", "A/Ch 2"), chapters.toSet())
        }

    @Test
    fun `pages of a folder and a CBZ in a picked folder are read`() =
        runTest {
            tree.pages("A/Ch 1", "2.png", "1.png")
            writeZip(File(tree, "A/Ch 2.cbz"), "b.png", "a.png")

            val folder = source().getPageList(chapter("A/Ch 1")).map { it.url }
            val archive = source().getPageList(chapter("A/Ch 2.cbz")).map { it.url }

            assertEquals(listOf("1.png", "2.png"), folder)
            assertEquals(listOf("a.png", "b.png"), archive)
            assertEquals(listOf("content://fake/tree/A/Ch 2.cbz"), cache.copied)
        }

    @Test
    fun `the chapter list reads ComicInfo of a picked CBZ without copying it`() =
        runTest {
            writeZip(
                File(tree, "A/Vol.cbz"),
                mapOf(
                    "1.png" to PNG_BYTES,
                    "ComicInfo.xml" to "<ComicInfo><Number>5</Number><Title>Five</Title></ComicInfo>".toByteArray(),
                ),
            )

            val chapter = source().getChapterList(manga("A")).single()

            assertEquals(5f, chapter.chapter_number)
            assertEquals("Five", chapter.name)
            assertEquals(emptyList<String>(), cache.copied)
        }

    @Test
    fun `a picked cover is its content location and a missing one is extracted to disk`() =
        runTest {
            tree.pages("A/Ch 1", "1.png")
            File(tree, "A/cover.jpg").writeBytes(PNG_BYTES)
            writeZip(File(tree, "B/Ch 1.cbz"), "1.png")

            val covers = source().getPopularManga(1).mangas.associate { it.url to it.thumbnail_url }
            val extracted = File(disk, "B/cover.jpg")

            assertEquals("content://fake/tree/A/cover.jpg", covers["A"])
            assertEquals(extracted.absolutePath, covers["B"])
            assertTrue(extracted.readBytes().contentEquals(PNG_BYTES))
        }

    @Test
    fun `details of a picked title are written to and read from disk`() =
        runTest {
            tree.pages("A/Ch 1", "1.png")
            val edited = manga("A").apply { author = "Someone" }

            val isSaved = source().updateMangaInfo(edited, lang = "en")
            val details = source().getMangaDetails(manga("A"))

            assertTrue(isSaved)
            assertTrue(File(disk, "A/info.json").isFile)
            assertEquals("Someone", details.author)
            assertEquals("en", source().getMangaLang(manga("A")))
        }

    @Test
    fun `a chapter url cannot leave a picked folder`() =
        runTest {
            writeZip(File(base, "outside.cbz"), "1.png")

            assertNull(source().resolve(chapter("../outside.cbz")))
            assertNull(source().resolve(chapter("A/missing.cbz")))
            assertEquals(emptyList<String>(), source().getPageList(chapter("../outside.cbz")).map { it.url })
        }
}
