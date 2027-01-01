package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiAppearance
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens

/**
 * The outline of a [tachiCardRow] that a drag lifts, whose layer also holds the [margin] beside the card: without it
 * the shadow is that of the whole row.
 */
@Composable
@ReadOnlyComposable
fun liftedCardShape(margin: Dp = TachiTokens.CardMargin): Shape =
    LiftedCardShape(margin = margin, corner = CardInnerCorner * LocalTachiAppearance.current.corners.scale)

private data class LiftedCardShape(
    val margin: Dp,
    val corner: Dp,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline =
        with(density) {
            val edge = margin.toPx()
            val card = Rect(left = edge, top = CardGap.toPx(), right = size.width - edge, bottom = size.height)

            Outline.Rounded(RoundRect(rect = card, cornerRadius = CornerRadius(corner.toPx())))
        }
}
