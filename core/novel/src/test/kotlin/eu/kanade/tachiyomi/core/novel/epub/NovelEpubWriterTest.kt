package eu.kanade.tachiyomi.core.novel.epub

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class NovelEpubWriterTest {
    private val png =
        NovelEpubWriter.Resource(
            byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte()),
            "image/png",
        )

    private fun book() =
        NovelEpubWriter.Book(
            title = "A <Test> & Book",
            authors = listOf("Er Gen"),
            description = "About \"it\"",
            language = "pt",
            identifier = "urn:uuid:1234",
            cover = NovelEpubWriter.Resource(byteArrayOf(1, 2, 3), "image/jpeg"),
            modified = "2026-12-13T00:00:00Z",
            chapters =
                listOf(
                    NovelEpubWriter.Chapter(
                        title = "Chapter 1",
                        html =
                            """<p onclick="x()" class="a">One&nbsp;<br>two</p>""" +
                                """<img src="https://x/a.png" data-novel-local="image_001.png">""" +
                                """<img src="https://x/b.png" alt="Map"><img src="https://x/c.png">""" +
                                """<script>bad()</script>""",
                        files = mapOf("image_001.png" to png),
                    ),
                    NovelEpubWriter.Chapter(title = "Chapter 2 & more", html = "Plain line\n\nSecond & last"),
                ),
        )

    private fun entries(): List<Pair<ZipEntry, ByteArray>> {
        val out = ByteArrayOutputStream()

        NovelEpubWriter.write(book(), out)
        val list = mutableListOf<Pair<ZipEntry, ByteArray>>()

        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { zip ->
            generateSequence { zip.nextEntry }.forEach { list += it to zip.readBytes() }
        }

        return list
    }

    @Test
    fun `mimetype comes first and is stored`() {
        val first = entries().first()

        assertEquals("mimetype", first.first.name)
        assertEquals(ZipEntry.STORED, first.first.method)
        assertEquals("application/epub+zip", String(first.second))
    }

    @Test
    fun `every xml file is well formed`() {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val xml =
            entries().filter { (entry) ->
                entry.name.endsWith(".xhtml") ||
                    entry.name.endsWith(".opf") ||
                    entry.name.endsWith(".ncx") ||
                    entry.name.endsWith(".xml")
            }

        assertEquals(7, xml.size) // container, cover, 2 chapters, nav, ncx, opf
        xml.forEach { (entry, bytes) ->
            runCatching { factory.newDocumentBuilder().parse(ByteArrayInputStream(bytes)) }
                .onFailure {
                    throw AssertionError("${entry.name} is not well formed: ${it.message.orEmpty()}\n${String(bytes)}")
                }
        }
    }

    @Test
    fun `chapters keep local images and drop remote ones`() {
        val files = entries().associate { it.first.name to it.second }
        val chapter = String(files.getValue("OEBPS/chapter1.xhtml"))

        assertTrue(Regex("""<img src="images/c1_image_001.png" alt="" ?/>""").containsMatchIn(chapter))
        assertTrue(files.containsKey("OEBPS/images/c1_image_001.png"))
        assertTrue(chapter.contains("[Map]"))
        assertFalse(chapter.contains("https://x/"))
        assertFalse(chapter.contains("script"))
        assertFalse(chapter.contains("onclick"))
        val plain = String(files.getValue("OEBPS/chapter2.xhtml"))

        assertTrue(plain.contains("<p>Plain line</p>\n<p>Second &amp; last</p>"))
    }

    @Test
    fun `package lists metadata, spine and navigation`() {
        val files = entries().associate { it.first.name to String(it.second) }
        val opf = files.getValue("OEBPS/content.opf")

        assertTrue(opf.contains("<dc:title>A &lt;Test&gt; &amp; Book</dc:title>"))
        assertTrue(opf.contains("<dc:creator>Er Gen</dc:creator>"))
        assertTrue(opf.contains("<dc:language>pt</dc:language>"))
        assertTrue(opf.contains("properties=\"nav\""))
        assertTrue(opf.contains("properties=\"cover-image\""))
        assertTrue(opf.indexOf("idref=\"cover\"") < opf.indexOf("idref=\"chapter1\""))
        assertTrue(opf.indexOf("idref=\"chapter1\"") < opf.indexOf("idref=\"chapter2\""))
        assertTrue(files.getValue("OEBPS/nav.xhtml").contains("Chapter 2 &amp; more"))
        assertTrue(files.getValue("OEBPS/toc.ncx").contains("playOrder=\"2\""))
    }
}
