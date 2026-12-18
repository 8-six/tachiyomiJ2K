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

    val bound: List<Preference<*>> = toggles.values + autoUpdate

    fun load(): SettingsBrowseState =
        SettingsBrowseState(
            toggles = toggles.mapValues { (_, preference) -> preference.get() },
            autoUpdateExtensions = autoUpdate.get(),
        )

    fun persist(event: SettingsEvent.BrowseRow) {
        when (event) {
            is SettingsEvent.BrowseToggleChanged -> toggles.getValue(event.toggle).set(event.isEnabled)
            is SettingsEvent.AutoUpdateExtensionsChanged -> autoUpdate.set(event.value)
        }
    }
}
