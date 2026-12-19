package eu.kanade.tachiyomi.feature.settings.state

/**
 * The list rows of Settings > Reader > Novel, with J2K's stored default of each. Sizes keep the stored units: text size
 * in sp, line height, paragraph spacing and indent in tenths, letter spacing in hundredths of an em, margins in dp.
 * [FONT] stores a name; here it holds the position of that name in [NOVEL_FONT_NAMES].
 */
enum class SettingsNovelChoice(
    val item: SettingsItem,
    val default: Int,
) {
    READING_MODE(SettingsNovelItems.readingMode, default = 0),
    THEME(SettingsNovelItems.theme, default = 0),
    FONT(SettingsNovelItems.font, default = 0),
    TEXT_SIZE(SettingsNovelItems.textSize, default = 18),
    LINE_HEIGHT(SettingsNovelItems.lineHeight, default = 15),
    LETTER_SPACING(SettingsNovelItems.letterSpacing, default = 0),
    ALIGNMENT(SettingsNovelItems.alignment, default = 0),
    PARAGRAPH_SPACING(SettingsNovelItems.paragraphSpacing, default = 8),
    PARAGRAPH_INDENT(SettingsNovelItems.paragraphIndent, default = 0),
    HORIZONTAL_MARGIN(SettingsNovelItems.horizontalMargin, default = 20),
    VERTICAL_MARGIN(SettingsNovelItems.verticalMargin, default = 16),
    AUTO_SCROLL_SPEED(SettingsNovelItems.autoScrollSpeed, default = 4),
}

/** The bundled fonts as the novel reader stores them in `novel_font`, in the page's order. */
val NOVEL_FONT_NAMES: List<String> = listOf("default", "serif", "monospace", "nunito")
