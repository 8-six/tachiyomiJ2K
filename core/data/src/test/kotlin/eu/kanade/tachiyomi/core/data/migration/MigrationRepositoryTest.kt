package eu.kanade.tachiyomi.core.data.migration

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.CategoryRecord
import eu.kanade.tachiyomi.core.data.HistoryRecord
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.TrackingRecord
import eu.kanade.tachiyomi.core.data.WorkMetadata
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationPlanningResult
import eu.kanade.tachiyomi.domain.migration.MigrationReadHistory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MigrationRepositoryTest {
    private val sourceKey = WorkKey(sourceId = 1L, path = "/source")
    private val destinationKey = WorkKey(sourceId = 2L, path = "/dest")
    private val novelKey = WorkKey(sourceId = 3L, path = "/novel")

    @Test
    fun `candidates rank same-kind library works by title and exclude the source and other kinds`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                LibraryRepository(database, dispatcher).restore(seedState())
                val repository = MigrationRepository(database, dispatcher)

                val candidates = checkNotNull(repository.candidates(sourceKey))
                val scored = candidates.candidates.single()

                assertEquals("Obra", candidates.sourceTitle)
                assertEquals(MediaKind.MANGA, candidates.sourceKind)
                assertEquals(destinationKey, scored.candidate.key)
                assertEquals("Ana", scored.candidate.author)
                assertEquals(2, scored.candidate.chapterCount)
                assertTrue(scored.score > 0.4)
            }
        }

    @Test
    fun `plan reads the stored source and destination and preserves progress and metadata`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                LibraryRepository(database, dispatcher).restore(seedState())
                val repository = MigrationRepository(database, dispatcher)

                val outcome =
                    repository.plan(
                        source = sourceKey,
                        destination = destinationKey,
                        mode = MigrationMode.COPY,
                        now = 900L,
                    )
                val plan = assertInstanceOf(MigrationPlanOutcome.Planned::class.java, outcome).plan
                val chapter = plan.chapters.single { it.path == "/d1" }

                assertEquals(900L, plan.destinationDateAdded)
                assertEquals(MediaKind.MANGA, plan.destination.kind)
                assertTrue(chapter.isRead)
                assertTrue(chapter.isBookmarked)
                assertEquals(ReadingPosition.Page(5), chapter.position)
                assertEquals(listOf("Lidos"), plan.categories)
                assertEquals(
                    MigrationReadHistory(chapterPath = "/d1", lastRead = 300, readDuration = 60),
                    plan.history.single(),
                )
                assertEquals(2f, plan.tracking.single().lastChapterRead)
            }
        }

    @Test
    fun `plan reports missing works and both planner rejections`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                LibraryRepository(database, dispatcher).restore(seedState())
                val repository = MigrationRepository(database, dispatcher)

                val missing =
                    repository.plan(
                        source = sourceKey,
                        destination = WorkKey(sourceId = 9L, path = "/gone"),
                        mode = MigrationMode.MOVE,
                        now = 900L,
                    )
                val mismatch =
                    repository.plan(
                        source = sourceKey,
                        destination = novelKey,
                        mode = MigrationMode.MOVE,
                        now = 900L,
                    )
                val sameWork =
                    repository.plan(
                        source = sourceKey,
                        destination = sourceKey,
                        mode = MigrationMode.MOVE,
                        now = 900L,
                    )

                assertEquals(MigrationPlanOutcome.Missing, missing)
                assertEquals(
                    MigrationPlanningResult.Rejection.FormatMismatch(
                        sourceKind = MediaKind.MANGA,
                        destinationKind = MediaKind.NOVEL,
                    ),
                    assertInstanceOf(MigrationPlanOutcome.Rejected::class.java, mismatch).reason,
                )
                assertEquals(
                    MigrationPlanningResult.Rejection.SameWork(sourceKey),
                    assertInstanceOf(MigrationPlanOutcome.Rejected::class.java, sameWork).reason,
                )
            }
        }

    private fun seedState(): LibraryState =
        LibraryState(
            categories = listOf(CategoryRecord(name = "Lidos", kind = MediaKind.MANGA, order = 1)),
            works = listOf(sourceRecord(), destinationRecord(), novelRecord(), unrelatedRecord()),
        )

    private fun sourceRecord(): WorkRecord =
        WorkRecord(
            work = Work(key = sourceKey, title = "Obra", kind = MediaKind.MANGA, isFavorite = true),
            metadata = WorkMetadata(author = "Ana", dateAdded = 42L),
            categoryKeys = listOf(CategoryKey(kind = MediaKind.MANGA, name = "Lidos")),
            chapters =
                listOf(
                    chapter(
                        path = "/s1",
                        title = "Chapter 1",
                        order = 1,
                        state = ChapterState(position = 5, isRead = true, isBookmarked = true),
                    ),
                    chapter(path = "/s2", title = "Chapter 2", order = 2),
                ),
            history = listOf(HistoryRecord("/s1", lastRead = 300, readDuration = 60)),
            tracking = listOf(TrackingRecord(syncId = 1, libraryId = 10, mediaId = 20)),
        )

    private fun destinationRecord(): WorkRecord =
        WorkRecord(
            work = Work(key = destinationKey, title = "Obra", kind = MediaKind.MANGA, isFavorite = true),
            metadata = WorkMetadata(author = "Ana", dateAdded = 7L),
            chapters =
                listOf(
                    chapter(path = "/d1", title = "Chapter 1", order = 1),
                    chapter(path = "/d2", title = "Chapter 2", order = 2),
                ),
            history = listOf(HistoryRecord("/d1", lastRead = 100, readDuration = 20)),
            tracking =
                listOf(
                    TrackingRecord(
                        syncId = 1,
                        libraryId = 99,
                        mediaId = 88,
                        lastChapterRead = 2f,
                    ),
                ),
        )

    private fun novelRecord(): WorkRecord =
        WorkRecord(
            work = Work(key = novelKey, title = "Obra", kind = MediaKind.NOVEL, isFavorite = true),
            chapters =
                listOf(
                    chapter(
                        path = "/n1",
                        title = "Chapter 1",
                        order = 1,
                        state = ChapterState(kind = MediaKind.NOVEL),
                    ),
                ),
        )

    private fun unrelatedRecord(): WorkRecord =
        WorkRecord(
            work =
                Work(
                    key = WorkKey(4L, "/unrelated"),
                    title = "Zzzz Qqqq",
                    kind = MediaKind.MANGA,
                    isFavorite = true,
                ),
        )

    private data class ChapterState(
        val position: Long = 0L,
        val isRead: Boolean = false,
        val isBookmarked: Boolean = false,
        val kind: MediaKind = MediaKind.MANGA,
    )

    private fun chapter(
        path: String,
        title: String,
        order: Long,
        state: ChapterState = ChapterState(),
    ): Chapter {
        val readingPosition =
            when (state.kind) {
                MediaKind.MANGA -> ReadingPosition.Page(state.position)
                MediaKind.NOVEL -> ReadingPosition.Text(state.position)
            }

        return Chapter(
            path = path,
            title = title,
            sourceOrder = order,
            position = readingPosition,
            isRead = state.isRead,
            isBookmarked = state.isBookmarked,
        )
    }
}
