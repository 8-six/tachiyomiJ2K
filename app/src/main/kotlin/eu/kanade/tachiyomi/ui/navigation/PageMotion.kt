package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.animation.core.CubicBezierEasing
import kotlin.math.pow

internal const val PAGE_MILLIS = 300f
internal const val FADE_OUT_MILLIS = 90f
internal const val FADE_THROUGH_START_SCALE = 0.92f
private const val SLIDE_DP = 30f
private const val DRAG_PACE = 0.5f
private const val DRAG_EASE = 0.6f
private const val DRAG_TOP_TRAVEL = 0.15f
private const val DRAG_UNDER_OFFSET = 0.2f
private const val DRAG_SHADOW = 0.33f

internal const val PAGE_DURATION_MILLIS = 300

// J2K's Motion tokens.
internal val Standard = CubicBezierEasing(a = 0.2f, b = 0f, c = 0f, d = 1f)
internal val EmphasizedDecelerate = CubicBezierEasing(a = 0.05f, b = 0.7f, c = 0.1f, d = 1f)

/** Which way the pages move. */
internal enum class PageMotionKind {
    PUSH,
    POP,
    TAB,

    /** The back gesture: the page on top slides off and fades as the one under it follows it in. */
    PREDICTIVE,
}

/**
 * The frame of the page that enters or leaves at [fraction] of the motion, as J2K's `PageChangeHandler`:
 * shared axis X over 30 dp for a push or a pop and a fade through between tabs. The page that leaves is
 * gone before the one that enters shows, so two pages are never drawn over each other. A back gesture moves them as
 * J2K's activity does under the finger, and [releasedAt] is where it was let go.
 */
internal fun pageFrame(
    kind: PageMotionKind,
    isEntering: Boolean,
    fraction: Float,
    releasedAt: Float? = null,
): PageFrame =
    when (kind) {
        PageMotionKind.PUSH -> sharedAxis(direction = 1f, isEntering = isEntering, fraction = fraction)
        PageMotionKind.POP -> sharedAxis(direction = -1f, isEntering = isEntering, fraction = fraction)
        PageMotionKind.TAB -> fadeThrough(isEntering = isEntering, fraction = fraction)
        PageMotionKind.PREDICTIVE -> gesture(isEntering = isEntering, fraction = fraction, releasedAt = releasedAt)
    }

private fun sharedAxis(
    direction: Float,
    isEntering: Boolean,
    fraction: Float,
): PageFrame {
    val move = EmphasizedDecelerate.transform(fraction)

    return if (isEntering) {
        PageFrame(alpha = incomingAlpha(fraction), translationDp = direction * SLIDE_DP * (1f - move) + 0f)
    } else {
        PageFrame(alpha = outgoingAlpha(fraction), translationDp = -direction * SLIDE_DP * move)
    }
}

private fun fadeThrough(
    isEntering: Boolean,
    fraction: Float,
): PageFrame {
    if (!isEntering) return PageFrame(alpha = outgoingAlpha(fraction))

    val grow = EmphasizedDecelerate.transform(afterFadeOut(fraction))

    return PageFrame(
        alpha = incomingAlpha(fraction),
        scale = FADE_THROUGH_START_SCALE + (1f - FADE_THROUGH_START_SCALE) * grow,
    )
}

// Below the point of release the gesture was cancelled, and the pages go back the way they came.
private fun gesture(
    isEntering: Boolean,
    fraction: Float,
    releasedAt: Float?,
): PageFrame =
    if (releasedAt == null || releasedAt >= 1f || fraction < releasedAt) {
        dragged(isEntering = isEntering, progress = fraction)
    } else {
        released(
            from = dragged(isEntering = isEntering, progress = releasedAt),
            isEntering = isEntering,
            fraction = (fraction - releasedAt) / (1f - releasedAt),
        )
    }

private fun dragged(
    isEntering: Boolean,
    progress: Float,
): PageFrame {
    val way = (progress * DRAG_PACE).pow(DRAG_EASE)
    val travel = way * DRAG_TOP_TRAVEL

    return if (isEntering) {
        PageFrame(alpha = way, translationWidths = travel - DRAG_UNDER_OFFSET)
    } else {
        PageFrame(alpha = 1f - way, translationWidths = travel, shadow = DRAG_SHADOW * (1f - way))
    }
}

private fun released(
    from: PageFrame,
    isEntering: Boolean,
    fraction: Float,
): PageFrame {
    val left = (1f - fraction) * (1f - fraction)

    return if (isEntering) {
        PageFrame(alpha = 1f - (1f - from.alpha) * left, translationWidths = from.translationWidths * left + 0f)
    } else {
        from.copy(alpha = from.alpha * left, translationDp = SLIDE_DP * (1f - left), shadow = from.shadow * left)
    }
}

private fun outgoingAlpha(fraction: Float): Float =
    1f - Standard.transform((fraction * PAGE_MILLIS / FADE_OUT_MILLIS).coerceAtMost(1f))

private fun afterFadeOut(fraction: Float): Float =
    ((fraction * PAGE_MILLIS - FADE_OUT_MILLIS) / (PAGE_MILLIS - FADE_OUT_MILLIS))
        .coerceIn(minimumValue = 0f, maximumValue = 1f)

private fun incomingAlpha(fraction: Float): Float = Standard.transform(afterFadeOut(fraction))
