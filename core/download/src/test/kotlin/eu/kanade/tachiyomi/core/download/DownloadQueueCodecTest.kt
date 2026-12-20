package eu.kanade.tachiyomi.core.download

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DownloadQueueCodecTest {
    @Test
    fun `round trips tasks order statuses progress errors and pause`() {
        val first =
            testTarget(
                chapterPath = "/1",
                chapterTitle = "Chapter 1",
                scanlator = "Scan",
                sourceOrder = 10,
                dateUpload = 1_700_000_000_000L,
                chapterNumber = 7.5,
            )
        val second = testTarget(chapterPath = "/2", chapterTitle = "Chapter 2", sourceOrder = 20)
        val tasks =
            listOf(
                DownloadTask(
                    target = first,
                    status = DownloadStatus.ERROR,
                    error = "network down",
                    progress = DownloadProgress(downloadedFiles = 1, totalFiles = 3),
                ),
                DownloadTask(
                    target = second,
                    status = DownloadStatus.DOWNLOADED,
                    progress = DownloadProgress(downloadedFiles = 2, totalFiles = 2),
                ),
            )

        val encoded = DownloadQueueCodec.encode(tasks = tasks, isPaused = true)
        val decoded = DownloadQueueCodec.decode(encoded)

        assertEquals(DownloadQueueDecodeResult.Decoded(tasks = tasks, isPaused = true), decoded)
    }

    @Test
    fun `round trips tabs newlines unicode and exclamation marks`() {
        val work =
            DownloadWork(
                source = DownloadSource(id = 7L, name = "Source\t!\n日本語"),
                path = "/work\n!path\t",
                title = "Work\tTitle\n!",
            )
        val target =
            DownloadTarget(
                work = work,
                chapter =
                    DownloadChapter(
                        path = "/chapter\n!\t",
                        title = "Capítulo !\n1",
                        scanlator = "!",
                        sourceOrder = -5L,
                        dateUpload = 42L,
                        chapterNumber = -2.25,
                    ),
            )
        val task =
            DownloadTask(
                target = target,
                status = DownloadStatus.ERROR,
                error = "error\t!\n日本語",
                progress = DownloadProgress(downloadedFiles = 1, totalFiles = 2),
            )

        val encoded = DownloadQueueCodec.encode(tasks = listOf(task), isPaused = true)
        val decoded = DownloadQueueCodec.decode(encoded)

        assertEquals(DownloadQueueDecodeResult.Decoded(tasks = listOf(task), isPaused = true), decoded)
        assertTrue(!encoded.contains("日本語"))
        assertTrue(!encoded.contains("Capítulo"))
    }

    @Test
    fun `decodes a legacy queue without upload date and chapter number`() {
        val work = testWork()
        val target = testTarget(work = work, chapterPath = "/1", chapterTitle = "Chapter 1", scanlator = "Scan")
        val tab = '\t'
        val fields =
            listOf(
                "QUEUED",
                "0",
                "0",
                "42",
                Base64FieldCodec.encode(work.source.name),
                Base64FieldCodec.encode(work.path),
                Base64FieldCodec.encode(work.title),
                Base64FieldCodec.encode(target.chapter.path),
                Base64FieldCodec.encode(target.chapter.title),
                Base64FieldCodec.encode("Scan"),
                "7",
                "!",
            )
        val legacy =
            buildString {
                appendLine("tachi-download-queue 1")
                appendLine(listOf("paused", "0").joinToString(separator = tab.toString()))
                appendLine(fields.joinToString(separator = tab.toString()))
            }

        val decoded = DownloadQueueCodec.decode(legacy)

        assertEquals(
            DownloadQueueDecodeResult.Decoded(
                tasks =
                    listOf(
                        DownloadTask(
                            target =
                                testTarget(
                                    chapterPath = "/1",
                                    chapterTitle = "Chapter 1",
                                    scanlator = "Scan",
                                    sourceOrder = 7,
                                ),
                        ),
                    ),
                isPaused = false,
            ),
            decoded,
        )
    }

    @Test
    fun `decode rejects corrupt payloads`() {
        val target = testTarget()
        val newline = '\n'
        val tab = '\t'
        val valid =
            DownloadQueueCodec.encode(
                tasks = listOf(DownloadTask(target = target)),
                isPaused = false,
            )
        val corrupt =
            listOf(
                "",
                "bad header$newline",
                "tachi-download-queue 1$newline",
                "tachi-download-queue 1${newline}paused${tab}maybe$newline",
                valid.replace(oldValue = "QUEUED", newValue = "UNKNOWN"),
                valid + "broken line$newline",
                valid.replace(
                    oldValue = "QUEUED${tab}0${tab}0$tab",
                    newValue = "QUEUED${tab}2${tab}1$tab",
                ),
                valid.replace(oldValue = "${tab}0$tab!$newline", newValue = "${tab}bad$tab!$newline"),
                valid.replace(oldValue = "${tab}0$tab!$newline", newValue = "${tab}0${tab}bad$newline"),
                DownloadQueueCodec.encode(
                    tasks = listOf(DownloadTask(target = target), DownloadTask(target = target)),
                    isPaused = false,
                ),
            )

        for (payload in corrupt) {
            assertTrue(
                DownloadQueueCodec.decode(payload) is DownloadQueueDecodeResult.Corrupt,
                "expected corrupt: $payload",
            )
        }
    }
}
