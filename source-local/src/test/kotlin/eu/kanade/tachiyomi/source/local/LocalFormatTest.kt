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
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.nio.file.Files

class LocalFormatTest {
    @Test
    fun `the format follows the file kind`(
        @TempDir directory: File,
    ) {
        val folder = File(directory, "folder").apply { mkdirs() }

        assertEquals(LocalFormat.Directory(folder), LocalFormat.detect(folder))
        assertTrue(LocalFormat.detect(File(directory, "a.CBZ")) is LocalFormat.Zip)
        assertTrue(LocalFormat.detect(File(directory, "a.zip")) is LocalFormat.Zip)
        assertTrue(LocalFormat.detect(File(directory, "a.Epub")) is LocalFormat.Epub)
        assertNull(LocalFormat.detect(File(directory, "a.txt")))
        assertTrue(LocalFormat.detect(File(directory, "a.rar")) is LocalFormat.Rar)
        assertTrue(LocalFormat.detect(File(directory, "a.CBR")) is LocalFormat.Rar)
    }

    @Test
    fun `zip pages are the images in natural order`(
        @TempDir directory: File,
    ) {
        val file =
            writeZip(
                File(directory, "a.cbz"),
                mapOf(
                    "10.png" to PNG_BYTES,
                    "2.png" to PNG_BYTES,
                    "1.png" to PNG_BYTES,
                    "notes.txt" to "hello".toByteArray(),
                    "dir/" to ByteArray(0),
                ),
            )

        val names = LocalFormat.Zip(file).openPages()?.use { it.names }

        assertEquals(listOf("1.png", "2.png", "10.png"), names)
    }

    @Test
    fun `rar pages are the images in natural order`(
        @TempDir directory: File,
    ) {
        val file =
            writeRar(
                File(directory, "a.cbr"),
                mapOf(
                    "10.png" to PNG_BYTES,
                    "2.png" to PNG_BYTES,
                    "1.png" to PNG_BYTES,
                    "notes.txt" to "hello".toByteArray(),
                ),
            )

        LocalFormat.Rar(file).openPages()?.use { pages ->
            assertEquals(listOf("1.png", "2.png", "10.png"), pages.names)
            assertEquals(PNG_BYTES.toList(), pages.open("2.png")?.use { it.readBytes() }?.toList())
            assertEquals("hello", pages.openMetadata("NOTES.txt")?.use { String(it.readBytes()) })
        } ?: error("The archive did not open")
    }

    @Test
    fun `rar entries with parent segments and encrypted entries are not pages`(
        @TempDir directory: File,
    ) {
        val unsafe = writeRar(File(directory, "a.rar"), "1.png", "../evil.png")
        val locked = writeRar(File(directory, "b.rar"), mapOf("1.png" to PNG_BYTES), encrypted = true)

        assertEquals(listOf("1.png"), LocalFormat.Rar(unsafe).openPages()?.use { it.names })
        assertEquals(emptyList<String>(), LocalFormat.Rar(locked).openPages()?.use { it.names })
    }

    @Test
    fun `a corrupt rar is not readable`(
        @TempDir directory: File,
    ) {
        val file = File(directory, "a.rar").apply { writeText("not a rar") }

        assertNull(LocalFormat.Rar(file).openPages())
    }

    @Test
    fun `zip entries with parent segments are not pages`(
        @TempDir directory: File,
    ) {
        val file = writeZip(File(directory, "a.cbz"), "1.png", "../evil.png", "a/../../evil2.png", "/abs.png")

        val pages = LocalFormat.Zip(file).openPages()

        assertEquals(listOf("1.png"), pages?.names)
        assertNull(pages?.open("../evil.png"))
        pages?.close()
    }

    @Test
    fun `a page can be read and a missing page is null`(
        @TempDir directory: File,
    ) {
        val file = writeZip(File(directory, "a.cbz"), "1.png")

        LocalFormat.Zip(file).openPages()?.use { pages ->
            assertEquals(PNG_BYTES.toList(), pages.open("1.png")?.use { it.readBytes() }?.toList())
            assertNull(pages.open("2.png"))
        }
    }

    @Test
    fun `an extension is not needed when the first bytes are an image`(
        @TempDir directory: File,
    ) {
        val file = writeZip(File(directory, "a.cbz"), mapOf("page-1" to PNG_BYTES, "readme" to "text".toByteArray()))

        val names = LocalFormat.Zip(file).openPages()?.use { it.names }

        assertEquals(listOf("page-1"), names)
    }

    @Test
    fun `an entry that inflates past the limit fails while it is read`(
        @TempDir directory: File,
    ) {
        val file = writeBombZip(File(directory, "bomb.cbz"), "1.png", LocalLimits.IMAGE_BYTES + 1)

        LocalFormat.Zip(file).openPages()?.use { pages ->
            val stream = pages.open("1.png")

            assertThrows(IOException::class.java) { stream?.use { it.copyTo(OutputStream.nullOutputStream()) } }
        }
    }

    @Test
    fun `a corrupt archive has no pages and does not throw`(
        @TempDir directory: File,
    ) {
        val file = File(directory, "bad.cbz").apply { writeText("not a zip") }

        assertNull(LocalFormat.Zip(file).openPages())
        assertNull(LocalFormat.Epub(file).openPages())
    }

    @Test
    fun `an archive with too many entries has no pages`(
        @TempDir directory: File,
    ) {
        val entries = (0..LocalLimits.ARCHIVE_ENTRIES).associate { "$it.png" to ByteArray(0) }

        assertNull(LocalFormat.Zip(writeZip(File(directory, "many.cbz"), entries)).openPages())
    }

    @Test
    fun `directory pages are the images in natural order`(
        @TempDir directory: File,
    ) {
        listOf("10.png", "2.png", "1.png").forEach { File(directory, it).writeBytes(PNG_BYTES) }
        File(directory, "notes.txt").writeText("x")
        File(directory, "sub.png").mkdirs()

        val pages = LocalFormat.Directory(directory).openPages()

        assertEquals(listOf("1.png", "2.png", "10.png"), pages?.names)
        assertEquals(PNG_BYTES.toList(), pages?.open("2.png")?.use { it.readBytes() }?.toList())
        assertNull(pages?.open("sub.png"))
    }

    @Test
    fun `epub pages are the images of the spine and the cover is the declared one`(
        @TempDir directory: File,
    ) {
        val file =
            writeEpub(
                File(directory, "a.epub"),
                sections = listOf(EpubSection("1", "<img src=\"images/p1.png\"/>")),
                cover = PNG_BYTES,
                extra = mapOf("OEBPS/images/p1.png" to PNG_BYTES),
            )

        val pages = LocalFormat.Epub(file).openPages()

        assertEquals(listOf("OEBPS/images/p1.png"), pages?.names)
        assertEquals("OEBPS/images/cover.png", pages?.coverName)
        pages?.close()
    }

    @Test
    fun `a directory with a symlink to a file outside is not read through it`(
        @TempDir directory: File,
        @TempDir outside: File,
    ) {
        val target = File(outside, "secret.png").apply { writeBytes(PNG_BYTES) }

        Files
            .createSymbolicLink(File(directory, "link.png").toPath(), target.toPath())

        val pages = LocalFormat.Directory(directory).openPages()

        assertEquals(emptyList<String>(), pages?.names)
        assertNull(pages?.open("link.png"))
    }
}
