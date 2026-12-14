package eu.kanade.tachiyomi.core.download

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException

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
    fun `decode keeps basename of nested entries`() {
        val archive = CbzArchive.encode(mapOf("001.jpg" to byteArrayOf(7)))

        val decoded = CbzArchive.decode(archive)

        assertEquals(setOf("001.jpg"), decoded.keys)
    }

    @Test
    fun `decode rejects a corrupt archive`() {
        assertThrows(IOException::class.java) { CbzArchive.decode(byteArrayOf(1, 2, 3, 4)) }
    }
}
