package eu.kanade.tachiyomi.feature.recents.state

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.HistoryRepository
import eu.kanade.tachiyomi.core.data.recents.RecentsRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.GroupType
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
class HistoryViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `a read chapter shows the next unread one and folds the read one in`() =
        withHistory { fixture ->
            val blue = fixture.work(path = "/blue", title = "Blue Period")

            fixture.chapter(workId = blue, path = "/b1", sourceOrder = 1L, isRead = true)
            fixture.chapter(workId = blue, path = "/b2", sourceOrder = 0L, isRead = false)
            fixture.read(workId = blue, path = "/b1", lastRead = NOW - HOUR)
            advanceUntilIdle()

            val state = fixture.viewModel.state.value
            val item = state.items.single()

            assertFalse(state.isLoading)
            assertEquals("/b2", item.chapter.path)
            assertTrue(item.isNextChapter)
            assertEquals(listOf("/b1"), item.extraChapters.map { chapter -> chapter.path })
            assertFalse(state.isExpanded(item))

            fixture.viewModel.onEvent(HistoryEvent.ExpandToggled(item.key))

            assertTrue(
                fixture.viewModel.state.value
                    .isExpanded(item),
            )
        }

    @Test
    fun `nothing is read while no screen shows the history, and it catches up when one does`() =
        withHistory { fixture ->
            advanceUntilIdle()
            fixture.viewModel.visibility.enter()
            fixture.viewModel.visibility.leave()
            advanceUntilIdle()

            val blue = fixture.work(path = "/blue", title = "Blue Period")

            fixture.chapter(workId = blue, path = "/b1")
            fixture.read(workId = blue, path = "/b1", lastRead = NOW - HOUR)
            advanceUntilIdle()

            assertEquals(emptyList<String>(), fixture.titles())

            fixture.viewModel.visibility.enter()
            advanceUntilIdle()

            assertEquals(listOf("Blue Period"), fixture.titles())
        }

    @Test
    fun `the type chip and the search narrow the history`() =
        withHistory { fixture ->
            val blue = fixture.work(path = "/blue", title = "Blue Period")
            val lord = fixture.work(path = "/lord", title = "Lord of Mysteries", kind = MediaKind.NOVEL)

            fixture.chapter(workId = blue, path = "/b1")
            fixture.chapter(workId = lord, path = "/l1")
            fixture.read(workId = blue, path = "/b1", lastRead = NOW - HOUR)
            fixture.read(workId = lord, path = "/l1", lastRead = NOW - 2 * HOUR)
            advanceUntilIdle()

            assertTrue(fixture.viewModel.state.value.hasNovels)
            assertEquals(listOf("Blue Period", "Lord of Mysteries"), fixture.titles())

            fixture.viewModel.onEvent(HistoryEvent.KindFilterChanged(RecentsKindFilter.NOVEL))
            advanceUntilIdle()

            assertEquals(listOf("Lord of Mysteries"), fixture.titles())
            assertEquals(RecentsKindFilter.NOVEL.preferenceValue, fixture.preferences.recentsContentType().get())

            fixture.viewModel.onEvent(HistoryEvent.KindFilterChanged(RecentsKindFilter.ALL))
            fixture.viewModel.onEvent(HistoryEvent.QueryChanged("blue"))
            advanceUntilIdle()

            assertEquals(listOf("Blue Period"), fixture.titles())

            fixture.preferences.uniformGrid().set(false)
            fixture.preferences.outlineOnCovers().set(false)
            advanceUntilIdle()

            assertFalse(fixture.viewModel.state.value.isUniformCovers)
            assertFalse(fixture.viewModel.state.value.isOutlineOnCovers)
        }

    @Test
    fun `grouping follows the preference and removing history drops the rows`() =
        withHistory { fixture ->
            val blue = fixture.work(path = "/blue", title = "Blue Period")

            fixture.chapter(workId = blue, path = "/b1")
            fixture.chapter(workId = blue, path = "/b2")
            fixture.read(workId = blue, path = "/b2", lastRead = NOW - HOUR)
            fixture.read(workId = blue, path = "/b1", lastRead = NOW - 2 * HOUR)
            advanceUntilIdle()

            assertEquals(listOf("/b2"), fixture.paths())

            fixture.viewModel.onEvent(HistoryEvent.GroupingChanged(GroupType.Never))
            advanceUntilIdle()

            assertEquals(GroupType.Never, fixture.viewModel.state.value.grouping)
            assertEquals(
                listOf("/b2", "/b1"),
                fixture.viewModel.state.value.items
                    .map { item -> item.chapter.path },
            )

            fixture.viewModel.onEvent(HistoryEvent.ChapterHistoryRemoved(work = BLUE_KEY, chapterPath = "/b2"))
            advanceUntilIdle()

            assertEquals(
                listOf("/b1"),
                fixture.viewModel.state.value.items
                    .map { item -> item.chapter.path },
            )

            fixture.viewModel.onEvent(HistoryEvent.WorkHistoryRemoved(work = BLUE_KEY))
            advanceUntilIdle()

            assertTrue(
                fixture.viewModel.state.value.items
                    .isEmpty(),
            )
        }

    @Test
    fun `rows ask the queue for their chapters and send download taps to it`() =
        withHistory { fixture ->
            val blue = fixture.work(path = "/blue", title = "Blue Period")
            val next = RecentsDownloadChapter(work = BLUE_KEY, chapterPath = "/b2")
            val read = RecentsDownloadChapter(work = BLUE_KEY, chapterPath = "/b1")

            fixture.chapter(workId = blue, path = "/b1", sourceOrder = 1L, isRead = true)
            fixture.chapter(workId = blue, path = "/b2", sourceOrder = 0L, isRead = false)
            fixture.read(workId = blue, path = "/b1", lastRead = NOW - HOUR)
            fixture.downloads.queue.value = mapOf(next to ChapterDownload(ChapterDownloadStatus.QUEUED))
            advanceUntilIdle()

            assertEquals(setOf(next, read), fixture.downloads.requestedSets.last())
            assertEquals(
                ChapterDownload(ChapterDownloadStatus.QUEUED),
                fixture.viewModel.state.value.downloads
                    .forWork(BLUE_KEY)
                    .button(chapterPath = "/b2", isRead = false),
            )

            val request = RecentsDownloadRequest(chapter = next, action = ChapterDownloadAction.CANCEL)

            fixture.viewModel.onEvent(HistoryEvent.DownloadRequested(request))
            advanceUntilIdle()

            assertEquals(listOf(request), fixture.downloads.requests)
        }

    @Test
    fun `pulling to refresh starts a library update and reports it once`() =
        withHistory { fixture ->
            fixture.viewModel.onEvent(HistoryEvent.LibraryUpdateRequested)

            assertEquals(listOf(LibraryUpdateRequest()), fixture.libraryUpdates.started)
            assertEquals(UpdatesLibraryNotice.STARTED, fixture.viewModel.state.value.libraryUpdateNotice)

            fixture.viewModel.onEvent(HistoryEvent.LibraryUpdateRequested)
            assertEquals(UpdatesLibraryNotice.ALREADY_RUNNING, fixture.viewModel.state.value.libraryUpdateNotice)

            fixture.viewModel.onEvent(HistoryEvent.LibraryUpdateCancelled)
            assertEquals(1, fixture.libraryUpdates.stops)
            fixture.viewModel.onEvent(HistoryEvent.LibraryUpdateNoticeShown)
            assertNull(fixture.viewModel.state.value.libraryUpdateNotice)
        }

    private fun withHistory(block: suspend TestScope.(Fixture) -> Unit) =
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
                    HistoryViewModel(
                        preferences = preferences,
                        recents = RecentsRepository(database = database, ioDispatcher = dispatcher),
                        history = HistoryRepository(database = database, ioDispatcher = dispatcher),
                        downloads = downloads,
                        libraryUpdates = libraryUpdates,
                        clock = FixedClock,
                        defaultDispatcher = dispatcher,
                    )

                block(
                    Fixture(
                        database = database,
                        preferences = preferences,
                        viewModel = viewModel,
                        downloads = downloads,
                        libraryUpdates = libraryUpdates,
                    ),
                )
            }
        }

    private class Fixture(
        val database: TachiDatabase,
        val preferences: Preferences,
        val viewModel: HistoryViewModel,
        val downloads: FakeRecentsDownloads,
        val libraryUpdates: FakeLibraryUpdateStarter,
    ) {
        fun titles(): List<String> =
            viewModel.state.value.items
                .map { item -> item.work.title }

        fun paths(): List<String> =
            viewModel.state.value.items
                .map { item -> item.chapter.path }

        fun work(
            path: String,
            title: String,
            kind: MediaKind = MediaKind.MANGA,
        ): Long {
            database.libraryQueries.insertWork(
                source_id = 1L,
                path = path,
                title = title,
                kind = kind.name,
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

            return database.libraryQueries
                .workByKey(1L, path)
                .executeAsOne()
                .id
        }

        fun chapter(
            workId: Long,
            path: String,
            sourceOrder: Long = 0L,
            isRead: Boolean = false,
        ) {
            database.libraryQueries.insertChapter(
                work_id = workId,
                path = path,
                title = "Chapter $path",
                source_order = sourceOrder,
                position = 0,
                read = isRead,
                bookmarked = false,
            )
        }

        fun read(
            workId: Long,
            path: String,
            lastRead: Long,
        ) {
            database.libraryQueries.insertHistory(
                work_id = workId,
                chapter_path = path,
                last_read = lastRead,
                read_duration = 0L,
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
