package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val BaseMargin = 16.dp

object TachiTokens {
    val TouchTarget = 48.dp
    val Icon = 24.dp
    val Spacing = 4.dp

    /** The room at the sides of a screen, the same for its titles, cards and rows. */
    val ListHorizontalMargin: Dp
        @Composable
        @ReadOnlyComposable
        get() = scaled(BaseMargin)

    val GridGap = 8.dp
}
