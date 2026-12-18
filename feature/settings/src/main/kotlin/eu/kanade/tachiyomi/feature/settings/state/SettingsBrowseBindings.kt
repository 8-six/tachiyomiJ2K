package eu.kanade.tachiyomi.feature.settings.state

import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.Preferences

/** The preferences of the Browse page beside the installer, which [SettingsPreferenceBindings] binds itself. */
internal class SettingsBrowseBindings(
    preferences: Preferences,
) {
    private val toggles: Map<SettingsBrowseToggle, Preference<Boolean>> =
        with(preferences) {
            mapOf(
                SettingsBrowseToggle.HIDE_IN_LIBRARY to hideInLibraryItems(),
                SettingsBrowseToggle.SHOW_DUPLICATES to showDuplicateInLibraryItems(),
                SettingsBrowseToggle.CHECK_EXTENSION_UPDATES to automaticExtUpdates(),
                SettingsBrowseToggle.ONLY_SEARCH_PINNED to onlySearchPinned(),
                SettingsBrowseToggle.SHOW_SEARCH_HISTORY to showBrowseSearchHistory(),
                SettingsBrowseToggle.SHOW_NSFW to showNsfwSources(),
            )
        }

    private val autoUpdate = preferences.autoUpdateExtensions()
    private val searchHistory = preferences.browseSearchHistory()

    val bound: List<Preference<*>> = toggles.values + autoUpdate

    /** The history has no row of its own to restore, but its clear row shows only while it holds searches. */
    val watched: List<Preference<*>> = listOf(searchHistory)

    fun load(): SettingsBrowseState =
        SettingsBrowseState(
            toggles = toggles.mapValues { (_, preference) -> preference.get() },
            autoUpdateExtensions = autoUpdate.get(),
            hasSearchHistory = hasStoredSearches(searchHistory.get()),
        )

    fun persist(event: SettingsEvent.BrowseRow) {
        when (event) {
            is SettingsEvent.BrowseToggleChanged -> toggles.getValue(event.toggle).set(event.isEnabled)
            is SettingsEvent.AutoUpdateExtensionsChanged -> autoUpdate.set(event.value)
            SettingsEvent.SearchHistoryCleared -> searchHistory.delete()
        }
    }
}

/** The history is stored as a JSON list, `[]` once it is empty. */
internal fun hasStoredSearches(stored: String): Boolean = stored.isNotBlank() && stored.trim() != "[]"
