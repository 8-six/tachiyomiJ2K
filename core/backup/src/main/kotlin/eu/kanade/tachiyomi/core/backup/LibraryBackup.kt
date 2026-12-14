@file:OptIn(ExperimentalSerializationApi::class)

package eu.kanade.tachiyomi.core.backup

import eu.kanade.tachiyomi.core.data.LibraryRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.protobuf.ProtoBuf
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.sql.SQLException
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

class LibraryBackup(
    private val library: LibraryRepository,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val decoder = LegacyBackupDecoder()
    private val encoder = LegacyBackupEncoder()

    suspend fun restore(input: InputStream): Result<Int> = restoreWithReport(input).map { it.restoredWorks }

    suspend fun restoreWithReport(input: InputStream): Result<BackupRestoreReport> =
        withContext(ioDispatcher) {
            try {
                val bytes = readCompressed(input)
                val backup = ProtoBuf.decodeFromByteArray(LegacyBackup.serializer(), bytes)
                val decoded = decoder.decode(backup)
                val summary = library.restore(decoded.state)
                val ignored =
                    decoded.ignored +
                        summary.ignored.map { issue ->
                            BackupIgnoredItem(location = issue.location, reason = issue.reason)
                        }

                Result.success(
                    BackupRestoreReport(
                        restoredWorks = summary.restoredWorks,
                        restoredCategories = summary.restoredCategories,
                        restoredChapters = summary.restoredChapters,
                        restoredHistoryEntries = summary.restoredHistoryEntries,
                        restoredTracks = summary.restoredTracks,
                        ignored = ignored,
                    ),
                )
            } catch (error: IOException) {
                Result.failure(error)
            } catch (error: SerializationException) {
                Result.failure(error)
            } catch (error: SQLException) {
                Result.failure(error)
            }
        }

    suspend fun write(output: OutputStream): Result<Unit> =
        withContext(ioDispatcher) {
            try {
                output.use { raw ->
                    val state = library.fullSnapshot()
                    val bytes = ProtoBuf.encodeToByteArray(LegacyBackup.serializer(), encoder.encode(state))

                    if (bytes.size > MAX_BYTES) throw IOException("Library backup exceeds $MAX_BYTES bytes")

                    GZIPOutputStream(raw).use { compressed -> compressed.write(bytes) }
                }

                Result.success(Unit)
            } catch (error: IOException) {
                Result.failure(error)
            } catch (error: SQLException) {
                Result.failure(error)
            }
        }

    private suspend fun readCompressed(input: InputStream): ByteArray =
        input.use { raw ->
            GZIPInputStream(raw).use { compressed ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(BUFFER_BYTES)
                var count = compressed.read(buffer)

                while (count != -1) {
                    currentCoroutineContext().ensureActive()

                    if (output.size() > MAX_BYTES - count) {
                        throw IOException("Library backup exceeds $MAX_BYTES bytes")
                    }

                    output.write(buffer, 0, count)
                    count = compressed.read(buffer)
                }

                output.toByteArray()
            }
        }

    private companion object {
        const val MAX_BYTES = 32 * 1024 * 1024
        const val BUFFER_BYTES = 8192
    }
}
