package eu.kanade.tachiyomi.feature.browse.state

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.browse.SourceContentType
import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue
import kotlinx.coroutines.CompletableDeferred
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
class GlobalSearchViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `the sources of the enabled languages are asked and each row fills as its source answers`() =
        withViewModel(before = { fixture ->
            fixture.catalog(BATO).gate = CompletableDeferred()
        }) { fixture, viewModel ->
            assertEquals(listOf(MANGADEX.id, BATO.id), viewModel.rowIds())
            assertEquals(GlobalSearchRowStatus.Loading, viewModel.row(BATO).status)
            assertEquals(listOf("/blue-1", "/blue-2", "/blue-3"), viewModel.paths(MANGADEX))
            assertEquals(1, viewModel.state.value.pendingCount)
            assertTrue(fixture.catalog(LECTOR).calls.isEmpty())

            fixture.catalog(BATO).gate?.complete(Unit)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.isSearching)
            assertEquals(3, viewModel.paths(BATO).size)
        }

    @Test
    fun `pinned sources come first and Pinned only asks just them`() =
        withViewModel(before = { fixture -> fixture.preferences.pinnedCatalogues().set(setOf(BATO.id.toString())) }) {
            fixture,
            viewModel,
            ->
            assertEquals(listOf(BATO.id, MANGADEX.id), viewModel.rowIds())
            assertTrue(viewModel.row(BATO).isPinned)

            viewModel.onEvent(GlobalSearchEvent.PinnedOnlyToggled)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.isPinnedOnly)
            assertTrue(fixture.preferences.onlySearchPinned().get())
            assertEquals(listOf(BATO.id), viewModel.rowIds())
            assertEquals(1, fixture.catalog(MANGADEX).calls.size)
        }

    @Test
    fun `the source category asks its own sources, whatever is pinned`() =
        withViewModel(before = { fixture ->
            fixture.preferences.pinnedCatalogues().set(setOf(MANGADEX.id.toString()))
            fixture.preferences.onlySearchPinned().set(true)
            SourceCategories(fixture.preferences).save(mapOf("Fast" to setOf(BATO.id)))
        }) { fixture, viewModel ->
            assertEquals(listOf(MANGADEX.id), viewModel.rowIds())

            viewModel.onEvent(GlobalSearchEvent.Category(SourceCategoryEvent.Picked("Fast")))
            advanceUntilIdle()

            assertEquals(listOf(BATO.id), viewModel.rowIds())
            assertEquals("Fast", fixture.preferences.globalSearchSourceCategory().get())
            assertEquals("", fixture.preferences.browseSourceCategory().get())
        }

    @Test
    fun `an extension filter asks only that extension until it is cleared`() =
        withViewModel(extensionFilter = "pkg.${BATO.id}") { _, viewModel ->
            assertEquals(listOf(BATO.id), viewModel.rowIds())
            assertEquals("Bato", viewModel.state.value.extensionName)

            viewModel.onEvent(GlobalSearchEvent.ExtensionFilterCleared)
            advanceUntilIdle()

            assertEquals(setOf(MANGADEX.id, BATO.id), viewModel.rowIds().toSet())
            assertEquals(null, viewModel.state.value.extensionName)
        }

    @Test
    fun `an extension that is not installed leaves the search on every source`() =
        withViewModel(extensionFilter = "pkg.gone") { _, viewModel ->
            assertEquals(2, viewModel.rowIds().size)
            assertEquals(null, viewModel.state.value.extensionName)
        }

    @Test
    fun `a new query cancels the sources still asked and is remembered`() =
        withViewModel(before = { fixture ->
            fixture.catalog(BATO).gate = CompletableDeferred()
        }) { fixture, viewModel ->
            viewModel.onEvent(GlobalSearchEvent.SearchTextChanged("red"))
            viewModel.onEvent(GlobalSearchEvent.SearchSubmitted)
            advanceUntilIdle()
            fixture.catalog(BATO).gate?.complete(Unit)
            advanceUntilIdle()

            assertEquals("red", viewModel.state.value.query)
            assertEquals(listOf("/red-1", "/red-2", "/red-3"), viewModel.paths(BATO))
            assertEquals(listOf("blue", "red"), fixture.catalog(BATO).calls.map { call -> call.first })
            assertEquals(
                listOf("red"),
                viewModel.state.value.history.recent
                    .map { entry -> entry.query },
            )
        }

    @Test
    fun `the same query again asks no source`() =
        withViewModel { fixture, viewModel ->
            viewModel.onEvent(GlobalSearchEvent.SearchSubmitted)
            advanceUntilIdle()

            assertEquals(1, fixture.catalog(MANGADEX).calls.size)
        }

    @Test
    fun `incognito mode keeps a search out of the history`() =
        withViewModel(before = { fixture -> fixture.preferences.incognitoMode().set(true) }) { _, viewModel ->
            viewModel.onEvent(GlobalSearchEvent.SearchTextChanged("red"))
            viewModel.onEvent(GlobalSearchEvent.SearchSubmitted)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.history.isEmpty)
        }

    @Test
    fun `a source that fails shows its error and retry fills its row`() =
        withViewModel(before = { fixture -> fixture.catalog(MANGADEX).failures = 1 }) { _, viewModel ->
            assertEquals(GlobalSearchRowStatus.Failed("HTTP 503"), viewModel.row(MANGADEX).status)
            assertEquals(listOf(BATO.id, MANGADEX.id), viewModel.rowIds())

            viewModel.onEvent(GlobalSearchEvent.RetryRequested(MANGADEX.id))
            advanceUntilIdle()

            assertEquals(3, viewModel.paths(MANGADEX).size)
        }

    @Test
    fun `a failed web source keeps its site and the issue the webview can fix`() =
        withViewModel(before = { fixture -> fixture.failWithCloudflare(MANGADEX) }) { _, viewModel ->
            val row = viewModel.row(MANGADEX)

            assertEquals(SITE, row.webUrl)
            assertEquals(
                GlobalSearchRowStatus.Failed(message = "HTTP 503", webIssue = CatalogWebIssue.CLOUDFLARE),
                row.status,
            )
            assertNull(viewModel.row(BATO).webUrl)
        }

    @Test
    fun `coming back from the webview searches the failed source again once`() =
        withViewModel(before = { fixture -> fixture.failWithCloudflare(MANGADEX) }) { fixture, viewModel ->
            viewModel.onEvent(GlobalSearchEvent.WebViewOpened(MANGADEX.id))
            viewModel.onEvent(GlobalSearchEvent.Resumed)
            advanceUntilIdle()

            assertEquals(3, viewModel.paths(MANGADEX).size)
            assertEquals(2, fixture.catalog(MANGADEX).calls.size)
            assertEquals(1, fixture.catalog(BATO).calls.size)

            viewModel.onEvent(GlobalSearchEvent.Resumed)
            advanceUntilIdle()

            assertEquals(2, fixture.catalog(MANGADEX).calls.size)
        }

    @Test
    fun `showing the screen again without the webview retries nothing`() =
        withViewModel(before = { fixture -> fixture.failWithCloudflare(MANGADEX) }) { fixture, viewModel ->
            viewModel.onEvent(GlobalSearchEvent.Resumed)
            advanceUntilIdle()

            assertEquals(1, fixture.catalog(MANGADEX).calls.size)
            assertTrue(viewModel.row(MANGADEX).status is GlobalSearchRowStatus.Failed)
        }

    @Test
    fun `Has results hides the sources without covers and says so when none has any`() =
        withViewModel(before = { fixture -> fixture.catalog(MANGADEX).results = 0 }) { fixture, viewModel ->
            assertEquals(GlobalSearchRowStatus.Empty, viewModel.row(MANGADEX).status)
            assertEquals(2, viewModel.state.value.shownRows.size)

            viewModel.onEvent(GlobalSearchEvent.OnlyWithResultsToggled)
            advanceUntilIdle()

            assertTrue(fixture.preferences.onlySearchWithResults().get())
            assertEquals(
                listOf(BATO.id),
                viewModel.state.value.shownRows
                    .map { row -> row.source.id },
            )
            assertFalse(viewModel.state.value.isEmptyOfResults)

            fixture.catalog(BATO).results = 0
            viewModel.onEvent(GlobalSearchEvent.SearchTextChanged("red"))
            viewModel.onEvent(GlobalSearchEvent.SearchSubmitted)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.isEmptyOfResults)
        }

    @Test
    fun `the content type picks the sources asked when manga and novel sources are both enabled`() =
        withViewModel(sources = listOf(MANGADEX, ROYAL_ROAD)) { fixture, viewModel ->
            assertTrue(viewModel.state.value.isShowingContentTypeFilter)
            assertEquals(setOf(MANGADEX.id, ROYAL_ROAD.id), viewModel.rowIds().toSet())

            viewModel.onEvent(GlobalSearchEvent.ContentTypeSelected(SourceContentType.NOVEL))
            advanceUntilIdle()

            assertEquals(SourceContentType.NOVEL, viewModel.state.value.contentType)
            assertEquals(listOf(ROYAL_ROAD.id), viewModel.rowIds())
            assertEquals(1, fixture.catalog(MANGADEX).calls.size)
        }

    @Test
    fun `an empty query opens the history and asks no source`() =
        withViewModel(query = "") { fixture, viewModel ->
            assertTrue(viewModel.state.value.isHistoryOpen)
            assertTrue(
                viewModel.state.value.rows
                    .isEmpty(),
            )
            assertTrue(fixture.catalog(MANGADEX).calls.isEmpty())
        }

    @Test
    fun `a remembered search runs again with its filters`() =
        withViewModel(query = "") { fixture, viewModel ->
            val entry =
                SearchHistoryEntry(
                    id = 1L,
                    query = "",
                    filters = listOf(SavedFilter.CheckBox(name = "Completed", isChecked = true)),
                    sourceId = BATO.id,
                )

            viewModel.onEvent(GlobalSearchEvent.HistoryEntryClicked(entry))
            advanceUntilIdle()

            assertEquals(entry.filters, viewModel.state.value.request.filters)
            assertFalse(viewModel.state.value.isHistoryOpen)
            assertEquals(GlobalSearchRowStatus.Skipped, viewModel.row(MANGADEX).status)
            assertTrue(fixture.catalog(MANGADEX).calls.isEmpty())
        }

    @Test
    fun `a long press adds a cover to the library and a second one asks before removing, with undo`() =
        withViewModel { _, viewModel ->
            val item = viewModel.entries(MANGADEX).first().item

            viewModel.onEvent(GlobalSearchEvent.EntryLongClicked(item))
            advanceUntilIdle()

            assertTrue(viewModel.entries(MANGADEX).first().isInLibrary)
            assertEquals(SourceNotice.ADDED, viewModel.state.value.notice)

            viewModel.onEvent(GlobalSearchEvent.EntryLongClicked(item))
            assertEquals(item, viewModel.state.value.removal)

            viewModel.onEvent(GlobalSearchEvent.RemovalConfirmed)
            advanceUntilIdle()

            assertFalse(viewModel.entries(MANGADEX).first().isInLibrary)
            assertEquals(SourceNotice.REMOVED, viewModel.state.value.notice)

            viewModel.onEvent(GlobalSearchEvent.RemovalUndone)
            advanceUntilIdle()

            assertTrue(viewModel.entries(MANGADEX).first().isInLibrary)
        }

    @Test
    fun `a cover of another source with a library title gets the duplicate badge when the setting asks`() =
        withViewModel { fixture, viewModel ->
            viewModel.onEvent(GlobalSearchEvent.EntryLongClicked(viewModel.entries(MANGADEX).first().item))
            advanceUntilIdle()
            assertTrue(
                viewModel.state.value.duplicateKeys
                    .isEmpty(),
            )

            fixture.preferences.showDuplicateInLibraryItems().set(true)
            advanceUntilIdle()

            val batoFirst = viewModel.entries(BATO).first().item

            assertEquals(setOf(batoFirst.key), viewModel.state.value.duplicateKeys)
        }

    @Test
    fun `library works can be left out of the rows`() =
        withViewModel { fixture, viewModel ->
            viewModel.onEvent(GlobalSearchEvent.EntryLongClicked(viewModel.entries(MANGADEX).first().item))
            advanceUntilIdle()
            fixture.preferences.hideInLibraryItems().set(true)
            advanceUntilIdle()

            val shown =
                viewModel.state.value.shownRows
                    .single { row -> row.source.id == MANGADEX.id }
                    .status as GlobalSearchRowStatus.Results

            assertEquals(listOf("/blue-2", "/blue-3"), shown.entries.map { entry -> entry.item.key.path })
        }

    @Test
    fun `a tap stores the work and opens it once`() =
        withViewModel { _, viewModel ->
            val item = viewModel.entries(MANGADEX).first().item

            viewModel.onEvent(GlobalSearchEvent.EntryClicked(item))
            advanceUntilIdle()
            assertEquals(item.key, viewModel.state.value.openedEntry)

            viewModel.onEvent(GlobalSearchEvent.EntryOpened)
            assertNull(viewModel.state.value.openedEntry)
        }

    @Test
    fun `opening a source records it as the last used one`() =
        withViewModel { fixture, viewModel ->
            viewModel.onEvent(GlobalSearchEvent.SourceOpened(BATO.id))

            assertEquals(BATO.id, fixture.preferences.lastUsedCatalogueSource().get())
        }

    @Test
    fun `leaving the screen cancels the sources still asked`() =
        runTest(main.testDispatcher) {
            GlobalSearchTestFixture(sources = SOURCES, dispatcher = main.testDispatcher).use { fixture ->
                val gate = CompletableDeferred<Unit>()

                fixture.catalog(BATO).gate = gate
                val store = ViewModelStore()
                val viewModel =
                    ViewModelProvider.create(store, viewModelFactory { initializer { fixture.viewModel("blue") } })[
                        GlobalSearchViewModel::class,
                    ]

                advanceUntilIdle()
                store.clear()
                gate.complete(Unit)
                advanceUntilIdle()

                assertEquals(GlobalSearchRowStatus.Loading, viewModel.row(BATO).status)
            }
        }

    private fun withViewModel(
        sources: List<BrowseSource> = SOURCES,
        query: String = "blue",
        extensionFilter: String? = null,
        before: (GlobalSearchTestFixture) -> Unit = {},
        block: suspend TestScope.(GlobalSearchTestFixture, GlobalSearchViewModel) -> Unit,
    ) = runTest(main.testDispatcher) {
        GlobalSearchTestFixture(sources = sources, dispatcher = main.testDispatcher).use { fixture ->
            before(fixture)
            val viewModel = fixture.viewModel(query = query, extensionFilter = extensionFilter)

            advanceUntilIdle()
            block(fixture, viewModel)
        }
    }

    private fun GlobalSearchViewModel.rowIds(): List<Long> = state.value.rows.map { row -> row.source.id }

    private fun GlobalSearchViewModel.row(source: BrowseSource): GlobalSearchRow =
        state.value.rows.single { row -> row.source.id == source.id }

    private fun GlobalSearchViewModel.entries(source: BrowseSource) =
        (row(source).status as GlobalSearchRowStatus.Results).entries

    private fun GlobalSearchViewModel.paths(source: BrowseSource): List<String> =
        entries(source).map { entry -> entry.item.key.path }

    private fun GlobalSearchTestFixture.failWithCloudflare(source: BrowseSource) {
        catalog(source).apply {
            failures = 1
            failureIssue = CatalogWebIssue.CLOUDFLARE
            webUrl = SITE
        }
    }

    private companion object {
        const val SITE = "https://mangadex.example"
        val SOURCES = listOf(MANGADEX, BATO, LECTOR)
    }
}
