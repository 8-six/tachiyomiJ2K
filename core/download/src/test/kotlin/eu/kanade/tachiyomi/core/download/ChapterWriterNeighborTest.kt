package eu.kanade.tachiyomi.core.download

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ChapterWriterNeighborTest {
    private val storage = FakeDownloadStorage()
    private val writer = ChapterWriter(storage = storage, layout = DownloadLayout())

    @Test
    fun `downloading one group's chapter keeps the same chapter without a group`() =
        runTest {
            download(testTarget(chapterPath = "/no-group", chapterTitle = "Chapter 1", scanlator = null))
            val before = storage.snapshotFiles().keys

            download(testTarget(chapterPath = "/group", chapterTitle = "Chapter 1", scanlator = "Group"))
            val after = storage.snapshotFiles().keys

            assertTrue(after.containsAll(before), "Deleted: ${before - after}")
        }

    private suspend fun download(target: DownloadTarget) {
        val outcome =
            writer.writeConcurrent(
                target = target,
                content = ChapterContentSource.Manga(listOf(RemoteFile(url = "1", fileName = "001.jpg"))),
                maxConcurrentPages = 1,
                load = { byteArrayOf(1) },
            )

        assertTrue(outcome is DownloadOutcome.Downloaded)
    }
}
