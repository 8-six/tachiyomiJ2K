package eu.kanade.tachiyomi.core.download

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class FileDownloadStorageTest {
    @TempDir
    lateinit var root: File

    @Test
    fun `writes creates directories and reads back bytes`() {
        val storage = FileDownloadStorage(root)
        val path = DownloadPath(listOf("work", "001.jpg"))

        storage.writeBytes(path, byteArrayOf(1, 2, 3))

        assertTrue(storage.exists(path))
        assertFalse(storage.isDirectory(path))
        assertArrayEquals(byteArrayOf(1, 2, 3), storage.readBytes(path))
        assertTrue(storage.isDirectory(DownloadPath(listOf("work"))))
    }

    @Test
    fun `lists entries sorted by name`() {
        val storage = FileDownloadStorage(root)
        val directory = DownloadPath(listOf("work"))

        storage.writeBytes(directory.child("b.jpg"), byteArrayOf(2))
        storage.writeBytes(directory.child("a.jpg"), byteArrayOf(1))
        storage.createDirectories(directory.child("sub"))

        val entries = storage.list(directory)

        assertEquals(listOf("a.jpg", "b.jpg", "sub"), entries.map { entry -> entry.name })
        assertTrue(entries.last().isDirectory)
        assertEquals(emptyList<StorageEntry>(), storage.list(DownloadPath(listOf("missing"))))
    }

    @Test
    fun `reads missing path as null`() {
        val storage = FileDownloadStorage(root)

        assertNull(storage.readBytes(DownloadPath(listOf("missing"))))
    }

    @Test
    fun `deletes files and directories recursively`() {
        val storage = FileDownloadStorage(root)
        val directory = DownloadPath(listOf("work", "chapter"))

        storage.writeBytes(directory.child("001.jpg"), byteArrayOf(1))

        assertFalse(storage.delete(DownloadPath(listOf("missing"))))
        assertTrue(storage.delete(DownloadPath(listOf("work"))))
        assertFalse(storage.exists(DownloadPath(listOf("work"))))
    }

    @Test
    fun `moves and replaces files atomically`() {
        val storage = FileDownloadStorage(root)
        val source = DownloadPath(listOf("work", "a.tmp"))
        val target = DownloadPath(listOf("work", "a.jpg"))

        storage.writeBytes(source, byteArrayOf(1))
        storage.writeBytes(target, byteArrayOf(2))

        storage.move(from = source, to = target)

        assertFalse(storage.exists(source))
        assertArrayEquals(byteArrayOf(1), storage.readBytes(target))
    }

    @Test
    fun `reports available bytes for existing and missing paths`() {
        val storage = FileDownloadStorage(root)

        assertTrue(storage.availableBytes(DownloadPath(listOf("missing"))) >= 0L)
        assertTrue(storage.availableBytes(DownloadPath.ROOT) >= 0L)
    }

    @Test
    fun `failed write leaves no file when parent cannot be created`() {
        val obstacle = File(root, "obstacle")

        obstacle.writeText("not a directory")
        val storage = FileDownloadStorage(root)
        val path = DownloadPath(listOf("obstacle", "child", "001.jpg"))

        val failure = runCatching { storage.writeBytes(path, byteArrayOf(1)) }

        assertTrue(failure.isFailure)
        assertFalse(storage.exists(path))
    }
}
