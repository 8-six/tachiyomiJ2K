package eu.kanade.tachiyomi.core.novel.highlight

/** The highlight colors. A highlight stores the ordinal, so the palette can change without touching saved data. */
enum class NovelHighlightColor(
    val argb: Int,
) {
    YELLOW(0xFFFFD54F.toInt()),
    GREEN(0xFF81C784.toInt()),
    BLUE(0xFF64B5F6.toInt()),
    PINK(0xFFF06292.toInt()),
    ;

    companion object {
        /** The color stored as [index], or the first one for an unknown index. */
        fun fromIndex(index: Int): NovelHighlightColor = entries.getOrElse(index) { YELLOW }
    }
}
