@file:OptIn(ExperimentalSerializationApi::class)

package eu.kanade.tachiyomi.core.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.protobuf.ProtoBuf
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryBackupRoundTripTest {
    @Test
    fun `exporting and restoring into an empty database preserves the full state`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val output = ByteArrayOutputStream()
            val expected =
                JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                    val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                    val backup = LibraryBackup(library, dispatcher)
                    val report = backup.restoreWithReport(BackupFixtures.sampleStream()).getOrThrow()

                    assertEquals(2, report.restoredWorks)
                    assertEquals(2, report.restoredCategories)
                    assertEquals(3, report.restoredChapters)
                    assertEquals(3, report.restoredHistoryEntries)
                    assertEquals(2, report.restoredTracks)
                    assertTrue(report.ignored.isEmpty())
                    assertTrue(backup.write(output).isSuccess)
                    library.fullSnapshot()
                }

            val exported = readExported(output.toByteArray())

            assertEquals(2, exported.entries.size)
            assertEquals(2, exported.categories.size)
            assertEquals("Artist", exported.entries.first().artist)
            assertEquals(listOf("Action", "Drama"), exported.entries.first().genre)
            assertEquals(listOf(2), exported.entries.first().categories)
            assertEquals(
                5L,
                exported.entries
                    .first()
                    .tracking
                    .single()
                    .mediaId,
            )
            assertEquals(
                77L,
                exported.entries
                    .last()
                    .tracking
                    .single()
                    .mediaId,
            )
            assertEquals("Reading", exported.categories.first().name)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                val backup = LibraryBackup(library, dispatcher)

                assertTrue(backup.restore(ByteArrayInputStream(output.toByteArray())).isSuccess)
                assertEquals(expected, library.fullSnapshot())
                val firstRecord = expected.works.first()
                val firstKey = firstRecord.work.key

                assertEquals(WorkKey(100, "/manga/one"), firstKey)
            }
        }

    @Test
    fun `restoring the same backup twice is idempotent and keeps newer local progress`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                val backup = LibraryBackup(library, dispatcher)

                assertTrue(backup.restore(BackupFixtures.sampleStream()).isSuccess)
                assertTrue(
                    library.saveProgress(
                        key = WorkKey(100, "/manga/one"),
                        chapterPath = "/manga/one/ch1",
                        position = ReadingPosition.Page(8),
                        read = true,
                    ),
                )
                val before = library.fullSnapshot()

                val report = backup.restoreWithReport(BackupFixtures.sampleStream()).getOrThrow()

                assertEquals(2, report.restoredWorks)
                assertTrue(report.ignored.isEmpty())
                assertEquals(before, library.fullSnapshot())
                val chapter =
                    library
                        .fullSnapshot()
                        .works
                        .first()
                        .chapters
                        .first()

                assertEquals(ReadingPosition.Page(8), chapter.position)
                assertTrue(chapter.isRead)
                assertTrue(chapter.isBookmarked)
            }
        }

    private fun readExported(bytes: ByteArray): LegacyBackup {
        val raw =
            GZIPInputStream(ByteArrayInputStream(bytes)).use { stream ->
                stream.readBytes()
            }

        return ProtoBuf.decodeFromByteArray(LegacyBackup.serializer(), raw)
    }
}
