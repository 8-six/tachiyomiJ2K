package eu.kanade.tachiyomi.feature.reader.novel.state

/** The text alignments, stored in `novel_alignment` by position, so the order is the stored format. */
enum class NovelTextAlign {
    LEFT,
    CENTER,
    RIGHT,
    JUSTIFY,
    ;

    val preferenceValue: Int
        get() = ordinal

    companion object {
        /** An unknown value reads as [LEFT]. */
        fun fromPreference(value: Int): NovelTextAlign = entries.getOrNull(value) ?: LEFT
    }
}
