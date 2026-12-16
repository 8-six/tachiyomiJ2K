@file:OptIn(ExperimentalSerializationApi::class)

package eu.kanade.tachiyomi.core.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.WorkCustomCover
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.protobuf.ProtoBuf
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryBackupCustomInfoTest {
    @Test
    fun `custom info genres and cover survive export and restore with J2K field numbers`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val cover = WorkCustomCover(byteArrayOf(1, 2, 3, 4, 5))
            val output = ByteArrayOutputStream()
            val expected =
                JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                    val database = TachiDatabase(driver)
                    val library = LibraryRepository(database, dispatcher)
                    val backup = LibraryBackup(library, dispatcher)
                    val workId = insertWork(database)

                    database.libraryQueries.insertWorkCustomInfo(
                        work_id = workId,
                        title = "Custom title",
                        artist = "Custom artist",
                        author = "Custom author",
                        description = "Custom description",
                        status = 2L,
                        genres_overridden = 1L,
                        cover = cover.bytes,
                    )
                    database.libraryQueries.insertWorkCustomGenre(
                        work_id = workId,
                        position = 0,
                        name = "Custom A",
                    )
                    database.libraryQueries.insertWorkCustomGenre(
                        work_id = workId,
                        position = 1,
                        name = "Custom B",
                    )

                    assertTrue(backup.write(output).isSuccess)

                    library.fullSnapshot()
                }

            val exported = decode(output.toByteArray())
            val exportedWork = exported.entries.single()

            assertEquals("Custom title", exportedWork.customTitle)
            assertEquals("Custom artist", exportedWork.customArtist)
            assertEquals("Custom author", exportedWork.customAuthor)
            assertEquals("Custom description", exportedWork.customDescription)
            assertEquals(listOf("Custom A", "Custom B"), exportedWork.customGenre)
            assertEquals(2, exportedWork.customStatus)
            assertEquals(listOf<Byte>(1, 2, 3, 4, 5), exportedWork.customCover?.toList())

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val backup = LibraryBackup(library, dispatcher)
                val report = backup.restoreWithReport(ByteArrayInputStream(output.toByteArray())).getOrThrow()

                assertEquals(1, report.restoredWorks)
                assertTrue(report.ignored.isEmpty())
                assertEquals(expected, library.fullSnapshot())
                val custom = expected.works.single().customInfo

                assertEquals("Custom title", custom?.title)
                assertEquals(listOf("Custom A", "Custom B"), custom?.genres)
                assertEquals(cover, custom?.cover)
                assertTrue(custom?.hasCover == true)
            }
        }

    @Test
    fun `restoring J2K custom fields keeps null genres as a fallback and imports the status`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val payload =
                LegacyBackup(
                    entries =
                        listOf(
                            LegacyWork(
                                source = 10,
                                url = "/m",
                                title = "Original",
                                customTitle = "Edited",
                                customStatus = 2,
                                contentType = 0,
                            ),
                        ),
                )

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val backup = LibraryBackup(library, dispatcher)

                assertTrue(backup.restore(BackupFixtures.stream(payload)).isSuccess)
                val custom =
                    library
                        .fullSnapshot()
                        .works
                        .single()
                        .customInfo

                assertEquals("Edited", custom?.title)
                assertEquals(2, custom?.status)
                assertNull(custom?.genres)
                assertNull(custom?.cover)
                assertTrue(custom?.hasCover == false)
            }
        }

    @Test
    fun `an oversized custom cover is ignored and reported while the rest of the work is restored`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val payload =
                LegacyBackup(
                    entries =
                        listOf(
                            LegacyWork(
                                source = 10,
                                url = "/m",
                                title = "Original",
                                customTitle = "Edited",
                                customCover = ByteArray(WorkCustomCover.MAX_BYTES + 1),
                                contentType = 0,
                            ),
                        ),
                )

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val backup = LibraryBackup(library, dispatcher)
                val report = backup.restoreWithReport(BackupFixtures.stream(payload)).getOrThrow()

                assertEquals(1, report.restoredWorks)
                val ignored = report.ignored.single()

                assertEquals("work 10:/m custom cover", ignored.location)
                assertEquals("custom cover exceeds ${WorkCustomCover.MAX_BYTES} bytes", ignored.reason)
                val custom =
                    library
                        .fullSnapshot()
                        .works
                        .single()
                        .customInfo

                assertEquals("Edited", custom?.title)
                assertNull(custom?.cover)
                assertTrue(custom?.hasCover == false)
            }
        }

    @Test
    fun `restoring custom info keeps an existing cover and an empty genre list overrides genres`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val existingCover = byteArrayOf(7, 7, 7)
            val payload =
                LegacyBackup(
                    entries =
                        listOf(
                            LegacyWork(
                                source = 10,
                                url = "/m",
                                title = "Original",
                                customTitle = "New title",
                                customGenre = emptyList(),
                                customGenresOverridden = true,
                                contentType = 0,
                            ),
                        ),
                )

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val backup = LibraryBackup(library, dispatcher)
                val workId = insertWork(database)

                database.libraryQueries.insertWorkCustomInfo(
                    work_id = workId,
                    title = "Old title",
                    artist = null,
                    author = null,
                    description = null,
                    status = null,
                    genres_overridden = 1L,
                    cover = existingCover,
                )
                database.libraryQueries.insertWorkCustomGenre(
                    work_id = workId,
                    position = 0,
                    name = "Old genre",
                )

                assertTrue(backup.restore(BackupFixtures.stream(payload)).isSuccess)
                val custom =
                    library
                        .fullSnapshot()
                        .works
                        .single()
                        .customInfo

                assertEquals("New title", custom?.title)
                assertEquals(emptyList<String>(), custom?.genres)
                assertTrue(existingCover.contentEquals(custom?.cover?.bytes))
                assertTrue(custom?.hasCover == true)
            }
        }

    @Test
    fun `J2K no-override status and blank title do not create custom info`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val payload =
                LegacyBackup(
                    entries =
                        listOf(
                            LegacyWork(
                                source = 10,
                                url = "/m",
                                title = "Original",
                                customTitle = "  ",
                                customStatus = -1,
                                contentType = 0,
                            ),
                        ),
                )

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val backup = LibraryBackup(library, dispatcher)

                assertTrue(backup.restore(BackupFixtures.stream(payload)).isSuccess)
                assertNull(
                    library
                        .fullSnapshot()
                        .works
                        .single()
                        .customInfo,
                )
            }
        }

    private fun insertWork(database: TachiDatabase): Long {
        database.libraryQueries.insertWorkRecord(
            source_id = 10,
            path = "/m",
            title = "Original",
            kind = MediaKind.MANGA.name,
            favorite = true,
            artist = "Artist",
            author = "Author",
            description = "Description",
            status = 1,
            thumbnail_url = null,
            date_added = 100,
            chapter_flags = 0,
            viewer_flags = 0,
            last_update = 0,
            initialized = true,
            hide_title = false,
            filtered_scanlators = null,
            scanlator_priority = null,
            smart_merge_mode = 0,
            preferred_tracker = 0,
            update_strategy = 0,
            memo = "{}",
            content_type_locked = false,
        )

        return database.libraryQueries
            .workByKey(10, "/m")
            .executeAsOne()
            .id
    }

    private fun decode(bytes: ByteArray): LegacyBackup {
        val raw =
            GZIPInputStream(ByteArrayInputStream(bytes)).use { stream ->
                stream.readBytes()
            }

        return ProtoBuf.decodeFromByteArray(LegacyBackup.serializer(), raw)
    }
}
