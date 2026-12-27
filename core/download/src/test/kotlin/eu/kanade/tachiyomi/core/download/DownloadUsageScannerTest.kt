package eu.kanade.tachiyomi.core.download

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DownloadUsageScannerTest {
    private val storage = FakeDownloadStorage()
    private val layout = DownloadLayout()

    @Test
    fun `sizes each work folder recursively, largest first`() {
        write("MangaDex/One Piece/Chapter 1/001.jpg", size = 10)
        write("MangaDex/One Piece/Chapter 1/002.jpg", size = 5)
        write("MangaDex/One Piece/Chapter 2.cbz", size = 20)
        write("Bato/Naruto/Chapter 1/001.jpg", size = 50)
        write("MangaDex/loose.txt", size = 99)
        write("root.txt", size = 99)

        val usage = DownloadUsageScanner(storage = storage, layout = layout).scan()

        assertEquals(
            listOf(
                DownloadFolderUsage(
                    path = path("Bato/Naruto"),
                    sourceName = "Bato",
                    workName = "Naruto",
                    bytes = 50,
                ),
                DownloadFolderUsage(
                    path = path("MangaDex/One Piece"),
                    sourceName = "MangaDex",
                    workName = "One Piece",
                    bytes = 35,
                ),
            ),
            usage,
        )
    }

    @Test
    fun `sizes only the downloaded chapters asked for`() {
        val work = DownloadWork(source = DownloadSource(id = 1, name = "MangaDex"), path = "/one", title = "One Piece")
        val chapters =
            (1..3).map { number -> DownloadChapter(path = "/$number", title = "Chapter $number") }

        write("MangaDex/One Piece/Chapter 1/001.jpg", size = 10)
        write("MangaDex/One Piece/Chapter 2.cbz", size = 20)
        write("MangaDex/One Piece/Chapter 9/001.jpg", size = 99)

        assertEquals(
            DownloadChaptersUsage(count = 2, bytes = 30),
            DownloadUsageScanner(storage = storage, layout = layout).chapters(work = work, chapters = chapters),
        )
    }

    @Test
    fun `an empty root has no usage`() {
        assertTrue(DownloadUsageScanner(storage = storage, layout = layout).scan().isEmpty())
        assertEquals(0L, DownloadUsageScanner(storage = storage, layout = layout).totalBytes())
    }

    @Test
    fun `the total adds every work folder of every source and skips loose files`() {
        write("MangaDex/One Piece/Chapter 1/001.jpg", size = 10)
        write("MangaDex/Bleach/Chapter 3.cbz", size = 7)
        write("Bato/Naruto/Chapter 1/001.jpg", size = 50)
        write("Bato/loose.txt", size = 99)
        write("root.txt", size = 99)

        assertEquals(67L, DownloadUsageScanner(storage = storage, layout = layout).totalBytes())
    }

    @Test
    fun `isInside matches the folder itself and paths below it only`() {
        assertTrue(path("A/B/C").isInside(path("A/B")))
        assertTrue(path("A/B").isInside(path("A/B")))
        assertTrue(path("A").isInside(DownloadPath.ROOT))
        assertFalse(path("A/BC").isInside(path("A/B")))
        assertFalse(path("A").isInside(path("A/B")))
    }

    private fun write(
        value: String,
        size: Int,
    ) {
        storage.writeBytes(path(value), ByteArray(size))
    }

    private fun path(value: String): DownloadPath = DownloadPath(value.split('/'))
}
