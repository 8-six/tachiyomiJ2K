package eu.kanade.tachiyomi.feature.reader.novel.state

private const val PERCENT_MAX = 100L

/** Maps a character offset to the percent the reader shows, and a slider fraction back to an offset. */
internal object NovelProgress {
    fun percent(
        offset: Long,
        length: Int,
    ): Int =
        if (length <= 0) {
            0
        } else {
            (offset.coerceIn(minimumValue = 0L, maximumValue = length.toLong()) * PERCENT_MAX / length).toInt()
        }

    fun offsetOf(
        fraction: Float,
        length: Int,
    ): Long = (fraction.coerceIn(minimumValue = 0f, maximumValue = 1f) * length.coerceAtLeast(0)).toLong()
}
