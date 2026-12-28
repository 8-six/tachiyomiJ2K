package eu.kanade.tachiyomi.feature.recents.state

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.ChapterRecord
import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.recents.RecentsRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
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
import org.junit.jupiter.api.Assertions.assertFalse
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
            fixture.library.work(path = "/blue", title = "Blue Period")
            fixture.chapterRepository.saveChapters(
                key = BLUE_KEY,
                chapters = listOf(ChapterRecord(path = "/b1", title = "Chapter 1", dateFetch = NOW - HOUR)),
            )
            val chapter = RecentsDownloadChapter(work = BLUE_KEY, chapterPath = "/b1")

            fixture.downloads.chapterStates.value = mapOf(chapter to ChapterDownload(ChapterDownloadStatus.DOWNLOADED))
            fixture.preferences.removeAfterMarkedAsRead().set(true)
            advanceUntilIdle()

            fixture.viewModel.onEvent(
                RecentsEvent.ReadChanged(work = BLUE_KEY, chapterPaths = listOf("/b1"), isRead = true),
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
    fun `the page shows the days, and what is hidden or filtered leaves them`() =
        withRecents { fixture ->
            val blue = fixture.library.work(path = "/blue", title = "Blue Period")
            val lord = fixture.library.work(path = "/lord", title = "Lord of Mysteries", kind = MediaKind.NOVEL)

            fixture.chapterRepository.saveChapters(
                key = BLUE_KEY,
                chapters =
                    listOf(
                        ChapterRecord(
                            path = "/b1",
                            title = "Chapter 1",
                            dateFetch = NOW - HOUR,
                            dateUpload = NOW - HOUR,
                        ),
                    ),
            )
            fixture.library.chapter(workId = lord, path = "/l1")
            fixture.library.read(workId = lord, path = "/l1", lastRead = NOW - 2 * HOUR)
            advanceUntilIdle()

            assertFalse(fixture.state.isLoading)
            assertTrue(fixture.state.hasNovels)
            assertEquals(listOf(blue, lord), fixture.workIds)

            fixture.viewModel.onEvent(RecentsEvent.ShownToggled(RecentsShown.READ))
            advanceUntilIdle()

            assertEquals(listOf(blue), fixture.workIds)
            assertTrue(fixture.state.isFiltered)
            assertEquals(setOf("read"), fixture.preferences.recentsHiddenContent().get())

            fixture.viewModel.onEvent(RecentsEvent.ShownToggled(RecentsShown.READ))
            fixture.viewModel.onEvent(RecentsEvent.KindPicked(RecentsKindFilter.NOVEL))
            advanceUntilIdle()

            assertEquals(listOf(lord), fixture.workIds)

            fixture.viewModel.onEvent(RecentsEvent.KindPicked(RecentsKindFilter.ALL))
            fixture.viewModel.onEvent(RecentsEvent.QueryChanged("blue"))
            advanceUntilIdle()

            assertEquals(listOf(blue), fixture.workIds)
        }

    @Test
    fun `what is predicted for tomorrow comes before the days`() =
        withRecents { fixture ->
            fixture.library.work(path = "/blue", title = "Blue Period", status = 1L)
            fixture.chapterRepository.saveChapters(
                key = BLUE_KEY,
                chapters =
                    List(5) { index ->
                        ChapterRecord(
                            path = "/b${index + 1}",
                            title = "Chapter ${index + 1}",
                            chapterNumber = index + 1.0,
                            dateUpload = NOW - (6 + 7 * (4 - index)) * DAY,
                        )
                    },
            )
            advanceUntilIdle()

            assertEquals(listOf(6), fixture.state.tomorrow.map { release -> release.chapterNumber })

            fixture.viewModel.onEvent(RecentsEvent.ShownToggled(RecentsShown.UPCOMING))
            advanceUntilIdle()

            assertEquals(emptyList<UpcomingRelease>(), fixture.state.tomorrow)
        }

    @Test
    fun `the queue shows while there is one and the swipe tip only until it is dismissed`() =
        withRecents { fixture ->
            val queue =
                RecentsQueue(workTitle = "Blue Period", chapterTitle = "1", position = 1, total = 2, progress = 0f)

            advanceUntilIdle()
            assertTrue(fixture.state.isSwipeTipPending)
            assertNull(fixture.state.queue)

            fixture.downloads.queue.value = queue
            fixture.viewModel.onEvent(RecentsEvent.SwipeTipDismissed)
            advanceUntilIdle()

            assertEquals(queue, fixture.state.queue)
            assertFalse(fixture.state.isSwipeTipPending)
            assertTrue(fixture.preferences.shownRecentsSwipeTutorial().get())
        }

    @Test
    fun `pulling to refresh starts a library update and reports it once`() =
        withRecents { fixture ->
            fixture.viewModel.onEvent(RecentsEvent.LibraryUpdateRequested)

            assertEquals(listOf(LibraryUpdateRequest()), fixture.libraryUpdates.started)
            assertEquals(RecentsLibraryNotice.STARTED, fixture.viewModel.state.value.libraryUpdateNotice)

            fixture.viewModel.onEvent(RecentsEvent.LibraryUpdateRequested)
            assertEquals(RecentsLibraryNotice.ALREADY_RUNNING, fixture.viewModel.state.value.libraryUpdateNotice)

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
                        library = RecentsTestLibrary(database),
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
        val library: RecentsTestLibrary,
        val chapterRepository: ChapterRepository,
        val preferences: Preferences,
        val viewModel: RecentsViewModel,
        val downloads: FakeRecentsDownloads,
        val libraryUpdates: FakeLibraryUpdateStarter,
    ) {
        val state: RecentsUiState
            get() = viewModel.state.value

        val workIds: List<Long>
            get() = state.days.flatMap { day -> day.items.map { item -> item.work.id } }
    }

    private object FixedClock : RecentsClock {
        override fun now(): Long = NOW

        override fun zone(): ZoneId = ZoneOffset.UTC
    }

    private companion object {
        val NOW: Long = Instant.parse("2026-12-17T12:00:00Z").toEpochMilli()
        const val HOUR = 3_600_000L
        const val DAY = 24 * HOUR
        val BLUE_KEY = WorkKey(sourceId = 1L, path = "/blue")
    }
}
