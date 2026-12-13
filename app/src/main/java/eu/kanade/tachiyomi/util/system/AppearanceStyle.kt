package eu.kanade.tachiyomi.util.system

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.android.material.navigation.NavigationBarView
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import uy.kohesive.injekt.injectLazy

// 8SIX -->

/**
 * Settings → Appearance: corner style, color contrast, font and navigation labels. The XML side is a set of theme
 * overlays applied over the chosen theme; Compose and the few views that draw their own corners read the same values.
 * Every default keeps the app's look from before these options.
 */
object AppearanceStyle {
    const val CORNERS_ROUNDED = 0
    const val CORNERS_MORE = 1
    const val CORNERS_SQUARE = 2

    const val CONTRAST_STANDARD = 0
    const val CONTRAST_MEDIUM = 1
    const val CONTRAST_HIGH = 2

    const val FONT_SYSTEM = 0
    const val FONT_ROUNDED = 1
    const val FONT_SERIF = 2

    const val LABELS_ALWAYS = 0
    const val LABELS_SELECTED = 1
    const val LABELS_NEVER = 2

    private val preferences: PreferencesHelper by injectLazy()

    /** Multiplies the app's own corner radii: 1 at Rounded, larger at More rounded, 0 at Square. */
    val cornerScale: Float
        get() =
            when (preferences.cornerStyle().get()) {
                CORNERS_MORE -> 1.5f
                CORNERS_SQUARE -> 0f
                else -> 1f
            }

    /** Theme overlays to apply after the theme itself, in order. Empty with every option at its default. */
    fun themeOverlays(): List<Int> =
        listOfNotNull(
            when (preferences.cornerStyle().get()) {
                CORNERS_MORE -> R.style.ThemeOverlay_Tachiyomi_Corners_More
                CORNERS_SQUARE -> R.style.ThemeOverlay_Tachiyomi_Corners_Square
                else -> null
            },
            when (preferences.colorContrast().get()) {
                CONTRAST_MEDIUM -> R.style.ThemeOverlay_Tachiyomi_Contrast_Medium
                CONTRAST_HIGH -> R.style.ThemeOverlay_Tachiyomi_Contrast_High
                else -> null
            },
            when (preferences.appFont().get()) {
                FONT_ROUNDED -> R.style.ThemeOverlay_Tachiyomi_Font_Rounded
                FONT_SERIF -> R.style.ThemeOverlay_Tachiyomi_Font_Serif
                else -> null
            },
        )

    val navLabelVisibility: Int
        get() =
            when (preferences.navLabels().get()) {
                LABELS_SELECTED -> NavigationBarView.LABEL_VISIBILITY_SELECTED
                LABELS_NEVER -> NavigationBarView.LABEL_VISIBILITY_UNLABELED
                else -> NavigationBarView.LABEL_VISIBILITY_LABELED
            }

    /** Corner sizes of the XML cards (`shapeAppearanceCornerSmall` and friends), scaled like the XML overlays. */
    fun composeShapes(): Shapes {
        val scale = cornerScale
        return Shapes(
            extraSmall = RoundedCornerShape((4 * scale).dp),
            small = RoundedCornerShape((8 * scale).dp),
            medium = RoundedCornerShape((8 * scale).dp),
            large = RoundedCornerShape((16 * scale).dp),
            extraLarge = RoundedCornerShape((28 * scale).dp),
        )
    }

    fun composeTypography(): Typography {
        val family =
            when (preferences.appFont().get()) {
                FONT_ROUNDED ->
                    FontFamily(
                        listOf(400, 500, 700).map { weight ->
                            Font(
                                R.font.nunito_variable,
                                FontWeight(weight),
                                variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
                            )
                        },
                    )
                FONT_SERIF -> FontFamily.Serif
                else -> return Typography()
            }

        fun TextStyle.withFont() = copy(fontFamily = family)
        val base = Typography()
        return Typography(
            displayLarge = base.displayLarge.withFont(),
            displayMedium = base.displayMedium.withFont(),
            displaySmall = base.displaySmall.withFont(),
            headlineLarge = base.headlineLarge.withFont(),
            headlineMedium = base.headlineMedium.withFont(),
            headlineSmall = base.headlineSmall.withFont(),
            titleLarge = base.titleLarge.withFont(),
            titleMedium = base.titleMedium.withFont(),
            titleSmall = base.titleSmall.withFont(),
            bodyLarge = base.bodyLarge.withFont(),
            bodyMedium = base.bodyMedium.withFont(),
            bodySmall = base.bodySmall.withFont(),
            labelLarge = base.labelLarge.withFont(),
            labelMedium = base.labelMedium.withFont(),
            labelSmall = base.labelSmall.withFont(),
        )
    }
}
// 8SIX <--
