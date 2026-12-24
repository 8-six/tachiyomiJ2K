package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
class SourceCategorySettingsViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val preferences =
        Preferences(store = FakePreferenceStore(), defaults = PreferenceDefaults(isDynamicColorAvailable = false))

    @Test
    fun `the picker opens the manager while there is no category`() =
        runTest(main.testDispatcher) {
            val viewModel = viewModel()

            viewModel.openPicker()
            advanceUntilIdle()

            assertEquals(SourceCategoryPage.Manager, viewModel.state.value.page)
        }

    @Test
    fun `a category made in the manager is picked for the global search only`() =
        runTest(main.testDispatcher) {
            val viewModel = viewModel()

            viewModel.openManager()
            viewModel.onEvent(SourceCategoryEvent.NewClicked)
            viewModel.onEvent(SourceCategoryEvent.Named("Favorites"))
            viewModel.onEvent(SourceCategoryEvent.Saved)
            viewModel.openPicker()
            viewModel.onEvent(SourceCategoryEvent.Picked("Favorites"))
            advanceUntilIdle()

            assertEquals("Favorites", viewModel.activeCategory.value)
            assertEquals("Favorites", preferences.globalSearchSourceCategory().get())
            assertEquals("", preferences.browseSourceCategory().get())
            assertEquals(null, viewModel.state.value.page)
        }

    @Test
    fun `cancel goes back one step and closes only from the first page`() =
        runTest(main.testDispatcher) {
            preferences.sourceCategories().set("""{"Favorites":[1]}""")
            val viewModel = viewModel()
            val pages = mutableListOf<SourceCategoryPage?>()

            viewModel.openManager()
            viewModel.onEvent(SourceCategoryEvent.EditClicked("Favorites"))
            viewModel.onEvent(SourceCategoryEvent.DeleteClicked)
            repeat(4) {
                viewModel.onEvent(SourceCategoryEvent.Dismissed)
                advanceUntilIdle()
                pages += viewModel.state.value.page
            }

            val editing = SourceCategoryPage.Editing(name = "Favorites", memberIds = setOf(1L), isNew = false)

            assertEquals(listOf(editing, SourceCategoryPage.Manager, SourceCategoryPage.Picker, null), pages)
        }

    @Test
    fun `the label starts at the stored category`() =
        runTest(main.testDispatcher) {
            preferences.sourceCategories().set("""{"Favorites":[1]}""")
            preferences.globalSearchSourceCategory().set("Favorites")

            assertEquals("Favorites", viewModel().activeCategory.value)
        }

    private fun viewModel(): SourceCategorySettingsViewModel =
        SourceCategorySettingsViewModel(preferences = preferences, sources = FakeBrowseSources(listOf(MANGADEX)))
}
