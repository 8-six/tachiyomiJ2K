package eu.kanade.tachiyomi.feature.recents.state

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.ChapterRecord
import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.data.HistoryRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.recents.RecentsRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.feature.recents.RecentsClock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class RecentsViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    @Suppress("LongMethod") // Exercises the whole ViewModel wiring from the preference to the delete request.
    fun `marking a downloaded new chapter read removes it when the preference is on`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val dispatcher = StandardTestDispatcher(testScheduler)
                val preferences =
                    Preferences(
                        store = FakePreferenceStore(),
                        defaults = PreferenceDefaults(isDynamicColorAvailable = false),
                    )
                val downloads = FakeRecentsDownloads()
                val chapterRepository = ChapterRepository(database = database, ioDispatcher = dispatcher)
                val viewModel =
                    RecentsViewModel(
                        preferences = preferences,
                        recents = RecentsRepository(database = database, ioDispatcher = dispatcher),
                        history = HistoryRepository(database = database, ioDispatcher = dispatcher),
                        library =
                            LibraryRepository(
                                database = database,
                                ioDispatcher = dispatcher,
                                sourceProvider = { error("No source in this test") },
                                downloadedChapters = { 0 },
                            ),
                        downloads = downloads,
                        clock = FixedClock,
                        defaultDispatcher = dispatcher,
                    )

                database.libraryQueries.insertWork(
                    source_id = 1L,
                    path = "/blue",
                    title = "Blue Period",
                    kind = "MANGA",
                    favorite = true,
                    artist = null,
                    author = null,
                    description = null,
                    status = 0,
                    thumbnail_url = null,
                    date_added = 0,
                    chapter_flags = 0,
                    viewer_flags = 0,
                )
                chapterRepository.saveChapters(
                    key = BLUE_KEY,
                    chapters = listOf(ChapterRecord(path = "/b1", title = "Chapter 1", dateFetch = NOW - HOUR)),
                )
                val chapter = RecentsDownloadChapter(work = BLUE_KEY, chapterPath = "/b1")

                downloads.queue.value = mapOf(chapter to RecentsChapterDownload(RecentsDownloadStatus.DOWNLOADED))
                preferences.removeAfterMarkedAsRead().set(true)
                advanceUntilIdle()

                viewModel.onEvent(
                    RecentsEvent.UpdatesChanged(
                        UpdatesEvent.ReadChanged(work = BLUE_KEY, chapterPath = "/b1", isRead = true),
                    ),
                )
                advanceUntilIdle()

                assertTrue(
                    chapterRepository.getChapter(key = BLUE_KEY, chapterPath = "/b1")?.isRead == true,
                )
                assertEquals(
                    listOf(RecentsDownloadRequest(chapter = chapter, action = RecentsDownloadAction.DELETE)),
                    downloads.requests,
                )
            }
        }

    private object FixedClock : RecentsClock {
        override fun now(): Long = NOW

        override fun zone(): ZoneId = ZoneOffset.UTC
    }

    private companion object {
        val NOW: Long = Instant.parse("2026-12-17T12:00:00Z").toEpochMilli()
        const val HOUR = 3_600_000L
        val BLUE_KEY = WorkKey(sourceId = 1L, path = "/blue")
    }
}
