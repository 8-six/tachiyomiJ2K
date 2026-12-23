package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.core.designsystem.R

private const val REGULAR_WEIGHT = 400
private const val MEDIUM_WEIGHT = 500
private const val BOLD_WEIGHT = 700
private val TightLetterSpacing = 0.1.sp

/** Nunito with its weight axis set: a variable font read without it draws at the axis default, extra light. */
val NunitoFontFamily by lazy {
    FontFamily(
        Font(
            R.font.nunito_variable,
            FontWeight(REGULAR_WEIGHT),
            variationSettings = FontVariation.Settings(FontVariation.weight(REGULAR_WEIGHT)),
        ),
        Font(
            R.font.nunito_variable,
            FontWeight(MEDIUM_WEIGHT),
            variationSettings = FontVariation.Settings(FontVariation.weight(MEDIUM_WEIGHT)),
        ),
        Font(
            R.font.nunito_variable,
            FontWeight(BOLD_WEIGHT),
            variationSettings = FontVariation.Settings(FontVariation.weight(BOLD_WEIGHT)),
        ),
    )
}

private val Material = Typography()

// J2K's text sizes: Material's scale makes every title and row taller than the app it replaces.
internal val TachiTypography =
    Material.copy(
        headlineLarge = Material.headlineLarge.sized(size = 28, line = 34),
        headlineMedium = Material.headlineMedium.sized(size = 24, line = 30),
        headlineSmall = Material.headlineSmall.sized(size = 20, line = 26),
        titleLarge = Material.titleLarge.sized(size = 20, line = 26),
        titleMedium = Material.titleMedium.sized(size = 15, line = 20),
        titleSmall = Material.titleSmall.sized(size = 13, line = 18),
        bodyLarge = Material.bodyLarge.sized(size = 15, line = 20),
        bodyMedium = Material.bodyMedium.sized(size = 14, line = 18),
        labelLarge = Material.labelLarge.sized(size = 13, line = 18),
    )

internal fun tachiTypography(font: ThemeFont): Typography =
    when (font) {
        ThemeFont.SYSTEM -> {
            TachiTypography
        }

        ThemeFont.ROUNDED -> {
            TachiTypography.withFamily(NunitoFontFamily)
        }

        ThemeFont.SERIF -> {
            TachiTypography.withFamily(FontFamily.Serif)
        }
    }

private fun Typography.withFamily(family: FontFamily) =
    Typography(
        displayLarge = displayLarge.withFamily(family),
        displayMedium = displayMedium.withFamily(family),
        displaySmall = displaySmall.withFamily(family),
        headlineLarge = headlineLarge.withFamily(family),
        headlineMedium = headlineMedium.withFamily(family),
        headlineSmall = headlineSmall.withFamily(family),
        titleLarge = titleLarge.withFamily(family),
        titleMedium = titleMedium.withFamily(family),
        titleSmall = titleSmall.withFamily(family),
        bodyLarge = bodyLarge.withFamily(family),
        bodyMedium = bodyMedium.withFamily(family),
        bodySmall = bodySmall.withFamily(family),
        labelLarge = labelLarge.withFamily(family),
        labelMedium = labelMedium.withFamily(family),
        labelSmall = labelSmall.withFamily(family),
    )

private fun TextStyle.sized(
    size: Int,
    line: Int,
) = copy(fontSize = size.sp, lineHeight = line.sp, letterSpacing = TightLetterSpacing)

private fun TextStyle.withFamily(family: FontFamily) = copy(fontFamily = family)
