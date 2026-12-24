package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.TrackingRepository
import eu.kanade.tachiyomi.core.data.merge.MERGED_SOURCE_ID
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.feature.manga.state.FakeSuggestionSearch.Companion.suggestion
import eu.kanade.tachiyomi.feature.manga.state.FakeTrackerSuggestions.Companion.recommendation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
class EntrySuggestionsViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val search = FakeSuggestionSearch()
    private val trackers = FakeTrackerSuggestions()
    private val cache = EntrySourceSuggestionsCache()

    @Test
    fun `nothing is searched before the row is shown`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                suggestionsViewModel()
                advanceUntilIdle()

                assertTrue(search.queries.isEmpty())
                assertTrue(trackers.asked.isEmpty())
            }
        }

    @Test
    fun `the title and its words are searched once, without the work itself or repeats`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                search.results["Blue Period"] = listOf(suggestion("/blue"), suggestion("/a"))
                search.results["blue"] = listOf(suggestion("/a"), suggestion("/b"))
                val viewModel = suggestionsViewModel()

                viewModel.onEvent(EntrySuggestionsEvent.Shown("Blue Period"))
                viewModel.onEvent(EntrySuggestionsEvent.Shown("Blue Period"))
                advanceUntilIdle()

                assertEquals(listOf("Blue Period", "blue", "period"), search.queries)
                assertEquals(EntrySuggestions.Status.LOADED, viewModel.state.value.status)
                assertEquals(
                    listOf("/a", "/b"),
                    viewModel.state.value.items
                        .paths(),
                )
            }
        }

    @Test
    fun `the row stops at thirty works`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                search.results["Blue Period"] = (1..40).map { index -> suggestion("/$index") }
                val viewModel = suggestionsViewModel()

                viewModel.onEvent(EntrySuggestionsEvent.Shown("Blue Period"))
                advanceUntilIdle()

                assertEquals(listOf("Blue Period"), search.queries)
                assertEquals(EntrySuggestionsLoader.MAX_SUGGESTIONS, viewModel.state.value.items.size)
            }
        }

    @Test
    fun `a failed first search offers a retry, a later failure keeps what was found`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                search.failing += "Blue Period"
                val viewModel = suggestionsViewModel()

                viewModel.onEvent(EntrySuggestionsEvent.Shown("Blue Period"))
                advanceUntilIdle()

                assertEquals(EntrySuggestions.Status.FAILED, viewModel.state.value.status)
                assertEquals(listOf("Blue Period"), search.queries)

                search.failing.clear()
                search.failing += "blue"
                search.results["Blue Period"] = listOf(suggestion("/a"))
                viewModel.onEvent(EntrySuggestionsEvent.Retried("Blue Period"))
                advanceUntilIdle()

                assertEquals(EntrySuggestions.Status.LOADED, viewModel.state.value.status)
                assertEquals(listOf("Blue Period", "Blue Period", "blue"), search.queries)
            }
        }

    @Test
    fun `a search with no results keeps the row's room and the setting hides the row`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                val empty = suggestionsViewModel()

                advanceUntilIdle()
                assertEquals(EntrySuggestions.Status.PENDING, empty.state.value.status)
                empty.onEvent(EntrySuggestionsEvent.Shown("Blue Period"))
                advanceUntilIdle()
                search.isSourceMissing = true
                val missing = suggestionsViewModel()

                missing.onEvent(EntrySuggestionsEvent.Shown("Blue Period"))
                advanceUntilIdle()
                preferences.mangaSuggestions().set(0)
                val off = suggestionsViewModel()

                off.onEvent(EntrySuggestionsEvent.Shown("Blue Period"))
                advanceUntilIdle()

                assertEquals(EntrySuggestions.Status.EMPTY, empty.state.value.status)
                assertEquals(EntrySuggestions.Status.EMPTY, missing.state.value.status)
                assertEquals(EntrySuggestions.Status.HIDDEN, off.state.value.status)
                assertFalse(off.state.value.isRowEnabled)
                // Three keywords for the empty source, one for the missing one, none when turned off.
                assertEquals(4, search.queries.size)
            }
        }

    @Test
    fun `wi-fi only waits for an unmetered network, always searches on any`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                search.isUnmetered = false
                suggestionsViewModel().onEvent(EntrySuggestionsEvent.Shown("Blue Period"))
                advanceUntilIdle()

                assertTrue(search.queries.isEmpty())

                preferences.mangaSuggestions().set(2)
                suggestionsViewModel().onEvent(EntrySuggestionsEvent.Shown("Blue Period"))
                advanceUntilIdle()

                assertEquals(3, search.queries.size)
            }
        }

    @Test
    fun `a tapped suggestion is stored before it opens`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                val viewModel = suggestionsViewModel()
                val picked = suggestion("/other", sourceId = 1L)

                viewModel.onEvent(EntrySuggestionsEvent.Clicked(picked))
                advanceUntilIdle()

                assertEquals(WorkKey(sourceId = 1L, path = "/other"), viewModel.state.value.openedEntry)
                assertEquals(
                    "Work /other",
                    queries.workByKey(source_id = 1L, path = "/other").executeAsOne().title,
                )

                viewModel.onEvent(EntrySuggestionsEvent.EntryOpened)
                advanceUntilIdle()

                assertNull(viewModel.state.value.openedEntry)
            }
        }

    @Test
    fun `a tapped tracker entry searches every source for its title`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                val viewModel = suggestionsViewModel()

                viewModel.onEvent(EntrySuggestionsEvent.Clicked(recommendation("Ao Haru Ride")))
                advanceUntilIdle()

                assertEquals("Ao Haru Ride", viewModel.state.value.searchedTitle)
                assertNull(viewModel.state.value.openedEntry)

                viewModel.onEvent(EntrySuggestionsEvent.SearchOpened)
                advanceUntilIdle()

                assertNull(viewModel.state.value.searchedTitle)
            }
        }

    @Test
    fun `the trackers' recommendations fill the row when the setting picks them, else the source does`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                preferences.mangaSuggestionsSource().set(1)
                trackers.trackers += SuggestionTracker(id = 2, name = "AniList")
                trackers.recommended[2] = listOf(recommendation("Ao Haru Ride"), recommendation("Honey and Clover"))
                val fromTrackers = suggestionsViewModel()

                fromTrackers.onEvent(EntrySuggestionsEvent.Shown("Blue Period"))
                advanceUntilIdle()

                assertEquals(listOf("Ao Haru Ride", "Honey and Clover"), fromTrackers.state.value.titles())
                assertTrue(search.queries.isEmpty())

                trackers.recommended.clear()
                search.results["Blue Period"] = listOf(suggestion("/a"))
                val fallback = suggestionsViewModel()

                fallback.onEvent(EntrySuggestionsEvent.Shown("Blue Period"))
                advanceUntilIdle()

                assertEquals(
                    listOf("/a"),
                    fallback.state.value.items
                        .paths(),
                )
            }
        }

    @Test
    fun `related works load with the row, and their switch or a merged work leaves them out`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                trackers.related += recommendation("Blue Period Side", relation = WorkRelation.SIDE_STORY)
                val viewModel = suggestionsViewModel()

                viewModel.onEvent(EntrySuggestionsEvent.Shown("Blue Period"))
                advanceUntilIdle()

                assertEquals(
                    listOf(WorkRelation.SIDE_STORY),
                    viewModel.state.value.relations
                        .map { item -> item.relation },
                )

                preferences.mangaRelations().set(false)
                val off = suggestionsViewModel()

                off.onEvent(EntrySuggestionsEvent.Shown("Blue Period"))
                advanceUntilIdle()
                preferences.mangaRelations().set(true)
                val merged = suggestionsViewModel(WorkKey(sourceId = MERGED_SOURCE_ID, path = "/merged"))

                merged.onEvent(EntrySuggestionsEvent.Shown("Blue Period"))
                advanceUntilIdle()

                assertTrue(
                    off.state.value.relations
                        .isEmpty(),
                )
                assertTrue(
                    merged.state.value.relations
                        .isEmpty(),
                )
                assertFalse(merged.state.value.isRowToggleable)
                assertEquals(1, trackers.asked.count { asked -> asked == "relations" })
            }
        }

    @Test
    fun `a local work has no switch and no row, but keeps its related works`() =
        runTest(main.testDispatcher) {
            withFixture(this, sourceId = 0L) {
                trackers.related += recommendation("Blue Period Side", relation = WorkRelation.SIDE_STORY)
                val viewModel = suggestionsViewModel()

                viewModel.onEvent(EntrySuggestionsEvent.Shown("Blue Period"))
                advanceUntilIdle()

                assertFalse(viewModel.state.value.isRowToggleable)
                assertEquals(EntrySuggestions.Status.HIDDEN, viewModel.state.value.status)
                assertTrue(search.queries.isEmpty())
                assertEquals(1, viewModel.state.value.relations.size)
            }
        }

    @Test
    fun `the switch hides the row and saves the setting, and turning it on shows the row again`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                search.results["Blue Period"] = listOf(suggestion("/a"))
                val viewModel = suggestionsViewModel()

                viewModel.onEvent(EntrySuggestionsEvent.Shown("Blue Period"))
                advanceUntilIdle()
                viewModel.onEvent(EntrySuggestionsEvent.RowToggled(isEnabled = false))
                advanceUntilIdle()

                assertEquals(EntrySuggestions.Status.HIDDEN, viewModel.state.value.status)
                assertFalse(viewModel.state.value.isRowEnabled)
                assertEquals(0, preferences.mangaSuggestions().get())

                viewModel.onEvent(EntrySuggestionsEvent.RowToggled(isEnabled = true))
                advanceUntilIdle()

                assertEquals(EntrySuggestions.Status.LOADED, viewModel.state.value.status)
                assertEquals(1, preferences.mangaSuggestions().get())
                // The source's answer was kept, so it is not searched again.
                assertEquals(listOf("Blue Period", "blue", "period"), search.queries)
            }
        }

    @Test
    fun `cards say which works the library holds, by key or by a tracker entry's title`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                insertFavorite(path = "/a", title = "Kimi ni Todoke")
                search.results["Blue Period"] = listOf(suggestion("/a"), suggestion("/b"))
                trackers.related += recommendation("BLUE-PERIOD", relation = WorkRelation.ADAPTATION)
                trackers.related += recommendation("Ao Haru Ride", relation = WorkRelation.SEQUEL)
                val viewModel = suggestionsViewModel()

                viewModel.onEvent(EntrySuggestionsEvent.Shown("Blue Period"))
                advanceUntilIdle()

                assertEquals(
                    listOf(true, false),
                    viewModel.state.value.items
                        .map { item -> item.isInLibrary },
                )
                assertEquals(
                    listOf(true, false),
                    viewModel.state.value.relations
                        .map { item -> item.isInLibrary },
                )
            }
        }

    @Test
    fun `keywords are the title, then its distinct words without numbers or short ones`() {
        assertEquals(
            listOf("Re: Zero (Part 2)", "zero", "part"),
            suggestionKeywords("Re: Zero (Part 2)"),
        )
        assertEquals(listOf("A", "B"), suggestionKeywords("A", "B", " "))
    }

    private fun EntryFixture.suggestionsViewModel(workKey: WorkKey = key): EntrySuggestionsViewModel =
        EntrySuggestionsViewModel(
            key = workKey,
            loader =
                EntrySuggestionsLoader(
                    search = search,
                    trackers = trackers,
                    cache = cache,
                    preferences = preferences,
                ),
            editing = editing,
            libraryIndex =
                EntryLibraryIndexSource(
                    library = library,
                    tracking = TrackingRepository(database, dispatcher),
                ).index(),
        )
}

internal fun EntryFixture.insertFavorite(
    path: String,
    title: String,
) {
    queries.insertWork(
        source_id = key.sourceId,
        path = path,
        title = title,
        kind = MediaKind.MANGA.name,
        favorite = true,
        artist = null,
        author = null,
        description = null,
        status = 0L,
        thumbnail_url = null,
        date_added = 0L,
        chapter_flags = 0L,
        viewer_flags = 0L,
    )
}

internal fun List<EntrySuggestion>.paths(): List<String> =
    map { item -> (item.target as EntrySuggestionTarget.Work).key.path }

internal fun EntrySuggestions.titles(): List<String> = items.map { item -> item.title }
