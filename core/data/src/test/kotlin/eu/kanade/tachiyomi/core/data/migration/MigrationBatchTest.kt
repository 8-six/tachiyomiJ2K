package eu.kanade.tachiyomi.core.data.migration

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.migration.MigrationBatchFixture.candidate
import eu.kanade.tachiyomi.core.data.migration.MigrationBatchFixture.dandadan
import eu.kanade.tachiyomi.core.data.migration.MigrationBatchFixture.destination
import eu.kanade.tachiyomi.core.data.migration.MigrationBatchFixture.frieren
import eu.kanade.tachiyomi.core.data.migration.MigrationBatchFixture.gone
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationFlags
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationPlan
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.sql.SQLException

@OptIn(ExperimentalCoroutinesApi::class)
class MigrationBatchTest {
    private val frierenOnline = candidate(sourceId = 2L, path = "/f2", title = "Frieren")

    @Test
    fun `a batch migrates found works, skips the rest and reports every work`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val online =
                ScriptedOnlineSource(
                    results = mapOf("Frieren" to listOf(frierenOnline)),
                    destinations = mapOf("/f2" to destination("f2", chapters = 3)),
                )
            val relocator = RecordingDownloadRelocator(downloaded = mapOf(frieren to setOf("/frieren/1")))

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val repository =
                    MigrationRepository(
                        database = database,
                        ioDispatcher = dispatcher,
                        onlineSource = online,
                        downloadRelocator = relocator,
                    )
                val progress = mutableListOf<Int>()

                library.restore(MigrationBatchFixture.library())
                val found = repository.autoMatch(frieren, MigrationSearchOptions())
                val notFound = repository.autoMatch(dandadan, MigrationSearchOptions())

                assertInstanceOf(MigrationAutoMatch.Found::class.java, found)
                assertInstanceOf(MigrationAutoMatch.NotFound::class.java, notFound)

                val report =
                    MigrationBatchRunner(store = repository, clock = { 900L }).apply(
                        selections =
                            listOf(
                                MigrationBatchSelection(source = frieren, destination = frierenOnline.key),
                                MigrationBatchSelection(source = dandadan, destination = null),
                                MigrationBatchSelection(source = gone, destination = frierenOnline.key),
                            ),
                        mode = MigrationMode.MOVE,
                        flags = MigrationFlags(),
                        onProgress = { done -> progress += done },
                    )
                val works = library.fullSnapshot().works.associateBy { record -> record.work.key }
                val migrated = checkNotNull(works[frierenOnline.key])

                assertEquals(listOf(1, 2, 3), progress)
                assertEquals(listOf(frieren, dandadan, gone), report.results.map { result -> result.source })
                assertEquals(1, report.migrated)
                assertEquals(1, report.skipped)
                assertEquals(1, report.failed)
                assertEquals(
                    MigrationBatchOutcome.Failed(MigrationBatchFailure.MISSING),
                    report.results.last().outcome,
                )
                assertEquals(3, report.writtenChapters)
                assertEquals(1, report.writtenHistoryEntries)
                assertEquals(1, report.linkedCategories)
                assertEquals(1, report.writtenTracking)
                assertEquals(1, report.downloadsReassociated)
                assertFalse(checkNotNull(works[frieren]).work.isFavorite)
                assertTrue(checkNotNull(works[dandadan]).work.isFavorite)
                assertTrue(migrated.work.isFavorite)
                assertEquals(listOf("Reading"), migrated.categoryKeys.map { key -> key.name })
                assertTrue(migrated.chapters.single { chapter -> chapter.title == "Chapter 1" }.isRead)
                assertEquals(1, relocator.relocated.size)
            }
        }

    @Test
    fun `boxes left off keep their data behind and copy keeps the source`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val online =
                ScriptedOnlineSource(
                    results = mapOf("Frieren" to listOf(frierenOnline)),
                    destinations = mapOf("/f2" to destination("f2", chapters = 2)),
                )
            val relocator = RecordingDownloadRelocator(downloaded = mapOf(frieren to setOf("/frieren/1")))

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val library = LibraryRepository(database, dispatcher)
                val repository =
                    MigrationRepository(
                        database = database,
                        ioDispatcher = dispatcher,
                        onlineSource = online,
                        downloadRelocator = relocator,
                    )

                library.restore(MigrationBatchFixture.library())
                repository.autoMatch(frieren, MigrationSearchOptions())

                val report =
                    MigrationBatchRunner(store = repository, clock = { 900L }).apply(
                        selections = listOf(MigrationBatchSelection(source = frieren, destination = frierenOnline.key)),
                        mode = MigrationMode.COPY,
                        flags =
                            MigrationFlags(
                                hasChapters = false,
                                hasCategories = false,
                                hasTracking = false,
                                hasDownloads = false,
                            ),
                    )
                val works = library.fullSnapshot().works.associateBy { record -> record.work.key }
                val migrated = checkNotNull(works[frierenOnline.key])

                assertEquals(1, report.migrated)
                assertEquals(0, report.writtenChapters)
                assertEquals(1, report.writtenHistoryEntries)
                assertEquals(0, report.linkedCategories)
                assertEquals(0, report.writtenTracking)
                assertTrue(migrated.categoryKeys.isEmpty())
                assertTrue(migrated.tracking.isEmpty())
                assertTrue(migrated.chapters.none { chapter -> chapter.isRead })
                assertTrue(checkNotNull(works[frieren]).work.isFavorite)
                assertTrue(relocator.relocated.isEmpty())
            }
        }

    @Test
    fun `one failing work does not stop the others`() =
        runTest {
            val other = WorkKey(sourceId = 1L, path = "/other")
            val store = FailingStore(failing = frieren)

            val report =
                MigrationBatchRunner(store = store, clock = { 1L }).apply(
                    selections =
                        listOf(
                            MigrationBatchSelection(source = frieren, destination = frierenOnline.key),
                            MigrationBatchSelection(source = other, destination = WorkKey(2L, "/o2")),
                        ),
                    mode = MigrationMode.MOVE,
                    flags = MigrationFlags.NONE,
                )

            assertEquals(
                MigrationBatchOutcome.Failed(MigrationBatchFailure.APPLY_FAILED),
                report.results.first().outcome,
            )
            assertInstanceOf(MigrationBatchOutcome.Migrated::class.java, report.results.last().outcome)
            assertEquals(listOf(MigrationFlags.NONE, MigrationFlags.NONE), store.flags)
        }

    /** Plans every pair and fails the apply of one source, as a database error would. */
    private class FailingStore(
        private val failing: WorkKey,
    ) : MigrationStore {
        val flags = mutableListOf<MigrationFlags>()

        override suspend fun candidates(source: WorkKey): MigrationCandidates? = null

        override suspend fun onlineCandidates(
            source: WorkKey,
            options: MigrationSearchOptions,
        ): MigrationOnlineCandidates? = null

        override suspend fun prepareOnlineDestination(
            candidate: MigrationOnlineCandidate,
        ): MigrationDestinationPrepareOutcome = MigrationDestinationPrepareOutcome.Failed

        override suspend fun plan(
            source: WorkKey,
            destination: WorkKey,
            mode: MigrationMode,
            now: Long,
            flags: MigrationFlags,
        ): MigrationPlanOutcome {
            this.flags += flags

            return MigrationPlanOutcome.Planned(MigrationBatchPlans.plan(source = source, destination = destination))
        }

        override suspend fun apply(plan: MigrationPlan): Result<MigrationApplyReport> =
            if (plan.source.key == failing) {
                Result.failure(SQLException("locked"))
            } else {
                Result.success(
                    MigrationApplyReport(
                        destination = plan.destination.key,
                        writtenChapters = 0,
                        writtenHistoryEntries = 0,
                        linkedCategories = 0,
                        writtenTracking = 0,
                        downloads = emptyList(),
                    ),
                )
            }
    }
}
