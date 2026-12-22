package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing

private const val PAGE_MILLIS = 300f
private const val FADE_OUT_MILLIS = 90f
private const val FADE_THROUGH_START_SCALE = 0.92f
private const val SLIDE_DP = 30f
private const val PREDICTIVE_SCALE_LOSS = 0.1f
private const val PREDICTIVE_FADE_START = 0.7f
private const val PREDICTIVE_CORNER_DP = 28f
private const val PREDICTIVE_CORNER_SPEED = 4f

internal const val PAGE_DURATION_MILLIS = 300

// J2K's Motion tokens.
private val Standard = CubicBezierEasing(a = 0.2f, b = 0f, c = 0f, d = 1f)
private val EmphasizedDecelerate = CubicBezierEasing(a = 0.05f, b = 0.7f, c = 0.1f, d = 1f)

/** Which way the pages move. */
internal enum class PageMotionKind {
    PUSH,
    POP,
    TAB,

    /** The back gesture: the page on top shrinks away from the one under it, which stays put. */
    PREDICTIVE,

    /** Screens that look like one page, such as the Recents modes, swap at once. */
    SWAP,
}

/** How one page is drawn at one moment; only layer properties, so nothing is laid out again. */
internal data class PageFrame(
    val alpha: Float = 1f,
    val translationDp: Float = 0f,
    val scale: Float = 1f,
    val cornerDp: Float = 0f,
)

/**
 * The frame of the page that enters or leaves at [fraction] of the motion, as J2K's `PageChangeHandler`:
 * shared axis X over 30 dp for a push or a pop and a fade through between tabs. The page that leaves is
 * gone before the one that enters shows, so two pages are never drawn over each other.
 */
internal fun pageFrame(
    kind: PageMotionKind,
    isEntering: Boolean,
    fraction: Float,
): PageFrame =
    when (kind) {
        PageMotionKind.PUSH -> sharedAxis(direction = 1f, isEntering = isEntering, fraction = fraction)
        PageMotionKind.POP -> sharedAxis(direction = -1f, isEntering = isEntering, fraction = fraction)
        PageMotionKind.TAB -> fadeThrough(isEntering = isEntering, fraction = fraction)
        PageMotionKind.PREDICTIVE -> predictive(isEntering = isEntering, fraction = fraction)
        PageMotionKind.SWAP -> PageFrame(alpha = if (isEntering) 1f else 0f)
    }

private fun sharedAxis(
    direction: Float,
    isEntering: Boolean,
    fraction: Float,
): PageFrame {
    val move = EmphasizedDecelerate.transform(fraction)

    return if (isEntering) {
        PageFrame(alpha = incomingAlpha(fraction), translationDp = direction * SLIDE_DP * (1f - move))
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

private fun predictive(
    isEntering: Boolean,
    fraction: Float,
): PageFrame {
    if (isEntering) return PageFrame()

    val fade = (fraction - PREDICTIVE_FADE_START) / (1f - PREDICTIVE_FADE_START)

    return PageFrame(
        alpha = 1f - LinearEasing.transform(fade.coerceIn(0f, 1f)),
        translationDp = SLIDE_DP * fraction,
        scale = 1f - PREDICTIVE_SCALE_LOSS * fraction,
        cornerDp = PREDICTIVE_CORNER_DP * (fraction * PREDICTIVE_CORNER_SPEED).coerceAtMost(1f),
    )
}

private fun outgoingAlpha(fraction: Float): Float = (1f - fraction * PAGE_MILLIS / FADE_OUT_MILLIS).coerceIn(0f, 1f)

private fun afterFadeOut(fraction: Float): Float =
    ((fraction * PAGE_MILLIS - FADE_OUT_MILLIS) / (PAGE_MILLIS - FADE_OUT_MILLIS)).coerceIn(0f, 1f)

private fun incomingAlpha(fraction: Float): Float = Standard.transform(afterFadeOut(fraction))
