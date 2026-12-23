package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// WCAG 2 AA for body text.
private const val READABLE_CONTRAST = 4.5f

// The flare WCAG adds to both luminances, so black on black is 1:1.
private const val FLARE = 0.05f

/** The page and text colors of one novel reading theme. Reading themes ignore the app's color scheme. */
@Immutable
data class NovelPaper(
    val background: Color,
    val text: Color,
) {
    /** False when the text is hard to read on the page: the pickers warn about it and still let it be chosen. */
    val isReadable: Boolean
        get() = contrastRatio(first = background, second = text) >= READABLE_CONTRAST
}

/** WCAG 2 contrast of two opaque colors, from 1 (the same) to 21 (black and white). */
fun contrastRatio(
    first: Color,
    second: Color,
): Float {
    val lightest = maxOf(a = first.luminance(), b = second.luminance())
    val darkest = minOf(a = first.luminance(), b = second.luminance())

    return (lightest + FLARE) / (darkest + FLARE)
}
