package eu.kanade.tachiyomi.core.download

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class OfflineChapterReaderTest {
    private val storage = FakeDownloadStorage()
    private val layout = DownloadLayout()
    private val reader = OfflineChapterReader(storage = storage, layout = layout)
    private val work = testWork()
    private val target = testTarget(work = work)
    private val chapterDir = layout.chapterDir(work = work, chapter = target.chapter)
    private val archive = layout.chapterArchive(work = work, chapter = target.chapter)

    @Test
    fun `hasChapter reports directory and archive artifacts`() {
        assertFalse(reader.hasChapter(target))

        storage.writeBytes(chapterDir.child("001.jpg"), byteArrayOf(1))
        assertTrue(reader.hasChapter(target))

        storage.delete(chapterDir)
        storage.writeBytes(archive, CbzArchive.encode(mapOf("001.jpg" to byteArrayOf(1))))
        assertTrue(reader.hasChapter(target))
    }

    @Test
    fun `reads manga pages from a directory sorted by name`() {
        storage.writeBytes(chapterDir.child("002.png"), byteArrayOf(2))
        storage.writeBytes(chapterDir.child("001.jpg"), byteArrayOf(1))
        storage.writeBytes(chapterDir.child("notes.txt"), byteArrayOf(3))
        storage.writeBytes(chapterDir.child(".nomedia"), byteArrayOf(0))

        val result = reader.readManga(target = target)

        val chapter = (result as OfflineRead.Ready).value

        assertEquals(listOf("001.jpg", "002.png"), chapter.pages.map { page -> page.name })
        assertEquals(listOf(0, 1), chapter.pages.map { page -> page.index })
        assertArrayEquals(byteArrayOf(1), reader.readPageBytes(chapter.pages[0]))
        assertArrayEquals(byteArrayOf(2), reader.readPageBytes(chapter.pages[1]))
        assertNull(chapter.pages[0].archiveEntry)
    }

    @Test
    fun `reads manga pages from a cbz archive`() {
        storage.writeBytes(
            archive,
            CbzArchive.encode(
                mapOf(
                    "002.jpg" to byteArrayOf(2),
                    "001.jpg" to byteArrayOf(1),
                    "readme.txt" to byteArrayOf(3),
                ),
            ),
        )

        val result = reader.readManga(target = target)

        val chapter = (result as OfflineRead.Ready).value

        assertEquals(listOf("001.jpg", "002.jpg"), chapter.pages.map { page -> page.name })
        assertEquals("001.jpg", chapter.pages[0].archiveEntry)
        assertArrayEquals(byteArrayOf(2), reader.readPageBytes(chapter.pages[1]))
    }

    @Test
    fun `reads one manga page and its bytes from a directory`() {
        storage.writeBytes(chapterDir.child("001.jpg"), byteArrayOf(1))
        storage.writeBytes(chapterDir.child("002.png"), byteArrayOf(2))

        val result = reader.readMangaPage(target = target, name = "002.png")

        val page = (result as OfflineRead.Ready).value

        assertEquals("002.png", page.page.name)
        assertEquals(1, page.page.index)
        assertArrayEquals(byteArrayOf(2), page.bytes)
    }

    @Test
    fun `reads one manga page and its bytes from a cbz archive`() {
        storage.writeBytes(
            archive,
            CbzArchive.encode(
                mapOf(
                    "002.jpg" to byteArrayOf(2),
                    "001.jpg" to byteArrayOf(1),
                    "readme.txt" to byteArrayOf(3),
                ),
            ),
        )

        val result = reader.readMangaPage(target = target, name = "001.jpg")

        val page = (result as OfflineRead.Ready).value

        assertEquals("001.jpg", page.page.name)
        assertEquals("001.jpg", page.page.archiveEntry)
        assertArrayEquals(byteArrayOf(1), page.bytes)
    }

    @Test
    fun `single manga page read validates expected page count for a directory`() {
        storage.writeBytes(chapterDir.child("001.jpg"), byteArrayOf(1))
        storage.writeBytes(chapterDir.child("002.png"), byteArrayOf(2))

        val mismatch = reader.readMangaPage(target = target, name = "002.png", expectedPageCount = 1)
        val exact = reader.readMangaPage(target = target, name = "002.png", expectedPageCount = 2)

        assertTrue((mismatch as OfflineRead.Failed).failure is OfflineReadFailure.Incomplete)

        val page = (exact as OfflineRead.Ready).value

        assertEquals("002.png", page.page.name)
        assertArrayEquals(byteArrayOf(2), page.bytes)
    }

    @Test
    fun `single manga page read validates expected page count for an archive`() {
        storage.writeBytes(
            archive,
            CbzArchive.encode(
                mapOf(
                    "001.jpg" to byteArrayOf(1),
                    "002.jpg" to byteArrayOf(2),
                ),
            ),
        )

        val mismatch = reader.readMangaPage(target = target, name = "002.jpg", expectedPageCount = 1)
        val exact = reader.readMangaPage(target = target, name = "002.jpg", expectedPageCount = 2)

        assertTrue((mismatch as OfflineRead.Failed).failure is OfflineReadFailure.Incomplete)

        val page = (exact as OfflineRead.Ready).value

        assertEquals("002.jpg", page.page.name)
        assertEquals("002.jpg", page.page.archiveEntry)
        assertArrayEquals(byteArrayOf(2), page.bytes)
    }

    @Test
    fun `single manga page read reports a missing page`() {
        storage.writeBytes(chapterDir.child("001.jpg"), byteArrayOf(1))

        val result = reader.readMangaPage(target = target, name = "002.jpg")

        assertEquals(OfflineRead.Failed(OfflineReadFailure.PageMissing("002.jpg")), result)
    }

    @Test
    fun `single manga page read reports not found and incomplete chapters`() {
        val missing = reader.readMangaPage(target = target, name = "001.jpg")

        assertEquals(OfflineRead.Failed(OfflineReadFailure.NotFound(target)), missing)

        storage.writeBytes(archive, byteArrayOf(1, 2, 3))
        val corrupt = reader.readMangaPage(target = target, name = "001.jpg")

        assertTrue((corrupt as OfflineRead.Failed).failure is OfflineReadFailure.Incomplete)
    }

    @Test
    fun `manga validation fails when missing incomplete empty or wrong count`() {
        val missing = reader.readManga(target = target)

        assertEquals(
            OfflineRead.Failed(OfflineReadFailure.NotFound(target)),
            missing,
        )

        storage.createDirectories(chapterDir)
        val empty = reader.readManga(target = target)

        assertTrue((empty as OfflineRead.Failed).failure is OfflineReadFailure.Incomplete)

        storage.writeBytes(chapterDir.child("001.jpg"), byteArrayOf(1))
        val wrongCount = reader.readManga(target = target, expectedPageCount = 2)

        assertTrue((wrongCount as OfflineRead.Failed).failure is OfflineReadFailure.Incomplete)

        val exact = reader.readManga(target = target, expectedPageCount = 1)

        assertTrue(exact is OfflineRead.Ready)
    }

    @Test
    fun `corrupt manga archive fails as incomplete`() {
        storage.writeBytes(archive, byteArrayOf(1, 2, 3))

        val result = reader.readManga(target = target)

        assertTrue((result as OfflineRead.Failed).failure is OfflineReadFailure.Incomplete)
    }

    @Test
    fun `reads novel html and resources from a directory`() {
        val html = "<p>Hello</p><img src=\"image_001.jpg\">"

        storage.writeBytes(chapterDir.child("content.html"), html.toByteArray())
        storage.writeBytes(chapterDir.child("image_001.jpg"), byteArrayOf(5))
        storage.writeBytes(chapterDir.child("extra.txt"), byteArrayOf(6))

        val result = reader.readNovel(target = target)

        val chapter = (result as OfflineRead.Ready).value

        assertEquals(
            NovelDocument.Text(format = NovelTextFormat.HTML, text = html),
            chapter.document,
        )
        assertEquals(listOf("extra.txt", "image_001.jpg"), chapter.resources.map { resource -> resource.name })
        assertArrayEquals(byteArrayOf(5), reader.readResourceBytes(chapter.resources[1]))
    }

    @Test
    fun `reads novel plain text and epub documents`() {
        storage.writeBytes(chapterDir.child("content.txt"), "plain".toByteArray())

        val textResult = reader.readNovel(target = target)

        assertEquals(
            NovelDocument.Text(format = NovelTextFormat.TEXT, text = "plain"),
            (textResult as OfflineRead.Ready).value.document,
        )

        storage.delete(chapterDir.child("content.txt"))
        storage.writeBytes(chapterDir.child("content.epub"), byteArrayOf(7, 8))

        val epubResult = reader.readNovel(target = target)

        val epub = (epubResult as OfflineRead.Ready).value.document as NovelDocument.Epub

        assertArrayEquals(byteArrayOf(7, 8), epub.bytes)
    }

    @Test
    fun `reads novel content and resources from a cbz archive`() {
        storage.writeBytes(
            archive,
            CbzArchive.encode(
                mapOf(
                    "content.html" to "<p>Archived</p>".toByteArray(),
                    "image_001.jpg" to byteArrayOf(9),
                ),
            ),
        )

        val result = reader.readNovel(target = target)

        val chapter = (result as OfflineRead.Ready).value

        assertEquals(
            NovelDocument.Text(format = NovelTextFormat.HTML, text = "<p>Archived</p>"),
            chapter.document,
        )
        assertEquals(listOf("image_001.jpg"), chapter.resources.map { resource -> resource.name })
        assertEquals("image_001.jpg", chapter.resources.single().archiveEntry)
        assertArrayEquals(byteArrayOf(9), reader.readResourceBytes(chapter.resources.single()))
    }

    @Test
    fun `novel missing or without document fails as incomplete or not found`() {
        val missing = reader.readNovel(target = target)

        assertEquals(OfflineRead.Failed(OfflineReadFailure.NotFound(target)), missing)

        storage.createDirectories(chapterDir)
        storage.writeBytes(chapterDir.child("image_001.jpg"), byteArrayOf(1))
        val noDocument = reader.readNovel(target = target)

        assertTrue((noDocument as OfflineRead.Failed).failure is OfflineReadFailure.Incomplete)
    }

    @Test
    fun `corrupt novel archive fails as incomplete`() {
        storage.writeBytes(archive, byteArrayOf(1, 2, 3))

        val result = reader.readNovel(target = target)

        assertTrue((result as OfflineRead.Failed).failure is OfflineReadFailure.Incomplete)
    }

    @Test
    fun `page and resource reads return null for missing entries or files`() {
        val missingPage = OfflinePage(index = 0, name = "001.jpg", path = chapterDir.child("001.jpg"))

        assertNull(reader.readPageBytes(missingPage))
        assertNull(
            reader.readResourceBytes(
                OfflineResource(name = "x", path = DownloadPath(listOf("work", "missing.cbz"))),
            ),
        )
    }
}
