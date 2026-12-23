package eu.kanade.tachiyomi.feature.settings.state

/** The two colors of the novel reader's custom theme, as ARGB with J2K's stored default of each. */
enum class SettingsNovelColor(
    val item: SettingsItem,
    val default: Int,
) {
    BACKGROUND(SettingsNovelItems.customBackground, default = -725_800),

    /** 0 is J2K's "Automatic": the text color follows the background. */
    TEXT(SettingsNovelItems.customText, default = 0),
}
