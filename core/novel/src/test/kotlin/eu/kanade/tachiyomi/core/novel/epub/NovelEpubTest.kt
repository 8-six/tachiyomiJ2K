package eu.kanade.tachiyomi.core.novel.epub

import eu.kanade.tachiyomi.core.novel.document.ChapterHtml
import eu.kanade.tachiyomi.core.novel.document.ChapterKey
import eu.kanade.tachiyomi.core.novel.document.ChapterLoadOptions
import eu.kanade.tachiyomi.core.novel.document.HtmlDocumentSource
import eu.kanade.tachiyomi.core.novel.document.NovelChapterRef
import eu.kanade.tachiyomi.core.novel.document.NovelChapterResult
import eu.kanade.tachiyomi.core.novel.document.ResourceType
import eu.kanade.tachiyomi.core.novel.text.NovelImageBlock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class NovelEpubTest {
    @TempDir
    lateinit var folder: File

    private val container =
        (
            """<?xml version="1.0"?><container xmlns="urn:oasis:names:tc:opendocument:xmlns:container">""" +
                """<rootfiles><rootfile full-path="OPS/book.opf" media-type="application/oebps-package+xml"/>""" +
                """</rootfiles></container>"""
        ).toByteArray()

    @Suppress("InjectDispatcher") // Every stage runs inline so the tests stay deterministic.
    private val io = Dispatchers.Unconfined

    private val longText = "Uma frase com bastante texto para contar como livro. ".repeat(10)

    private fun epub(
        name: String,
        files: Map<String, ByteArray>,
    ): File {
        val file = File(folder, name)

        file.outputStream().use { stream ->
            ZipOutputStream(stream).use { zip ->
                files.forEach { (path, bytes) ->
                    zip.putNextEntry(ZipEntry(path))
                    zip.write(bytes)
                    zip.closeEntry()
                }
            }
        }

        return file
    }

    private fun epub2(): File {
        val opf =
            """<?xml version="1.0" encoding="UTF-8"?>""" +
                """<package xmlns="http://www.idpf.org/2007/opf" version="2.0">""" +
                """<metadata xmlns:dc="http://purl.org/dc/elements/1.1/">""" +
                """<dc:title>Livro</dc:title><dc:creator>Ana</dc:creator><dc:creator>Bia</dc:creator>""" +
                """<dc:description>&lt;p&gt;Sobre&lt;/p&gt;</dc:description><dc:language>ja</dc:language>""" +
                """<meta name="cover" content="img"/></metadata>""" +
                """<manifest><item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>""" +
                """<item id="img" href="images/capa%201.jpg" media-type="image/jpeg"/>""" +
                """<item id="c1" href="text/cap%C3%ADtulo%201.xhtml" media-type="application/xhtml+xml"/>""" +
                """<item id="c2" href="text/c2.xhtml" media-type="application/xhtml+xml"/>""" +
                """<item id="notes" href="text/notes.xhtml" media-type="application/xhtml+xml"/>""" +
                """<item id="c3" href="text/c3.xhtml" media-type="application/xhtml+xml"/></manifest>""" +
                """<spine toc="ncx"><itemref idref="c1"/><itemref idref="c2"/>""" +
                """<itemref idref="notes" linear="no"/><itemref idref="c3"/></spine></package>"""
        val ncx =
            """<?xml version="1.0"?><ncx xmlns="http://www.daisy.org/z3986/2005/ncx/"><navMap>""" +
                """<navPoint id="a"><navLabel><text>Primeiro</text></navLabel>""" +
                """<content src="text/cap%C3%ADtulo%201.xhtml#start"/>""" +
                """<navPoint id="b"><navLabel><text>Parte</text></navLabel>""" +
                """<content src="text/c2.xhtml"/></navPoint>""" +
                """</navPoint></navMap></ncx>"""
        val sjis =
            """<?xml version="1.0" encoding="Shift_JIS"?><html xmlns="http://www.w3.org/1999/xhtml"><body><p>日本語の本文です。$longText</p></body></html>"""

        return epub(
            "epub2.epub",
            mapOf(
                "mimetype" to "application/epub+zip".toByteArray(),
                "META-INF/container.xml" to container,
                "OPS/book.opf" to opf.toByteArray(),
                "OPS/toc.ncx" to ncx.toByteArray(),
                "OPS/images/capa 1.jpg" to byteArrayOf(1, 2, 3),
                "OPS/text/capítulo 1.xhtml" to
                    (
                        """<html><body><p>$longText</p><img src="../images/capa%201.jpg"/>""" +
                            """<img src="../images/missing.png"/><script>x()</script></body></html>"""
                    ).toByteArray(),
                "OPS/text/c2.xhtml" to sjis.toByteArray(charset("Shift_JIS")),
                "OPS/text/notes.xhtml" to "<html><body><p>Notas</p></body></html>".toByteArray(),
                "OPS/text/c3.xhtml" to
                    (
                        """<html><body><svg><image xlink:href="../images/capa%201.jpg"/></svg>""" +
                            """<p>$longText</p></body></html>"""
                    ).toByteArray(),
            ),
        )
    }

    @Test
    fun `epub 2 sections, ncx titles and metadata`() {
        NovelEpub(epub2()).use { book ->
            assertEquals(
                listOf("OPS/text/capítulo 1.xhtml", "OPS/text/c2.xhtml", "OPS/text/c3.xhtml"),
                book.sections.map { it.path },
            )
            assertEquals(listOf("Primeiro", "Parte", null), book.sections.map { it.title })
            val meta = book.metadata

            assertEquals("Livro", meta.title)
            assertEquals(listOf("Ana", "Bia"), meta.authors)
            assertEquals("Sobre", meta.description)
            assertEquals("ja", meta.language)
            assertEquals("OPS/images/capa 1.jpg", meta.coverPath)
            assertFalse(book.isProtected)
            assertTrue(book.isBook())
        }
    }

    @Test
    fun `sections read with their charset and local images`() {
        NovelEpub(epub2()).use { book ->
            val first =
                book
                    .readSection(
                        book.sections[0].path,
                        { path -> book.readBytes(path)?.let { "file:///x/$path" } },
                    )

            assertTrue(first.contains("""src="file:///x/OPS/images/capa 1.jpg""""))
            assertFalse(first.contains("missing"))
            assertFalse(first.contains("script"))
            assertTrue(book.readSection(book.sections[1].path, { null }).contains("日本語の本文です。"))
            assertTrue(
                book
                    .readSection(book.sections[2].path, { "file:///$it" })
                    .contains("""<img src="file:///OPS/images/capa 1.jpg">"""),
            )
        }
    }

    @Test
    fun `spine sections supply the document without exposing archive paths`() =
        runBlocking {
            NovelEpub(epub2()).use { book ->
                val section = book.sections.first()
                val local = "file:///fixtures/cover.jpg"
                val chapter = NovelChapterRef(url = section.path, name = "Section")
                val source =
                    HtmlDocumentSource(
                        key = ChapterKey(sourceId = 0, novelPath = "book", chapterPath = chapter.url),
                        ioDispatcher = io,
                        parseDispatcher = io,
                    ) {
                        val html =
                            book.readSection(section.path, { path -> local.takeIf { book.readBytes(path) != null } })

                        ChapterHtml(html, localResources = setOf(local))
                    }

                val ready = source.loadChapter(chapter, ChapterLoadOptions()) as NovelChapterResult.Ready

                assertTrue(ready.document.text.startsWith(longText.trim()))
                assertEquals(
                    listOf(ResourceType.IMAGE),
                    ready.document.resources.values
                        .map { it.type },
                )
                assertTrue(ready.document.blocks.last() is NovelImageBlock)
                assertFalse(ready.document.toString().contains(local))
            }
        }

    @Test
    fun `epub 3 nav titles and declared cover`() {
        val out = File(folder, "written.epub")

        out.outputStream().use { stream ->
            NovelEpubWriter.write(
                NovelEpubWriter.Book(
                    title = "Escrito",
                    authors = listOf("Er Gen"),
                    cover = NovelEpubWriter.Resource(byteArrayOf(9), "image/png"),
                    modified = "2026-12-13T00:00:00Z",
                    chapters =
                        listOf(
                            NovelEpubWriter.Chapter(title = "Um", html = "<p>$longText</p>"),
                            NovelEpubWriter.Chapter(title = "Dois", html = "<p>$longText</p>"),
                        ),
                ),
                stream,
            )
        }

        NovelEpub(out).use { book ->
            assertEquals(listOf(null, "Um", "Dois"), book.sections.map { it.title })
            assertEquals("OEBPS/images/cover.png", book.metadata.coverPath)
            assertEquals("Escrito", book.metadata.title)
            assertTrue(book.isBook())
        }
    }

    @Test
    fun `comics and fixed layout are not books`() {
        val opf = { layout: String ->
            (
                """<package xmlns="http://www.idpf.org/2007/opf" version="3.0">""" +
                    """<metadata>$layout</metadata><manifest>""" +
                    """<item id="p1" href="p1.xhtml" media-type="application/xhtml+xml"/>""" +
                    """<item id="p2" href="p2.xhtml" media-type="application/xhtml+xml"/>""" +
                    """</manifest><spine><itemref idref="p1"/><itemref idref="p2"/></spine></package>"""
            ).toByteArray()
        }

        val page = """<html><body><img src="a.jpg"/></body></html>""".toByteArray()
        val comic =
            epub(
                "comic.epub",
                mapOf(
                    "META-INF/container.xml" to container,
                    "OPS/book.opf" to opf(""),
                    "OPS/p1.xhtml" to page,
                    "OPS/p2.xhtml" to page,
                ),
            )

        NovelEpub(comic).use { assertFalse(it.isBook()) }
        val text = "<html><body><p>$longText</p></body></html>".toByteArray()
        val fixed =
            epub(
                "fixed.epub",
                mapOf(
                    "META-INF/container.xml" to container,
                    "OPS/book.opf" to opf("""<meta property="rendition:layout">pre-paginated</meta>"""),
                    "OPS/p1.xhtml" to text,
                    "OPS/p2.xhtml" to text,
                ),
            )

        NovelEpub(fixed).use { assertFalse(it.isBook()) }
    }

    @Test
    fun `drm is refused but font obfuscation is not`() {
        fun encryption(algorithm: String) =
            (
                """<encryption xmlns="urn:oasis:names:tc:opendocument:xmlns:container" """ +
                    """xmlns:enc="http://www.w3.org/2001/04/xmlenc#">""" +
                    """<enc:EncryptedData><enc:EncryptionMethod Algorithm="$algorithm"/></enc:EncryptedData></encryption>"""
            ).toByteArray()
        val opf =
            """<package xmlns="http://www.idpf.org/2007/opf"><metadata/><manifest/><spine/></package>""".toByteArray()
        val base = mapOf("META-INF/container.xml" to container, "OPS/book.opf" to opf)

        NovelEpub(
            epub("font.epub", base + ("META-INF/encryption.xml" to encryption("http://www.idpf.org/2008/embedding"))),
        ).use {
            assertFalse(it.isProtected)
        }

        NovelEpub(
            epub(
                "drm.epub",
                base + ("META-INF/encryption.xml" to encryption("http://www.w3.org/2001/04/xmlenc#aes128-cbc")),
            ),
        ).use {
            assertTrue(it.isProtected)
        }

        NovelEpub(epub("adept.epub", base + ("META-INF/rights.xml" to "<rights/>".toByteArray()))).use {
            assertTrue(it.isProtected)
        }

        NovelEpub(epub("plain.epub", base)).use { book ->
            assertFalse(book.isProtected)

            assertNull(book.metadata.coverPath)
        }
    }

    @Test
    fun `paths resolve and decode`() {
        assertEquals("OPS/images/a b.jpg", NovelEpub.resolve(base = "OPS/text/c.xhtml", href = "../images/a%20b.jpg#x"))
        assertEquals("OPS/text/c.xhtml", NovelEpub.resolve(base = "OPS/text/c.xhtml", href = "#note"))
        assertEquals("img/a.png", NovelEpub.resolve(base = "OPS/c.xhtml", href = "/img/a.png"))
        assertEquals("capítulo+1", NovelEpub.percentDecode("cap%C3%ADtulo+1"))
        assertEquals(Charsets.UTF_8, NovelEpub.charsetOf("<html>".toByteArray()))
        assertEquals(charset("EUC-JP"), NovelEpub.charsetOf("""<html><head><meta charset="EUC-JP">""".toByteArray()))
    }
}
