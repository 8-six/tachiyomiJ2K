package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.runtime.Immutable

/** A zoom of the long strip and its pan in screen pixels, where a zoom animation ends. */
@Immutable
data class StripZoomTarget(
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float,
)
