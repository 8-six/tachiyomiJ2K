package eu.kanade.tachiyomi.data.reader

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class ChapterCacheFilesTest {
    private val base: File = Files.createTempDirectory("chapter-cache").toFile()
    private val cache = File(base, "reader-novel-images")
    private val downloads = File(base, "downloads")

    @After
    fun tearDown() {
        base.deleteRecursively()
    }

    @Test
    fun `the size counts every cached file and nothing outside the cache`() {
        write(File(cache, "a/1.png"), bytes = 100)
        write(File(cache, "b/2.png"), bytes = 50)
        write(File(downloads, "chapter/1.png"), bytes = 1_000)

        assertEquals(150L, ChapterCacheFiles(listOf(cache)).size())
    }

    @Test
    fun `clearing deletes the cached files, keeps downloads and leaves the size at zero`() {
        write(File(cache, "a/1.png"), bytes = 100)
        write(File(cache, "a/2.png"), bytes = 10)
        write(File(downloads, "chapter/1.png"), bytes = 1_000)
        val files = ChapterCacheFiles(listOf(cache))

        assertEquals(2, files.clear())
        assertEquals(0L, files.size())
        assertTrue(cache.isDirectory)
        assertTrue(File(downloads, "chapter/1.png").isFile)
    }

    @Test
    fun `a missing cache folder is empty`() {
        val files = ChapterCacheFiles(listOf(File(base, "missing")))

        assertEquals(0L, files.size())
        assertEquals(0, files.clear())
    }

    private fun write(
        file: File,
        bytes: Int,
    ) {
        file.parentFile?.mkdirs()
        file.writeBytes(ByteArray(bytes))
    }
}
