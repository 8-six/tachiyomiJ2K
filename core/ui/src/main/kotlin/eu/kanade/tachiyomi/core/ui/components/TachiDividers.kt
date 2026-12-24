package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/** The line between two parts of a list or a menu. */
@NonRestartableComposable
@Composable
fun TachiDivider(
    modifier: Modifier = Modifier,
    color: Color = DividerDefaults.color,
) {
    HorizontalDivider(modifier = modifier, color = color)
}

/** [TachiDivider] between two things side by side. */
@NonRestartableComposable
@Composable
fun TachiVerticalDivider(
    modifier: Modifier = Modifier,
    color: Color = DividerDefaults.color,
) {
    VerticalDivider(modifier = modifier, color = color)
}
