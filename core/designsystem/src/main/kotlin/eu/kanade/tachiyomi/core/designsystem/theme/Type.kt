package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import eu.kanade.tachiyomi.core.designsystem.R

private const val REGULAR_WEIGHT = 400
private const val MEDIUM_WEIGHT = 500
private const val BOLD_WEIGHT = 700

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

// J2K draws with Material 3's own type scale: its TextAppearance.Material3 styles, size, weight, line height and letter
// spacing per role. Where one of its widgets uses another size, the component sets it: see the table in
// docs/references/j2k-typography.md.
internal val TachiTypography = Typography()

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

private fun TextStyle.withFamily(family: FontFamily) = copy(fontFamily = family)
