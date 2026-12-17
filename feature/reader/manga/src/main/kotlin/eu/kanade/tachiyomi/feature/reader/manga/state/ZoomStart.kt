package eu.kanade.tachiyomi.feature.reader.manga.state

/** `pref_zoom_start_key`: where a page larger than the screen starts, J2K's automatic following the reading side. */
enum class ZoomStart(
    val prefValue: Int,
) {
    AUTOMATIC(prefValue = 1),
    LEFT(prefValue = 2),
    RIGHT(prefValue = 3),
    CENTER(prefValue = 4),
    ;

    /** The side a page starts on: -1 left, 0 centered, 1 right. */
    fun bias(isRightToLeft: Boolean): Int =
        when (this) {
            AUTOMATIC -> if (isRightToLeft) 1 else -1
            LEFT -> -1
            RIGHT -> 1
            CENTER -> 0
        }

    companion object {
        fun fromPreference(value: Int): ZoomStart =
            entries.firstOrNull { start -> start.prefValue == value } ?: AUTOMATIC
    }
}
