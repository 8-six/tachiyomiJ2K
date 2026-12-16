package eu.kanade.tachiyomi.core.download

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class FileDownloadQueuePersistenceTest {
    @TempDir
    lateinit var root: File

    @Test
    fun `missing file loads null`() {
        val persistence = FileDownloadQueuePersistence(File(root, "queue.txt"))

        assertNull(persistence.load())
    }

    @Test
    fun `save creates parent directories and replaces atomically`() {
        val file = File(root, "nested/queue.txt")
        val persistence = FileDownloadQueuePersistence(file)

        persistence.save("first")
        persistence.save("second")

        assertEquals("second", persistence.load())
        assertFalse(File(root, "nested/queue.txt.tmp").exists())
    }
}
