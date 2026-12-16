package eu.kanade.tachiyomi.core.download

import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ChapterWriterConcurrentTest {
    private val storage = FakeDownloadStorage()
    private val layout = DownloadLayout()
    private val writer = ChapterWriter(storage = storage, layout = layout)

    @Test
    fun `parallel progress never decreases and ends at total`() =
        runTest {
            val pages =
                (1..3).map { index ->
                    RemoteFile(url = "https://img/$index", fileName = "00$index.jpg")
                }

            val reported = mutableListOf<DownloadProgress>()

            val outcome =
                writer.writeConcurrent(
                    target = testTarget(),
                    content = ChapterContentSource.Manga(pages = pages),
                    maxConcurrentPages = 3,
                    load = { byteArrayOf(1) },
                    onProgress = { progress ->
                        if (progress.downloadedFiles == 1) {
                            delay(100)
                        }

                        reported.add(progress)
                    },
                )

            assertTrue(outcome is DownloadOutcome.Downloaded)
            assertTrue(
                reported.zipWithNext().all { (first, second) -> second.downloadedFiles >= first.downloadedFiles },
            )
            assertEquals(DownloadProgress(downloadedFiles = 3, totalFiles = 3), reported.last())
        }
}
