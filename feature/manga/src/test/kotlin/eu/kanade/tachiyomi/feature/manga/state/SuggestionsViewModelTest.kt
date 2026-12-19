package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.TrackingRepository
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
class SuggestionsViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val search = FakeSuggestionSearch()
    private val trackers = FakeTrackerSuggestions()
    private val cache = EntrySourceSuggestionsCache()

    @Test
    fun `the source's row comes first, then a row per tracker, each with its own works`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                search.results["Blue Period"] = listOf(suggestion("/a"))
                trackers.trackers += listOf(SuggestionTracker(id = 2, name = "AniList"), SuggestionTracker(1, "MAL"))
                trackers.recommended[2] = listOf(recommendation("Ao Haru Ride"))
                trackers.recommended[1] = listOf(recommendation("Honey and Clover", trackerId = 1))
                val viewModel = screenViewModel()

                advanceUntilIdle()
                val rows = viewModel.state.value.rows

                assertFalse(viewModel.state.value.isLoadingRows)
                assertEquals(listOf("Source A", "AniList", "MAL"), rows.map { row -> row.name })
                assertEquals(listOf(null, 2, 1), rows.map { row -> row.trackerId })
                assertTrue(rows.all { row -> row.status == SuggestionsRow.Status.LOADED })
                assertEquals(listOf("/a"), rows[0].items.paths())
                assertEquals(listOf("Ao Haru Ride"), rows[1].items.map { item -> item.title })
                assertEquals(listOf("Honey and Clover"), rows[2].items.map { item -> item.title })
            }
        }

    @Test
    fun `the source's row reuses what the details row found`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                cache.put(key, listOf(suggestion("/cached")))
                val viewModel = screenViewModel()

                advanceUntilIdle()

                assertTrue(search.queries.isEmpty())
                assertEquals(
                    listOf("/cached"),
                    viewModel.state.value.rows
                        .single()
                        .items
                        .paths(),
                )
            }
        }

    @Test
    fun `a failed tracker row offers a retry while the others show`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                trackers.trackers += SuggestionTracker(id = 2, name = "AniList")
                trackers.failing += 2
                val viewModel = screenViewModel(sourceName = null)

                advanceUntilIdle()

                assertEquals(
                    SuggestionsRow.Status.FAILED,
                    viewModel.state.value.rows
                        .single()
                        .status,
                )

                trackers.failing.clear()
                trackers.recommended[2] = listOf(recommendation("Ao Haru Ride"))
                viewModel.onEvent(SuggestionsEvent.RowRetried("tracker_2"))
                advanceUntilIdle()

                val row =
                    viewModel.state.value.rows
                        .single()

                assertEquals(SuggestionsRow.Status.LOADED, row.status)
                assertEquals(listOf("recommendations 2", "recommendations 2"), trackers.asked)
            }
        }

    @Test
    fun `without a source or trackers the screen says nothing was found`() =
        runTest(main.testDispatcher) {
            withFixture(this, sourceId = 0L) {
                val viewModel = screenViewModel()

                advanceUntilIdle()

                assertFalse(viewModel.state.value.isLoadingRows)
                assertTrue(
                    viewModel.state.value.rows
                        .isEmpty(),
                )
                assertTrue(search.queries.isEmpty())
            }
        }

    @Test
    fun `a row opens whole and closes again`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                search.results["Blue Period"] = listOf(suggestion("/a"))
                val viewModel = screenViewModel()

                advanceUntilIdle()
                viewModel.onEvent(SuggestionsEvent.RowOpened(SuggestionsRow.SOURCE_ROW_ID))
                advanceUntilIdle()

                assertEquals(
                    "Source A",
                    viewModel.state.value.openedRow
                        ?.name,
                )

                viewModel.onEvent(SuggestionsEvent.RowClosed)
                advanceUntilIdle()

                assertNull(viewModel.state.value.openedRow)
            }
        }

    @Test
    fun `a source's work opens its details, a tracker's entry searches its title`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                val viewModel = screenViewModel()

                viewModel.onEvent(SuggestionsEvent.Clicked(suggestion("/other")))
                viewModel.onEvent(SuggestionsEvent.Clicked(recommendation("Ao Haru Ride")))
                advanceUntilIdle()

                assertEquals(WorkKey(sourceId = 1L, path = "/other"), viewModel.state.value.openedEntry)
                assertEquals("Ao Haru Ride", viewModel.state.value.searchedTitle)
                assertEquals("Work /other", queries.workByKey(source_id = 1L, path = "/other").executeAsOne().title)

                viewModel.onEvent(SuggestionsEvent.EntryOpened)
                viewModel.onEvent(SuggestionsEvent.SearchOpened)
                advanceUntilIdle()

                assertNull(viewModel.state.value.openedEntry)
                assertNull(viewModel.state.value.searchedTitle)
            }
        }

    @Test
    fun `the rows' cards say which works the library holds`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                insertFavorite(path = "/a", title = "Kimi ni Todoke")
                search.results["Blue Period"] = listOf(suggestion("/a"), suggestion("/b"))
                val viewModel = screenViewModel()

                advanceUntilIdle()

                assertEquals(
                    listOf(true, false),
                    viewModel.state.value.rows
                        .single()
                        .items
                        .map { item -> item.isInLibrary },
                )
            }
        }

    private fun EntryFixture.screenViewModel(sourceName: String? = "Source A"): SuggestionsViewModel =
        SuggestionsViewModel(
            request = SuggestionsRequest(key = key, title = "Blue Period", sourceName = sourceName),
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
