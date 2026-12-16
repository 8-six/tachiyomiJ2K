package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

private val ExtraSmallCorner = 4.dp
private val SmallCorner = 8.dp
private val MediumCorner = 12.dp
private val LargeCorner = 16.dp
private val ExtraLargeCorner = 28.dp

internal val TachiShapes = tachiShapes(ThemeCorners.ROUNDED)

internal fun tachiShapes(corners: ThemeCorners): Shapes {
    val scale = corners.scale

    return Shapes(
        extraSmall = RoundedCornerShape(ExtraSmallCorner * scale),
        small = RoundedCornerShape(SmallCorner * scale),
        medium = RoundedCornerShape(MediumCorner * scale),
        large = RoundedCornerShape(LargeCorner * scale),
        extraLarge = RoundedCornerShape(ExtraLargeCorner * scale),
    )
}
