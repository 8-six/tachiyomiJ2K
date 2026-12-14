package eu.kanade.tachiyomi.core.download

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class FileDownloadIndexPersistenceTest {
    @TempDir
    lateinit var root: File

    @Test
    fun `missing file loads null`() {
        val persistence = FileDownloadIndexPersistence(File(root, "index.txt"))

        assertNull(persistence.load())
    }

    @Test
    fun `save creates parent directories and replaces atomically`() {
        val file = File(root, "nested/index.txt")
        val persistence = FileDownloadIndexPersistence(file)

        persistence.save("first")
        persistence.save("second")

        assertEquals("second", persistence.load())
        assertFalse(File(root, "nested/index.txt.tmp").exists())
    }
}
