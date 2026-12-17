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
class UpdatesViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `fetched chapters show by day and fold open by default`() =
        withUpdates { fixture ->
            fixture.work(path = "/blue", title = "Blue Period")
            fixture.chapters(
                path = "/blue",
                ChapterRecord(path = "/b2", title = "Chapter 2", sourceOrder = 0L, dateFetch = NOW - HOUR),
                ChapterRecord(path = "/b1", title = "Chapter 1", sourceOrder = 1L, dateFetch = NOW - 2 * HOUR),
            )
            advanceUntilIdle()

            val state = fixture.viewModel.state.value
            val item =
                state.sections
                    .single()
                    .items
                    .single()

            assertFalse(state.isLoading)
            assertEquals("/b1", item.chapter.path)
            assertTrue(state.isExpanded(item))

            fixture.preferences.collapseGroupedUpdates().set(true)
            advanceUntilIdle()

            assertFalse(
                fixture.viewModel.state.value
                    .isExpanded(item),
            )
        }

    @Test
    fun `the type chip and the search narrow the updates`() =
        withUpdates { fixture ->
            fixture.work(path = "/blue", title = "Blue Period")
            fixture.work(path = "/lord", title = "Lord of Mysteries", kind = MediaKind.NOVEL)
            fixture.chapters(path = "/blue", ChapterRecord(path = "/b1", title = "Chapter 1", dateFetch = NOW - HOUR))
            fixture.chapters(path = "/lord", ChapterRecord(path = "/l1", title = "Chapter 1", dateFetch = NOW - HOUR))
            advanceUntilIdle()

            assertTrue(fixture.viewModel.state.value.hasNovels)
            assertEquals(setOf("Blue Period", "Lord of Mysteries"), fixture.titles())

            fixture.viewModel.onEvent(UpdatesEvent.KindFilterChanged(RecentsKindFilter.MANGA))
            advanceUntilIdle()

            assertEquals(setOf("Blue Period"), fixture.titles())

            fixture.viewModel.onEvent(UpdatesEvent.KindFilterChanged(RecentsKindFilter.ALL))
            fixture.viewModel.onEvent(UpdatesEvent.QueryChanged("lord"))
            advanceUntilIdle()

            assertEquals(setOf("Lord of Mysteries"), fixture.titles())
        }

    @Test
    fun `a swipe marks the chapter read and back`() =
        withUpdates { fixture ->
            fixture.work(path = "/blue", title = "Blue Period")
            fixture.chapters(path = "/blue", ChapterRecord(path = "/b1", title = "Chapter 1", dateFetch = NOW - HOUR))
            advanceUntilIdle()

            fixture.viewModel.onEvent(UpdatesEvent.ReadChanged(work = BLUE_KEY, chapterPath = "/b1", isRead = true))
            advanceUntilIdle()

            assertTrue(fixture.chapter().isRead)

            fixture.viewModel.onEvent(UpdatesEvent.ReadChanged(work = BLUE_KEY, chapterPath = "/b1", isRead = false))
            advanceUntilIdle()

            assertFalse(fixture.chapter().isRead)
        }

    private fun withUpdates(block: suspend TestScope.(Fixture) -> Unit) =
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
                    UpdatesViewModel(
                        preferences = preferences,
                        recents = RecentsRepository(database = database, ioDispatcher = dispatcher),
                        library =
                            LibraryRepository(
                                database = database,
                                ioDispatcher = dispatcher,
                                sourceProvider = { error("No source in this test") },
                                downloadedChapters = { 0 },
                            ),
                        clock = FixedClock,
                        defaultDispatcher = dispatcher,
                    )

                block(
                    Fixture(
                        database = database,
                        chapterRepository = ChapterRepository(database = database, ioDispatcher = dispatcher),
                        preferences = preferences,
                        viewModel = viewModel,
                    ),
                )
            }
        }

    private class Fixture(
        val database: TachiDatabase,
        val chapterRepository: ChapterRepository,
        val preferences: Preferences,
        val viewModel: UpdatesViewModel,
    ) {
        fun titles(): Set<String> {
            val sections = viewModel.state.value.sections

            return sections.flatMap { section -> section.items }.mapTo(mutableSetOf()) { item -> item.work.title }
        }

        suspend fun chapter(): ChapterRecord =
            requireNotNull(chapterRepository.getChapter(key = BLUE_KEY, chapterPath = "/b1"))

        fun work(
            path: String,
            title: String,
            kind: MediaKind = MediaKind.MANGA,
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
                status = 0,
                thumbnail_url = null,
                date_added = 0,
                chapter_flags = 0,
                viewer_flags = 0,
            )
        }

        suspend fun chapters(
            path: String,
            vararg chapters: ChapterRecord,
        ) {
            chapterRepository.saveChapters(key = WorkKey(sourceId = 1L, path = path), chapters = chapters.toList())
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
