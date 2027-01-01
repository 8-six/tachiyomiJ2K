package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.ui.geometry.Offset

/** A zoom over the page drawn at fit-screen and its pan in pixels, positive to show the left and top edges. */
internal data class PageZoom(
    val scale: Float,
    val offset: Offset,
)
