package eu.kanade.tachiyomi.core.download

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class CbzArchiveTest {
    @Test
    fun `round trips entries sorted by name`() {
        val entries =
            linkedMapOf(
                "002.jpg" to byteArrayOf(2),
                "001.jpg" to byteArrayOf(1),
                "content.html" to "<p>text</p>".toByteArray(),
            )

        val archive = CbzArchive.encode(entries)
        val decoded = CbzArchive.decode(archive)

        assertEquals(listOf("001.jpg", "002.jpg", "content.html"), decoded.keys.toList())
        assertArrayEquals(byteArrayOf(1), decoded.getValue("001.jpg"))
        assertArrayEquals("<p>text</p>".toByteArray(), decoded.getValue("content.html"))
    }

    @Test
    fun `empty archive round trips`() {
        val archive = CbzArchive.encode(emptyMap())

        assertTrue(CbzArchive.decode(archive).isEmpty())
    }

    @Test
    fun `decode keeps basename of slash and backslash nested entries`() {
        val archive =
            deflatedArchive(
                "001.jpg" to byteArrayOf(7),
                "folder/002.jpg" to byteArrayOf(8),
                "nested\\003.jpg" to byteArrayOf(9),
            )
        val limits =
            CbzArchive.Limits(
                maxEntryBytes = 64,
                maxTotalBytes = 24,
                maxEntries = 3,
            )

        val decoded = CbzArchive.decode(archive, limits)

        assertEquals(listOf("001.jpg", "002.jpg", "003.jpg"), decoded.keys.toList())
        assertArrayEquals(byteArrayOf(7), decoded.getValue("001.jpg"))
        assertArrayEquals(byteArrayOf(8), decoded.getValue("002.jpg"))
        assertArrayEquals(byteArrayOf(9), decoded.getValue("003.jpg"))
    }

    @Test
    fun `decode counts backslash nested entry bytes toward maxTotalBytes`() {
        val archive = deflatedArchive("nested\\003.jpg" to ByteArray(64))
        val limits =
            CbzArchive.Limits(
                maxEntryBytes = 1024,
                maxTotalBytes = 32,
                maxEntries = 10,
            )

        assertThrows(IOException::class.java) { CbzArchive.decode(archive, limits) }
    }

    @Test
    fun `decode rejects empty and one byte archives`() {
        assertThrows(IOException::class.java) { CbzArchive.decode(byteArrayOf()) }
        assertThrows(IOException::class.java) { CbzArchive.decode(byteArrayOf(0x50)) }
    }

    @Test
    fun `decode rejects a corrupt archive`() {
        val archive = CbzArchive.encode(mapOf("001.jpg" to byteArrayOf(1))).copyOf(30)

        assertThrows(IOException::class.java) { CbzArchive.decode(archive) }
    }

    @Test
    fun `decode allows entries at the exact limits`() {
        val archive =
            CbzArchive.encode(
                mapOf(
                    "001.jpg" to ByteArray(32),
                    "002.jpg" to ByteArray(32),
                ),
            )
        val limits =
            CbzArchive.Limits(
                maxEntryBytes = 32,
                maxTotalBytes = 64,
                maxEntries = 2,
            )

        val decoded = CbzArchive.decode(archive, limits)

        assertEquals(setOf("001.jpg", "002.jpg"), decoded.keys)
    }

    @Test
    fun `decode rejects an entry larger than maxEntryBytes`() {
        val archive = CbzArchive.encode(mapOf("001.jpg" to ByteArray(64)))
        val limits =
            CbzArchive.Limits(
                maxEntryBytes = 32,
                maxTotalBytes = 1024,
                maxEntries = 10,
            )

        assertThrows(IOException::class.java) { CbzArchive.decode(archive, limits) }
    }

    @Test
    fun `decode rejects a deflated bomb that exceeds maxEntryBytes`() {
        val archive = deflatedArchive("001.jpg" to ByteArray(1024 * 1024))
        val limits =
            CbzArchive.Limits(
                maxEntryBytes = 4096,
                maxTotalBytes = 2L * 1024 * 1024,
                maxEntries = 10,
            )

        assertTrue(archive.size < 4096)

        assertThrows(IOException::class.java) { CbzArchive.decode(archive, limits) }
    }

    @Test
    fun `decode rejects total bytes larger than maxTotalBytes`() {
        val archive =
            deflatedArchive(
                "001.jpg" to ByteArray(64),
                "002.jpg" to ByteArray(64),
            )
        val limits =
            CbzArchive.Limits(
                maxEntryBytes = 128,
                maxTotalBytes = 100,
                maxEntries = 10,
            )

        assertThrows(IOException::class.java) { CbzArchive.decode(archive, limits) }
    }

    @Test
    fun `decode rejects archives with too many entries`() {
        val archive =
            deflatedArchive(
                "001.jpg" to byteArrayOf(1),
                "002.jpg" to byteArrayOf(2),
                "003.jpg" to byteArrayOf(3),
                "004.jpg" to byteArrayOf(4),
            )
        val limits =
            CbzArchive.Limits(
                maxEntryBytes = 64,
                maxTotalBytes = 1024,
                maxEntries = 3,
            )

        assertThrows(IOException::class.java) { CbzArchive.decode(archive, limits) }
    }

    @Test
    fun `decode does not retain directory or invalid entries`() {
        val archive =
            deflatedArchive(
                "001.jpg" to byteArrayOf(1),
                "nested/002.jpg" to byteArrayOf(2),
                "folder/" to byteArrayOf(3),
                "sub/." to byteArrayOf(4),
                "sub/.." to byteArrayOf(5),
                "sub\\" to byteArrayOf(6),
            )
        val limits =
            CbzArchive.Limits(
                maxEntryBytes = 1024,
                maxTotalBytes = 1024,
                maxEntries = 10,
            )

        val decoded = CbzArchive.decode(archive, limits)

        assertEquals(setOf("001.jpg", "002.jpg"), decoded.keys)
        assertArrayEquals(byteArrayOf(1), decoded.getValue("001.jpg"))
        assertArrayEquals(byteArrayOf(2), decoded.getValue("002.jpg"))
    }

    @Test
    fun `decode counts directory bytes toward maxTotalBytes`() {
        val archive = deflatedArchive("folder/" to ByteArray(128))
        val limits =
            CbzArchive.Limits(
                maxEntryBytes = 1024,
                maxTotalBytes = 64,
                maxEntries = 10,
            )

        assertThrows(IOException::class.java) { CbzArchive.decode(archive, limits) }
    }

    @Test
    fun `decode counts invalid entry bytes toward maxTotalBytes`() {
        val archive = deflatedArchive("sub/.." to ByteArray(128))
        val limits =
            CbzArchive.Limits(
                maxEntryBytes = 1024,
                maxTotalBytes = 64,
                maxEntries = 10,
            )

        assertThrows(IOException::class.java) { CbzArchive.decode(archive, limits) }
    }

    @Test
    fun `decode counts ignored entries toward maxEntries`() {
        val archive =
            deflatedArchive(
                "folder/" to byteArrayOf(1),
                "sub/.." to byteArrayOf(2),
                "001.jpg" to byteArrayOf(3),
            )
        val limits =
            CbzArchive.Limits(
                maxEntryBytes = 64,
                maxTotalBytes = 1024,
                maxEntries = 2,
            )

        assertThrows(IOException::class.java) { CbzArchive.decode(archive, limits) }
    }

    @Test
    fun `decode keeps last duplicate and counts duplicates toward maxTotalBytes`() {
        val archive =
            deflatedArchive(
                "001.jpg" to byteArrayOf(1),
                "nested/001.jpg" to byteArrayOf(2, 3),
            )
        val fits =
            CbzArchive.Limits(
                maxEntryBytes = 64,
                maxTotalBytes = 3,
                maxEntries = 10,
            )
        val tooLarge =
            CbzArchive.Limits(
                maxEntryBytes = 64,
                maxTotalBytes = 2,
                maxEntries = 10,
            )

        val decoded = CbzArchive.decode(archive, fits)

        assertEquals(setOf("001.jpg"), decoded.keys)
        assertArrayEquals(byteArrayOf(2, 3), decoded.getValue("001.jpg"))
        assertThrows(IOException::class.java) { CbzArchive.decode(archive, tooLarge) }
    }

    private fun deflatedArchive(vararg entries: Pair<String, ByteArray>): ByteArray {
        val output = ByteArrayOutputStream()

        ZipOutputStream(output).use { zip ->
            for ((name, bytes) in entries) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }

        return output.toByteArray()
    }
}
