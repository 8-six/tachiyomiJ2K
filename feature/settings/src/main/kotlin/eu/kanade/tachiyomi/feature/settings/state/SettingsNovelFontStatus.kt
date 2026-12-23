package eu.kanade.tachiyomi.feature.settings.state

/** What became of the last font file picked on the Reading page, shown under its row. */
enum class SettingsNovelFontStatus {
    IMPORTED,
    UNSUPPORTED_TYPE,
    NOT_A_FONT,
    TOO_LARGE,
    UNREADABLE,
}
