package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.feature.manga.state.FakeSuggestionSearch.Companion.suggestion
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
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

    @Test
    fun `nothing is searched before the row is shown`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                suggestionsViewModel()
                advanceUntilIdle()

                assertTrue(search.queries.isEmpty())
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
                        .map { item -> item.key.path },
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
                assertEquals(EntrySuggestionsViewModel.MAX_SUGGESTIONS, viewModel.state.value.items.size)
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
    fun `no results, a missing source or the setting keep the row hidden`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                val empty = suggestionsViewModel()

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

                assertEquals(EntrySuggestions.Status.HIDDEN, empty.state.value.status)
                assertEquals(EntrySuggestions.Status.HIDDEN, missing.state.value.status)
                assertEquals(EntrySuggestions.Status.HIDDEN, off.state.value.status)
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

                assertNull(viewModel.state.value.openedEntry)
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

    private fun EntryFixture.suggestionsViewModel(): EntrySuggestionsViewModel =
        EntrySuggestionsViewModel(key = key, search = search, editing = editing, preferences = preferences)
}
