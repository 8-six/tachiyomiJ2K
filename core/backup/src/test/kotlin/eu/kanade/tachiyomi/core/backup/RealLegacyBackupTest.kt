@file:OptIn(ExperimentalSerializationApi::class)

package eu.kanade.tachiyomi.core.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.protobuf.ProtoBuf
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Path
import java.util.zip.GZIPInputStream

/**
 * Restores a backup that the J2K app wrote on a device. The file stays outside the repository: set
 * TACHI_J2K_BACKUP to its path. Without it the test is skipped.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RealLegacyBackupTest {
    @TempDir
    lateinit var directory: Path

    private fun url(name: String) = "jdbc:sqlite:${directory.resolve(name)}"

    private suspend fun restore(
        databaseName: String,
        dispatcher: CoroutineDispatcher,
        input: ByteArray,
        onRestored: suspend (LibraryBackup) -> Unit = {},
    ): BackupRestoreReport =
        JdbcSqliteDriver(url(databaseName), schema = TachiDatabase.Schema).use { driver ->
            val backup = LibraryBackup(LibraryRepository(TachiDatabase(driver), dispatcher), dispatcher)
            val report = input.inputStream().use { backup.restoreWithReport(it) }.getOrThrow()

            onRestored(backup)

            report
        }

    @Test
    fun `a backup written by J2K restores and survives an export and import`() =
        runTest {
            val path = System.getenv("TACHI_J2K_BACKUP")

            assumeTrue(path != null && File(path).isFile, "TACHI_J2K_BACKUP is not set")

            val file = File(checkNotNull(path))
            val raw = file.inputStream().use { stream -> GZIPInputStream(stream).use { it.readBytes() } }
            val source = ProtoBuf.decodeFromByteArray(LegacyBackup.serializer(), raw)
            val dispatcher = StandardTestDispatcher(testScheduler)
            val exported = ByteArrayOutputStream()
            val report =
                restore("real.db", dispatcher, file.readBytes()) { backup -> backup.write(exported).getOrThrow() }

            val again = restore("again.db", dispatcher, exported.toByteArray())
            val summary =
                "entries=${source.entries.size} categories=${source.categories.size} " +
                    "chapters=${source.entries.sumOf { it.chapters.size }} " +
                    "history=${source.entries.sumOf { it.history.size }} " +
                    "tracks=${source.entries.sumOf { it.tracking.size }} " +
                    "restoredWorks=${report.restoredWorks} restoredChapters=${report.restoredChapters} " +
                    "restoredHistory=${report.restoredHistoryEntries} restoredTracks=${report.restoredTracks} " +
                    "ignored=${report.ignored.size} reasons=${report.ignored.map { it.reason }.distinct()} " +
                    "reimportWorks=${again.restoredWorks} reimportChapters=${again.restoredChapters} " +
                    "reimportIgnored=${again.ignored.size}"
            val ignoredWorks = report.ignored.count { it.location.startsWith("entries") }

            System.getenv("TACHI_J2K_REPORT")?.let { File(it).writeText(summary) }

            assertEquals(source.entries.size, report.restoredWorks + ignoredWorks, summary)
            assertEquals(report.restoredWorks, again.restoredWorks, summary)
            assertEquals(report.restoredChapters, again.restoredChapters, summary)
        }
}
