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
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.feature.recents.RecentsClock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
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
    fun `marking a downloaded new chapter read removes it when the preference is on`() =
        withRecents { fixture ->
            fixture.database.libraryQueries.insertWork(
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
            fixture.chapterRepository.saveChapters(
                key = BLUE_KEY,
                chapters = listOf(ChapterRecord(path = "/b1", title = "Chapter 1", dateFetch = NOW - HOUR)),
            )
            val chapter = RecentsDownloadChapter(work = BLUE_KEY, chapterPath = "/b1")

            fixture.downloads.queue.value = mapOf(chapter to ChapterDownload(ChapterDownloadStatus.DOWNLOADED))
            fixture.preferences.removeAfterMarkedAsRead().set(true)
            advanceUntilIdle()

            fixture.viewModel.onEvent(
                RecentsEvent.UpdatesChanged(
                    UpdatesEvent.ReadChanged(work = BLUE_KEY, chapterPath = "/b1", isRead = true),
                ),
            )
            advanceUntilIdle()

            assertTrue(
                fixture.chapterRepository.getChapter(key = BLUE_KEY, chapterPath = "/b1")?.isRead == true,
            )
            assertEquals(
                listOf(RecentsDownloadRequest(chapter = chapter, action = ChapterDownloadAction.DELETE)),
                fixture.downloads.requests,
            )
        }

    @Test
    fun `pulling to refresh starts a library update and reports it once`() =
        withRecents { fixture ->
            fixture.viewModel.onEvent(RecentsEvent.LibraryUpdateRequested)

            assertEquals(listOf(LibraryUpdateRequest()), fixture.libraryUpdates.started)
            assertEquals(UpdatesLibraryNotice.STARTED, fixture.viewModel.state.value.libraryUpdateNotice)

            fixture.viewModel.onEvent(RecentsEvent.LibraryUpdateRequested)
            assertEquals(UpdatesLibraryNotice.ALREADY_RUNNING, fixture.viewModel.state.value.libraryUpdateNotice)

            fixture.viewModel.onEvent(RecentsEvent.LibraryUpdateCancelled)
            assertEquals(1, fixture.libraryUpdates.stops)
            fixture.viewModel.onEvent(RecentsEvent.LibraryUpdateNoticeShown)
            assertNull(fixture.viewModel.state.value.libraryUpdateNotice)
        }

    private fun withRecents(block: suspend TestScope.(Fixture) -> Unit) =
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
                val libraryUpdates = FakeLibraryUpdateStarter()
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
                        libraryUpdates = libraryUpdates,
                        clock = FixedClock,
                        defaultDispatcher = dispatcher,
                    )

                block(
                    Fixture(
                        database = database,
                        chapterRepository = ChapterRepository(database = database, ioDispatcher = dispatcher),
                        preferences = preferences,
                        viewModel = viewModel,
                        downloads = downloads,
                        libraryUpdates = libraryUpdates,
                    ),
                )
            }
        }

    private data class Fixture(
        val database: TachiDatabase,
        val chapterRepository: ChapterRepository,
        val preferences: Preferences,
        val viewModel: RecentsViewModel,
        val downloads: FakeRecentsDownloads,
        val libraryUpdates: FakeLibraryUpdateStarter,
    )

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
