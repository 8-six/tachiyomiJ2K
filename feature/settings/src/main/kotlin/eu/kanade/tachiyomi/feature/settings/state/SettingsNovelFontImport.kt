package eu.kanade.tachiyomi.feature.settings.state

/** The end of a font import; [font] is the copy the app keeps, and null when [status] is a problem. */
data class SettingsNovelFontImport(
    val status: SettingsNovelFontStatus,
    val font: SettingsNovelFont? = null,
)
