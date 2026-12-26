package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp

private val MarkSize = 24.dp
private val MarkIconSize = 16.dp
private val DashWidth = 10.dp
private val DashHeight = 2.dp

/**
 * The app's mark of a selected cover, card or option: a primary badge in the theme's extra-large shape, round at the
 * default and rounder corner styles and square at the square one, with a check, or a dash while [state] is
 * [ToggleableState.Indeterminate]. It is drawn on a cover or control, so its size stays fixed at every density; it is
 * visual only, and the cover, card or row around it owns the click and the selected semantics. [ToggleableState.Off]
 * draws nothing.
 */
@Composable
fun TachiSelectionMark(
    modifier: Modifier = Modifier,
    state: ToggleableState = ToggleableState.On,
) {
    if (state == ToggleableState.Off) return

    val colors = MaterialTheme.colorScheme

    Box(
        modifier =
            modifier
                .size(MarkSize)
                .background(colors.primary, MaterialTheme.shapes.extraLarge),
        contentAlignment = Alignment.Center,
    ) {
        if (state == ToggleableState.On) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = colors.onPrimary,
                modifier = Modifier.size(MarkIconSize),
            )
        } else {
            Box(
                modifier =
                    Modifier
                        .size(width = DashWidth, height = DashHeight)
                        .background(colors.onPrimary, MaterialTheme.shapes.extraSmall),
            )
        }
    }
}
