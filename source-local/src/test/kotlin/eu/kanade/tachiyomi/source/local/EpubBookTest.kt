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

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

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
    fun `a short book with text and no images is a book`(
        @TempDir directory: File,
    ) {
        val tiny = EpubBook.open(minimalEpub(File(directory, "tiny.epub")))

        assertTrue(tiny?.use { it.isBook() } == true)
    }

    @Test
    fun `a book as tools write it reads its percent-encoded sections in spine order`(
        @TempDir directory: File,
    ) {
        val book = EpubBook.open(realWorldEpub(File(directory, "real.epub")))

        book.use { opened ->
            val sections = checkNotNull(opened).sections

            assertEquals(listOf("Chapter 1", "Chapter 2", "Chapter 3"), sections.map { it.title })
            assertTrue(opened.isBook())
            sections.forEachIndexed { index, section ->
                val text = checkNotNull(opened.readBytes(section.path)).decodeToString()

                assertTrue(text.contains("Paragraph 25 of chapter ${index + 1}."))
            }
        }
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
    fun `a book written with backslash entry names opens from bytes`(
        @TempDir directory: File,
    ) {
        val bytes = writeEpub(File(directory, "w.epub"), title = "Windows Bytes", separator = '\\').readBytes()

        val title =
            EpubBook.open(bytes)?.use { opened ->
                assertTrue(opened.readBytes("OEBPS/s0.xhtml")?.isNotEmpty() == true)

                opened.metadata.title
            }

        assertEquals("Windows Bytes", title)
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
    fun `an EPUB can be opened from bytes`(
        @TempDir directory: File,
    ) {
        val file = writeEpub(File(directory, "a.epub"), title = "In Memory")

        EpubBook.open(file.readBytes())?.use { opened ->
            assertEquals("In Memory", opened.metadata.title)
            assertEquals(
                listOf("OEBPS/s0.xhtml"),
                opened.sections.map { section -> section.path },
            )
            assertTrue(opened.readBytes("OEBPS/s0.xhtml")?.isNotEmpty() == true)
        }
    }

    @Test
    fun `a book with an empty spine opens with no sections`(
        @TempDir directory: File,
    ) {
        val file = writeEpub(File(directory, "empty.epub"), sections = emptyList())

        val sectionsFromFile = EpubBook.open(file)?.use { book -> book.sections }
        val sectionsFromBytes = EpubBook.open(file.readBytes())?.use { book -> book.sections }

        assertEquals(emptyList<EpubBook.Section>(), sectionsFromFile)
        assertEquals(emptyList<EpubBook.Section>(), sectionsFromBytes)
    }

    @Test
    fun `an EPUB with stored entries opens from bytes`() {
        val section = "<html><body><p>Stored</p></body></html>".toByteArray()
        val container =
            """<?xml version="1.0"?><container xmlns="urn:oasis:names:tc:opendocument:xmlns:container">""" +
                """<rootfiles><rootfile full-path="OEBPS/content.opf" """ +
                """media-type="application/oebps-package+xml"/></rootfiles></container>"""
        val packageDocument =
            """<package xmlns="http://www.idpf.org/2007/opf" version="3.0">""" +
                """<metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>Stored</dc:title></metadata>""" +
                """<manifest><item id="s0" href="s0.xhtml" media-type="application/xhtml+xml"/></manifest>""" +
                """<spine><itemref idref="s0"/></spine></package>"""
        val bytes =
            storedZip(
                mapOf(
                    "META-INF/container.xml" to container.toByteArray(),
                    "OEBPS/content.opf" to packageDocument.toByteArray(),
                    "OEBPS/s0.xhtml" to section,
                ),
            )

        val book = EpubBook.open(bytes) ?: error("Expected the stored EPUB to open")

        book.use { opened ->
            assertEquals("Stored", opened.metadata.title)
            assertArrayEquals(section, opened.readBytes("OEBPS/s0.xhtml"))
        }
    }

    @Test
    fun `a bytes archive rejects encrypted entries`() {
        val bytes =
            storedZip(mapOf("file.txt" to "data".toByteArray())).apply {
                markCentralEntryEncrypted()
            }

        val archive = BytesArchive.open(bytes)

        assertThrows(IOException::class.java) { archive.open("file.txt") }
    }

    @Test
    fun `a bytes archive rejects unsupported compression methods`() {
        val bytes =
            storedZip(mapOf("file.txt" to "data".toByteArray())).apply {
                setCentralEntryMethod(99)
            }

        val archive = BytesArchive.open(bytes)

        assertThrows(IOException::class.java) { archive.open("file.txt") }
    }

    @Test
    fun `bytes that are not an EPUB open as null`() {
        assertNull(EpubBook.open("not a zip".toByteArray()))
        assertNull(EpubBook.open(ByteArray(0)))
    }

    @Test
    fun `truncated zip bytes open as null`(
        @TempDir directory: File,
    ) {
        val bytes = writeEpub(File(directory, "a.epub")).readBytes()

        assertNull(EpubBook.open(bytes.copyOf(bytes.size / 2)))
        assertNull(EpubBook.open(bytes.copyOf(bytes.size - 4)))
    }

    @Test
    fun `bytes with a zip64 sentinel open as null`(
        @TempDir directory: File,
    ) {
        val bytes = writeEpub(File(directory, "a.epub")).readBytes()
        val eocd = bytes.size - 22

        bytes[eocd + 8] = 0xFF.toByte()
        bytes[eocd + 9] = 0xFF.toByte()
        bytes[eocd + 10] = 0xFF.toByte()
        bytes[eocd + 11] = 0xFF.toByte()

        assertNull(EpubBook.open(bytes))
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
    fun `a declared small entry read from bytes is bounded`(
        @TempDir directory: File,
    ) {
        val file =
            writeEpub(
                File(directory, "a.epub"),
                extra = mapOf("OEBPS/big.bin" to ByteArray(64 * 1024)),
            )
        val bytes = declareSmallSizes(file).readBytes()

        val book = EpubBook.open(bytes)

        assertNotNull(book)
        assertNull(book?.readBytes("OEBPS/big.bin", limit = 1024))
        assertNotNull(book?.readBytes("OEBPS/big.bin", limit = 64 * 1024))
        book?.close()
    }

    @Test
    fun `an archive with too many entries is refused`(
        @TempDir directory: File,
    ) {
        val entries = (0..LocalLimits.ARCHIVE_ENTRIES).associate { "f$it" to ByteArray(0) }
        val file = writeZip(File(directory, "many.epub"), entries)

        assertNull(EpubBook.open(file))
        assertNull(EpubBook.open(file.readBytes()))
    }
}

private fun storedZip(entries: Map<String, ByteArray>): ByteArray {
    val output = ByteArrayOutputStream()

    ZipOutputStream(output).use { zip ->
        for ((name, content) in entries) {
            val checksum = CRC32()

            checksum.update(content)

            val entry =
                ZipEntry(name).apply {
                    method = ZipEntry.STORED
                    size = content.size.toLong()
                    compressedSize = content.size.toLong()
                    crc = checksum.value
                }

            zip.putNextEntry(entry)
            zip.write(content)
            zip.closeEntry()
        }
    }

    return output.toByteArray()
}

private const val CENTRAL_ENTRY_FLAGS_OFFSET = 8
private const val CENTRAL_ENTRY_METHOD_OFFSET = 10
private const val CENTRAL_ENTRY_SIGNATURE = 0x02014B50
private const val BYTE_MASK = 0xFF
private const val BITS_PER_BYTE = 8

private fun ByteArray.markCentralEntryEncrypted() {
    val offset = centralEntryOffset()

    this[offset + CENTRAL_ENTRY_FLAGS_OFFSET] = 1
}

private fun ByteArray.setCentralEntryMethod(method: Int) {
    val offset = centralEntryOffset()

    this[offset + CENTRAL_ENTRY_METHOD_OFFSET] = (method and BYTE_MASK).toByte()
    this[offset + CENTRAL_ENTRY_METHOD_OFFSET + 1] = (method shr BITS_PER_BYTE and BYTE_MASK).toByte()
}

private fun ByteArray.centralEntryOffset(): Int {
    for (index in 0..<size - 3) {
        val signature =
            this[index].toInt() and BYTE_MASK or
                (this[index + 1].toInt() and BYTE_MASK shl BITS_PER_BYTE) or
                (this[index + 2].toInt() and BYTE_MASK shl 2 * BITS_PER_BYTE) or
                (this[index + 3].toInt() and BYTE_MASK shl 3 * BITS_PER_BYTE)

        if (signature == CENTRAL_ENTRY_SIGNATURE) {
            return index
        }
    }

    error("Central directory entry not found")
}
