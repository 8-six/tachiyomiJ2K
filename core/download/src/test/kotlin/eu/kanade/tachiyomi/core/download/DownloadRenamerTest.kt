package eu.kanade.tachiyomi.core.download

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DownloadRenamerTest {
    private val storage = FakeDownloadStorage()
    private val layout = DownloadLayout()
    private val index = DownloadIndex()
    private val renamer = DownloadRenamer(storage = storage, layout = layout, index = index)
    private val work = testWork(title = "Hunter")

    @Test
    fun `a renamed work keeps its downloads`() {
        val renamed = work.copy(title = "Hunter: Season 2")
        val chapter = chapter(path = "/1", title = "Chapter 1")

        download(work = work, chapter = chapter, content = 1)
        renamer.renameWork(source = work, destination = renamed)

        assertEquals(1, contentOf(work = renamed, chapter = chapter))
        assertFalse(storage.exists(layout.workDir(work)))
        assertTrue(index.isChapterDownloaded(DownloadTarget(renamed, chapter), storage, layout))
    }

    @Test
    fun `a renamed work joins the folder that already has its new title`() {
        val renamed = work.copy(title = "Hunter: Season 2")
        val first = chapter(path = "/1", title = "Chapter 1")
        val second = chapter(path = "/2", title = "Chapter 2")

        download(work = work, chapter = first, content = 1)
        download(work = renamed, chapter = second, content = 2)
        renamer.renameWork(source = work, destination = renamed)

        assertEquals(listOf(1, 2), listOf(first, second).map { contentOf(work = renamed, chapter = it) })
        assertFalse(storage.exists(layout.workDir(work)))
    }

    @Test
    fun `a chapter keeps its download when its name or group changes`() {
        val old = chapter(path = "/1", title = "Chapter 1", scanlator = "Group")
        val new = chapter(path = "/1", title = "Chapter 1")
        val archive = chapter(path = "/2", title = "Chapter 2")
        val renamedArchive = chapter(path = "/2", title = "Chapter 2: Dusk")

        download(work = work, chapter = old, content = 1)
        storage.writeBytes(layout.chapterArchive(work, archive), byteArrayOf(2))
        index.addChapter(work = work, chapterDirName = layout.chapterDirName(archive))
        renamer.renameChapters(
            work = work,
            chapters =
                listOf(
                    DownloadChapterMove(source = old, destination = new),
                    DownloadChapterMove(source = archive, destination = renamedArchive),
                ),
        )

        assertEquals(1, contentOf(work = work, chapter = new))
        assertTrue(storage.exists(layout.chapterArchive(work, renamedArchive)))
        assertEquals(setOf("chapter 1", "chapter 2_ dusk"), index.snapshot()[work.key])
    }

    // Webtoon lists do this when a notice is added among the episodes.
    @Test
    fun `a renumbered list keeps each download with its own chapter`() {
        val downloaded = listOf(chapter(path = "/a", title = "Episode 1"), chapter(path = "/b", title = "Episode 2"))
        val missing = chapter(path = "/c", title = "Episode 3")
        val moves =
            (downloaded + missing).mapIndexed { index, chapter ->
                DownloadChapterMove(source = chapter, destination = chapter.copy(title = "Episode ${index + 2}"))
            }

        downloaded.forEachIndexed { index, chapter -> download(work = work, chapter = chapter, content = index) }
        renamer.renameChapters(work = work, chapters = moves)

        assertEquals(0, contentOf(work = work, chapter = moves[0].destination))
        assertEquals(1, contentOf(work = work, chapter = moves[1].destination))
        assertFalse(index.isChapterDownloaded(DownloadTarget(work, moves[2].destination), storage, layout))
        assertEquals(setOf("episode 2", "episode 3"), index.snapshot()[work.key])
    }

    private fun chapter(
        path: String,
        title: String,
        scanlator: String? = null,
    ) = DownloadChapter(path = path, title = title, scanlator = scanlator)

    private fun download(
        work: DownloadWork,
        chapter: DownloadChapter,
        content: Int,
    ) {
        storage.writeBytes(layout.chapterDir(work, chapter).child("001.jpg"), byteArrayOf(content.toByte()))
        index.addChapter(work = work, chapterDirName = layout.chapterDirName(chapter))
    }

    private fun contentOf(
        work: DownloadWork,
        chapter: DownloadChapter,
    ): Int? = storage.readBytes(layout.chapterDir(work, chapter).child("001.jpg"))?.run { single().toInt() }
}
