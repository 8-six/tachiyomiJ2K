@file:OptIn(ExperimentalSerializationApi::class)

package eu.kanade.tachiyomi.core.backup

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.protobuf.ProtoBuf
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream

internal object BackupFixtures {
    fun sampleBackup(): LegacyBackup =
        LegacyBackup(
            entries = listOf(sampleManga(), sampleNovel()),
            categories =
                listOf(
                    LegacyCategory(
                        name = "Reading",
                        order = 2,
                        flags = 1,
                        mangaSort = 'a',
                        parentName = "Parent",
                        trackerStatus = 1,
                        updateInterval = 24,
                        dateAdded = 111,
                        dateModified = 222,
                        contentType = 0,
                    ),
                    LegacyCategory(
                        name = "Novels",
                        order = 2,
                        flags = 0,
                        mangaSort = null,
                        parentName = null,
                        trackerStatus = 0,
                        updateInterval = 0,
                        dateAdded = 333,
                        dateModified = 444,
                        contentType = 1,
                    ),
                ),
        )

    fun stream(backup: LegacyBackup): ByteArrayInputStream =
        stream(ProtoBuf.encodeToByteArray(LegacyBackup.serializer(), backup))

    fun stream(bytes: ByteArray): ByteArrayInputStream = ByteArrayInputStream(gzip(bytes))

    fun sampleStream(): ByteArrayInputStream = stream(sampleBackup())

    private fun sampleManga(): LegacyWork =
        LegacyWork(
            source = 100,
            url = "/manga/one",
            title = "Manga one",
            artist = "Artist",
            author = "Author",
            description = "Description",
            genre = listOf("Action", "Drama"),
            status = 2,
            thumbnailUrl = "https://example.test/cover",
            dateAdded = 1234,
            viewer = 3,
            chapters =
                listOf(
                    LegacyChapter(
                        url = "/manga/one/ch1",
                        name = "Chapter 1",
                        read = true,
                        bookmarked = true,
                        position = 4,
                        sourceOrder = 1,
                    ),
                    LegacyChapter(
                        url = "/manga/one/ch2",
                        name = "Chapter 2",
                        position = 0,
                        sourceOrder = 2,
                    ),
                ),
            categories = listOf(2),
            tracking = listOf(sampleMangaTracking()),
            favorite = true,
            chapterFlags = 7,
            viewerFlags = 3,
            history =
                listOf(
                    LegacyHistory(url = "/manga/one/ch1", lastRead = 999, readDuration = 42),
                    LegacyHistory(url = "/manga/one/ch2", lastRead = 500, readDuration = 10),
                ),
            contentType = 0,
        )

    private fun sampleMangaTracking(): LegacyTracking =
        LegacyTracking(
            syncId = 1,
            libraryId = 10,
            mediaIdInt = 5,
            trackingUrl = "https://track.example.test/one",
            title = "Tracked one",
            lastChapterRead = 1.5f,
            totalChapters = 10,
            score = 8.5f,
            status = 1,
            startedReadingDate = 100,
            finishedReadingDate = 200,
            isPrivate = true,
        )

    private fun sampleNovel(): LegacyWork =
        LegacyWork(
            source = 200,
            url = "/novel/two",
            title = "Novel two",
            author = "Novelist",
            genre = listOf("Fantasy"),
            status = 3,
            dateAdded = 5678,
            chapters =
                listOf(
                    LegacyChapter(
                        url = "/novel/two/ch1",
                        name = "Chapter one",
                        bookmarked = true,
                        position = 225,
                        sourceOrder = 1,
                    ),
                ),
            categories = listOf(2),
            tracking = listOf(sampleNovelTracking()),
            favorite = true,
            history = listOf(LegacyHistory(url = "/novel/two/ch1", lastRead = 700, readDuration = 60)),
            contentType = 1,
        )

    private fun sampleNovelTracking(): LegacyTracking =
        LegacyTracking(
            syncId = 2,
            libraryId = 20,
            mediaId = 77,
            lastChapterRead = 0.5f,
            totalChapters = 20,
            score = 7f,
            status = 2,
            isPrivate = false,
        )

    private fun gzip(bytes: ByteArray): ByteArray {
        val output = ByteArrayOutputStream()

        GZIPOutputStream(output).use { stream -> stream.write(bytes) }

        return output.toByteArray()
    }
}
