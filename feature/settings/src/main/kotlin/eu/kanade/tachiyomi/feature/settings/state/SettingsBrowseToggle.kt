package eu.kanade.tachiyomi.feature.settings.state

/** The switches of J2K's Settings > Browse, with J2K's default of each. Sources to search shows as two choices. */
enum class SettingsBrowseToggle(
    val item: SettingsItem,
    val isOnByDefault: Boolean,
) {
    HIDE_IN_LIBRARY(SettingsBrowseItems.hideInLibrary, isOnByDefault = false),
    SHOW_DUPLICATES(SettingsBrowseItems.showDuplicates, isOnByDefault = false),
    CHECK_EXTENSION_UPDATES(SettingsBrowseItems.checkExtensionUpdates, isOnByDefault = true),
    ONLY_SEARCH_PINNED(SettingsBrowseItems.onlySearchPinned, isOnByDefault = false),
    SHOW_RELATED_MANGA(SettingsBrowseItems.showRelatedManga, isOnByDefault = true),
    SHOW_SEARCH_HISTORY(SettingsBrowseItems.showSearchHistory, isOnByDefault = true),
    SKIP_PRE_MIGRATION(SettingsBrowseItems.skipPreMigration, isOnByDefault = false),
    SHOW_NSFW(SettingsBrowseItems.showNsfw, isOnByDefault = true),
}
