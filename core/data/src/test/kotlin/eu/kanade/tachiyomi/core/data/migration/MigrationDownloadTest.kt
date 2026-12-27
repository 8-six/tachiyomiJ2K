package eu.kanade.tachiyomi.core.data.migration

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.WorkMetadata
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationDownload
import eu.kanade.tachiyomi.domain.migration.MigrationFlags
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationPlan
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MigrationDownloadTest {
    private val sourceKey = WorkKey(sourceId = 1L, path = "/source")
    private val destinationKey = WorkKey(sourceId = 2L, path = "/dest")

    @Test
    fun `plan includes downloaded source chapters mapped to their destination chapters`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val relocator = FakeDownloadRelocator(downloaded = setOf("/s1"))
                val repository =
                    MigrationRepository(
                        database = database,
                        ioDispatcher = dispatcher,
                        downloadRelocator = relocator,
                    )

                LibraryRepository(database, dispatcher).restore(seedState())

                val outcome =
                    repository.plan(
                        source = sourceKey,
                        destination = destinationKey,
                        mode = MigrationMode.MOVE,
                        now = 900L,
                    )
                val plan = (outcome as MigrationPlanOutcome.Planned).plan

                assertEquals(
                    listOf(MigrationDownload(sourceChapterPath = "/s1", targetChapterPath = "/d1")),
                    plan.downloads,
                )
                assertEquals(0, outcome.downloadsLeft)
                assertEquals(listOf(sourceKey), relocator.downloadedFor)
                assertNull(relocator.relocated)
            }
        }

    @Test
    fun `a move counts the downloads it leaves and a copy leaves none`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val remaining = MigrationRemainingDownloads(count = 1, bytes = 480L)
                val repository =
                    MigrationRepository(
                        database = database,
                        ioDispatcher = dispatcher,
                        downloadRelocator =
                            FakeDownloadRelocator(downloaded = setOf("/s1"), remaining = remaining),
                    )

                LibraryRepository(database, dispatcher).restore(seedState())
                val outcomes =
                    listOf(MigrationMode.COPY, MigrationMode.MOVE).map { mode ->
                        repository.plan(
                            source = sourceKey,
                            destination = destinationKey,
                            mode = mode,
                            now = 900L,
                            flags = MigrationFlags(hasDownloads = false),
                        ) as MigrationPlanOutcome.Planned
                    }

                assertEquals(listOf(0, 1), outcomes.map { outcome -> outcome.downloadsLeft })
                assertEquals(
                    listOf(MigrationRemainingDownloads(), remaining),
                    outcomes.map { outcome -> repository.apply(outcome.plan).getOrThrow().remainingDownloads },
                )
            }
        }

    @Test
    fun `apply relocates planned downloads after the transaction and reports the counts`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val relocation =
                    MigrationDownloadRelocation(reassociated = 1, existing = 1, missing = 1, failed = 1)
                val relocator = FakeDownloadRelocator(downloaded = setOf("/s1"), relocation = relocation)
                val library = LibraryRepository(database, dispatcher)
                val repository =
                    MigrationRepository(
                        database = database,
                        ioDispatcher = dispatcher,
                        downloadRelocator = relocator,
                    )

                library.restore(seedState())
                val plan =
                    (
                        repository.plan(
                            source = sourceKey,
                            destination = destinationKey,
                            mode = MigrationMode.MOVE,
                            now = 900L,
                        ) as MigrationPlanOutcome.Planned
                    ).plan

                val report = repository.apply(plan).getOrThrow()
                val destination = library.fullSnapshot().works.single { work -> work.work.key == destinationKey }

                assertEquals(plan, relocator.relocated)
                assertEquals(relocation, report.downloadRelocation)
                assertEquals(2, report.downloadRelocation.reassociatedOrExisting)
                assertTrue(destination.work.isFavorite)
            }
        }

    @Test
    fun `apply skips relocation when the plan has no downloaded chapters`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val relocator = FakeDownloadRelocator(downloaded = emptySet())
                val repository =
                    MigrationRepository(
                        database = database,
                        ioDispatcher = dispatcher,
                        downloadRelocator = relocator,
                    )

                LibraryRepository(database, dispatcher).restore(seedState())
                val plan =
                    (
                        repository.plan(
                            source = sourceKey,
                            destination = destinationKey,
                            mode = MigrationMode.COPY,
                            now = 900L,
                        ) as MigrationPlanOutcome.Planned
                    ).plan

                val report = repository.apply(plan).getOrThrow()

                assertTrue(plan.downloads.isEmpty())
                assertNull(relocator.relocated)
                assertEquals(MigrationDownloadRelocation(), report.downloadRelocation)
            }
        }

    private fun seedState(): LibraryState =
        LibraryState(
            works =
                listOf(
                    WorkRecord(
                        work = Work(key = sourceKey, title = "Obra", kind = MediaKind.MANGA, isFavorite = true),
                        metadata = WorkMetadata(author = "Ana", dateAdded = 42L),
                        chapters = listOf(chapter(path = "/s1", order = 1L)),
                    ),
                    WorkRecord(
                        work = Work(key = destinationKey, title = "Obra", kind = MediaKind.MANGA, isFavorite = true),
                        metadata = WorkMetadata(author = "Ana", dateAdded = 10L),
                        chapters = listOf(chapter(path = "/d1", order = 1L)),
                    ),
                ),
        )

    private fun chapter(
        path: String,
        order: Long,
    ): Chapter =
        Chapter(
            path = path,
            title = "Chapter 1",
            sourceOrder = order,
            position = ReadingPosition.Page(0),
            isRead = false,
            isBookmarked = false,
        )

    private class FakeDownloadRelocator(
        private val downloaded: Set<String>,
        private val relocation: MigrationDownloadRelocation = MigrationDownloadRelocation(),
        private val remaining: MigrationRemainingDownloads = MigrationRemainingDownloads(),
    ) : MigrationDownloadRelocator {
        val downloadedFor = mutableListOf<WorkKey>()
        var relocated: MigrationPlan? = null

        override suspend fun downloadedChapterPaths(work: WorkKey): Set<String> {
            downloadedFor += work

            return downloaded
        }

        override suspend fun relocate(plan: MigrationPlan): MigrationDownloadRelocation {
            relocated = plan

            return relocation
        }

        override suspend fun remaining(work: WorkKey): MigrationRemainingDownloads = remaining
    }
}
