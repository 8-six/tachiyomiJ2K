@file:OptIn(ExperimentalSerializationApi::class)

package eu.kanade.tachiyomi.core.backup

import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryRestoreOptions
import eu.kanade.tachiyomi.core.data.RestoreProgressListener
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.protobuf.ProtoBuf
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.io.PushbackInputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** The largest backup read, unpacked. The file, its growing copy and what it decodes to are in memory together. */
internal val MAX_RESTORE_BYTES = maxOf(a = 32L * 1024 * 1024, b = Runtime.getRuntime().maxMemory() / 8)

class LibraryBackup(
    private val library: LibraryRepository,
    private val ioDispatcher: CoroutineDispatcher,
    preferenceStore: BackupPreferenceStore? = null,
    sourcePreferenceProvider: BackupSourcePreferenceProvider? = null,
    private val sourceNameProvider: BackupSourceNameProvider? = null,
) {
    private val decoder = LegacyBackupDecoder()
    private val encoder = LegacyBackupEncoder()
    private val preferenceHelper = LibraryBackupPreferences(preferenceStore, sourcePreferenceProvider)

    @Volatile
    private var lastReport: BackupRestoreReport? = null

    @Volatile
    private var lastBackupFlags: Int = BackupConst.BACKUP_ALL

    @Volatile
    private var lastRestoreFlags: Int = BackupConst.RESTORE_ALL

    fun debugInfo(): BackupDebugInfo =
        BackupDebugInfo(
            backupFlags = lastBackupFlags,
            restoreFlags = lastRestoreFlags,
            lastRestoreReport = lastReport,
        )

    suspend fun restore(
        input: InputStream,
        flags: Int = BackupConst.RESTORE_ALL,
    ): Result<Int> = restoreWithReport(input, flags).map { it.restoredWorks }

    /** Reads the backup at [input] without restoring it, for the check J2K runs before its restore dialog. */
    @Suppress("TooGenericExceptionCaught") // Boundary maps any decoding failure to Result.failure.
    suspend fun inspect(input: InputStream): Result<BackupContents> =
        withContext(ioDispatcher) {
            try {
                val payload = LegacyBrokenFieldRemapper.remap(readPayload(input))
                val backup = ProtoBuf.decodeFromByteArray(LegacyBackup.serializer(), payload)
                val names = backup.sourceNames()

                val sources = backup.entries.associate { entry -> entry.source to names[entry.source].orEmpty() }
                val trackers =
                    backup.entries.flatMapTo(mutableSetOf()) { entry -> entry.tracking.map { track -> track.syncId } }

                Result
                    .success(BackupContents(workCount = backup.entries.size, sources = sources, trackerIds = trackers))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.failure(error)
            }
        }

    // Boundary rolls back preferences and rethrows cancellation; maps other failures to Result.failure.
    @Suppress("TooGenericExceptionCaught", "SuspendFunSwallowedCancellation")
    suspend fun restoreWithReport(
        input: InputStream,
        flags: Int = BackupConst.RESTORE_ALL,
        progress: RestoreProgressListener? = null,
    ): Result<BackupRestoreReport> =
        withContext(ioDispatcher) {
            try {
                val payload = LegacyBrokenFieldRemapper.remap(readPayload(input))
                val backup = ProtoBuf.decodeFromByteArray(LegacyBackup.serializer(), payload)
                val decoded = decoder.decode(backup)
                // After the preferences, so the names a backup carries are not overwritten by its own settings.
                val preferenceRestore = preferenceHelper.restore(decoded = decoded, flags = flags)

                sourceNameProvider?.remember(backup.sourceNames())
                val summary =
                    try {
                        library.restore(
                            decoded.state,
                            LibraryRestoreOptions(
                                isRestoreLibrary = flags has BackupConst.RESTORE_LIBRARY,
                                isRestoreCategories = flags has BackupConst.RESTORE_CATEGORY,
                            ),
                            progress,
                        )
                    } catch (error: CancellationException) {
                        rollbackPreferences(restore = preferenceRestore, cause = error)

                        throw error
                    } catch (error: Exception) {
                        rollbackPreferences(restore = preferenceRestore, cause = error)

                        throw error
                    }

                // Only now does each category have its number here.
                preferenceHelper.renumberCategories(decoded = decoded, flags = flags, ids = library.categoryIds())

                val ignored =
                    decoded.ignored +
                        summary.ignored.map { issue ->
                            BackupIgnoredItem(location = issue.location, reason = issue.reason)
                        } +
                        preferenceRestore.ignored
                val report =
                    BackupRestoreReport(
                        restoredWorks = summary.restoredWorks,
                        restoredCategories = summary.restoredCategories,
                        restoredChapters = summary.restoredChapters,
                        restoredHistoryEntries = summary.restoredHistoryEntries,
                        restoredTracks = summary.restoredTracks,
                        ignored = ignored,
                        restoredHighlights = summary.restoredHighlights,
                        restoredMergedMembers = summary.restoredMergedMembers,
                        restoredPreferences = preferenceRestore.restoredPreferences,
                        restoredSourcePreferences = preferenceRestore.restoredSourcePreferences,
                    )

                lastReport = report
                lastRestoreFlags = flags

                Result.success(report)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.failure(error)
            }
        }

    /** Writes the backup and closes [output], also when it fails. */
    @Suppress("TooGenericExceptionCaught") // Boundary maps any store or database failure to Result.failure.
    suspend fun write(
        output: OutputStream,
        flags: Int = BackupConst.BACKUP_ALL,
    ): Result<Unit> =
        withContext(ioDispatcher) {
            try {
                output.use { raw ->
                    val bytes = encode(flags)

                    GZIPOutputStream(raw).use { compressed -> compressed.write(bytes) }
                }

                lastBackupFlags = flags
                Result.success(Unit)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Result.failure(error)
            }
        }

    private suspend fun encode(flags: Int): ByteArray {
        val encoded = encoder.encode(state = library.fullSnapshot(), flags = flags, categoryIds = library.categoryIds())
        val sourceIds = encoded.entries.mapTo(linkedSetOf()) { entry -> entry.source }
        val sources =
            sourceIds.map { sourceId ->
                LegacySource(name = sourceNameProvider?.name(sourceId).orEmpty(), sourceId = sourceId)
            }

        val backup =
            encoded.copy(
                sources = sources,
                preferences = preferenceHelper.encode(flags = flags),
                sourcePreferences = preferenceHelper.encodeSource(flags = flags),
            )

        return ProtoBuf.encodeToByteArray(LegacyBackup.serializer(), backup)
    }

    private fun rollbackPreferences(
        restore: LibraryBackupPreferenceRestore,
        cause: Throwable,
    ) {
        val rollbackError = restore.rollback()

        if (rollbackError != null && rollbackError !== cause) {
            cause.addSuppressed(rollbackError)
        }
    }

    private suspend fun readPayload(input: InputStream): ByteArray =
        input.use { raw ->
            PushbackInputStream(raw, 2).use { stream ->
                val header = ByteArray(2)
                var read = 0

                while (read < header.size) {
                    val count = stream.read(header, read, header.size - read)

                    if (count < 0) break

                    read += count
                }

                if (read < header.size) {
                    throw IOException("Library backup is too short")
                }

                stream.unread(header, 0, header.size)
                val isGzip =
                    header[0] == GZIP_MAGIC_0.toByte() &&
                        header[1] == GZIP_MAGIC_1.toByte()

                if (isGzip) {
                    GZIPInputStream(stream).use { compressed -> readBounded(compressed) }
                } else {
                    readBounded(stream)
                }
            }
        }

    private suspend fun readBounded(input: InputStream): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER_BYTES)
        var total = 0L

        while (true) {
            currentCoroutineContext().ensureActive()
            val count = input.read(buffer)

            if (count == -1) break

            total += count

            if (total > MAX_RESTORE_BYTES) {
                throw IOException("Library backup exceeds $MAX_RESTORE_BYTES bytes")
            }

            output.write(buffer, 0, count)
        }

        return output.toByteArray()
    }

    private infix fun Int.has(flag: Int): Boolean = and(flag) == flag

    private companion object {
        const val BUFFER_BYTES = 8192
        const val GZIP_MAGIC_0 = 0x1f
        const val GZIP_MAGIC_1 = 0x8b
    }
}

// Old backups keep some sources in the broken list; the current list wins for a source in both.
private fun LegacyBackup.sourceNames(): Map<Long, String> =
    brokenSources.associate { source -> source.sourceId to source.name } +
        sources.associate { source -> source.sourceId to source.name }
