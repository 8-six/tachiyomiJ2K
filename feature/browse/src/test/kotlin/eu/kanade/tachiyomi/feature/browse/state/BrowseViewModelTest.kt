package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.browse.BrowseGrouping
import eu.kanade.tachiyomi.domain.browse.BrowseSection
import eu.kanade.tachiyomi.domain.browse.SourceContentType
import eu.kanade.tachiyomi.feature.browse.BrowseClock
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

@OptIn(ExperimentalCoroutinesApi::class)
class BrowseViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val mangaOnly = FakeBrowseSources(listOf(MANGADEX, BATO))

    @Test
    fun `the sources load into language sections`() =
        withViewModel(sources = FakeBrowseSources(listOf(MANGADEX, LECTOR, LOCAL))) { _, viewModel ->
            val state = viewModel.state.value

            assertFalse(state.isLoading)
            assertFalse(state.hasError)
            assertEquals(
                listOf(BrowseSection.Language("en"), BrowseSection.Language("other")),
                state.groups.map { it.section },
            )
            assertEquals(
                listOf(MANGADEX),
                state.groups
                    .first()
                    .rows
                    .map { it.source },
            )
            assertEquals(mapOf(MANGADEX.id to ICON), state.icons)
        }

    @Test
    fun `pinning writes the J2K key and adds the pinned section`() =
        withViewModel { preferences, viewModel ->
            viewModel.onEvent(BrowseEvent.PinToggled(MANGADEX.id))
            advanceUntilIdle()

            assertEquals(setOf("1"), preferences.pinnedCatalogues().get())
            assertEquals(
                BrowseSection.Pinned,
                viewModel.state.value.groups
                    .first()
                    .section,
            )
            assertTrue(
                viewModel.state.value.groups
                    .first()
                    .rows
                    .single()
                    .isPinned,
            )

            viewModel.onEvent(BrowseEvent.PinToggled(MANGADEX.id))
            advanceUntilIdle()

            assertEquals(emptySet<String>(), preferences.pinnedCatalogues().get())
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
            assertEquals(setOf("1:$NOW"), preferences.lastUsedSources().get())
            assertEquals(
                BrowseSection.LastUsed,
                viewModel.state.value.groups
                    .first()
                    .section,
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
    fun `the content type chips show only with manga and novel sources`() =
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

            assertEquals(BrowseGrouping.REPOSITORY, viewModel.state.value.grouping)
            assertEquals(
                listOf(
                    BrowseSection.Repository("https://other.example/index.min.json"),
                    BrowseSection.Repository("https://repo.example/index.min.json"),
                ),
                viewModel.state.value.groups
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

    private fun BrowseUiState.sourceIds(): List<Long> = groups.flatMap { group -> group.rows.map { it.source.id } }

    private fun withViewModel(
        sources: FakeBrowseSources = FakeBrowseSources(listOf(MANGADEX, BATO)),
        block: suspend TestScope.(Preferences, BrowseViewModel) -> Unit,
    ) = runTest(main.testDispatcher) {
        val preferences =
            Preferences(store = FakePreferenceStore(), defaults = PreferenceDefaults(isDynamicColorAvailable = false))

        preferences.enabledLanguages().set(setOf("en"))

        val viewModel =
            BrowseViewModel(
                preferences = preferences,
                sources = sources,
                icons = FakeBrowseSourceIcons(mapOf(MANGADEX.id to ICON)),
                clock = BrowseClock { NOW },
                defaultDispatcher = StandardTestDispatcher(testScheduler),
            )

        advanceUntilIdle()
        block(preferences, viewModel)
    }

    private companion object {
        const val NOW = 1_000L
        const val ICON = "https://repo.example/icon/mangadex.png"
        const val PACKAGE = "eu.kanade.tachiyomi.extension.en.mangadex"
    }
}
