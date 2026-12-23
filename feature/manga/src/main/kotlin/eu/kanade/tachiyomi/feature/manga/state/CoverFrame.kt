package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable
import kotlin.math.roundToInt

/** Width over height of every cover in the app. */
internal const val COVER_FRAME_RATIO = 2f / 3f
internal const val COVER_FRAME_MAX_ZOOM = 8f

// Rounding leaves less than this at an edge.
private const val EDGE = 0.5f
private const val CENTER = 0.5f

/**
 * What J2K's 2:3 frame shows of a [width] by [height] picture. At [zoom] 1 the frame holds as much as fits without an
 * empty edge. [left] and [top] are picture pixels, so the frame does not depend on its size on the screen.
 */
@Immutable
data class CoverFrame(
    val width: Int,
    val height: Int,
    val zoom: Float,
    val left: Float,
    val top: Float,
) {
    /** The picture pixels across the frame. */
    val shownWidth: Float
        get() = (height * COVER_FRAME_RATIO).coerceAtMost(width.toFloat()) / zoom

    val shownHeight: Float
        get() = shownWidth / COVER_FRAME_RATIO

    internal val maxLeft: Float
        get() = (width - shownWidth).coerceAtLeast(0f)

    internal val maxTop: Float
        get() = (height - shownHeight).coerceAtLeast(0f)

    val hasMoreLeft: Boolean
        get() = left > EDGE

    val hasMoreRight: Boolean
        get() = left < maxLeft - EDGE

    val hasMoreAbove: Boolean
        get() = top > EDGE

    val hasMoreBelow: Boolean
        get() = top < maxTop - EDGE
}

/** The middle of the picture, as J2K opens it. */
internal fun centeredFrame(
    width: Int,
    height: Int,
): CoverFrame {
    val whole = CoverFrame(width = width, height = height, zoom = 1f, left = 0f, top = 0f)

    return whole.copy(left = whole.maxLeft / 2, top = whole.maxTop / 2)
}

/** Moves over the picture by parts of what the frame shows: 1 is one whole frame to the right or down. */
internal fun CoverFrame.movedBy(
    x: Float = 0f,
    y: Float = 0f,
): CoverFrame = placedAt(left = left + x * shownWidth, top = top + y * shownHeight)

/** Zooms and keeps the picture under the point [x], [y] of the frame, each from 0 to 1, where it is. */
internal fun CoverFrame.zoomedBy(
    factor: Float,
    x: Float = CENTER,
    y: Float = CENTER,
): CoverFrame {
    val zoomed = copy(zoom = (zoom * factor).coerceIn(minimumValue = 1f, maximumValue = COVER_FRAME_MAX_ZOOM))

    return zoomed.placedAt(
        left = left + x * (shownWidth - zoomed.shownWidth),
        top = top + y * (shownHeight - zoomed.shownHeight),
    )
}

internal fun CoverFrame.crop(): CoverCrop {
    val cropLeft = left.roundToInt().coerceAtMost(width - 1)
    val cropTop = top.roundToInt().coerceAtMost(height - 1)

    return CoverCrop(
        left = cropLeft,
        top = cropTop,
        right = (left + shownWidth).roundToInt().coerceIn(minimumValue = cropLeft + 1, maximumValue = width),
        bottom = (top + shownHeight).roundToInt().coerceIn(minimumValue = cropTop + 1, maximumValue = height),
    )
}

private fun CoverFrame.placedAt(
    left: Float,
    top: Float,
): CoverFrame =
    copy(
        left = left.coerceIn(minimumValue = 0f, maximumValue = maxLeft),
        top = top.coerceIn(minimumValue = 0f, maximumValue = maxTop),
    )
