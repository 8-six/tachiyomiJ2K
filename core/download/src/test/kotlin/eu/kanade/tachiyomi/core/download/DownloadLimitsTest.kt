@file:Suppress("MissingUseCall") // Streams of the test.

package eu.kanade.tachiyomi.core.download

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class DownloadLimitsTest {
    private val layout = DownloadLayout()
    private val indexStore = DownloadIndexStore()

    @Test
    fun `a volume of 200 MB is saved as a CBZ without filling the heap`(
        @TempDir folder: File,
    ) {
        val pages =
            List(100) { index ->
                RemoteFile(url = "p$index", fileName = "${(index + 1).toString().padStart(3, '0')}.jpg")
            }

        val page = ByteArray(2 * 1024 * 1024) { index -> index.toByte() }
        val source =
            FakeChapterDownloadSource(content = { ChapterContentSource.Manga(pages = pages) }, loader = { page })
        val downloader =
            Downloader(
                storage = FileDownloadStorage(folder),
                layout = layout,
                indexStore = indexStore,
                queue = DownloadQueue(),
                source = source,
                options = DownloadOptions(format = DownloadFormat.CBZ),
            )

        val outcome =
            try {
                runBlocking { downloader.download(testTarget(), maxConcurrentPages = 5) }
            } catch (error: OutOfMemoryError) {
                fail("The chapter does not fit the heap", error)
            }

        assertTrue(outcome is DownloadOutcome.Downloaded, "$outcome")

        val reader = OfflineChapterReader(storage = FileDownloadStorage(folder), layout = layout)
        val read = reader.readMangaPage(target = testTarget(), name = "100.jpg")

        assertEquals(page.size, (read as? OfflineRead.Ready)?.run { value.bytes.size }, "$read")
    }

    @Test
    fun `deleting one release keeps the download of another release with the same title`() {
        val storage = FakeDownloadStorage()
        val withGroup = testTarget(chapterPath = "/group", chapterTitle = "Chapter 1", scanlator = "Group")
        val plain = testTarget(chapterPath = "/plain", chapterTitle = "Chapter 1", scanlator = null)
        val downloader =
            Downloader(
                storage = storage,
                layout = layout,
                indexStore = indexStore,
                queue = DownloadQueue(),
                source = FakeChapterDownloadSource(),
                options = DownloadOptions(format = DownloadFormat.CBZ),
            )

        downloader.enqueue(listOf(withGroup))
        downloader.runQueued()
        downloader.enqueue(listOf(plain))
        downloader.runQueued()

        val plainArchive = layout.chapterArchive(plain.work, plain.chapter)

        assertTrue(storage.exists(plainArchive))

        indexStore.withLockedIndex { index ->
            IndexedDownloadFiles(storage = storage, layout = layout).deleteChapter(index = index, target = withGroup)
        }

        assertTrue(storage.exists(plainArchive), "the other release was deleted too")
    }

    // ext4, f2fs and Linux take a name of at most 255 bytes, not 255 characters.
    @Test
    fun `a long Japanese title makes a folder name the file system takes`() {
        val name = validFilename("転生したら最強の魔法使いだった件について語る".repeat(4))

        assertTrue(name.toByteArray().size in 240..247, "${name.length} characters, ${name.toByteArray().size} bytes")
        assertEquals("a".repeat(240), validFilename("a".repeat(300)))
        // Each of these takes two chars and four bytes; none is cut in half.
        assertEquals("\uD83D\uDE00".repeat(61), validFilename("\uD83D\uDE00".repeat(100)))
    }

    @Test
    fun `an archive whose names are not UTF-8 is read`() {
        val storage = FakeDownloadStorage()
        val target = testTarget()
        val output = ByteArrayOutputStream()

        ZipOutputStream(output, Charsets.ISO_8859_1).use { zip ->
            zip.putNextEntry(ZipEntry("página-ã.jpg"))
            zip.write(byteArrayOf(1))
            zip.closeEntry()
        }

        storage.writeBytes(layout.chapterArchive(target.work, target.chapter), output.toByteArray())

        val read = OfflineChapterReader(storage = storage, layout = layout).readManga(target)

        assertEquals(1, (read as? OfflineRead.Ready)?.run { value.pages.size }, "$read")
    }
}
