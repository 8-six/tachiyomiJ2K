package eu.kanade.tachiyomi.core.track.metadata

/**
 * What the user chose about the details taken from trackers, as far as the parsers need to know.
 *
 * [titleOrder] is the title styles to try, first to last; when none of them has a title, any title is used.
 * [minTagRank] is for AniList only: tags the community finds less relevant than this (0 to 100) are left out.
 * [isUsingComickLatestCover] is for ComicK only: use the cover of the latest volume instead of the cover of the series.
 */
data class MetadataOptions(
    val titleStyle: String = TITLE_AUTO,
    val titleOrder: List<String> = orderFor(titleStyle),
    val isHidingSpoilerTags: Boolean = true,
    val minTagRank: Int = DEFAULT_MIN_TAG_RANK,
    val isUsingComickLatestCover: Boolean = false,
) {
    companion object {
        const val TITLE_AUTO = "auto"
        const val TITLE_ENGLISH = "english"
        const val TITLE_ROMAJI = "romaji"
        const val TITLE_NATIVE = "native"

        const val DEFAULT_MIN_TAG_RANK = 50

        /** The order a single preferred style stands for: that style, then the others in a sensible order. */
        fun orderFor(style: String): List<String> =
            when (style) {
                TITLE_ROMAJI -> listOf(TITLE_ROMAJI, TITLE_ENGLISH, TITLE_NATIVE)
                TITLE_NATIVE -> listOf(TITLE_NATIVE, TITLE_ROMAJI, TITLE_ENGLISH)
                else -> listOf(TITLE_ENGLISH, TITLE_ROMAJI, TITLE_NATIVE)
            }
    }
}
