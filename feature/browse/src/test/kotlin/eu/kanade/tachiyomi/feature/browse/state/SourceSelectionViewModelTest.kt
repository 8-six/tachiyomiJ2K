package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.ui.state.ToggleableState
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.core.ui.components.CategoryChange
import eu.kanade.tachiyomi.core.ui.components.CategoryPick
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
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
class SourceSelectionViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `a long press picks a result, and taps then pick others instead of opening them`() =
        withViewModel { _, viewModel ->
            val (first, second) = viewModel.items()

            viewModel.onEvent(SourceEvent.EntryLongClicked(first))
            viewModel.onEvent(SourceEvent.EntryClicked(second))
            advanceUntilIdle()

            assertEquals(setOf(first.key, second.key), viewModel.state.value.selection.keys)
            assertNull(viewModel.state.value.openedEntry)

            viewModel.onEvent(SourceEvent.EntryClicked(first))
            viewModel.onEvent(SourceEvent.EntryClicked(second))

            assertFalse(viewModel.state.value.isSelecting)
        }

    @Test
    fun `a long press during a selection picks everything from the last pick`() =
        withViewModel { _, viewModel ->
            val (first, _, third) = viewModel.items()

            viewModel.onEvent(SourceEvent.EntryLongClicked(third))
            viewModel.onEvent(SourceEvent.EntryLongClicked(first))

            assertEquals(viewModel.items().keys(), viewModel.state.value.selection.keys)
        }

    @Test
    fun `all results, the other ones and the ones outside the library can be picked at once`() =
        withViewModel { _, viewModel ->
            val (first, second, third) = viewModel.items()

            add(viewModel, first)
            viewModel.onEvent(SourceEvent.EntryLongClicked(first))
            viewModel.onEvent(SourceEvent.AllSelected)
            assertEquals(viewModel.items().keys(), viewModel.state.value.selection.keys)

            viewModel.onEvent(SourceEvent.EntryClicked(second))
            viewModel.onEvent(SourceEvent.SelectionInverted)
            assertEquals(setOf(second.key), viewModel.state.value.selection.keys)

            viewModel.onEvent(SourceEvent.NewSelected)
            assertEquals(setOf(second.key, third.key), viewModel.state.value.selection.keys)

            viewModel.onEvent(SourceEvent.SelectionCleared)
            assertFalse(viewModel.state.value.isSelecting)
        }

    @Test
    fun `another list starts without the picks of the one before`() =
        withViewModel { _, viewModel ->
            viewModel.onEvent(SourceEvent.EntryLongClicked(viewModel.items().first()))
            viewModel.onEvent(SourceEvent.LatestSelected)
            advanceUntilIdle()

            assertEquals(SourceSelection(), viewModel.state.value.selection)
        }

    @Test
    fun `the picks go into the library together and out of it after a question, with undo`() =
        withViewModel { _, viewModel ->
            val (first, second) = viewModel.items()

            add(viewModel, first, second)

            assertEquals(listOf(true, true, false), viewModel.libraryMarks())
            assertEquals(SourceNotice.ADDED, viewModel.state.value.notice)
            assertFalse(viewModel.state.value.isSelecting)

            viewModel.pick(first, second)
            viewModel.onEvent(SourceEvent.SelectionRemovalAsked)
            assertEquals(listOf(first, second), viewModel.state.value.removal)

            viewModel.onEvent(SourceEvent.RemovalConfirmed)
            advanceUntilIdle()

            assertEquals(listOf(false, false, false), viewModel.libraryMarks())
            assertEquals(SourceNotice.REMOVED, viewModel.state.value.notice)

            viewModel.onEvent(SourceEvent.RemovalUndone)
            advanceUntilIdle()

            assertEquals(listOf(true, true, false), viewModel.libraryMarks())
        }

    @Test
    fun `picks that differ add only the missing ones and remove only the others`() =
        withViewModel { _, viewModel ->
            val (first, second) = viewModel.items()

            add(viewModel, first)
            viewModel.pick(first, second)
            viewModel.onEvent(SourceEvent.SelectionRemovalAsked)
            assertEquals(listOf(first), viewModel.state.value.removal)

            viewModel.onEvent(SourceEvent.RemovalDismissed)
            viewModel.onEvent(SourceEvent.SelectionAdded)
            advanceUntilIdle()

            assertEquals(listOf(true, true, false), viewModel.libraryMarks())
        }

    @Test
    fun `a removal deletes the downloads only once undo is no longer offered`() =
        withViewModel { fixture, viewModel ->
            val item = viewModel.items().first()

            add(viewModel, item)
            remove(viewModel, item)
            assertEquals(emptyList<WorkKey>(), fixture.deletedDownloads)

            viewModel.onEvent(SourceEvent.RemovalUndone)
            viewModel.onEvent(SourceEvent.NoticeShown)
            advanceUntilIdle()
            assertEquals(emptyList<WorkKey>(), fixture.deletedDownloads)

            remove(viewModel, item)
            viewModel.onEvent(SourceEvent.NoticeShown)

            assertEquals(listOf(item.key), fixture.deletedDownloads)
        }

    @Test
    fun `a work added again while undo shows keeps its downloads, and the others lose theirs`() =
        withViewModel { fixture, viewModel ->
            val (first, second) = viewModel.items()

            add(viewModel, first, second)
            remove(viewModel, first, second)
            add(viewModel, first)
            viewModel.onEvent(SourceEvent.NoticeShown)

            assertEquals(listOf(second.key), fixture.deletedDownloads)
            assertEquals(listOf(true, false, false), viewModel.libraryMarks())
        }

    @Test
    fun `a second removal settles the first and gives its own undo, as J2K`() =
        withViewModel { fixture, viewModel ->
            val (first, second) = viewModel.items()

            add(viewModel, first, second)
            remove(viewModel, first)
            remove(viewModel, second)

            assertEquals(listOf(first.key), fixture.deletedDownloads)
            assertEquals(2, viewModel.state.value.removals)

            viewModel.onEvent(SourceEvent.RemovalUndone)
            viewModel.onEvent(SourceEvent.NoticeShown)
            advanceUntilIdle()

            assertEquals(listOf(first.key), fixture.deletedDownloads)
            assertEquals(listOf(false, true, false), viewModel.libraryMarks())
        }

    @Test
    fun `when the default category asks, the picked categories take the works`() =
        withViewModel { fixture, viewModel ->
            fixture.editing.createCategory(name = "Reading", kind = MediaKind.MANGA)
            fixture.preferences.defaultCategory().set(-1)
            val (first, second) = viewModel.items()

            add(viewModel, first, second)
            assertEquals(
                listOf(CategoryPick("Reading")),
                viewModel.state.value.categoryPick
                    ?.picks,
            )

            viewModel.onEvent(
                SourceEvent.CategoriesPicked(CategoryChange(added = setOf("Reading", "Later"), removed = emptySet())),
            )
            advanceUntilIdle()

            assertNull(viewModel.state.value.categoryPick)
            assertEquals(listOf(true, true, false), viewModel.libraryMarks())
            assertEquals(setOf("Reading", "Later"), fixture.categoriesOf(second.key))
        }

    @Test
    fun `the category sheet shows what the picks share and leaves untouched categories alone`() =
        withViewModel { fixture, viewModel ->
            listOf("Reading", "Later").forEach { name -> fixture.editing.createCategory(name, MediaKind.MANGA) }
            fixture.preferences.defaultCategory().set(0)
            val (first, second) = viewModel.items()

            add(viewModel, first, second)
            setCategories(viewModel, CategoryChange(added = setOf("Reading"), removed = emptySet()), first)
            assertEquals(SourceNotice.CATEGORIES_SET, viewModel.state.value.notice)

            viewModel.pick(first, second)
            viewModel.onEvent(SourceEvent.SelectionCategoriesOpened)
            advanceUntilIdle()

            assertEquals(
                mapOf("Reading" to ToggleableState.Indeterminate, "Later" to ToggleableState.Off),
                viewModel.state.value.categoryPick
                    ?.run { picks.associate { pick -> pick.name to pick.state } },
            )

            viewModel.onEvent(
                SourceEvent.CategoriesPicked(CategoryChange(added = setOf("Later"), removed = emptySet())),
            )
            advanceUntilIdle()

            assertEquals(setOf("Reading", "Later"), fixture.categoriesOf(first.key))
            assertEquals(setOf("Later"), fixture.categoriesOf(second.key))
        }

    @Test
    fun `a category given to works outside the library brings them in`() =
        withViewModel { fixture, viewModel ->
            val item = viewModel.items().last()

            fixture.editing.createCategory(name = "Later", kind = MediaKind.MANGA)
            setCategories(viewModel, CategoryChange(added = setOf("Later"), removed = emptySet()), item)

            assertEquals(listOf(false, false, true), viewModel.libraryMarks())
            assertEquals(SourceNotice.ADDED, viewModel.state.value.notice)
        }

    @Test
    fun `sharing hands over one address per pick and keeps the picks`() =
        withViewModel { _, viewModel ->
            val (first, second) = viewModel.items()

            viewModel.pick(first, second)
            viewModel.onEvent(SourceEvent.SelectionShared)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.hasWorkUrls)
            assertEquals(
                "https://mangadex.example${first.key.path}\nhttps://mangadex.example${second.key.path}",
                viewModel.state.value.shareText,
            )
            assertTrue(viewModel.state.value.isSelecting)

            viewModel.onEvent(SourceEvent.ShareHandled)
            assertNull(viewModel.state.value.shareText)
        }

    @Test
    fun `library works can be left out of the results`() =
        withViewModel { fixture, viewModel ->
            val (first, second, third) = viewModel.items()

            add(viewModel, first)
            fixture.preferences.hideInLibraryItems().set(true)
            advanceUntilIdle()

            assertEquals(listOf(second, third), viewModel.items())
        }

    private fun SourceViewModel.items(): List<CatalogItem> = state.value.entries.map { entry -> entry.item }

    private fun SourceViewModel.libraryMarks(): List<Boolean> = state.value.entries.map { entry -> entry.isInLibrary }

    private fun List<CatalogItem>.keys(): Set<WorkKey> = mapTo(mutableSetOf()) { item -> item.key }

    private fun SourceViewModel.pick(vararg items: CatalogItem) {
        onEvent(SourceEvent.EntryLongClicked(items.first()))
        items.drop(1).forEach { item -> onEvent(SourceEvent.EntryClicked(item)) }
    }

    private fun TestScope.add(
        viewModel: SourceViewModel,
        vararg items: CatalogItem,
    ) {
        viewModel.pick(*items)
        viewModel.onEvent(SourceEvent.SelectionAdded)
        advanceUntilIdle()
    }

    private fun TestScope.remove(
        viewModel: SourceViewModel,
        vararg items: CatalogItem,
    ) {
        viewModel.pick(*items)
        viewModel.onEvent(SourceEvent.SelectionRemovalAsked)
        viewModel.onEvent(SourceEvent.RemovalConfirmed)
        advanceUntilIdle()
    }

    private fun TestScope.setCategories(
        viewModel: SourceViewModel,
        change: CategoryChange,
        item: CatalogItem,
    ) {
        viewModel.pick(item)
        viewModel.onEvent(SourceEvent.SelectionCategoriesOpened)
        advanceUntilIdle()
        viewModel.onEvent(SourceEvent.CategoriesPicked(change))
        advanceUntilIdle()
    }

    private suspend fun SourceTestFixture.categoriesOf(key: WorkKey): Set<String> =
        categories.getWorkCategoryNames(key).toSet()

    private fun withViewModel(block: suspend TestScope.(SourceTestFixture, SourceViewModel) -> Unit) =
        runTest(main.testDispatcher) {
            SourceTestFixture(catalog = FakeSourceCatalog(), dispatcher = main.testDispatcher).use { fixture ->
                val viewModel = fixture.viewModel()

                advanceUntilIdle()
                block(fixture, viewModel)
            }
        }
}
