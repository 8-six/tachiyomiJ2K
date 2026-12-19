package eu.kanade.tachiyomi.feature.reader.novel.state

/**
 * The bundled fonts stored by name in `novel_font`; an unknown name, such as a removed imported font, reads as
 * [SYSTEM].
 */
enum class NovelFont(
    val preferenceValue: String,
) {
    SYSTEM("default"),
    SERIF("serif"),
    MONOSPACE("monospace"),
    NUNITO("nunito"),
    ;

    companion object {
        fun fromPreference(value: String): NovelFont =
            entries.firstOrNull { font -> font.preferenceValue == value } ?: SYSTEM
    }
}
