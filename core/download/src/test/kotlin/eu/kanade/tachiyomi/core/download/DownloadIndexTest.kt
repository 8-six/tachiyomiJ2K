package eu.kanade.tachiyomi.core.download

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DownloadIndexTest {
    private val layout = DownloadLayout()
    private val storage = FakeDownloadStorage()
    private val index = DownloadIndex()

    @Test
    fun `new index is not initialized and reports nothing downloaded`() {
        assertFalse(index.isInitialized)
        assertFalse(
            index.isChapterDownloaded(
                target = testTarget(),
                storage = storage,
                layout = layout,
            ),
        )
        assertEquals(0, index.getDownloadCount(testWork()))
    }

    @Test
    fun `addChapter matches valid names case insensitively and accepts cbz`() {
        val work = testWork()
        val chapter = DownloadChapter(path = "/1", title = "Chapter 1", scanlator = "Scan")
        val target = DownloadTarget(work = work, chapter = chapter)

        index.addChapter(work, "Scan_Chapter 1")
        index.addChapter(work, "Chapter 2.cbz")

        assertTrue(index.isChapterDownloaded(target = target, storage = storage, layout = layout))
        assertTrue(
            index.isChapterDownloaded(
                target = testTarget(chapterPath = "/1", chapterTitle = "Chapter 1", scanlator = "scan"),
                storage = storage,
                layout = layout,
            ),
        )
        assertTrue(
            index.isChapterDownloaded(
                target = testTarget(chapterPath = "/2", chapterTitle = "Chapter 2"),
                storage = storage,
                layout = layout,
            ),
        )
        assertFalse(
            index.isChapterDownloaded(
                target = testTarget(work = testWork(path = "/other"), chapterPath = "/1", chapterTitle = "Chapter 1"),
                storage = storage,
                layout = layout,
            ),
        )
    }

    @Test
    fun `skipCache reads the filesystem`() {
        val target = testTarget()

        storage.createDirectories(layout.chapterDir(target.work, target.chapter))

        assertTrue(
            index.isChapterDownloaded(
                target = target,
                storage = storage,
                layout = layout,
                skipCache = true,
            ),
        )
        assertFalse(index.isChapterDownloaded(target = target, storage = storage, layout = layout))
    }

    @Test
    fun `count ignores temporary names`() {
        val work = testWork()

        index.addChapter(work, "Chapter 1")
        index.addChapter(work, "Chapter 1_tmp")
        index.addChapter(work, "Chapter 2")

        assertEquals(2, index.getDownloadCount(work))

        storage.createDirectories(layout.workDir(work).child("Chapter 1"))
        storage.createDirectories(layout.workDir(work).child("Chapter 1_tmp"))

        assertEquals(1, index.countOnDisk(work, storage = storage, layout = layout))
    }

    @Test
    fun `remove methods clear the matching entries`() {
        val work = testWork()
        val chapter = DownloadChapter(path = "/1", title = "Chapter: 1", scanlator = "Scan")

        index.addChapter(work, "Scan_Chapter_ 1")
        index.addChapter(work, "Chapter_ 1")
        index.addChapter(work, "Keep")

        index.removeChapters(listOf(DownloadTarget(work = work, chapter = chapter)), layout)

        assertFalse(index.snapshot().getValue(work.key).contains("scan_chapter_ 1"))
        // The bare title may be another group's download, which stays on disk too.
        assertTrue(index.snapshot().getValue(work.key).contains("chapter_ 1"))
        assertTrue(index.snapshot().getValue(work.key).contains("keep"))

        index.removeFolders(listOf("Chapter_ 1", "Keep", "Missing"), work)
        assertTrue(index.snapshot().getValue(work.key).isEmpty())

        index.removeWork(work)
        assertTrue(index.snapshot().isEmpty())
    }

    @Test
    fun `removeChapters removes lowercase and cbz entries`() {
        val work = testWork()
        val chapter = DownloadChapter(path = "/1", title = "Chapter 1", scanlator = "Scan")
        val target = DownloadTarget(work = work, chapter = chapter)

        index.addChapter(work, "Scan_Chapter 1")
        index.addChapter(work, "Scan_Chapter 1.cbz")
        index.addChapter(work, "Keep")

        index.removeChapters(listOf(target), layout)

        assertEquals(setOf("keep"), index.snapshot().getValue(work.key))
    }

    @Test
    fun `refresh scans disk matches case insensitively and strips cbz`() {
        val work = testWork(source = testSource(name = "Source One"), title = "Work Title")
        val other = testWork(source = testSource(name = "Source One"), path = "/other", title = "Other")

        storage.createDirectories(layout.workDir(work))
        storage.writeBytes(layout.workDir(work).child("Chapter 1.cbz"), byteArrayOf(1))
        storage.createDirectories(layout.workDir(work).child("Chapter 2"))
        storage.createDirectories(layout.workDir(work).child("Chapter 3_tmp"))

        index.refresh(works = listOf(work, other), storage = storage, layout = layout)

        assertTrue(index.isInitialized)
        val names = index.snapshot().getValue(work.key)

        assertEquals(setOf("chapter 1", "chapter 2", "chapter 3_tmp"), names)
        assertEquals(2, index.getDownloadCount(work))
        assertFalse(index.snapshot().containsKey(other.key))
    }

    @Test
    fun `refresh removes stale entries for known works`() {
        val work = testWork()

        index.addChapter(work, "Old Chapter")
        index.refresh(works = listOf(work), storage = storage, layout = layout)

        assertTrue(index.isInitialized)
        assertFalse(index.snapshot().containsKey(work.key))
    }

    @Test
    fun `snapshot and restore round trip lowercased names`() {
        val work = testWork()

        index.addChapter(work, "Chapter 1")
        val snapshot = index.snapshot()

        val restored = DownloadIndex()

        restored.restore(snapshot.mapValues { (_, names) -> names.map { it.uppercase() }.toSet() })

        assertTrue(restored.isInitialized)
        assertEquals(setOf("chapter 1"), restored.snapshot().getValue(work.key))
        restored.clear()
        assertFalse(restored.isInitialized)
        assertTrue(restored.snapshot().isEmpty())
    }

    @Test
    fun `snapshot survives codec round trip`() {
        val work = testWork()

        index.addChapter(work, "Chapter 1")
        val encoded = DownloadIndexCodec.encode(index.snapshot())

        val restored = DownloadIndex()

        restored.restore(DownloadIndexCodec.decode(encoded))
        assertEquals(setOf("chapter 1"), restored.snapshot().getValue(work.key))
        assertTrue(restored.isInitialized)
    }
}
