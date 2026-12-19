package eu.kanade.tachiyomi.feature.reader.manga.state

import kotlin.math.min

// J2K caps the landscape zoom at twice the fit-screen scale, so a very tall screen does not blow the page up.
private const val MAX_LANDSCAPE_ZOOM = 2f

/** J2K's `landscape_zoom` target: the page zoom and horizontal pan that fill the viewer's height from one edge. */
internal data class LandscapeZoom(
    val scale: Float,
    val offsetX: Float,
)

/**
 * The zoom of a wide page in a portrait viewer, or null when it does not apply. [bias] is the zoom start side
 * (-1 left, 0 center, 1 right); the offset is positive to show the left edge, matching [PageZoomState.panBy].
 */
internal fun landscapeZoom(
    viewerWidth: Float,
    viewerHeight: Float,
    imageWidth: Int,
    imageHeight: Int,
    bias: Int,
): LandscapeZoom? {
    val isWidePageInTallViewer =
        viewerWidth > 0f && viewerHeight > viewerWidth && imageHeight > 0 && imageWidth > imageHeight
    val fitScale = if (isWidePageInTallViewer) min(a = viewerWidth / imageWidth, b = viewerHeight / imageHeight) else 0f
    val fillHeightScale = viewerHeight / imageHeight.coerceAtLeast(minimumValue = 1)
    val scale =
        if (isWidePageInTallViewer) min(a = fillHeightScale, b = fitScale * MAX_LANDSCAPE_ZOOM) / fitScale else 1f

    return if (scale > 1f) LandscapeZoom(scale = scale, offsetX = -bias * viewerWidth * (scale - 1f) / 2f) else null
}
