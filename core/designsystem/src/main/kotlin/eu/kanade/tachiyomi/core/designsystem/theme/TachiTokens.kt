package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

private val BaseMargin = 16.dp
private val BaseCardMargin = 10.dp

object TachiTokens {
    val TouchTarget = 48.dp
    val Icon = 24.dp
    val Spacing = 4.dp

    /** The room at the sides of a screen, the same for its titles, cards and rows. */
    val ListHorizontalMargin: Dp
        @Composable
        @ReadOnlyComposable
        get() = scaled(BaseMargin)

    /** The room beside a card of a list, smaller than that of the text around it, as in J2K. */
    val CardMargin: Dp
        @Composable
        @ReadOnlyComposable
        get() = scaled(BaseCardMargin)

    /** Where the text of a card starts, for a title or a note that stands over or under one. */
    val CardTextMargin: Dp
        @Composable
        @ReadOnlyComposable
        get() = CardMargin + ListHorizontalMargin

    val GridGap = 8.dp

    /** The cover of a row with one or two lines. */
    val SmallCover = DpSize(width = 40.dp, height = 40.dp)

    /** The cover of a taller row. */
    val LargeCover = DpSize(width = 60.dp, height = 80.dp)
}
