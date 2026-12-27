package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.browse.BrowseSection
import eu.kanade.tachiyomi.domain.browse.SourceContentType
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

@OptIn(ExperimentalCoroutinesApi::class)
class BrowseViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val mangaOnly = FakeBrowseSources(listOf(MANGADEX, BATO))

    @Test
    fun `the sources load into one list`() =
        withViewModel(sources = FakeBrowseSources(listOf(MANGADEX, LECTOR, LOCAL))) { _, viewModel ->
            val state = viewModel.state.value

            assertFalse(state.isLoading)
            assertFalse(state.hasError)
            assertEquals(listOf(BrowseSection.All), state.others.map { it.section })
            assertEquals(setOf(MANGADEX.id, LOCAL.id), state.sourceIds().toSet())
            assertEquals(mapOf(MANGADEX.id to BrowseTestFixture.ICON), state.icons)
        }

    @Test
    fun `pinning writes the J2K key and moves the source to the top`() =
        withViewModel { preferences, viewModel ->
            viewModel.onEvent(BrowseEvent.PinToggled(MANGADEX.id))
            advanceUntilIdle()

            assertEquals(setOf("1"), preferences.pinnedCatalogues().get())
            assertEquals(
                listOf(MANGADEX.id),
                viewModel.state.value.pinned
                    .map { it.source.id },
            )
            assertEquals(listOf(BATO.id), viewModel.state.value.sourceIds())

            viewModel.onEvent(BrowseEvent.PinToggled(MANGADEX.id))
            advanceUntilIdle()

            assertEquals(emptySet<String>(), preferences.pinnedCatalogues().get())
            assertTrue(
                viewModel.state.value.pinned
                    .isEmpty(),
            )
        }

    @Test
    fun `a pinned source is asked for its covers once its row shows`() =
        withPinned { fixture, viewModel ->
            assertTrue(fixture.mangaDex.calls.isEmpty())

            viewModel.onEvent(BrowseEvent.ShelfShown(MANGADEX.id))
            advanceUntilIdle()

            assertEquals(3, viewModel.shelf().entries.size)

            viewModel.onEvent(BrowseEvent.ShelfShown(MANGADEX.id))
            viewModel.onEvent(BrowseEvent.Resumed)
            advanceUntilIdle()

            assertEquals(1, fixture.mangaDex.calls.size)
        }

    @Test
    fun `pulling the list asks the sources that were shown again`() =
        withPinned { fixture, viewModel ->
            viewModel.onEvent(BrowseEvent.ShelfShown(MANGADEX.id))
            advanceUntilIdle()
            viewModel.onEvent(BrowseEvent.ShelvesRefreshed)
            assertTrue(viewModel.state.value.isRefreshing)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.isRefreshing)
            assertEquals(2, fixture.mangaDex.calls.size)
            assertTrue(
                fixture.catalogs
                    .getValue(BATO.id)
                    .calls
                    .isEmpty(),
            )
        }

    @Test
    fun `a failed source is asked again by its retry and after a visit to its site`() =
        withPinned { fixture, viewModel ->
            fixture.mangaDex.failures = 2
            viewModel.onEvent(BrowseEvent.ShelfShown(MANGADEX.id))
            advanceUntilIdle()
            assertEquals("HTTP 503", viewModel.shelf().failure?.message)

            viewModel.onEvent(BrowseEvent.ShelfRetried(MANGADEX.id))
            advanceUntilIdle()
            assertEquals("HTTP 503", viewModel.shelf().failure?.message)

            viewModel.onEvent(BrowseEvent.ShelfWebViewOpened(MANGADEX.id))
            viewModel.onEvent(BrowseEvent.Resumed)
            advanceUntilIdle()
            assertNull(viewModel.shelf().failure)
            assertEquals(3, viewModel.shelf().entries.size)
        }

    @Test
    fun `a press opens a work and a long press moves it in and out of the library`() =
        withPinned { _, viewModel ->
            val send = { event: WorkEvent -> viewModel.onEvent(BrowseEvent.Works(event)) }

            viewModel.onEvent(BrowseEvent.ShelfShown(MANGADEX.id))
            advanceUntilIdle()

            val item =
                viewModel
                    .shelf()
                    .entries
                    .first()
                    .item

            send(WorkEvent.Clicked(item))
            advanceUntilIdle()
            assertEquals(item.key, viewModel.state.value.works.opened)
            send(WorkEvent.Opened)

            send(WorkEvent.LongClicked(item))
            advanceUntilIdle()
            assertEquals(SourceNotice.ADDED, viewModel.state.value.works.notice)
            assertTrue(viewModel.isFirstInLibrary())
            send(WorkEvent.NoticeShown)

            send(WorkEvent.LongClicked(item))
            advanceUntilIdle()
            assertEquals(item, viewModel.state.value.works.removal)
            send(WorkEvent.RemovalConfirmed)
            advanceUntilIdle()
            assertFalse(viewModel.isFirstInLibrary())

            send(WorkEvent.RemovalUndone)
            advanceUntilIdle()
            assertTrue(viewModel.isFirstInLibrary())
        }

    @Test
    fun `works in the library leave the covers when J2K hides them`() =
        withPinned { fixture, viewModel ->
            viewModel.onEvent(BrowseEvent.ShelfShown(MANGADEX.id))
            advanceUntilIdle()

            val item =
                viewModel
                    .shelf()
                    .entries
                    .first()
                    .item

            viewModel.onEvent(BrowseEvent.Works(WorkEvent.LongClicked(item)))
            advanceUntilIdle()
            fixture.preferences.hideInLibraryItems().set(true)
            advanceUntilIdle()

            assertEquals(2, viewModel.shelf().entries.size)
        }

    @Test
    fun `hiding a source removes it and undo brings it back`() =
        withViewModel { preferences, viewModel ->
            viewModel.onEvent(BrowseEvent.SourceHidden(BATO.id))
            advanceUntilIdle()

            assertEquals(setOf("2"), preferences.hiddenSources().get())
            assertFalse(
                viewModel.state.value
                    .sourceIds()
                    .contains(BATO.id),
            )

            viewModel.onEvent(BrowseEvent.SourceUnhidden(BATO.id))
            advanceUntilIdle()

            assertEquals(emptySet<String>(), preferences.hiddenSources().get())
            assertTrue(
                viewModel.state.value
                    .sourceIds()
                    .contains(BATO.id),
            )
        }

    @Test
    fun `opening a source records it as last used`() =
        withViewModel { preferences, viewModel ->
            viewModel.onEvent(BrowseEvent.SourceOpened(MANGADEX))
            advanceUntilIdle()

            assertEquals(MANGADEX.id, preferences.lastUsedCatalogueSource().get())
            assertEquals(setOf("1:${BrowseTestFixture.NOW}"), preferences.lastUsedSources().get())
            assertTrue(
                viewModel.state.value.others
                    .single()
                    .rows
                    .first()
                    .isLastUsed,
            )
        }

    @Test
    fun `incognito mode records nothing`() =
        withViewModel { preferences, viewModel ->
            preferences.incognitoMode().set(true)

            viewModel.onEvent(BrowseEvent.SourceOpened(MANGADEX))
            advanceUntilIdle()

            assertEquals(-1L, preferences.lastUsedCatalogueSource().get())
            assertEquals(emptySet<String>(), preferences.lastUsedSources().get())
        }

    @Test
    fun `an incognito extension records nothing`() =
        withViewModel(
            sources = FakeBrowseSources(listOf(MANGADEX, BATO), packages = mapOf(MANGADEX.id to PACKAGE)),
        ) { preferences, viewModel ->
            preferences.incognitoExtensions().set(setOf(PACKAGE))

            viewModel.onEvent(BrowseEvent.SourceOpened(MANGADEX))
            advanceUntilIdle()

            assertEquals(-1L, preferences.lastUsedCatalogueSource().get())

            viewModel.onEvent(BrowseEvent.SourceOpened(BATO))
            advanceUntilIdle()

            assertEquals(BATO.id, preferences.lastUsedCatalogueSource().get())
        }

    @Test
    fun `local updates only the last used source`() =
        withViewModel(sources = FakeBrowseSources(listOf(MANGADEX, LOCAL))) { preferences, viewModel ->
            viewModel.onEvent(BrowseEvent.SourceOpened(LOCAL))
            advanceUntilIdle()

            assertEquals(LOCAL.id, preferences.lastUsedCatalogueSource().get())
            assertEquals(emptySet<String>(), preferences.lastUsedSources().get())
        }

    @Test
    fun `the content types show only with manga and novel sources`() =
        withViewModel(sources = mangaOnly) { preferences, viewModel ->
            assertFalse(viewModel.state.value.isShowingContentTypeFilter)

            mangaOnly.list.value = listOf(MANGADEX, ROYAL_ROAD)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.isShowingContentTypeFilter)

            viewModel.onEvent(BrowseEvent.ContentTypeSelected(SourceContentType.NOVEL))
            advanceUntilIdle()

            assertEquals(SourceContentType.NOVEL.preferenceValue, preferences.sourceContentType().get())
            assertEquals(SourceContentType.NOVEL, viewModel.state.value.contentType)
            assertEquals(listOf(ROYAL_ROAD.id), viewModel.state.value.sourceIds())
        }

    @Test
    fun `the query filters sources by name`() =
        withViewModel { _, viewModel ->
            viewModel.onEvent(BrowseEvent.QueryChanged("bat"))
            advanceUntilIdle()

            assertEquals("bat", viewModel.state.value.query)
            assertEquals(listOf(BATO.id), viewModel.state.value.sourceIds())
        }

    @Test
    fun `grouping by repository is kept in memory`() =
        withViewModel { _, viewModel ->
            viewModel.onEvent(BrowseEvent.GroupingToggled)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.isGroupedByRepository)
            assertEquals(
                listOf(
                    BrowseSection.Repository("https://other.example/index.min.json"),
                    BrowseSection.Repository("https://repo.example/index.min.json"),
                ),
                viewModel.state.value.others
                    .map { it.section },
            )
        }

    @Test
    fun `a failed load shows the error and retry loads again`() =
        withViewModel(sources = FakeBrowseSources(listOf(MANGADEX), failures = 1)) { _, viewModel ->
            assertTrue(viewModel.state.value.hasError)

            viewModel.onEvent(BrowseEvent.Retried)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.hasError)
            assertEquals(listOf(MANGADEX.id), viewModel.state.value.sourceIds())
        }

    @Test
    fun `a new category is named, filled and then limits the list`() =
        withViewModel { preferences, viewModel ->
            val send = { event: SourceCategoryEvent -> viewModel.onEvent(BrowseEvent.Category(event)) }

            send(SourceCategoryEvent.PickerOpened)
            advanceUntilIdle()
            assertEquals(SourceCategoryPage.Manager, viewModel.state.value.category.page)

            send(SourceCategoryEvent.NewClicked)
            send(SourceCategoryEvent.Named(" Fast "))
            send(SourceCategoryEvent.MemberToggled(BATO.id))
            send(SourceCategoryEvent.Saved)
            send(SourceCategoryEvent.Picked("Fast"))
            advanceUntilIdle()

            assertEquals("Fast", preferences.browseSourceCategory().get())
            assertEquals("", preferences.globalSearchSourceCategory().get())
            assertEquals(listOf(BATO.id), viewModel.state.value.sourceIds())
            assertEquals("Fast", viewModel.state.value.category.active)
        }

    @Test
    fun `deleting the active category shows every source again`() =
        withViewModel { preferences, viewModel ->
            val send = { event: SourceCategoryEvent -> viewModel.onEvent(BrowseEvent.Category(event)) }

            SourceCategories(preferences).save(mapOf("Fast" to setOf(BATO.id)))
            preferences.browseSourceCategory().set("Fast")
            send(SourceCategoryEvent.EditClicked("Fast"))
            send(SourceCategoryEvent.DeleteClicked)
            advanceUntilIdle()
            assertEquals(SourceCategoryPage.Deleting("Fast"), viewModel.state.value.category.page)

            send(SourceCategoryEvent.DeleteConfirmed)
            advanceUntilIdle()

            assertEquals(
                2,
                viewModel.state.value
                    .sourceIds()
                    .size,
            )
            assertEquals("", viewModel.state.value.category.active)
        }

    @Test
    fun `a taken or blank category name goes nowhere`() =
        withViewModel { preferences, viewModel ->
            SourceCategories(preferences).save(mapOf("Fast" to setOf(BATO.id)))
            viewModel.onEvent(BrowseEvent.Category(SourceCategoryEvent.NewClicked))
            viewModel.onEvent(BrowseEvent.Category(SourceCategoryEvent.Named("Fast")))
            viewModel.onEvent(BrowseEvent.Category(SourceCategoryEvent.Named("  ")))
            advanceUntilIdle()

            assertEquals(SourceCategoryPage.Naming, viewModel.state.value.category.page)
        }

    private fun BrowseUiState.sourceIds(): List<Long> = others.flatMap { group -> group.rows.map { it.source.id } }

    private fun BrowseViewModel.shelf(): BrowseShelf =
        state.value.shelves
            .getValue(MANGADEX.id)

    private fun BrowseViewModel.isFirstInLibrary(): Boolean = shelf().entries.first().isInLibrary

    private fun withPinned(block: suspend TestScope.(BrowseTestFixture, BrowseViewModel) -> Unit) =
        withFixture(FakeBrowseSources(listOf(MANGADEX, BATO))) { fixture ->
            fixture.preferences.pinnedCatalogues().set(setOf(MANGADEX.id.toString()))

            val viewModel = fixture.viewModel()

            advanceUntilIdle()
            block(fixture, viewModel)
        }

    private fun withViewModel(
        sources: FakeBrowseSources = FakeBrowseSources(listOf(MANGADEX, BATO)),
        block: suspend TestScope.(Preferences, BrowseViewModel) -> Unit,
    ) = withFixture(sources) { fixture ->
        val viewModel = fixture.viewModel()

        advanceUntilIdle()
        block(fixture.preferences, viewModel)
    }

    private fun withFixture(
        sources: FakeBrowseSources,
        block: suspend TestScope.(BrowseTestFixture) -> Unit,
    ) = runTest(main.testDispatcher) {
        BrowseTestFixture(sources = sources, dispatcher = StandardTestDispatcher(testScheduler)).use { fixture ->
            fixture.preferences.enabledLanguages().set(setOf("en"))
            block(fixture)
        }
    }

    private companion object {
        const val PACKAGE = "eu.kanade.tachiyomi.extension.en.mangadex"
    }
}
