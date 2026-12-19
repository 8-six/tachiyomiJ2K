@file:Suppress("MissingUseCall") // The cache owns the books it opens and closes them itself.

package eu.kanade.tachiyomi.data.reader

import eu.kanade.tachiyomi.source.local.EpubBook
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.io.path.createTempDirectory

class EpubBookCacheTest {
    private val root = createTempDirectory(prefix = "epub-cache").toFile()
    private val opened = mutableListOf<String>()
    private val cache =
        EpubBookCache(capacity = 2) { file ->
            opened += file.name
            EpubBook.open(file)
        }

    @After
    fun tearDown() {
        cache.clear()
        root.deleteRecursively()
    }

    @Test
    fun `every section and image of one book reads from a single open`() {
        val book = writeBook("a.epub")

        repeat(SECTIONS) { index ->
            assertEquals("Section $index", cache.withBook(book) { epub -> text(epub, "OEBPS/s$index.xhtml") })
        }

        assertEquals(IMAGE.toList(), cache.withBook(book) { epub -> epub.readBytes("OEBPS/i.png")?.toList() })
        assertEquals(listOf("a.epub"), opened)
    }

    @Test
    fun `the oldest book beyond the capacity is closed and opened again when read`() {
        val first = writeBook("a.epub")
        val second = writeBook("b.epub")
        val third = writeBook("c.epub")

        cache.withBook(first) { epub -> text(epub, "OEBPS/s0.xhtml") }
        cache.withBook(second) { epub -> text(epub, "OEBPS/s0.xhtml") }
        cache.withBook(third) { epub -> text(epub, "OEBPS/s0.xhtml") }
        cache.withBook(second) { epub -> text(epub, "OEBPS/s1.xhtml") }
        cache.withBook(first) { epub -> text(epub, "OEBPS/s1.xhtml") }

        assertEquals(listOf("a.epub", "b.epub", "c.epub", "a.epub"), opened)
    }

    @Test
    fun `a book evicted while it is read stays open until the read ends`() {
        val first = writeBook("a.epub")
        val second = writeBook("b.epub")
        val third = writeBook("c.epub")

        val text =
            cache.withBook(first) { epub ->
                cache.withBook(second) { other -> text(other, "OEBPS/s0.xhtml") }
                cache.withBook(third) { other -> text(other, "OEBPS/s0.xhtml") }

                text(epub, "OEBPS/s2.xhtml")
            }

        assertEquals("Section 2", text)
    }

    @Test
    fun `a replaced file is opened again and a file that is not an epub is null`() {
        val book = writeBook("a.epub")
        val broken = File(root, "broken.epub").apply { writeText("not a zip") }

        cache.withBook(book) { epub -> text(epub, "OEBPS/s0.xhtml") }
        writeBook("a.epub", extra = "replaced")
        book.setLastModified(book.lastModified() + MODIFIED_STEP)
        cache.withBook(book) { epub -> text(epub, "OEBPS/s0.xhtml") }

        assertNull(cache.withBook(broken) { epub -> epub.sections })
        assertEquals(listOf("a.epub", "a.epub", "broken.epub"), opened)
    }

    private fun text(
        book: EpubBook,
        path: String,
    ): String? {
        val html = book.readBytes(path)?.decodeToString() ?: return null

        return html.substringAfter("<p>").substringBefore("</p>")
    }

    private fun writeBook(
        name: String,
        extra: String = "",
    ): File {
        val file = File(root, name)
        val items =
            (0 until SECTIONS).joinToString("") { index ->
                """<item id="s$index" href="s$index.xhtml" media-type="application/xhtml+xml"/>"""
            }

        val spine = (0 until SECTIONS).joinToString("") { index -> """<itemref idref="s$index"/>""" }

        ZipOutputStream(file.outputStream()).use { zip ->
            fun put(
                entry: String,
                bytes: ByteArray,
            ) {
                zip.putNextEntry(ZipEntry(entry))
                zip.write(bytes)
                zip.closeEntry()
            }

            put(entry = "mimetype", bytes = "application/epub+zip".toByteArray())
            put(entry = "META-INF/container.xml", bytes = CONTAINER.toByteArray())
            put(
                entry = "OEBPS/content.opf",
                bytes =
                    (
                        """<package xmlns="http://www.idpf.org/2007/opf" version="3.0"><metadata/>""" +
                            """<manifest>$items</manifest><spine>$spine</spine></package><!--$extra-->"""
                    ).toByteArray(),
            )
            repeat(SECTIONS) { index ->
                put(
                    entry = "OEBPS/s$index.xhtml",
                    bytes = "<html><body><p>Section $index</p><img src=\"i.png\"/></body></html>".toByteArray(),
                )
            }

            put(entry = "OEBPS/i.png", bytes = IMAGE)
        }

        return file
    }

    private companion object {
        const val SECTIONS = 3
        const val MODIFIED_STEP = 5_000L
        val IMAGE = byteArrayOf(1, 2, 3, 4)
        const val CONTAINER =
            """<?xml version="1.0"?><container xmlns="urn:oasis:names:tc:opendocument:xmlns:container">""" +
                """<rootfiles><rootfile full-path="OEBPS/content.opf" """ +
                """media-type="application/oebps-package+xml"/></rootfiles></container>"""
    }
}
