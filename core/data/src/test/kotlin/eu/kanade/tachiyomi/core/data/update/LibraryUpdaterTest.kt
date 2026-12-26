package eu.kanade.tachiyomi.core.data.update

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.domain.library.update.ChapterSyncResult
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateFailure
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateProgress
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateReport
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSettings
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateTarget
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateWork
import eu.kanade.tachiyomi.domain.library.update.SourceChapter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryUpdaterTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema)
    private val library = UpdateLibrary(driver)
    private val sync = FakeChapterSync()
    private val tracking = FakeLibraryTrackSync()
    private val settings = LibraryUpdateSettings(isRefreshingCovers = false)

    @AfterEach
    fun closeDriver() {
        driver.close()
    }

    @Test
    fun `new chapters come in source order with their titles and removed paths per work`() =
        runTest {
            val key = library.work(UpdateWorkSeed(path = "/a"))
            val source = FakeUpdateSource()

            source.chapterLists[key] =
                listOf(
                    SourceChapter(path = "/c3", title = "Three", chapterNumber = 3.0),
                    SourceChapter(path = "/c2", title = "Two"),
                    SourceChapter(path = "/c1", title = "One"),
                )
            sync.results[key] = ChapterSyncResult(added = listOf("/c1", "/c3"), removed = listOf("/old"))

            val report = updater(source).run(LibraryUpdateRequest(), settings)
            val chapters = report.newChapters.single()

            assertEquals(listOf("/c3", "/c1"), chapters.chapterPaths)
            assertEquals(listOf("Three", "One"), chapters.chapterTitles)
            assertEquals(listOf(3.0, null), chapters.chapterNumbers)
            assertEquals(mapOf(key to listOf("/old")), report.removedChapterPaths)
            assertEquals(listOf(CLOCK), sync.fetchedAt)
            assertFalse(report.isCancelled)
        }

    @Test
    fun `a failing work does not stop the others and a missing source fails its works`() =
        runTest {
            val first = library.work(UpdateWorkSeed(path = "/a"))
            val broken = library.work(UpdateWorkSeed(path = "/b"))
            val last = library.work(UpdateWorkSeed(path = "/c"))
            val orphan = library.work(UpdateWorkSeed(path = "/d", sourceId = MISSING_SOURCE))
            val source = FakeUpdateSource(missingSources = setOf(MISSING_SOURCE))
            val progress = mutableListOf<LibraryUpdateProgress>()

            source.failing += broken

            val report = updater(source).run(LibraryUpdateRequest(), settings) { step -> progress += step }

            assertEquals(listOf(first, last), sync.written)
            assertEquals(listOf(first, last), report.newChapters.map { entry -> entry.work.key })
            assertEquals(
                listOf(
                    LibraryUpdateFailure(LibraryUpdateWork(broken, "b"), "HTTP 500 for /b"),
                    LibraryUpdateFailure(LibraryUpdateWork(orphan, "d"), "Source not installed"),
                ),
                report.failures,
            )
            assertEquals(LibraryUpdateProgress(done = 3, total = 3, largestMeteredQueue = 3), progress.last())
        }

    @Test
    fun `progress reports each work when it starts and when it finishes`() =
        runTest {
            val first = LibraryUpdateWork(library.work(UpdateWorkSeed(path = "/a")), "a")
            val second = LibraryUpdateWork(library.work(UpdateWorkSeed(path = "/b")), "b")
            val progress = mutableListOf<LibraryUpdateProgress>()

            updater(FakeUpdateSource()).run(LibraryUpdateRequest(), settings) { step -> progress += step }

            assertEquals(
                listOf(
                    LibraryUpdateProgress(done = 0, total = 2, current = listOf(first), largestMeteredQueue = 2),
                    LibraryUpdateProgress(done = 1, total = 2, largestMeteredQueue = 2),
                    LibraryUpdateProgress(done = 1, total = 2, current = listOf(second), largestMeteredQueue = 2),
                    LibraryUpdateProgress(done = 2, total = 2, largestMeteredQueue = 2),
                ),
                progress,
            )
        }

    @Test
    fun `sources run at most five at once and one work at a time each`() =
        runTest {
            val keys =
                (1L..7L).flatMap { sourceId ->
                    listOf("/a$sourceId", "/b$sourceId").map { path ->
                        library.work(UpdateWorkSeed(path = path, sourceId = sourceId))
                    }
                }

            val source = FakeUpdateSource(fetchDelayMillis = 100L)

            val report = updater(source).run(LibraryUpdateRequest(), settings)

            assertEquals(5, source.maxActive)
            assertEquals(1, source.maxActivePerSource)
            assertEquals(keys.toSet(), sync.written.toSet())
            assertEquals(14, report.newChapters.size)
        }

    @Test
    fun `refreshing covers fetches details only for works with new chapters`() =
        runTest {
            val updated = library.work(UpdateWorkSeed(path = "/a"))
            val unchanged = library.work(UpdateWorkSeed(path = "/b"))

            sync.results[unchanged] = ChapterSyncResult(updated = 1)

            updater(FakeUpdateSource()).run(LibraryUpdateRequest(), settings.copy(isRefreshingCovers = true))

            assertEquals(listOf(updated to true), sync.detailsWritten)
        }

    @Test
    fun `a details run writes every selected work and no chapters`() =
        runTest {
            val completed = library.work(UpdateWorkSeed(path = "/a", status = 2L))
            val unread = library.work(UpdateWorkSeed(path = "/b", unreadChapters = 3))

            val report =
                updater(FakeUpdateSource()).run(LibraryUpdateRequest(target = LibraryUpdateTarget.DETAILS), settings)

            assertEquals(listOf(completed to true, unread to true), sync.detailsWritten)
            assertTrue(sync.written.isEmpty())
            assertEquals(LibraryUpdateReport(target = LibraryUpdateTarget.DETAILS), report)
        }

    @Test
    fun `a covers run writes only the covers the sources send`() =
        runTest {
            val withCover = library.work(UpdateWorkSeed(path = "/a"))
            val withoutCover = library.work(UpdateWorkSeed(path = "/b"))
            val source = FakeUpdateSource().apply { covers[withCover] = "https://cover/a" }

            val report = updater(source).run(LibraryUpdateRequest(target = LibraryUpdateTarget.COVERS), settings)

            assertEquals(listOf(withCover to "https://cover/a"), sync.coversWritten)
            assertTrue(withoutCover !in sync.coversWritten.map { (key, _) -> key })
            assertTrue(sync.detailsWritten.isEmpty())
            assertTrue(sync.written.isEmpty())
            assertEquals(LibraryUpdateReport(target = LibraryUpdateTarget.COVERS), report)
        }

    @Test
    fun `a tracking run asks the trackers about every selected work, its source installed or not`() =
        runTest {
            val completed = library.work(UpdateWorkSeed(path = "/a", status = 2L))
            val orphan = library.work(UpdateWorkSeed(path = "/b", sourceId = MISSING_SOURCE))
            val source = FakeUpdateSource(missingSources = setOf(MISSING_SOURCE))
            val progress = mutableListOf<LibraryUpdateProgress>()

            val report =
                updater(source).run(
                    request = LibraryUpdateRequest(target = LibraryUpdateTarget.TRACKING),
                    settings = settings.copy(isSkippingCompleted = true),
                ) { update -> progress += update }

            assertEquals(listOf(completed, orphan), tracking.refreshed)
            assertEquals(LibraryUpdateReport(target = LibraryUpdateTarget.TRACKING), report)
            assertEquals(2, progress.last().done)
            assertTrue(sync.written.isEmpty())
        }

    @Test
    fun `only works with new chapters get their progress synced with the trackers`() =
        runTest {
            val fresh = library.work(UpdateWorkSeed(path = "/a"))
            val same = library.work(UpdateWorkSeed(path = "/b"))
            val source = FakeUpdateSource()

            source.chapterLists[fresh] = listOf(SourceChapter(path = "/c2", title = "Two"))
            source.chapterLists[same] = listOf(SourceChapter(path = "/c1", title = "One"))
            sync.results[same] = ChapterSyncResult(added = emptyList(), removed = emptyList())

            updater(source).run(LibraryUpdateRequest(), settings)

            assertEquals(listOf(fresh), tracking.synced)
            assertTrue(tracking.refreshed.isEmpty())
        }

    @Test
    fun `cancelling during a fetch returns the finished works and writes nothing more`() =
        runTest {
            val first = library.work(UpdateWorkSeed(path = "/a"))
            val stuck = library.work(UpdateWorkSeed(path = "/b"))
            val source = FakeUpdateSource()

            library.work(UpdateWorkSeed(path = "/c"))
            source.gates[stuck] = CompletableDeferred()

            val updater = updater(source)
            var report: LibraryUpdateReport? = null
            val job = launch { report = updater.run(LibraryUpdateRequest(), settings) }

            advanceUntilIdle()
            job.cancelAndJoin()

            val result = checkNotNull(report)

            assertTrue(result.isCancelled)
            assertEquals(listOf(first), result.newChapters.map { entry -> entry.work.key })
            assertTrue(result.failures.isEmpty())
            assertEquals(listOf(first), sync.written)
            assertEquals(listOf(first, stuck), source.fetched)
        }

    @Test
    fun `cancelling during a write lets it finish and reports it`() =
        runTest {
            val first = library.work(UpdateWorkSeed(path = "/a"))
            val slowSync = FakeChapterSync(writeDelayMillis = 100L)
            val updater = updater(FakeUpdateSource(), slowSync)

            library.work(UpdateWorkSeed(path = "/b"))

            var report: LibraryUpdateReport? = null
            val job = launch { report = updater.run(LibraryUpdateRequest(), settings) }

            testScheduler.advanceTimeBy(50L)
            job.cancelAndJoin()

            val result = checkNotNull(report)

            assertTrue(result.isCancelled)
            assertEquals(listOf(first), slowSync.written)
            assertEquals(listOf(first), result.newChapters.map { entry -> entry.work.key })
        }

    @Test
    fun `an unmetered source never counts toward the large update warning`() =
        runTest {
            library.work(UpdateWorkSeed(path = "/a"))
            val source = FakeUpdateSource()
            val progress = mutableListOf<LibraryUpdateProgress>()

            source.isUnmetered = true
            updater(source).run(LibraryUpdateRequest(), settings) { step -> progress += step }

            assertEquals(listOf(0, 0), progress.map { step -> step.largestMeteredQueue })
        }

    private fun TestScope.updater(
        source: FakeUpdateSource,
        chapterSync: FakeChapterSync = sync,
    ) = LibraryUpdater(
        source = source,
        chapterSync = chapterSync,
        candidateReader = library.reader,
        tracking = tracking,
        clock = { CLOCK },
        ioDispatcher = StandardTestDispatcher(testScheduler),
    )

    private companion object {
        const val CLOCK = 1_000L
        const val MISSING_SOURCE = 99L
    }
}
