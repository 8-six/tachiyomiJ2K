package eu.kanade.tachiyomi.core.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.WorkCustomCover
import eu.kanade.tachiyomi.core.data.WorkCustomInfo
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryBackupLossTest {
    @Test
    fun `categories that share an order after a restore survive the next backup`() =
        runTest {
            val file = ByteArrayOutputStream()

            withLibrary(testScheduler) { library, backup ->
                val first =
                    backup.restoreWithReport(BackupFixtures.stream(backupWithCategory(name = "Reading", path = "/a")))
                val second =
                    backup.restoreWithReport(BackupFixtures.stream(backupWithCategory(name = "Later", path = "/b")))

                assertTrue(first.isSuccess && second.isSuccess)
                assertEquals(listOf(1, 1), library.fullSnapshot().works.map { it.categoryKeys.size })
                assertTrue(backup.write(file).isSuccess)
            }

            withLibrary(testScheduler) { library, backup ->
                val report = backup.restoreWithReport(ByteArrayInputStream(file.toByteArray())).getOrThrow()

                assertEquals(
                    mapOf("/a" to listOf("Reading"), "/b" to listOf("Later")),
                    library.fullSnapshot().works.associate { work ->
                        work.work.key.path to work.categoryKeys.map { key -> key.name }
                    },
                    "ignored: ${report.ignored}",
                )
            }
        }

    @Test
    fun `a library with nine custom covers of the allowed size can be backed up`() =
        runTest {
            withLibrary(testScheduler) { library, backup ->
                library.restore(coveredLibrary())
                val result = backup.write(ByteArrayOutputStream())

                assertTrue(result.isSuccess, "The backup failed: ${result.exceptionOrNull()?.message.orEmpty()}")
            }
        }

    @Test
    fun `a J2K backup of a large library is accepted`() =
        runTest {
            val works = (1..2_000).map(::largeWork)

            withLibrary(testScheduler) { _, backup ->
                val contents = backup.inspect(BackupFixtures.stream(LegacyBackup(entries = works)))

                assertTrue(
                    contents.isSuccess,
                    "The backup was refused: ${contents.exceptionOrNull()?.message.orEmpty()}",
                )
            }
        }

    @Test
    fun `a score that is not a number does not lose the whole restore`() =
        runTest {
            val broken =
                LegacyWork(
                    source = 1,
                    url = "/broken",
                    title = "Broken",
                    tracking = listOf(LegacyTracking(syncId = 1, libraryId = 1, score = Float.NaN)),
                )
            val good = LegacyWork(source = 1, url = "/good", title = "Good")

            withLibrary(testScheduler) { library, backup ->
                val result =
                    backup.restoreWithReport(BackupFixtures.stream(LegacyBackup(entries = listOf(good, broken))))

                assertTrue(result.isSuccess, "The restore failed: ${result.exceptionOrNull()?.message.orEmpty()}")
                assertEquals(2, library.snapshot().size)
            }
        }

    @Test
    fun `chapter zero keeps its number and a chapter without one stays without`() =
        runTest {
            val work =
                LegacyWork(
                    source = 1,
                    url = "/work",
                    title = "Work",
                    chapters =
                        listOf(
                            LegacyChapter(url = "/zero", name = "Chapter 0"),
                            LegacyChapter(url = "/none", name = "Prologue"),
                            // J2K's own word for a chapter it could not number.
                            LegacyChapter(url = "/unknown", name = "Epilogue", chapterNumber = -1f),
                        ),
                )
            val expected = mapOf("/zero" to 0.0, "/none" to null, "/unknown" to null)
            val file = ByteArrayOutputStream()

            withLibrary(testScheduler) { library, backup ->
                val result = backup.restoreWithReport(BackupFixtures.stream(LegacyBackup(entries = listOf(work))))

                assertTrue(result.isSuccess)
                assertEquals(expected, library.chapterNumbers())
                assertTrue(backup.write(file).isSuccess)
            }

            withLibrary(testScheduler) { library, backup ->
                val result = backup.restoreWithReport(ByteArrayInputStream(file.toByteArray()))

                assertTrue(result.isSuccess)
                assertEquals(expected, library.chapterNumbers())
            }
        }

    private suspend fun LibraryRepository.chapterNumbers(): Map<String, Double?> =
        fullSnapshot()
            .works
            .single()
            .chapterDetails
            .associate { chapter -> chapter.path to chapter.chapterNumber }

    @Suppress("MissingUseCall") // Closing it is what the backup has to do.
    @Test
    fun `a backup closes the file it was given even when it fails`() =
        runTest {
            var isClosed = false
            val output =
                object : ByteArrayOutputStream() {
                    override fun close() {
                        isClosed = true
                    }
                }

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val dispatcher = UnconfinedTestDispatcher(testScheduler)
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)

                // Without its tables the library cannot be read.
                driver.execute(identifier = null, sql = "DROP TABLE category", parameters = 0)

                assertTrue(LibraryBackup(library, dispatcher).write(output).isFailure)
                assertTrue(isClosed, "The stream stays open")
            }
        }

    private fun favorite(key: WorkKey) = Work(key = key, title = key.path, kind = MediaKind.MANGA, isFavorite = true)

    private fun coveredLibrary() =
        LibraryState(
            categories = emptyList(),
            works =
                (1..9).map { index ->
                    WorkRecord(
                        work = favorite(WorkKey(sourceId = 1, path = "/$index")),
                        customInfo = WorkCustomInfo(cover = WorkCustomCover(ByteArray(WorkCustomCover.MAX_BYTES))),
                    )
                },
        )

    private fun largeWork(work: Int) =
        LegacyWork(
            source = 1,
            url = "/manga/00000000-0000-0000-0000-00000000$work",
            title = "Work $work",
            chapters =
                (1..150).map { chapter ->
                    LegacyChapter(
                        url = "/chapter/00000000-0000-0000-0000-000000$work-$chapter",
                        name = "Vol.10 Ch.$chapter - Chapter title",
                        scanlator = "Scanlation group",
                        dateFetch = 1_700_000_000_000,
                        dateUpload = 1_700_000_000_000,
                        chapterNumber = chapter.toFloat(),
                        sourceOrder = chapter.toLong(),
                    )
                },
        )

    private fun backupWithCategory(
        name: String,
        path: String,
    ) = LegacyBackup(
        entries = listOf(LegacyWork(source = 1, url = path, title = path, categories = listOf(0))),
        categories = listOf(LegacyCategory(name = name, order = 0)),
    )

    private suspend fun withLibrary(
        scheduler: TestCoroutineScheduler,
        block: suspend (LibraryRepository, LibraryBackup) -> Unit,
    ) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val dispatcher = UnconfinedTestDispatcher(scheduler)
            val library = LibraryRepository(TachiDatabase(driver), dispatcher)

            block(library, LibraryBackup(library, dispatcher))
        }
    }
}
