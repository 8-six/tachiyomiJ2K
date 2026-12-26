package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val BaseExtraSmall = 4.dp
private val BaseSmall = 8.dp
private val BaseMedium = 16.dp
private val BaseLarge = 24.dp
private val BaseRowVertical = 12.dp
private val BaseGridGap = 8.dp

// A list row, with one line or two, is 56 dp at full size, 48 dp at the middle step and 40 dp at the smallest.
private val RowHeightFloor = 24.dp
private val RowHeightSpan = 32.dp
private val BaseItemVertical = 10.dp

// The space a control takes in a layout. A smaller control still answers a touch in
// 48 dp: Compose widens the touch area of anything clickable.
private val ControlFloor = 24.dp
private val ControlSpan = 24.dp

@Immutable
data class TachiSpacing(
    val extraSmall: Dp,
    val small: Dp,
    val medium: Dp,
    val large: Dp,
    val rowVertical: Dp,
    val gridGap: Dp,
    val rowHeight: Dp,
    val itemVertical: Dp,
    val control: Dp,
    /** How far the density in use is from the app's default one. */
    val fromDefault: Float = 1f,
) {
    companion object {
        fun forDensity(density: ThemeDensity): TachiSpacing {
            val scale = density.scale

            return TachiSpacing(
                extraSmall = BaseExtraSmall * scale,
                small = BaseSmall * scale,
                medium = BaseMedium * scale,
                large = BaseLarge * scale,
                rowVertical = BaseRowVertical * scale,
                gridGap = BaseGridGap * scale,
                rowHeight = RowHeightFloor + RowHeightSpan * scale,
                itemVertical = BaseItemVertical * scale,
                control = ControlFloor + ControlSpan * scale,
                fromDefault = scale / ThemeDensity.COMFORTABLE.scale,
            )
        }
    }
}

/** [size], as a screen draws it at the app's default density, at the density in use. */
fun TachiSpacing.scaled(size: Dp): Dp = size * fromDefault

val LocalTachiSpacing = staticCompositionLocalOf { TachiSpacing.forDensity(ThemeDensity.COMFORTABLE) }

/** A gap or a margin of [size], as a screen draws it at the app's default density, at the density in use. */
@Composable
@ReadOnlyComposable
fun scaled(size: Dp): Dp = LocalTachiSpacing.current.scaled(size)
