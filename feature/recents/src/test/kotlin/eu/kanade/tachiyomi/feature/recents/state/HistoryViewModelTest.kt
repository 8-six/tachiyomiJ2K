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
import eu.kanade.tachiyomi.feature.recents.RecentsClock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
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
    fun `a read chapter goes on at the next unread one`() =
        withHistory { fixture ->
            val blue = fixture.library.work(path = "/blue", title = "Blue Period")

            fixture.library.chapter(workId = blue, path = "/b1", sourceOrder = 2L, isRead = true)
            fixture.library.chapter(workId = blue, path = "/b2", sourceOrder = 1L, isRead = true)
            fixture.library.chapter(workId = blue, path = "/b3", sourceOrder = 0L)
            fixture.library.read(workId = blue, path = "/b1", lastRead = NOW - 2 * HOUR)
            fixture.library.read(workId = blue, path = "/b2", lastRead = NOW - HOUR)
            advanceUntilIdle()

            val state = fixture.viewModel.state.value
            val item = state.items.single()

            assertFalse(state.isLoading)
            assertEquals("/b3", item.nextChapterPath)
            assertEquals(listOf("/b2", "/b1"), item.readChapters.map { chapter -> chapter.path })
            assertFalse(state.isExpanded(item))

            fixture.viewModel.onEvent(HistoryEvent.ExpandToggled(item.key))

            assertTrue(
                fixture.viewModel.state.value
                    .isExpanded(item),
            )
        }

    @Test
    fun `a chapter left in the middle says at which page and goes on there`() =
        withHistory { fixture ->
            val blue = fixture.library.work(path = "/blue", title = "Blue Period")

            fixture.library.chapter(workId = blue, path = "/b1", position = 7L)
            fixture.library.read(workId = blue, path = "/b1", lastRead = NOW - HOUR)
            advanceUntilIdle()

            val item =
                fixture.viewModel.state.value.items
                    .single()

            assertEquals("/b1", item.nextChapterPath)
            assertEquals(7L, item.readChapters.single().position)
        }

    @Test
    fun `nothing is read while no screen shows the history, and it catches up when one does`() =
        withHistory { fixture ->
            advanceUntilIdle()
            fixture.viewModel.visibility.enter()
            fixture.viewModel.visibility.leave()
            advanceUntilIdle()

            val blue = fixture.library.work(path = "/blue", title = "Blue Period")

            fixture.library.chapter(workId = blue, path = "/b1")
            fixture.library.read(workId = blue, path = "/b1", lastRead = NOW - HOUR)
            advanceUntilIdle()

            assertEquals(emptyList<String>(), fixture.titles())

            fixture.viewModel.visibility.enter()
            advanceUntilIdle()

            assertEquals(listOf("Blue Period"), fixture.titles())
        }

    @Test
    fun `the type and the search narrow the history`() =
        withHistory { fixture ->
            val blue = fixture.library.work(path = "/blue", title = "Blue Period")
            val lord = fixture.library.work(path = "/lord", title = "Lord of Mysteries", kind = MediaKind.NOVEL)

            fixture.library.chapter(workId = blue, path = "/b1")
            fixture.library.chapter(workId = lord, path = "/l1")
            fixture.library.read(workId = blue, path = "/b1", lastRead = NOW - HOUR)
            fixture.library.read(workId = lord, path = "/l1", lastRead = NOW - 2 * HOUR)
            advanceUntilIdle()

            assertTrue(fixture.viewModel.state.value.hasNovels)
            assertEquals(listOf("Blue Period", "Lord of Mysteries"), fixture.titles())

            fixture.viewModel.onEvent(HistoryEvent.KindPicked(RecentsKindFilter.NOVEL))
            advanceUntilIdle()

            assertEquals(listOf("Lord of Mysteries"), fixture.titles())
            assertEquals(RecentsKindFilter.NOVEL.preferenceValue, fixture.preferences.recentsContentType().get())

            fixture.viewModel.onEvent(HistoryEvent.KindPicked(RecentsKindFilter.ALL))
            fixture.viewModel.onEvent(HistoryEvent.QueryChanged("blue"))
            advanceUntilIdle()

            assertEquals(listOf("Blue Period"), fixture.titles())

            fixture.preferences.outlineOnCovers().set(false)
            advanceUntilIdle()

            assertFalse(fixture.viewModel.state.value.isOutlineOnCovers)
        }

    @Test
    fun `grouping follows the preference and removing history drops the rows`() =
        withHistory { fixture ->
            val blue = fixture.library.work(path = "/blue", title = "Blue Period")

            fixture.library.chapter(workId = blue, path = "/b1")
            fixture.library.chapter(workId = blue, path = "/b2")
            fixture.library.read(workId = blue, path = "/b2", lastRead = NOW - HOUR)
            fixture.library.read(workId = blue, path = "/b1", lastRead = NOW - 2 * HOUR)
            advanceUntilIdle()

            assertEquals(listOf("/b2"), fixture.paths())

            fixture.preferences.groupChaptersHistory().set(GroupType.Never)
            advanceUntilIdle()

            assertEquals(listOf("/b2", "/b1"), fixture.paths())

            fixture.viewModel.onEvent(HistoryEvent.ChaptersRemoved(work = BLUE_KEY, chapterPaths = listOf("/b2")))
            advanceUntilIdle()

            assertEquals(listOf("/b1"), fixture.paths())

            fixture.viewModel.onEvent(HistoryEvent.WorkRemoved(work = BLUE_KEY))
            advanceUntilIdle()

            assertEquals(emptyList<String>(), fixture.paths())
        }

    @Test
    fun `undo puts back what a swipe removed`() =
        withHistory { fixture ->
            val blue = fixture.library.work(path = "/blue", title = "Blue Period")

            fixture.library.chapter(workId = blue, path = "/b1")
            fixture.library.chapter(workId = blue, path = "/b2")
            fixture.library.read(workId = blue, path = "/b2", lastRead = NOW - HOUR)
            fixture.library.read(workId = blue, path = "/b1", lastRead = NOW - 2 * HOUR)
            advanceUntilIdle()

            val before = fixture.viewModel.state.value.items
            val removed = before.single().readChapters

            fixture.viewModel.onEvent(
                HistoryEvent.ChaptersRemoved(work = BLUE_KEY, chapterPaths = removed.map { it.path }),
            )
            advanceUntilIdle()

            assertEquals(emptyList<String>(), fixture.paths())

            fixture.viewModel.onEvent(HistoryEvent.ChaptersRestored(work = BLUE_KEY, chapters = removed))
            advanceUntilIdle()

            assertEquals(before, fixture.viewModel.state.value.items)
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
                val viewModel =
                    HistoryViewModel(
                        preferences = preferences,
                        recents = RecentsRepository(database = database, ioDispatcher = dispatcher),
                        history = HistoryRepository(database = database, ioDispatcher = dispatcher),
                        clock = FixedClock,
                        defaultDispatcher = dispatcher,
                    )

                block(
                    Fixture(
                        library = RecentsTestLibrary(database),
                        preferences = preferences,
                        viewModel = viewModel,
                    ),
                )
            }
        }

    private class Fixture(
        val library: RecentsTestLibrary,
        val preferences: Preferences,
        val viewModel: HistoryViewModel,
    ) {
        fun titles(): List<String> =
            viewModel.state.value.items
                .map { item -> item.work.title }

        fun paths(): List<String> =
            viewModel.state.value.items
                .map { item -> item.readChapters.first().path }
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
