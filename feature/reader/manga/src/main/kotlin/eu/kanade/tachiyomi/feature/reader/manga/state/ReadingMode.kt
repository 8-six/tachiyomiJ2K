package eu.kanade.tachiyomi.feature.reader.manga.state

/**
 * J2K's `ReadingModeType`, stored in the low bits of a work's `viewer_flags` and in
 * `pref_default_reading_mode_key`.
 */
enum class ReadingMode(
    val flagValue: Int,
) {
    LEFT_TO_RIGHT(flagValue = 1),
    RIGHT_TO_LEFT(flagValue = 2),
    VERTICAL(flagValue = 3),
    WEBTOON(flagValue = 4),
    CONTINUOUS_VERTICAL(flagValue = 5),
    ;

    val isPaged: Boolean
        get() = this == LEFT_TO_RIGHT || this == RIGHT_TO_LEFT || this == VERTICAL

    companion object {
        const val MASK = 7

        fun fromFlag(flag: Int): ReadingMode? = entries.firstOrNull { mode -> mode.flagValue == flag and MASK }

        /** The work's own mode, else [defaultMode]; J2K opens an unknown value in the right to left pager. */
        fun resolve(
            viewerFlags: Int,
            defaultMode: Int,
        ): ReadingMode = fromFlag(viewerFlags) ?: fromFlag(defaultMode) ?: RIGHT_TO_LEFT

        fun withMode(
            viewerFlags: Int,
            mode: ReadingMode?,
        ): Int = viewerFlags and MASK.inv() or (mode?.flagValue ?: 0)
    }
}
