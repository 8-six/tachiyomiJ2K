package eu.kanade.tachiyomi.feature.recents.state

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.ChapterRecord
import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.data.recents.RecentsRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.feature.recents.RecentsClock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("CoroutineLaunchedInTestWithoutRunTest") // withUpcoming runs every test in runTest.
class UpcomingViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `an ongoing work of the library shows on its predicted days`() =
        withUpcoming { fixture ->
            fixture.weeklyWork(path = "/blue", title = "Blue Period")
            fixture.weeklyWork(path = "/done", title = "Done", status = 2L)
            advanceUntilIdle()

            val state = fixture.state

            assertFalse(state.isLoading)
            assertEquals(TODAY, state.today)
            assertEquals(YearMonth.parse("2026-12"), state.month)
            assertEquals(listOf(TODAY.plusDays(7)), state.shownDays.map { day -> day.date })
            assertEquals(
                listOf("Blue Period" to 6),
                state.shownDays
                    .single()
                    .releases
                    .map { it.work.title to it.chapterNumber },
            )
        }

    @Test
    fun `the type chip and the search narrow the calendar`() =
        withUpcoming { fixture ->
            fixture.weeklyWork(path = "/blue", title = "Blue Period")
            fixture.weeklyWork(path = "/lord", title = "Lord of Mysteries", kind = MediaKind.NOVEL)
            advanceUntilIdle()

            assertTrue(fixture.state.hasNovels)
            assertEquals(setOf("Blue Period", "Lord of Mysteries"), fixture.titles())

            fixture.viewModel.onEvent(UpcomingEvent.KindFilterChanged(RecentsKindFilter.NOVEL))
            advanceUntilIdle()

            assertEquals(setOf("Lord of Mysteries"), fixture.titles())
            assertEquals(RecentsKindFilter.NOVEL.preferenceValue, fixture.preferences.recentsContentType().get())

            fixture.viewModel.onEvent(UpcomingEvent.KindFilterChanged(RecentsKindFilter.ALL))
            fixture.viewModel.onEvent(UpcomingEvent.QueryChanged(" blue "))
            advanceUntilIdle()

            assertEquals(setOf("Blue Period"), fixture.titles())
        }

    @Test
    fun `the type chip stays while it hides everything`() =
        withUpcoming { fixture ->
            fixture.weeklyWork(path = "/blue", title = "Blue Period")
            fixture.viewModel.onEvent(UpcomingEvent.KindFilterChanged(RecentsKindFilter.NOVEL))
            advanceUntilIdle()

            assertTrue(fixture.state.days.isEmpty())
            assertTrue(fixture.state.hasNovels)
        }

    @Test
    fun `a search that hides the selected day shows the month again`() =
        withUpcoming { fixture ->
            fixture.weeklyWork(path = "/blue", title = "Blue Period")
            advanceUntilIdle()
            fixture.viewModel.onEvent(UpcomingEvent.DayClicked(TODAY.plusDays(7)))

            assertEquals(TODAY.plusDays(7), fixture.state.selectedDay)

            fixture.viewModel.onEvent(UpcomingEvent.QueryChanged("nothing"))
            advanceUntilIdle()

            assertNull(fixture.state.selectedDay)
        }

    @Test
    fun `coming back on another day moves the calendar on`() =
        withUpcoming { fixture ->
            fixture.weeklyWork(path = "/blue", title = "Blue Period")
            advanceUntilIdle()
            fixture.clock.today = LocalDate.parse("2027-01-02")
            fixture.viewModel.onEvent(UpcomingEvent.Resumed)
            advanceUntilIdle()

            assertEquals(LocalDate.parse("2027-01-02"), fixture.state.today)
            assertEquals(YearMonth.parse("2027-01"), fixture.state.month)
            assertEquals(
                LocalDate.parse("2027-01-05"),
                fixture.state.days
                    .first()
                    .date,
            )
        }

    @Test
    fun `a change made off screen waits for the next visit`() =
        withUpcoming { fixture ->
            advanceUntilIdle()
            fixture.screen.cancel()
            advanceUntilIdle()
            fixture.weeklyWork(path = "/blue", title = "Blue Period")
            advanceUntilIdle()

            assertTrue(fixture.state.days.isEmpty())

            fixture.viewModel.state.launchIn(backgroundScope)
            runCurrent()
            advanceUntilIdle()

            assertEquals(setOf("Blue Period"), fixture.titles())
        }

    @Test
    fun `pulling to refresh starts a library update and reports it once`() =
        withUpcoming { fixture ->
            fixture.viewModel.onEvent(UpcomingEvent.LibraryUpdateRequested)

            assertEquals(listOf(LibraryUpdateRequest()), fixture.libraryUpdates.started)
            assertEquals(UpdatesLibraryNotice.STARTED, fixture.state.libraryUpdateNotice)

            advanceUntilIdle()
            assertEquals(UpdatesLibraryNotice.STARTED, fixture.state.libraryUpdateNotice)

            fixture.viewModel.onEvent(UpcomingEvent.LibraryUpdateCancelled)
            fixture.viewModel.onEvent(UpcomingEvent.LibraryUpdateNoticeShown)

            assertEquals(1, fixture.libraryUpdates.stops)
            assertNull(fixture.state.libraryUpdateNotice)
        }

    private fun withUpcoming(block: suspend TestScope.(Fixture) -> Unit) =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val dispatcher = StandardTestDispatcher(testScheduler)
                val preferences =
                    Preferences(
                        store = FakePreferenceStore(),
                        defaults = PreferenceDefaults(isDynamicColorAvailable = false),
                    )
                val clock = FakeClock()
                val libraryUpdates = FakeLibraryUpdateStarter()
                val viewModel =
                    UpcomingViewModel(
                        preferences = preferences,
                        recents = RecentsRepository(database = database, ioDispatcher = dispatcher),
                        libraryUpdates = libraryUpdates,
                        clock = clock,
                        defaultDispatcher = dispatcher,
                    )

                val screen = viewModel.state.launchIn(backgroundScope)

                block(
                    Fixture(
                        database = database,
                        chapters = ChapterRepository(database, dispatcher),
                        preferences = preferences,
                        viewModel = viewModel,
                        screen = screen,
                        clock = clock,
                        libraryUpdates = libraryUpdates,
                    ),
                )
            }
        }

    @Suppress("LongParameterList") // The ViewModel and every fake it was built with.
    private class Fixture(
        private val database: TachiDatabase,
        private val chapters: ChapterRepository,
        val preferences: Preferences,
        val viewModel: UpcomingViewModel,
        val screen: Job,
        val clock: FakeClock,
        val libraryUpdates: FakeLibraryUpdateStarter,
    ) {
        val state: UpcomingUiState get() = viewModel.state.value

        fun titles(): Set<String> = state.days.flatMapTo(mutableSetOf()) { day -> day.releases.map { it.work.title } }

        /** Five chapters, a week apart, the last one today. */
        suspend fun weeklyWork(
            path: String,
            title: String,
            kind: MediaKind = MediaKind.MANGA,
            status: Long = 1L,
        ) {
            database.libraryQueries.insertWork(
                source_id = 1L,
                path = path,
                title = title,
                kind = kind.name,
                favorite = true,
                artist = null,
                author = null,
                description = null,
                status = status,
                thumbnail_url = null,
                date_added = 0,
                chapter_flags = 0,
                viewer_flags = 0,
            )
            chapters.saveChapters(
                key = WorkKey(sourceId = 1L, path = path),
                chapters =
                    List(5) { index ->
                        ChapterRecord(
                            path = "$path/$index",
                            title = "Chapter ${index + 1}",
                            chapterNumber = index + 1.0,
                            dateUpload = noon(TODAY.minusWeeks(4L - index)),
                        )
                    },
            )
        }
    }

    private class FakeClock(
        var today: LocalDate = TODAY,
    ) : RecentsClock {
        override fun now(): Long = noon(today)

        override fun zone(): ZoneId = ZoneOffset.UTC
    }

    private companion object {
        val TODAY: LocalDate = LocalDate.parse("2026-12-22")

        fun noon(date: LocalDate): Long = Instant.parse("${date}T12:00:00Z").toEpochMilli()
    }
}
