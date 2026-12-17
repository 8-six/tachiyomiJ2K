package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow

private const val SCRIM_BOTTOM_ALPHA = 0.85f
private const val SCRIM_MIDDLE_ALPHA = 0.5f
private const val SHADOW_ALPHA = 0.8f
private const val SHADOW_OFFSET_Y = 1f
private const val SHADOW_BLUR = 4f

/**
 * Colors for text drawn over a cover, as in the J2K compact grid: white text with a dark shadow on
 * a fade that is darkest at the bottom. They stay the same in light and dark themes because the
 * cover behind them can be any color.
 */
object TachiCoverOverlay {
    val Text = Color.White

    val TextShadow =
        Shadow(
            color = Color.Black.copy(alpha = SHADOW_ALPHA),
            offset = Offset(x = 0f, y = SHADOW_OFFSET_Y),
            blurRadius = SHADOW_BLUR,
        )

    val Scrim =
        Brush.verticalGradient(
            0f to Color.Transparent,
            0.5f to Color.Black.copy(alpha = SCRIM_MIDDLE_ALPHA),
            1f to Color.Black.copy(alpha = SCRIM_BOTTOM_ALPHA),
        )
}
