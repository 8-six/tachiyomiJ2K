package eu.kanade.tachiyomi.feature.settings.state

/** The switches of Settings > Reader > Novel, with J2K's default of each. */
enum class SettingsNovelToggle(
    val item: SettingsItem,
    val isOnByDefault: Boolean,
) {
    PAGE_ANIMATION(SettingsNovelItems.pageAnimation, isOnByDefault = true),
    KEEP_SCREEN_ON(SettingsNovelItems.keepScreenOn, isOnByDefault = true),
    HYPHENATION(SettingsNovelItems.hyphenation, isOnByDefault = true),
    BIONIC_READING(SettingsNovelItems.bionicReading, isOnByDefault = false),
    VOLUME_KEYS(SettingsNovelItems.volumeKeys, isOnByDefault = false),
    INVERT_VOLUME_KEYS(SettingsNovelItems.invertVolumeKeys, isOnByDefault = false),
}
