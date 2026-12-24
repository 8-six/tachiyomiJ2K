@file:OptIn(ExperimentalSerializationApi::class)

package eu.kanade.tachiyomi.core.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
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
import java.io.IOException
import java.io.InputStream
import java.util.zip.GZIPOutputStream

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryBackupInputTest {
    @Test
    fun `raw protobuf input is accepted without gzip`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val payload =
                LegacyBackup(
                    entries =
                        listOf(
                            LegacyWork(
                                source = 50,
                                url = "/raw",
                                title = "Raw",
                                contentType = 0,
                            ),
                        ),
                )
            val raw = ProtoBuf.encodeToByteArray(LegacyBackup.serializer(), payload)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                val backup = LibraryBackup(library, dispatcher)
                val report = backup.restoreWithReport(ByteArrayInputStream(raw)).getOrThrow()

                val snapshot = library.fullSnapshot()
                val restored = snapshot.works.single()

                assertEquals(1, report.restoredWorks)
                assertEquals("Raw", restored.work.title)
                assertEquals(WorkKey(50L, "/raw"), restored.work.key)
            }
        }

    @Test
    fun `corrupt or truncated gzip is rejected without touching the database`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val corrupt =
                byteArrayOf(
                    0x1F,
                    0x8B.toByte(),
                    0x08,
                    0x00,
                    0x00,
                    0x00,
                    0x00,
                    0x00,
                    0x00,
                    0x03,
                )

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { delegate ->
                FailingDriver(delegate).use { driver ->
                    val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                    val backup = LibraryBackup(library, dispatcher)

                    driver.disableFailure()
                    library.restore(seedState())
                    val before = library.fullSnapshot()

                    driver.disableFailure()

                    val result = backup.restoreWithReport(ByteArrayInputStream(corrupt))

                    assertTrue(result.isFailure)
                    assertTrue(result.exceptionOrNull() is IOException)
                    assertEquals(0, driver.writes)
                    assertEquals(before, library.fullSnapshot())
                }
            }
        }

    @Test
    fun `oversized raw and gzip input are rejected before any database write`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { delegate ->
                FailingDriver(delegate).use { driver ->
                    val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                    val backup = LibraryBackup(library, dispatcher)

                    driver.disableFailure()
                    library.restore(seedState())
                    val before = library.fullSnapshot()

                    driver.disableFailure()

                    val rawResult =
                        ZeroInputStream(MAX_BYTES + 1).use { stream ->
                            backup.restoreWithReport(stream)
                        }

                    val gzipResult = backup.restoreWithReport(oversizedGzip())

                    assertTrue(rawResult.isFailure)
                    assertTrue(rawResult.exceptionOrNull() is IOException)
                    assertTrue(gzipResult.isFailure)
                    assertTrue(gzipResult.exceptionOrNull() is IOException)
                    assertEquals(0, driver.writes)
                    assertEquals(before, library.fullSnapshot())
                    assertTrue(
                        rawResult
                            .exceptionOrNull()
                            ?.message
                            .orEmpty()
                            .contains("exceeds"),
                    )
                    assertTrue(
                        gzipResult
                            .exceptionOrNull()
                            ?.message
                            .orEmpty()
                            .contains("exceeds"),
                    )
                }
            }
        }

    private fun seedState() = LibrarySeedFixtures.richState()

    private fun oversizedGzip(): ByteArrayInputStream {
        val output = ByteArrayOutputStream()

        GZIPOutputStream(output).use { gzip ->
            val block = ByteArray(8192)
            var remaining = MAX_BYTES + 1

            while (remaining > 0) {
                val count = minOf(a = remaining, b = block.size)

                gzip.write(block, 0, count)
                remaining -= count
            }
        }

        return ByteArrayInputStream(output.toByteArray())
    }

    private class ZeroInputStream(
        private var remaining: Int,
    ) : InputStream() {
        override fun read(): Int =
            if (remaining > 0) {
                remaining -= 1
                0
            } else {
                -1
            }

        override fun read(
            buffer: ByteArray,
            offset: Int,
            length: Int,
        ): Int {
            if (remaining <= 0) return -1

            val count = minOf(a = length, b = remaining)

            buffer.fill(element = 0, fromIndex = offset, toIndex = offset + count)
            remaining -= count

            return count
        }
    }

    private companion object {
        val MAX_BYTES = MAX_RESTORE_BYTES.toInt()
    }
}
