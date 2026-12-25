package eu.kanade.tachiyomi.data.reader

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.data.track.FakeTrackProgressSync
import eu.kanade.tachiyomi.domain.session.ProgressSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ApplicationReaderExitProgressTest {
    @BeforeEach
    fun registerDriver() {
        // DriverManager keeps no driver another test's class loader registered.
        Class.forName("org.sqlite.JDBC")
    }

    @Test
    fun `exit progress survives cancellation of the screen scope`() =
        runTest {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val dispatcher = StandardTestDispatcher(testScheduler)
                val appScope = CoroutineScope(SupervisorJob() + dispatcher)
                val screenScope = CoroutineScope(SupervisorJob() + dispatcher)
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                val key = WorkKey(sourceId = 1L, path = "/work")
                val chapter =
                    Chapter(
                        path = "/chapter",
                        title = "Chapter",
                        sourceOrder = 0,
                        position = ReadingPosition.Page(0),
                        isRead = false,
                        isBookmarked = false,
                    )
                val saver =
                    ApplicationReaderExitProgress(
                        library = library,
                        tracking = FakeTrackProgressSync(),
                        scope = appScope,
                    )

                try {
                    library.restoreMissing(
                        listOf(
                            WorkChapters(
                                work = Work(key = key, title = "Work", kind = MediaKind.MANGA, isFavorite = true),
                                chapters = listOf(chapter),
                            ),
                        ),
                    )

                    screenScope.launch(start = CoroutineStart.UNDISPATCHED) {
                        saver.save(
                            key = key,
                            progress = ProgressSnapshot("/chapter", ReadingPosition.Page(4), isRead = false),
                            previous = null,
                        )
                    }

                    screenScope.cancel()
                    advanceUntilIdle()

                    assertEquals(
                        ReadingPosition.Page(4),
                        checkNotNull(library.getWork(key)).chapters.single().position,
                    )
                } finally {
                    screenScope.cancel()
                    appScope.cancel()
                }
            }
        }

    @Test
    fun `stale exit progress cannot revive a chapter marked unread`() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema)

            driver.use {
                val dispatcher = StandardTestDispatcher(testScheduler)
                val appScope = CoroutineScope(SupervisorJob() + dispatcher)
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                val key = WorkKey(sourceId = 1L, path = "/work")
                val chapter =
                    Chapter(
                        path = "/chapter",
                        title = "Chapter",
                        sourceOrder = 0,
                        position = ReadingPosition.Page(4),
                        isRead = true,
                        isBookmarked = false,
                    )
                val saver =
                    ApplicationReaderExitProgress(
                        library = library,
                        tracking = FakeTrackProgressSync(),
                        scope = appScope,
                    )

                try {
                    library.restoreMissing(
                        listOf(
                            WorkChapters(
                                work = Work(key = key, title = "Work", kind = MediaKind.MANGA, isFavorite = true),
                                chapters = listOf(chapter),
                            ),
                        ),
                    )

                    library.setChapterRead(key = key, chapterPath = "/chapter", read = false)
                    saver.save(
                        key = key,
                        progress = ProgressSnapshot("/chapter", ReadingPosition.Page(4), isRead = true),
                        previous = ProgressSnapshot("/chapter", ReadingPosition.Page(4), isRead = true),
                    )
                    advanceUntilIdle()

                    val stored = checkNotNull(library.getWork(key)).chapters.single()

                    assertEquals(ReadingPosition.Page(0), stored.position)
                    assertEquals(false, stored.isRead)
                } finally {
                    appScope.cancel()
                }
            }
        }

    @Test
    fun `an incognito session saves nothing on exit for a work without trackers`() =
        runTest {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val dispatcher = StandardTestDispatcher(testScheduler)
                val appScope = CoroutineScope(SupervisorJob() + dispatcher)
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                val key = WorkKey(sourceId = 1L, path = "/work")
                val chapter =
                    Chapter(
                        path = "/chapter",
                        title = "Chapter",
                        sourceOrder = 0,
                        position = ReadingPosition.Page(0),
                        isRead = false,
                        isBookmarked = false,
                    )
                val saver =
                    ApplicationReaderExitProgress(
                        library = library,
                        tracking = FakeTrackProgressSync(isKept = false),
                        scope = appScope,
                    )

                try {
                    library.restoreMissing(
                        listOf(
                            WorkChapters(
                                work = Work(key = key, title = "Work", kind = MediaKind.MANGA, isFavorite = true),
                                chapters = listOf(chapter),
                            ),
                        ),
                    )

                    saver.save(
                        key = key,
                        progress = ProgressSnapshot("/chapter", ReadingPosition.Page(4), isRead = true),
                        previous = null,
                    )
                    advanceUntilIdle()

                    val stored = checkNotNull(library.getWork(key)).chapters.single()

                    assertEquals(ReadingPosition.Page(0), stored.position)
                    assertEquals(false, stored.isRead)
                } finally {
                    appScope.cancel()
                }
            }
        }
}
