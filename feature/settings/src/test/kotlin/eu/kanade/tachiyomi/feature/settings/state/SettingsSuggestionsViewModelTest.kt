package eu.kanade.tachiyomi.feature.settings.state

import android.content.Context
import android.os.Looper
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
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
class SettingsSuggestionsViewModelTest {
    private lateinit var preferences: Preferences

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        val shared = context.getSharedPreferences("settings-suggestions-${System.nanoTime()}", Context.MODE_PRIVATE)

        preferences = Preferences(AndroidPreferenceStore(shared), PreferenceDefaults())
    }

    @Test
    fun `a fresh install shows j2k's suggestion defaults`() {
        val browse = viewModel().state.value.browse

        assertEquals(1, browse.value(SettingsBrowseChoice.MANGA_SUGGESTIONS))
        assertEquals(0, browse.value(SettingsBrowseChoice.MANGA_SUGGESTIONS_SOURCE))
        assertEquals(1, browse.value(SettingsBrowseChoice.PRECACHE_COVER_CHOICES))
        assertTrue(browse.isOn(SettingsBrowseToggle.SHOW_RELATED_MANGA))
    }

    @Test
    fun `the suggestion bindings use j2k's keys and defaults`() {
        with(preferences) {
            assertEquals("manga_suggestions", mangaSuggestions().key())
            assertEquals(1, mangaSuggestions().defaultValue())
            assertEquals("manga_suggestions_source", mangaSuggestionsSource().key())
            assertEquals(0, mangaSuggestionsSource().defaultValue())
            assertEquals("precache_cover_choices", precacheCoverChoices().key())
            assertEquals(1, precacheCoverChoices().defaultValue())
            assertEquals("manga_relations", mangaRelations().key())
            assertEquals(true, mangaRelations().defaultValue())
        }
    }

    @Test
    fun `suggestion events persist j2k's keys and restore puts the defaults back`() {
        val viewModel = viewModel()

        viewModel.onEvent(
            SettingsEvent.BrowseChoiceChanged(
                SettingsBrowseChoice.MANGA_SUGGESTIONS,
                0,
            ),
        )
        viewModel.onEvent(
            SettingsEvent.BrowseChoiceChanged(
                SettingsBrowseChoice.MANGA_SUGGESTIONS_SOURCE,
                1,
            ),
        )
        viewModel.onEvent(
            SettingsEvent.BrowseChoiceChanged(
                SettingsBrowseChoice.PRECACHE_COVER_CHOICES,
                2,
            ),
        )
        viewModel.onEvent(SettingsEvent.BrowseToggleChanged(SettingsBrowseToggle.SHOW_RELATED_MANGA, false))

        assertEquals(0, preferences.mangaSuggestions().get())
        assertEquals(1, preferences.mangaSuggestionsSource().get())
        assertEquals(2, preferences.precacheCoverChoices().get())
        assertFalse(preferences.mangaRelations().get())
        val browse = viewModel.state.value.browse
        val modifiedKeys = viewModel.state.value.modifiedKeys

        assertEquals(0, browse.value(SettingsBrowseChoice.MANGA_SUGGESTIONS))
        assertFalse(browse.isOn(SettingsBrowseToggle.SHOW_RELATED_MANGA))
        assertEquals(
            setOf(
                SettingsBrowseItems.showMangaSuggestions.key,
                SettingsBrowseItems.mangaSuggestionsSource.key,
                SettingsBrowseItems.precacheCoverChoices.key,
                SettingsBrowseItems.showRelatedManga.key,
            ),
            modifiedKeys,
        )

        viewModel.onEvent(SettingsEvent.RestoreDefault(SettingsBrowseItems.showMangaSuggestions.key))
        viewModel.onEvent(SettingsEvent.RestoreDefault(SettingsBrowseItems.mangaSuggestionsSource.key))
        viewModel.onEvent(SettingsEvent.RestoreDefault(SettingsBrowseItems.precacheCoverChoices.key))
        viewModel.onEvent(SettingsEvent.RestoreDefault(SettingsBrowseItems.showRelatedManga.key))

        assertEquals(1, preferences.mangaSuggestions().get())
        assertEquals(0, preferences.mangaSuggestionsSource().get())
        assertEquals(1, preferences.precacheCoverChoices().get())
        assertTrue(preferences.mangaRelations().get())
        val restoredKeys = viewModel.state.value.modifiedKeys

        assertTrue(restoredKeys.isEmpty())
    }

    @Test
    fun `suggestion preferences changed elsewhere reload the page`() {
        val viewModel = viewModel()

        preferences.mangaSuggestions().set(2)
        preferences.mangaRelations().set(false)
        shadowOf(Looper.getMainLooper()).idle()

        val browse = viewModel.state.value.browse

        assertEquals(2, browse.value(SettingsBrowseChoice.MANGA_SUGGESTIONS))
        assertFalse(browse.isOn(SettingsBrowseToggle.SHOW_RELATED_MANGA))
    }

    private fun viewModel() = SettingsViewModel(preferences, ShizukuInstallCheck { true })
}
