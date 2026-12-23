package eu.kanade.tachiyomi.feature.manga.state

/** A part of a picture in its pixels; [right] and [bottom] are outside it. */
data class CoverCrop(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
)
