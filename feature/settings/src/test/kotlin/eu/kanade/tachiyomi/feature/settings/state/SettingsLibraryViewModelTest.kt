package eu.kanade.tachiyomi.feature.settings.state

import android.content.Context
import android.os.Looper
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.DEVICE_CHARGING
import eu.kanade.tachiyomi.core.preferences.DEVICE_ONLY_ON_WIFI
import eu.kanade.tachiyomi.core.preferences.MANGA_HAS_UNREAD
import eu.kanade.tachiyomi.core.preferences.MANGA_NON_COMPLETED
import eu.kanade.tachiyomi.core.preferences.MANGA_NON_READ
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.PreferenceKeys
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class SettingsLibraryViewModelTest {
    private lateinit var preferences: Preferences

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        val shared = context.getSharedPreferences("settings-library-${System.nanoTime()}", Context.MODE_PRIVATE)

        preferences = Preferences(AndroidPreferenceStore(shared), PreferenceDefaults())
    }

    @Test
    fun `a fresh install shows j2k's library defaults and nothing changed`() {
        val viewModel = viewModel()
        val library = viewModel.state.value.library

        assertEquals(SettingsLibraryState(), library)
        assertEquals(24, library.updateInterval)
        assertEquals(setOf(DEVICE_ONLY_ON_WIFI), library.updateDeviceRestrictions)
        assertEquals(setOf(MANGA_HAS_UNREAD, MANGA_NON_COMPLETED, MANGA_NON_READ), library.updateEntryRestrictions)
        assertEquals(DEFAULT_CATEGORY_LAST_USED, library.defaultCategory)
        assertTrue(
            viewModel.state.value.modifiedKeys
                .isEmpty(),
        )
    }

    @Test
    fun `global update events persist j2k's keys and mark the rows`() {
        val viewModel = viewModel()

        viewModel.onEvent(SettingsEvent.UpdateIntervalChanged(0))
        viewModel.onEvent(SettingsEvent.UpdateDeviceRestrictionsChanged(setOf(DEVICE_CHARGING)))
        viewModel.onEvent(SettingsEvent.UpdateEntryRestrictionsChanged(emptySet()))
        viewModel.onEvent(SettingsEvent.RefreshCoversChanged(false))

        assertEquals(0, preferences.libraryUpdateInterval().get())
        assertEquals(setOf(DEVICE_CHARGING), preferences.libraryUpdateDeviceRestriction().get())
        assertEquals(emptySet<String>(), preferences.libraryUpdateMangaRestriction().get())
        assertFalse(preferences.refreshCoversToo().get())
        assertEquals(
            setOf(
                PreferenceKeys.LIBRARY_UPDATE_INTERVAL,
                SettingsItems.updateDeviceRestrictions.key,
                SettingsItems.updateEntryRestrictions.key,
                PreferenceKeys.REFRESH_COVERS_TOO,
            ),
            viewModel.state.value.modifiedKeys,
        )
    }

    @Test
    fun `a category is never both included and excluded`() {
        val viewModel = viewModel()

        viewModel.onEvent(SettingsEvent.UpdateCategoriesChanged(included = setOf("1", "2"), excluded = setOf("2")))

        assertEquals(setOf("1"), preferences.libraryUpdateCategories().get())
        assertEquals(setOf("2"), preferences.libraryUpdateCategoriesExclude().get())
        assertEquals(setOf("1"), viewModel.state.value.library.updateCategories)
    }

    @Test
    fun `only excluding a category still marks the categories row, and restoring clears both sets`() {
        val viewModel = viewModel()

        viewModel.onEvent(SettingsEvent.UpdateCategoriesChanged(included = emptySet(), excluded = setOf("3")))
        assertTrue(SettingsItems.updateCategories.key in viewModel.state.value.modifiedKeys)

        viewModel.onEvent(SettingsEvent.RestoreDefault(SettingsItems.updateCategories.key))

        assertEquals(emptySet<String>(), preferences.libraryUpdateCategoriesExclude().get())
        assertEquals(emptySet<String>(), viewModel.state.value.library.updateCategoriesExcluded)
        assertFalse(SettingsItems.updateCategories.key in viewModel.state.value.modifiedKeys)
    }

    @Test
    fun `general and category events persist j2k's keys`() {
        val viewModel = viewModel()

        viewModel.onEvent(SettingsEvent.RemoveArticlesChanged(true))
        viewModel.onEvent(SettingsEvent.ChapterNameFormatChanged(2))
        viewModel.onEvent(SettingsEvent.AutoRereadChanged(1))
        viewModel.onEvent(SettingsEvent.SmartScanlatorMergeChanged(false))
        viewModel.onEvent(SettingsEvent.MarkDuplicateReadChanged(setOf("new")))
        viewModel.onEvent(SettingsEvent.SubcategoryIncludedChanged(true))
        viewModel.onEvent(SettingsEvent.DefaultCategoryChanged(5))

        assertTrue(preferences.removeArticles().get())
        assertEquals(2, preferences.chapterNameFormat().get())
        assertEquals(1, preferences.autoReread().get())
        assertFalse(preferences.smartScanlatorMerge().get())
        assertEquals(setOf("new"), preferences.markDuplicateReadChapterAsRead().get())
        assertTrue(preferences.includeSubcategoryManga().get())
        assertEquals(5, preferences.defaultCategory().get())
    }

    @Test
    fun `turning search suggestions off drops the shown suggestion`() {
        preferences.showLibrarySearchSuggestions().set(true)
        preferences.librarySearchSuggestion().set("one piece")
        val viewModel = viewModel()

        viewModel.onEvent(SettingsEvent.SearchSuggestionsChanged(false))

        assertFalse(preferences.showLibrarySearchSuggestions().get())
        assertEquals("", preferences.librarySearchSuggestion().get())
    }

    @Test
    fun `categories load on request and survive a preference reload`() {
        val categories = listOf(SettingsLibraryCategory(id = 4, name = "Reading", isSubcategory = true))
        val viewModel = SettingsViewModel(preferences, ShizukuInstallCheck { true }) { categories }

        viewModel.onEvent(SettingsEvent.CategoriesRequested)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(categories, viewModel.state.value.library.categories)
        assertTrue(viewModel.state.value.library.hasSubcategories)

        preferences.removeArticles().set(true)
        shadowOf(Looper.getMainLooper()).idle()

        assertTrue(viewModel.state.value.library.isRemovingArticles)
        assertEquals(categories, viewModel.state.value.library.categories)
    }

    @Test
    fun `library rows are indexed under library with their group`() {
        val resources = RuntimeEnvironment.getApplication().resources
        val hit = settingsSearchIndex(resources).search("Device restrictions").first()

        assertEquals(SettingsSection.LIBRARY, hit.section)
        assertEquals(SettingsItems.updateDeviceRestrictions.key, hit.key)
        assertEquals(
            resources.getString(
                R.string.search_breadcrumb,
                resources.getString(R.string.library),
                resources.getString(R.string.global_updates),
            ),
            hit.breadcrumb,
        )
    }

    private fun viewModel() = SettingsViewModel(preferences, ShizukuInstallCheck { true })
}
