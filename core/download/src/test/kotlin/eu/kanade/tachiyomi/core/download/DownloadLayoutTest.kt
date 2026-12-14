package eu.kanade.tachiyomi.core.download

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DownloadLayoutTest {
    private val layout = DownloadLayout()

    @Test
    fun `matches the J2K source work chapter layout`() {
        val work = testWork(source = testSource(name = "MangaDex (EN)"), title = "One: Piece")
        val chapter = DownloadChapter(path = "/1", title = "Chapter 1", scanlator = "Scan")

        assertEquals(
            "MangaDex (EN)/One_ Piece/Scan_Chapter 1",
            layout.chapterDir(work, chapter).value,
        )
    }

    @Test
    fun `uses the chapter title when scanlator is blank`() {
        val work = testWork()
        val chapter = DownloadChapter(path = "/1", title = "Chapter 1", scanlator = "  ")

        assertEquals("MangaDex (EN)/One Piece/Chapter 1", layout.chapterDir(work, chapter).value)
        assertEquals("MangaDex (EN)/One Piece/Chapter 1_tmp", layout.tempDir(work, chapter).value)
    }

    @Test
    fun `includes the underscore prefix for blank scanlator variant`() {
        val chapter = DownloadChapter(path = "/1", title = "Chapter 1")

        assertEquals("Chapter 1", layout.chapterDirName(chapter))
        assertEquals("_Chapter 1", layout.chapterDirName(chapter, includeBlank = true))
    }

    @Test
    fun `valid names include normal blank and legacy names in order`() {
        val chapter = DownloadChapter(path = "/1", title = "Chapter: 1", scanlator = "Scan")
        val noScanlator = DownloadChapter(path = "/1", title = "Chapter: 1")

        assertEquals(
            listOf("Scan_Chapter_ 1", "Chapter_ 1"),
            layout.validChapterDirNames(chapter),
        )
        assertEquals(
            listOf("Chapter_ 1", "_Chapter_ 1"),
            layout.validChapterDirNames(noScanlator),
        )
    }

    @Test
    fun `temp and archive paths use J2K suffixes`() {
        val work = testWork()
        val chapter = DownloadChapter(path = "/1", title = "Chapter 1", scanlator = "Scan")

        assertEquals("MangaDex (EN)/One Piece/Scan_Chapter 1", layout.chapterDir(work, chapter).value)
        assertEquals("MangaDex (EN)/One Piece/Scan_Chapter 1_tmp", layout.tempDir(work, chapter).value)
        assertEquals("MangaDex (EN)/One Piece/Scan_Chapter 1.cbz", layout.chapterArchive(work, chapter).value)
        assertEquals("MangaDex (EN)/One Piece/Scan_Chapter 1.cbz_tmp", layout.tempArchive(work, chapter).value)
    }

    @Test
    fun `finds a directory archive or legacy artifact`() {
        val storage = FakeDownloadStorage()
        val work = testWork()
        val chapter = DownloadChapter(path = "/1", title = "Chapter 1", scanlator = "Scan")
        val expected = layout.chapterDir(work, chapter)

        assertNull(layout.findChapterArtifact(work, chapter, storage))

        storage.createDirectories(expected)

        assertEquals(
            ChapterArtifact(path = expected, isArchive = false),
            layout.findChapterArtifact(work, chapter, storage),
        )
    }

    @Test
    fun `find prefers directory before cbz and ignores temp artifacts`() {
        val storage = FakeDownloadStorage()
        val work = testWork()
        val chapter = DownloadChapter(path = "/1", title = "Chapter 1")
        val tempDir = layout.tempDir(work, chapter)
        val tempArchive = layout.tempArchive(work, chapter)

        storage.createDirectories(tempDir)
        storage.createDirectories(layout.workDir(work))
        storage.writeBytes(tempArchive, byteArrayOf(1))

        assertNull(layout.findChapterArtifact(work, chapter, storage))

        val archive = layout.chapterArchive(work, chapter)

        storage.writeBytes(archive, byteArrayOf(1))

        assertEquals(
            ChapterArtifact(path = archive, isArchive = true),
            layout.findChapterArtifact(work, chapter, storage),
        )
    }

    @Test
    fun `find accepts the legacy sanitized name`() {
        val storage = FakeDownloadStorage()
        val work = testWork()
        val chapter = DownloadChapter(path = "/1", title = "Chapter: 1", scanlator = "Scan")
        val legacy = layout.workDir(work).child("Chapter_ 1")

        storage.createDirectories(legacy)

        assertEquals(
            ChapterArtifact(path = legacy, isArchive = false),
            layout.findChapterArtifact(work, chapter, storage),
        )
    }
}
