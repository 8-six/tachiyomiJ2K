package eu.kanade.tachiyomi.feature.reader.manga.state

import kotlin.math.max
import kotlin.math.min

// J2K caps the landscape zoom at twice the fit-screen scale, so a very tall screen does not blow the page up.
private const val MAX_LANDSCAPE_ZOOM = 2f

/** J2K's `landscape_zoom` target: the page zoom and horizontal pan that fill the viewer's height from one edge. */
internal data class LandscapeZoom(
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float = 0f,
)

/**
 * J2K's smart fit: a page taller than wide fills the viewer's width, starting at its top, and a wider one fills the
 * height, starting at [bias]. Null when fitting the screen already does that.
 */
internal fun smartFitZoom(
    viewerWidth: Float,
    viewerHeight: Float,
    imageWidth: Int,
    imageHeight: Int,
    bias: Int,
): LandscapeZoom? {
    val isMeasured = minOf(a = viewerWidth, b = viewerHeight) > 0f && minOf(a = imageWidth, b = imageHeight) > 0
    val widthScale = if (isMeasured) viewerWidth / imageWidth else 1f
    val heightScale = if (isMeasured) viewerHeight / imageHeight else 1f
    val fit = min(a = widthScale, b = heightScale)
    val isTall = imageHeight > imageWidth
    val scale = (if (isTall) widthScale else heightScale) / fit
    val overflowX = max(a = imageWidth * fit * scale - viewerWidth, b = 0f)
    val overflowY = max(a = imageHeight * fit * scale - viewerHeight, b = 0f)

    return LandscapeZoom(
        scale = scale,
        offsetX = if (isTall) 0f else -bias * overflowX / 2f,
        offsetY = if (isTall) overflowY / 2f else 0f,
    ).takeIf { scale > 1f }
}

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
