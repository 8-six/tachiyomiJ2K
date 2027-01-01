package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size

// J2K caps the landscape zoom at twice the fit-screen scale, so a very tall screen does not blow the page up.
private const val MAX_LANDSCAPE_ZOOM = 2f

/**
 * How a page sits in its [viewer]: [content] is the size it is drawn at, and [start] the zoom it opens with, which is
 * also the smallest. [landscape] is J2K's `landscape_zoom`, where a wide page goes by itself once it is shown.
 */
internal data class PageFit(
    val viewer: Size,
    val content: Size,
    val start: PageZoom = PageZoom(scale = 1f, offset = Offset.Zero),
    val landscape: PageZoom? = null,
)

/**
 * The fit of an [image] of that many pixels. [bias] is the side a page wider than the viewer starts from: -1 left,
 * 0 center, 1 right. A page taller than the viewer starts at its top.
 */
internal fun pageFit(
    viewer: Size,
    image: Size,
    scale: PageScale,
    bias: Int,
    isLandscapeZoomed: Boolean,
): PageFit {
    if (viewer.minDimension <= 0f || image.minDimension <= 0f || scale == PageScale.STRETCH) {
        return PageFit(viewer = viewer, content = viewer)
    }

    val widthScale = viewer.width / image.width
    val heightScale = viewer.height / image.height
    val fit = minOf(a = widthScale, b = heightScale)

    val target =
        when (scale) {
            PageScale.FIT_SCREEN, PageScale.STRETCH -> fit
            PageScale.FIT_WIDTH -> widthScale
            PageScale.FIT_HEIGHT -> heightScale
            PageScale.ORIGINAL -> 1f
            PageScale.SMART_FIT -> if (image.height > image.width) widthScale else heightScale
        }

    val content = image * fit
    val isLandscape = isLandscapeZoomed && scale == PageScale.FIT_SCREEN && viewer.height > viewer.width

    val landscapeScale =
        if (isLandscape && image.width > image.height) minOf(a = heightScale / fit, b = MAX_LANDSCAPE_ZOOM) else 1f

    return PageFit(
        viewer = viewer,
        content = content,
        start = startingZoom(viewer = viewer, content = content, scale = target / fit, bias = bias),
        landscape =
            startingZoom(viewer = viewer, content = content, scale = landscapeScale, bias = bias)
                .takeIf { landscapeScale > 1f },
    )
}

private fun startingZoom(
    viewer: Size,
    content: Size,
    scale: Float,
    bias: Int,
): PageZoom {
    val room = panRoom(viewer = viewer, content = content, scale = scale)

    return PageZoom(scale = scale, offset = Offset(x = -bias * room.width, y = room.height))
}

// How far a page can be panned to each side of its center before its edge comes into the viewer.
private fun panRoom(
    viewer: Size,
    content: Size,
    scale: Float,
): Size =
    Size(
        width = ((content.width * scale - viewer.width) / 2f).coerceAtLeast(0f),
        height = ((content.height * scale - viewer.height) / 2f).coerceAtLeast(0f),
    )

/** The closest pan to [offset] that shows nothing past the page's edges at that [scale]. */
internal fun PageFit.insidePage(
    offset: Offset,
    scale: Float,
): Offset {
    val room = panRoom(viewer = viewer, content = content, scale = scale)

    return Offset(
        x = offset.x.coerceIn(minimumValue = -room.width, maximumValue = room.width),
        y = offset.y.coerceIn(minimumValue = -room.height, maximumValue = room.height),
    )
}
