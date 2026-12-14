@file:OptIn(ExperimentalSerializationApi::class)

package eu.kanade.tachiyomi.core.backup

import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.protobuf.ProtoBuf
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

class LibraryBackup(
    private val library: LibraryRepository,
    private val ioDispatcher: CoroutineDispatcher,
) {
    suspend fun restore(input: InputStream): Result<Int> =
        withContext(ioDispatcher) {
            try {
                val bytes =
                    input.use { raw ->
                        GZIPInputStream(raw).use { compressed ->
                            val output = ByteArrayOutputStream()
                            val buffer = ByteArray(BUFFER_BYTES)
                            var count = compressed.read(buffer)

                            while (count != -1) {
                                ensureActive()

                                if (output.size() >
                                    MAX_BYTES - count
                                ) {
                                    throw IOException("Library backup exceeds $MAX_BYTES bytes")
                                }

                                output.write(buffer, 0, count)
                                count = compressed.read(buffer)
                            }

                            output.toByteArray()
                        }
                    }

                val entries = ProtoBuf.decodeFromByteArray(LegacyBackup.serializer(), bytes).entries.map(::toEntry)

                library.restoreMissing(entries)
                Result.success(entries.size)
            } catch (error: IOException) {
                Result.failure(error)
            } catch (error: SerializationException) {
                Result.failure(error)
            }
        }

    suspend fun write(output: OutputStream): Result<Unit> =
        withContext(ioDispatcher) {
            try {
                output.use { raw ->
                    val entries = library.snapshot().map(::toBackup)
                    val bytes = ProtoBuf.encodeToByteArray(LegacyBackup.serializer(), LegacyBackup(entries))

                    if (bytes.size > MAX_BYTES) throw IOException("Library backup exceeds $MAX_BYTES bytes")

                    GZIPOutputStream(raw).use { compressed -> compressed.write(bytes) }
                }

                Result.success(Unit)
            } catch (error: IOException) {
                Result.failure(error)
            }
        }

    private fun toEntry(entry: LegacyWork): WorkChapters {
        val kind =
            when (entry.contentType) {
                LEGACY_MANGA -> MediaKind.MANGA
                LEGACY_NOVEL -> MediaKind.NOVEL
                else -> throw IOException("Unknown content type: ${entry.contentType}")
            }

        if (entry.url.isBlank()) throw IOException("A library entry has an empty path")

        val work =
            Work(key = WorkKey(entry.source, entry.url), title = entry.title, kind = kind, isFavorite = entry.favorite)

        return WorkChapters(work, entry.chapters.map { toChapter(it, kind) })
    }

    private fun toChapter(
        chapter: LegacyChapter,
        kind: MediaKind,
    ): Chapter {
        if (chapter.url.isBlank() || chapter.position < 0) throw IOException("Invalid chapter in library backup")

        val position =
            when (kind) {
                MediaKind.MANGA -> ReadingPosition.Page(chapter.position)
                MediaKind.NOVEL -> ReadingPosition.Text(chapter.position)
            }

        return Chapter(
            path = chapter.url,
            title = chapter.name,
            sourceOrder = chapter.sourceOrder,
            position = position,
            isRead = chapter.read,
            isBookmarked = chapter.bookmarked,
        )
    }

    private fun toBackup(entry: WorkChapters): LegacyWork {
        val (work, chapters) = entry
        val contentType =
            when (work.kind) {
                MediaKind.MANGA -> LEGACY_MANGA
                MediaKind.NOVEL -> LEGACY_NOVEL
            }

        return LegacyWork(
            source = work.key.sourceId,
            url = work.key.path,
            title = work.title,
            chapters =
                chapters.map { chapter ->
                    LegacyChapter(
                        url = chapter.path,
                        name = chapter.title,
                        read = chapter.isRead,
                        bookmarked = chapter.isBookmarked,
                        position = chapter.position.index,
                        sourceOrder = chapter.sourceOrder,
                    )
                },
            favorite = work.isFavorite,
            contentType = contentType,
        )
    }

    private companion object {
        const val MAX_BYTES = 32 * 1024 * 1024
        const val BUFFER_BYTES = 8192
        const val LEGACY_MANGA = 0
        const val LEGACY_NOVEL = 1
    }
}
