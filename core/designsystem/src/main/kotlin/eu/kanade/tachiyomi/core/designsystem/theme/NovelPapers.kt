package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

private const val LIGHT_LUMINANCE = 0.5f

object NovelPapers {
    val Light = NovelPaper(background = Color(0xFFFFFFFF), text = Color(0xFF1F1F1F))
    val Sepia = NovelPaper(background = Color(0xFFF4ECD8), text = Color(0xFF5B4636))
    val Dark = NovelPaper(background = Color(0xFF242424), text = Color(0xFFDADADA))
    val Black = NovelPaper(background = Color(0xFF000000), text = Color(0xFFCFCFCF))

    /** Backgrounds offered for the custom theme; the first one is J2K's `novel_custom_background` default. */
    val CustomBackgrounds: List<Color> =
        listOf(
            Color(0xFFF4ECD8),
            Color(0xFFFFFFFF),
            Color(0xFFE8F1E4),
            Color(0xFFE3ECF5),
            Color(0xFFF6E3E8),
            Color(0xFF3A3F44),
            Color(0xFF1B2A36),
            Color(0xFF000000),
        )

    /** Text colors offered for the custom theme, each readable on the backgrounds of matching lightness. */
    val CustomTexts: List<Color> =
        listOf(
            Color(0xFF1F1F1F),
            Color(0xFF5B4636),
            Color(0xFF1E3A5F),
            Color(0xFFDADADA),
            Color(0xFFF2E6C9),
            Color(0xFFB8D8B0),
        )

    /** The text color that keeps contrast on [background] when the custom theme has no text color. */
    fun textFor(background: Color): Color = if (background.luminance() > LIGHT_LUMINANCE) Light.text else Dark.text
}
