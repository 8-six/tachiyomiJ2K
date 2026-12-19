package eu.kanade.tachiyomi.feature.settings.state

/** The switches of Settings > Downloads, with J2K's default of each. */
enum class SettingsDownloadToggle(
    val item: SettingsItem,
    val isOnByDefault: Boolean,
) {
    ONLY_OVER_WIFI(SettingsDownloadItems.onlyOverWifi, isOnByDefault = true),
    SAVE_AS_CBZ(SettingsDownloadItems.saveAsCbz, isOnByDefault = true),
    SPLIT_TALL_IMAGES(SettingsDownloadItems.splitTallImages, isOnByDefault = false),
    REMOVE_WHEN_MARKED_READ(SettingsDownloadItems.removeWhenMarkedRead, isOnByDefault = false),
    REMOVE_BOOKMARKED(SettingsDownloadItems.removeBookmarked, isOnByDefault = false),
    DOWNLOAD_NEW(SettingsDownloadItems.downloadNew, isOnByDefault = false),
}
