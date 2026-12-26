package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
// spacing per role. Where one of its widgets uses another size, the component sets it.
internal val TachiTypography = Typography()

/** The family [ThemeFont] draws with. */
fun ThemeFont.family(): FontFamily =
    when (this) {
        ThemeFont.SYSTEM -> FontFamily.Default
        ThemeFont.ROUNDED -> NunitoFontFamily
        ThemeFont.SERIF -> FontFamily.Serif
    }

internal fun tachiTypography(font: ThemeFont): Typography =
    if (font == ThemeFont.SYSTEM) TachiTypography else TachiTypography.withFamily(font.family())

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun Typography.withFamily(family: FontFamily) =
    copy(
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
        // What Material's own components draw a selected or active text with.
        displayLargeEmphasized = displayLargeEmphasized.withFamily(family),
        displayMediumEmphasized = displayMediumEmphasized.withFamily(family),
        displaySmallEmphasized = displaySmallEmphasized.withFamily(family),
        headlineLargeEmphasized = headlineLargeEmphasized.withFamily(family),
        headlineMediumEmphasized = headlineMediumEmphasized.withFamily(family),
        headlineSmallEmphasized = headlineSmallEmphasized.withFamily(family),
        titleLargeEmphasized = titleLargeEmphasized.withFamily(family),
        titleMediumEmphasized = titleMediumEmphasized.withFamily(family),
        titleSmallEmphasized = titleSmallEmphasized.withFamily(family),
        bodyLargeEmphasized = bodyLargeEmphasized.withFamily(family),
        bodyMediumEmphasized = bodyMediumEmphasized.withFamily(family),
        bodySmallEmphasized = bodySmallEmphasized.withFamily(family),
        labelLargeEmphasized = labelLargeEmphasized.withFamily(family),
        labelMediumEmphasized = labelMediumEmphasized.withFamily(family),
        labelSmallEmphasized = labelSmallEmphasized.withFamily(family),
    )

private fun TextStyle.withFamily(family: FontFamily) = copy(fontFamily = family)
