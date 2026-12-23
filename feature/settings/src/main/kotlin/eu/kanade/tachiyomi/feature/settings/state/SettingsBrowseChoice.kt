package eu.kanade.tachiyomi.feature.settings.state

/** The list rows of Settings > Library > Suggestions, with J2K's stored default of each. */
enum class SettingsBrowseChoice(
    val item: SettingsItem,
    val default: Int,
) {
    /** 0 never, 1 over Wi-Fi only, 2 always. */
    MANGA_SUGGESTIONS(SettingsBrowseItems.showMangaSuggestions, default = 1),

    /** 0 the manga's source, 1 tracker recommendations. */
    MANGA_SUGGESTIONS_SOURCE(SettingsBrowseItems.mangaSuggestionsSource, default = 0),

    /** 0 never, 1 over Wi-Fi only, 2 always. */
    PRECACHE_COVER_CHOICES(SettingsBrowseItems.precacheCoverChoices, default = 1),
}
