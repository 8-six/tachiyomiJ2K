package eu.kanade.tachiyomi.core.download

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class DownloadPathTest {
    @Test
    fun `joins segments with slashes`() {
        val path = DownloadPath(listOf("source", "work")).child("chapter")

        assertEquals("source/work/chapter", path.value)
        assertEquals("chapter", path.name)
    }

    @Test
    fun `rejects empty dot dot and separators`() {
        assertThrows(IllegalArgumentException::class.java) { DownloadPath(listOf("")) }
        assertThrows(IllegalArgumentException::class.java) { DownloadPath(listOf(".")) }
        assertThrows(IllegalArgumentException::class.java) { DownloadPath(listOf("..")) }
        assertThrows(IllegalArgumentException::class.java) { DownloadPath(listOf("a/b")) }
        assertThrows(IllegalArgumentException::class.java) { DownloadPath(listOf("a\\b")) }
        assertThrows(IllegalArgumentException::class.java) { DownloadPath(listOf("a\u0000b")) }
    }

    @Test
    fun `sibling replaces the last segment`() {
        val path = DownloadPath(listOf("work", "001.jpg"))

        assertEquals("work/001.jpg.tmp", path.sibling("001.jpg.tmp").value)
    }

    @Test
    fun `sibling on root fails`() {
        assertThrows(IllegalArgumentException::class.java) { DownloadPath.ROOT.sibling("x") }
    }
}
