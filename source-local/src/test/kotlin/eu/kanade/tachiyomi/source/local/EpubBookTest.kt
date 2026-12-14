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

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class EpubBookTest {
    @Test
    fun `metadata is read from the package document`(
        @TempDir directory: File,
    ) {
        val file =
            writeEpub(
                File(directory, "a.epub"),
                title = "The Book",
                creators = listOf("Ann", "Bob", "Ann"),
                description = "&lt;p&gt;Hello &lt;b&gt;world&lt;/b&gt;&lt;/p&gt;",
                publisher = "Press",
                date = "2020-01-01T00:00:00Z",
                cover = PNG_BYTES,
            )

        val meta = EpubBook.open(file)?.use { it.metadata }

        assertEquals("The Book", meta?.title)
        assertEquals(listOf("Ann", "Bob"), meta?.authors)
        assertEquals("Hello world", meta?.description)
        assertEquals("Press", meta?.publisher)
        assertEquals("2020-01-01T00:00:00Z", meta?.date)
        assertEquals("en", meta?.language)
        assertEquals("OEBPS/images/cover.png", meta?.coverPath)
    }

    @Test
    fun `sections follow the spine and take titles from the navigation document`(
        @TempDir directory: File,
    ) {
        val sections = listOf(EpubSection("One", "<p>a</p>"), EpubSection("Two", "<p>b</p>"))

        val result = EpubBook.open(writeEpub(File(directory, "a.epub"), sections = sections))?.use { it.sections }

        assertEquals(
            listOf(EpubBook.Section("OEBPS/s0.xhtml", "One"), EpubBook.Section("OEBPS/s1.xhtml", "Two")),
            result,
        )
    }

    @Test
    fun `sections take titles from an NCX table of contents`(
        @TempDir directory: File,
    ) {
        val sections = listOf(EpubSection("Old One", "<p>a</p>"), EpubSection("Old Two", "<p>b</p>"))

        val result =
            EpubBook.open(writeEpub(File(directory, "a.epub"), sections = sections, ncx = true))?.use {
                it.sections
            }

        assertEquals(listOf("Old One", "Old Two"), result?.map { it.title })
    }

    @Test
    fun `a book with text sections is a book and one with images is not`(
        @TempDir directory: File,
    ) {
        val novel = EpubBook.open(writeEpub(File(directory, "n.epub")))
        val comic = EpubBook.open(comicEpub(File(directory, "c.epub"), pages = 3))

        assertTrue(novel?.use { it.isBook() } == true)
        assertFalse(comic?.use { it.isBook() } == true)
    }

    @Test
    fun `images are listed in reading order`(
        @TempDir directory: File,
    ) {
        val file = comicEpub(File(directory, "c.epub"), pages = 3)

        val images = EpubBook.open(file)?.use { it.imagePaths() }

        assertEquals(listOf("OEBPS/images/p1.png", "OEBPS/images/p2.png", "OEBPS/images/p3.png"), images)
    }

    @Test
    fun `images of a non linear spine item are listed but its section is not`(
        @TempDir directory: File,
    ) {
        val opf =
            """<package xmlns="http://www.idpf.org/2007/opf" version="3.0">
            <metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>T</dc:title></metadata>
            <manifest>
            <item id="s0" href="s0.xhtml" media-type="application/xhtml+xml"/>
            <item id="s1" href="s1.xhtml" media-type="application/xhtml+xml"/>
            </manifest>
            <spine><itemref idref="s0" linear="no"/><itemref idref="s1"/></spine>
            </package>"""
        val file =
            writeEpub(
                File(directory, "c.epub"),
                sections =
                    listOf(
                        EpubSection("Cover", "<img src=\"images/p0.png\"/>"),
                        EpubSection("Two", "<img src=\"images/p1.png\"/>"),
                    ),
                extra =
                    mapOf(
                        "OEBPS/content.opf" to opf.toByteArray(),
                        "OEBPS/images/p0.png" to PNG_BYTES,
                        "OEBPS/images/p1.png" to PNG_BYTES,
                    ),
            )

        val book = EpubBook.open(file)

        assertEquals(listOf("OEBPS/images/p0.png", "OEBPS/images/p1.png"), book?.use { it.imagePaths() })
        assertEquals(listOf("OEBPS/s1.xhtml"), EpubBook.open(file)?.use { b -> b.sections.map { it.path } })
    }

    @Test
    fun `an SVG cover image is listed`(
        @TempDir directory: File,
    ) {
        val file =
            writeEpub(
                File(directory, "c.epub"),
                sections = listOf(EpubSection("Cover", "<svg><image xlink:href=\"images/cover.png\"/></svg>")),
                extra = mapOf("OEBPS/images/cover.png" to PNG_BYTES),
            )

        val images = EpubBook.open(file)?.use { it.imagePaths() }

        assertEquals(listOf("OEBPS/images/cover.png"), images)
    }

    @Test
    fun `a link that climbs out of the archive finds nothing`(
        @TempDir directory: File,
    ) {
        val file =
            writeEpub(
                File(directory, "c.epub"),
                sections = listOf(EpubSection("x", "<img src=\"../../../../etc/passwd\"/>")),
            )

        val book = EpubBook.open(file)

        assertEquals(emptyList<String>(), book?.use { it.imagePaths() })
    }

    @Test
    fun `a book written with backslash entry names opens`(
        @TempDir directory: File,
    ) {
        val file = writeEpub(File(directory, "w.epub"), title = "Windows", separator = '\\')

        val title = EpubBook.open(file)?.use { it.metadata.title }

        assertEquals("Windows", title)
    }

    @Test
    fun `DRM is detected and font obfuscation is not`(
        @TempDir directory: File,
    ) {
        fun encryption(algorithm: String) =
            mapOf(
                "META-INF/encryption.xml" to
                    """<encryption><EncryptedData><EncryptionMethod Algorithm="$algorithm"/></EncryptedData></encryption>"""
                        .toByteArray(),
            )

        val drm =
            writeEpub(File(directory, "drm.epub"), extra = encryption("http://www.w3.org/2001/04/xmlenc#aes128-cbc"))
        val fonts = writeEpub(File(directory, "fonts.epub"), extra = encryption("http://www.idpf.org/2008/embedding"))
        val rights = writeEpub(File(directory, "rights.epub"), extra = mapOf("META-INF/rights.xml" to ByteArray(1)))

        assertTrue(EpubBook.open(drm)?.use { it.isProtected } == true)
        assertFalse(EpubBook.open(fonts)?.use { it.isProtected } == true)
        assertTrue(EpubBook.open(rights)?.use { it.isProtected } == true)
    }

    @Test
    fun `a file that is not an EPUB opens as null`(
        @TempDir directory: File,
    ) {
        val text = File(directory, "a.epub").apply { writeText("not a zip") }
        val empty = writeZip(File(directory, "b.epub"), "readme.txt")
        val missing = File(directory, "missing.epub")

        assertNull(EpubBook.open(text))
        assertNull(EpubBook.open(empty))
        assertNull(EpubBook.open(missing))
    }

    @Test
    fun `an external entity in the package document is not resolved`(
        @TempDir directory: File,
    ) {
        val secret = File(directory, "secret.txt").apply { writeText("TOPSECRET") }
        val opf =
            """<?xml version="1.0"?><!DOCTYPE p [<!ENTITY xxe SYSTEM "file://${secret.absolutePath}">]>
            <package><metadata xmlns:dc="x"><dc:title>&xxe;</dc:title></metadata><manifest/><spine/></package>"""
        val file = writeZip(File(directory, "x.epub"), mapOf("content.opf" to opf.toByteArray()))

        val title = EpubBook.open(file)?.use { it.metadata.title }

        assertFalse(title.orEmpty().contains("TOPSECRET"))
    }

    @Test
    fun `an entry that inflates past the limit is not read`(
        @TempDir directory: File,
    ) {
        val file = writeEpub(File(directory, "a.epub"), extra = mapOf("OEBPS/big.bin" to ByteArray(64 * 1024)))
        val book = EpubBook.open(declareSmallSizes(file))

        assertNull(book?.readBytes("OEBPS/big.bin", limit = 1024))
        book?.close()
    }

    @Test
    fun `a package document larger than the limit is refused`(
        @TempDir directory: File,
    ) {
        val padding = " ".repeat(LocalLimits.PACKAGE_BYTES)
        val file =
            writeZip(File(directory, "big.epub"), mapOf("content.opf" to "<package>$padding</package>".toByteArray()))

        assertNull(EpubBook.open(file))
    }

    @Test
    fun `a file larger than the limit is not read`(
        @TempDir directory: File,
    ) {
        val file = writeEpub(File(directory, "a.epub"), extra = mapOf("OEBPS/big.bin" to ByteArray(2048)))

        val book = EpubBook.open(file)

        assertNotNull(book?.readBytes("OEBPS/big.bin", limit = 2048))
        assertNull(book?.readBytes("OEBPS/big.bin", limit = 2047))
        book?.close()
    }

    @Test
    fun `an archive with too many entries is refused`(
        @TempDir directory: File,
    ) {
        val entries = (0..LocalLimits.ARCHIVE_ENTRIES).associate { "f$it" to ByteArray(0) }

        assertNull(EpubBook.open(writeZip(File(directory, "many.epub"), entries)))
    }
}
