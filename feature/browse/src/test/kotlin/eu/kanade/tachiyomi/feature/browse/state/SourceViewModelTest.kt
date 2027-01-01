package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.catalog.CatalogLoad
import eu.kanade.tachiyomi.domain.catalog.CatalogPage
import eu.kanade.tachiyomi.domain.catalog.CatalogSection
import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
class SourceViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `the first page of Popular loads and later pages follow until the source has no more`() =
        withViewModel { fixture, viewModel ->
            assertEquals(listOf("/popular-1-1", "/popular-1-2", "/popular-1-3"), viewModel.paths())

            repeat(times = 3) {
                viewModel.onEvent(SourceEvent.NextPageRequested)
                advanceUntilIdle()
            }

            assertEquals(9, viewModel.paths().size)
            assertTrue(viewModel.state.value.isEndOfList)
            assertEquals(listOf(1, 2, 3), fixture.source.calls.map { call -> call.page })
        }

    @Test
    fun `Latest opens when the route asks for it and a source without it opens Popular`() {
        withViewModel(isLatest = true) { _, viewModel ->
            assertEquals(CatalogSection.Latest, viewModel.state.value.section)
            assertEquals("/latest-1-1", viewModel.paths().first())
        }

        withViewModel(catalog = FakeSourceCatalog(hasLatest = false), isLatest = true) { _, viewModel ->
            assertEquals(CatalogSection.Popular, viewModel.state.value.section)
        }
    }

    @Test
    fun `a failed first page shows the error and retry loads it`() =
        withViewModel(catalog = FakeSourceCatalog().apply { failures = 1 }) { _, viewModel ->
            assertEquals(CatalogLoad.Failed(page = 1, message = "HTTP 503"), viewModel.state.value.load)
            assertTrue(viewModel.paths().isEmpty())

            viewModel.onEvent(SourceEvent.RetryRequested)
            advanceUntilIdle()

            assertEquals(CatalogLoad.Idle, viewModel.state.value.load)
            assertEquals(3, viewModel.paths().size)
        }

    @Test
    fun `a cloudflare failure carries its issue and the source's site`() =
        withViewModel(catalog = failingWith(CatalogWebIssue.CLOUDFLARE, failures = 1)) { _, viewModel ->
            val load = viewModel.state.value.load

            assertEquals(
                CatalogLoad.Failed(page = 1, message = "HTTP 503", webIssue = CatalogWebIssue.CLOUDFLARE),
                load,
            )
            assertEquals("https://mangadex.example", viewModel.state.value.webUrl)
        }

    @Test
    fun `coming back from the webview retries a failed page once`() =
        withViewModel(catalog = failingWith(CatalogWebIssue.LOGIN, failures = 2)) { fixture, viewModel ->
            viewModel.onEvent(SourceEvent.WebViewOpened)
            viewModel.onEvent(SourceEvent.Resumed)
            advanceUntilIdle()

            // The retry failed too; another resume without a new visit to the WebView leaves the error alone.
            assertEquals(2, fixture.source.calls.size)
            viewModel.onEvent(SourceEvent.Resumed)
            advanceUntilIdle()
            assertEquals(2, fixture.source.calls.size)

            viewModel.onEvent(SourceEvent.WebViewOpened)
            viewModel.onEvent(SourceEvent.Resumed)
            advanceUntilIdle()

            assertEquals(CatalogLoad.Idle, viewModel.state.value.load)
            assertEquals(3, viewModel.paths().size)
        }

    @Test
    fun `a resume without the webview or without an error loads nothing`() =
        withViewModel { fixture, viewModel ->
            viewModel.onEvent(SourceEvent.Resumed)
            viewModel.onEvent(SourceEvent.WebViewOpened)
            viewModel.onEvent(SourceEvent.Resumed)
            advanceUntilIdle()

            assertEquals(1, fixture.source.calls.size)
        }

    @Test
    fun `a failed later page keeps the results and retry loads that page`() =
        withViewModel { fixture, viewModel ->
            fixture.source.failures = 1
            viewModel.onEvent(SourceEvent.NextPageRequested)
            advanceUntilIdle()

            assertEquals(CatalogLoad.Failed(page = 2, message = "HTTP 503"), viewModel.state.value.load)
            assertEquals(3, viewModel.paths().size)

            viewModel.onEvent(SourceEvent.RetryRequested)
            advanceUntilIdle()

            assertEquals(6, viewModel.paths().size)
        }

    @Test
    fun `an empty first page ends the list`() =
        withViewModel(
            catalog =
                FakeSourceCatalog().apply {
                    pages = { _, _ -> CatalogPage(items = emptyList(), hasMore = false) }
                },
        ) { _, viewModel ->
            assertTrue(viewModel.state.value.isEndOfList)
            assertTrue(
                viewModel.state.value.entries
                    .isEmpty(),
            )
        }

    @Test
    fun `a new request cancels the page in flight so it never lands in the new list`() =
        withViewModel(catalog = FakeSourceCatalog().apply { blockedSection = CatalogSection.Latest }) {
            fixture,
            viewModel,
            ->
            viewModel.onEvent(SourceEvent.LatestSelected)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.load is CatalogLoad.Loading)

            viewModel.onEvent(SourceEvent.PopularSelected)
            fixture.source.gate.complete(Unit)
            advanceUntilIdle()

            assertEquals(CatalogSection.Popular, viewModel.state.value.section)
            assertTrue(viewModel.paths().all { path -> path.startsWith("/popular") })
        }

    @Test
    fun `a search runs with the source's filters as they are and is remembered`() =
        withViewModel { fixture, viewModel ->
            search(viewModel, "blue")

            val call = fixture.source.calls.last()

            assertEquals(CatalogSection.Search("blue"), call.section)
            assertEquals(FILTERS, call.filters)
            assertEquals("/search-blue-1-1", viewModel.paths().first())
            assertEquals(
                listOf("blue"),
                viewModel.state.value.history.recent
                    .map { entry -> entry.query },
            )
        }

    @Test
    fun `clearing the search goes back to the source's own list`() =
        withViewModel { _, viewModel ->
            search(viewModel, "blue")

            viewModel.onEvent(SourceEvent.SearchTextChanged(""))
            advanceUntilIdle()

            assertEquals(CatalogSection.Popular, viewModel.state.value.section)
            assertEquals("/popular-1-1", viewModel.paths().first())
        }

    @Test
    fun `changed filters run a search when the sheet closes and reset brings the defaults back`() =
        withViewModel { fixture, viewModel ->
            viewModel.onEvent(SourceEvent.FilterSheetOpened)
            viewModel.onEvent(SourceEvent.FilterChanged(SourceFilterPath(index = 1), COMPLETED.copy(isChecked = true)))
            viewModel.onEvent(SourceEvent.FiltersApplied)
            advanceUntilIdle()

            val changed = FILTERS.replaced(SourceFilterPath(index = 1), COMPLETED.copy(isChecked = true))

            assertNull(viewModel.state.value.draftFilters)
            assertEquals(CatalogSection.Search(""), viewModel.state.value.section)
            assertEquals(
                changed,
                fixture.source.calls
                    .last()
                    .filters,
            )

            viewModel.onEvent(SourceEvent.FilterSheetOpened)
            viewModel.onEvent(SourceEvent.FiltersReset)
            viewModel.onEvent(SourceEvent.FiltersApplied)
            advanceUntilIdle()

            assertEquals(CatalogSection.Popular, viewModel.state.value.section)
        }

    @Test
    fun `closing the sheet without a change loads nothing`() =
        withViewModel { fixture, viewModel ->
            val calls = fixture.source.calls.size

            viewModel.onEvent(SourceEvent.FilterSheetOpened)
            viewModel.onEvent(SourceEvent.FiltersApplied)
            advanceUntilIdle()

            assertEquals(calls, fixture.source.calls.size)
        }

    @Test
    fun `the saved searches row closes the sheet and shows the history`() =
        withViewModel { _, viewModel ->
            viewModel.onEvent(SourceEvent.FilterSheetOpened)
            viewModel.onEvent(SourceEvent.SaveSearchOpened)
            viewModel.onEvent(SourceEvent.SearchSaved(name = "Finished", isOnAllSources = false))
            advanceUntilIdle()
            viewModel.onEvent(SourceEvent.SavedSearchesOpened)

            assertEquals(null, viewModel.state.value.draftFilters)
            assertTrue(viewModel.state.value.isHistoryShown)
        }

    @Test
    fun `the saved searches row clears a search that ran`() =
        withViewModel { _, viewModel ->
            search(viewModel, "blue")
            val sets = viewModel.state.value.searchTextSets

            viewModel.onEvent(SourceEvent.SavedSearchesOpened)
            advanceUntilIdle()

            assertEquals("", viewModel.state.value.searchText)
            assertEquals(sets + 1, viewModel.state.value.searchTextSets)
            assertEquals(CatalogSection.Popular, viewModel.state.value.section)
            assertTrue(viewModel.state.value.isHistoryShown)
        }

    @Test
    fun `a saved search runs its query and filters`() =
        withViewModel { fixture, viewModel ->
            viewModel.onEvent(SourceEvent.FilterSheetOpened)
            viewModel.onEvent(SourceEvent.FilterChanged(SourceFilterPath(index = 1), COMPLETED.copy(isChecked = true)))
            viewModel.onEvent(SourceEvent.SaveSearchOpened)
            viewModel.onEvent(SourceEvent.SearchSaved(name = "Finished", isOnAllSources = false))
            viewModel.onEvent(SourceEvent.FiltersReset)
            viewModel.onEvent(SourceEvent.FiltersApplied)
            advanceUntilIdle()

            val saved =
                viewModel.state.value.history.saved
                    .single()

            viewModel.onEvent(SourceEvent.HistoryEntryClicked(saved))
            advanceUntilIdle()

            assertEquals("Finished", saved.name)
            assertEquals(
                COMPLETED.copy(isChecked = true),
                fixture.source.calls
                    .last()
                    .filters[1],
            )
            assertNull(viewModel.state.value.notice)
        }

    @Test
    fun `a search handed over by global search runs at once with its filters and is not remembered again`() =
        runTest(main.testDispatcher) {
            val catalog = FakeSourceCatalog(filters = FILTERS)

            SourceTestFixture(catalog = catalog, dispatcher = main.testDispatcher).use { fixture ->
                val search =
                    SearchHistoryEntry(
                        id = 0L,
                        query = "blue",
                        filters = listOf(SavedFilter.CheckBox(name = "Completed", isChecked = true)),
                        sourceId = FakeSourceCatalog.SOURCE_ID,
                    )
                val viewModel = fixture.viewModel(initialSearch = search)

                advanceUntilIdle()

                val call = fixture.source.calls.single()

                assertEquals(CatalogSection.Search("blue"), call.section)
                assertEquals(COMPLETED.copy(isChecked = true), call.filters[1])
                assertEquals("/search-blue-1-1", viewModel.paths().first())
                assertTrue(
                    viewModel.state.value.history.recent
                        .isEmpty(),
                )
            }
        }

    @Test
    fun `incognito mode remembers no search`() =
        withViewModel { fixture, viewModel ->
            fixture.preferences.incognitoExtensions().set(setOf(SourceTestFixture.PACKAGE))
            search(viewModel, "blue")

            assertTrue(
                viewModel.state.value.history.recent
                    .isEmpty(),
            )
        }

    @Test
    fun `a tapped result is stored outside the library before it opens`() =
        withViewModel { fixture, viewModel ->
            val item =
                viewModel.state.value.entries
                    .first()
                    .item

            viewModel.onEvent(SourceEvent.EntryClicked(item))
            advanceUntilIdle()

            val row =
                fixture.database.libraryQueries
                    .workByKey(source_id = item.key.sourceId, path = item.key.path)
                    .executeAsOne()

            assertEquals(item.key, viewModel.state.value.openedEntry)
            assertFalse(row.favorite)
            assertEquals(MediaKind.MANGA.name, row.kind)

            viewModel.onEvent(SourceEvent.EntryOpened)
            assertNull(viewModel.state.value.openedEntry)
        }

    @Test
    fun `a long press adds to the library and a second one asks before removing, with undo`() =
        withViewModel { _, viewModel ->
            val item =
                viewModel.state.value.entries
                    .first()
                    .item

            viewModel.onEvent(SourceEvent.EntryLongClicked(item))
            advanceUntilIdle()

            assertTrue(
                viewModel.state.value.entries
                    .first()
                    .isInLibrary,
            )
            assertEquals(SourceNotice.ADDED, viewModel.state.value.notice)

            viewModel.onEvent(SourceEvent.EntryLongClicked(item))
            assertEquals(item, viewModel.state.value.removal)

            viewModel.onEvent(SourceEvent.RemovalConfirmed)
            advanceUntilIdle()

            assertFalse(
                viewModel.state.value.entries
                    .first()
                    .isInLibrary,
            )
            assertEquals(SourceNotice.REMOVED, viewModel.state.value.notice)

            viewModel.onEvent(SourceEvent.RemovalUndone)
            advanceUntilIdle()

            assertTrue(
                viewModel.state.value.entries
                    .first()
                    .isInLibrary,
            )
        }

    @Test
    fun `a removal deletes the downloads only once undo is no longer offered`() =
        withViewModel { fixture, viewModel ->
            val item =
                viewModel.state.value.entries
                    .first()
                    .item
            val remove = {
                viewModel.onEvent(SourceEvent.EntryLongClicked(item))
                advanceUntilIdle()
                viewModel.onEvent(SourceEvent.EntryLongClicked(item))
                viewModel.onEvent(SourceEvent.RemovalConfirmed)
                advanceUntilIdle()
            }

            remove()
            assertEquals(emptyList<WorkKey>(), fixture.deletedDownloads)

            viewModel.onEvent(SourceEvent.RemovalUndone)
            viewModel.onEvent(SourceEvent.NoticeShown)
            advanceUntilIdle()
            assertEquals(emptyList<WorkKey>(), fixture.deletedDownloads)

            viewModel.onEvent(SourceEvent.EntryLongClicked(item))
            viewModel.onEvent(SourceEvent.RemovalConfirmed)
            advanceUntilIdle()
            viewModel.onEvent(SourceEvent.NoticeShown)

            assertEquals(listOf(item.key), fixture.deletedDownloads)
        }

    @Test
    fun `a work added again while undo shows keeps its downloads`() =
        withViewModel { fixture, viewModel ->
            val item =
                viewModel.state.value.entries
                    .first()
                    .item
            val press = {
                viewModel.onEvent(SourceEvent.EntryLongClicked(item))
                advanceUntilIdle()
            }

            press()
            press()
            viewModel.onEvent(SourceEvent.RemovalConfirmed)
            advanceUntilIdle()
            press()
            viewModel.onEvent(SourceEvent.NoticeShown)

            assertEquals(emptyList<WorkKey>(), fixture.deletedDownloads)
            assertTrue(
                viewModel.state.value.entries
                    .first()
                    .isInLibrary,
            )
        }

    @Test
    fun `a second removal settles the first and gives its own undo, as J2K`() =
        withViewModel { fixture, viewModel ->
            val (first, second) =
                viewModel.state.value.entries
                    .take(2)
                    .map { entry -> entry.item }

            listOf(first, second).forEach { item ->
                viewModel.onEvent(SourceEvent.EntryLongClicked(item))
                advanceUntilIdle()
                viewModel.onEvent(SourceEvent.EntryLongClicked(item))
                viewModel.onEvent(SourceEvent.RemovalConfirmed)
                advanceUntilIdle()
            }

            assertEquals(listOf(first.key), fixture.deletedDownloads)
            assertEquals(2, viewModel.state.value.removals)

            viewModel.onEvent(SourceEvent.RemovalUndone)
            viewModel.onEvent(SourceEvent.NoticeShown)
            advanceUntilIdle()

            assertEquals(listOf(first.key), fixture.deletedDownloads)
            assertEquals(
                listOf(false, true),
                viewModel.state.value.entries
                    .take(2)
                    .map { entry -> entry.isInLibrary },
            )
        }

    @Test
    fun `when the default category asks, the picked categories take the work`() =
        withViewModel { fixture, viewModel ->
            fixture.editing.createCategory(name = "Reading", kind = MediaKind.MANGA)
            fixture.preferences.defaultCategory().set(-1)
            val item =
                viewModel.state.value.entries
                    .first()
                    .item

            viewModel.onEvent(SourceEvent.EntryLongClicked(item))
            advanceUntilIdle()

            assertEquals(
                listOf("Reading"),
                viewModel.state.value.categoryPick
                    ?.names,
            )

            viewModel.onEvent(SourceEvent.CategoriesPicked(setOf("Reading", "Later")))
            advanceUntilIdle()

            assertNull(viewModel.state.value.categoryPick)
            assertTrue(
                viewModel.state.value.entries
                    .first()
                    .isInLibrary,
            )
        }

    @Test
    fun `library works can be left out of the results`() =
        withViewModel { fixture, viewModel ->
            viewModel.onEvent(
                SourceEvent.EntryLongClicked(
                    viewModel.state.value.entries
                        .first()
                        .item,
                ),
            )
            advanceUntilIdle()
            fixture.preferences.hideInLibraryItems().set(true)
            advanceUntilIdle()

            assertEquals(listOf("/popular-1-2", "/popular-1-3"), viewModel.paths())
        }

    @Test
    fun `a result whose title is in the library from another source gets the duplicate badge`() =
        withViewModel { fixture, viewModel ->
            fixture.addToLibrary(WorkKey(sourceId = OTHER_SOURCE_ID, path = "/elsewhere"), title = " Popular-1-2")
            fixture.preferences.showDuplicateInLibraryItems().set(true)
            advanceUntilIdle()

            assertEquals(
                listOf("/popular-1-2"),
                viewModel.state.value.duplicateKeys
                    .map { key -> key.path },
            )

            fixture.preferences.showDuplicateInLibraryItems().set(false)
            advanceUntilIdle()

            assertTrue(
                viewModel.state.value.duplicateKeys
                    .isEmpty(),
            )
        }

    @Test
    fun `a source shows its works as the library does until it gets a layout of its own`() =
        withViewModel { fixture, viewModel ->
            val preferences = fixture.preferences

            preferences.libraryLayout().set(SourceLayout.COMPACT.storedValue)
            advanceUntilIdle()
            assertEquals(SourceLayout.COMPACT, viewModel.state.value.display.layout)

            viewModel.onEvent(SourceEvent.LayoutPicked(SourceLayout.LIST))
            advanceUntilIdle()
            assertEquals(SourceLayout.LIST, viewModel.state.value.display.layout)

            viewModel.onEvent(SourceEvent.LayoutPicked(null))
            advanceUntilIdle()
            assertEquals(SourceLayout.COMPACT, viewModel.state.value.display.layout)
        }

    @Test
    fun `a layout picked for one source leaves the others alone`() =
        withViewModel { fixture, viewModel ->
            val preference = fixture.preferences.sourceLayouts()

            preference.set(encodeSourceLayouts(mapOf(OTHER_SOURCE_ID to SourceLayout.COMPACT)))
            viewModel.onEvent(SourceEvent.LayoutPicked(SourceLayout.LIST))

            val stored = decodeSourceLayouts(preference.get())

            assertEquals(SourceLayout.COMPACT, stored[OTHER_SOURCE_ID])
            assertEquals(2, stored.size)
        }

    @Test
    fun `a source that is not installed is unavailable and loads nothing`() =
        withViewModel(catalog = null) { _, viewModel ->
            assertTrue(viewModel.state.value.isUnavailable)
            assertFalse(viewModel.state.value.isOpening)
            assertNull(viewModel.state.value.catalog)
        }

    private fun TestScope.search(
        viewModel: SourceViewModel,
        query: String,
    ) {
        viewModel.onEvent(SourceEvent.SearchFocused)
        viewModel.onEvent(SourceEvent.SearchTextChanged(query))
        viewModel.onEvent(SourceEvent.SearchSubmitted)
        advanceUntilIdle()
    }

    private fun failingWith(
        issue: CatalogWebIssue,
        failures: Int,
    ): FakeSourceCatalog =
        FakeSourceCatalog().apply {
            this.failures = failures
            failureIssue = issue
        }

    private fun SourceViewModel.paths(): List<String> = state.value.entries.map { entry -> entry.item.key.path }

    private fun withViewModel(
        catalog: FakeSourceCatalog? = FakeSourceCatalog(filters = FILTERS),
        isLatest: Boolean = false,
        block: suspend TestScope.(SourceTestFixture, SourceViewModel) -> Unit,
    ) = runTest(main.testDispatcher) {
        SourceTestFixture(catalog = catalog, dispatcher = main.testDispatcher).use { fixture ->
            val viewModel = fixture.viewModel(isLatest = isLatest)

            advanceUntilIdle()
            block(fixture, viewModel)
        }
    }

    private companion object {
        const val OTHER_SOURCE_ID = 99L
        val COMPLETED = SourceFilter.CheckBox(name = "Completed")
        val FILTERS =
            listOf(
                SourceFilter.Header(name = "Status"),
                COMPLETED,
                SourceFilter.TriState(name = "Action"),
            )
    }
}
