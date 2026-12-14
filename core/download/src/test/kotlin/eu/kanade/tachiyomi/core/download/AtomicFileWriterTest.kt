package eu.kanade.tachiyomi.core.download

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException

class AtomicFileWriterTest {
    private val storage = FakeDownloadStorage()
    private val writer = AtomicFileWriter(storage)
    private val target = DownloadPath(listOf("work", "001.jpg"))

    @Test
    fun `writes through a temporary file and renames it`() {
        writer.write(target, byteArrayOf(1, 2, 3))

        assertArrayEquals(byteArrayOf(1, 2, 3), storage.readBytes(target))
        assertFalse(storage.exists(target.sibling("001.jpg.tmp")))
    }

    @Test
    fun `overwrites an existing destination`() {
        storage.writeBytes(target, byteArrayOf(9))

        writer.write(target, byteArrayOf(1))

        assertArrayEquals(byteArrayOf(1), storage.readBytes(target))
    }

    @Test
    fun `write failure removes temporary and keeps the old destination`() {
        storage.writeBytes(target, byteArrayOf(9))
        storage.isNextWriteFailing = true

        assertThrows(IOException::class.java) { writer.write(target, byteArrayOf(1)) }

        assertArrayEquals(byteArrayOf(9), storage.readBytes(target))
        assertFalse(storage.exists(target.sibling("001.jpg.tmp")))
    }

    @Test
    fun `move failure removes temporary and keeps the old destination`() {
        storage.writeBytes(target, byteArrayOf(9))
        storage.isNextMoveFailing = true

        assertThrows(IOException::class.java) { writer.write(target, byteArrayOf(1)) }

        assertArrayEquals(byteArrayOf(9), storage.readBytes(target))
        assertFalse(storage.exists(target.sibling("001.jpg.tmp")))
    }

    @Test
    fun `first write failure leaves no destination`() {
        storage.isNextWriteFailing = true

        assertThrows(IOException::class.java) { writer.write(target, byteArrayOf(1)) }

        assertFalse(storage.exists(target))
        assertFalse(storage.exists(target.sibling("001.jpg.tmp")))
    }

    @Test
    fun `root target is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { writer.write(DownloadPath.ROOT, byteArrayOf(1)) }
        assertTrue(storage.snapshotFiles().isEmpty())
    }
}
