package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.tachiFadeThrough

/** What a search card holds: its [search], or the [selectionRow] while there is a selection, null for none. */
@Composable
fun TachiSelectionSwap(
    selectionRow: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    search: @Composable () -> Unit,
) {
    val isReduced = LocalReduceMotion.current
    // The picks are gone while the row fades out, so it leaves with the last ones.
    var lastRow by remember { mutableStateOf(selectionRow) }

    if (selectionRow != null) lastRow = selectionRow

    AnimatedContent(
        targetState = selectionRow != null,
        modifier = modifier,
        transitionSpec = { tachiFadeThrough(isReduced) },
        contentAlignment = Alignment.Center,
        label = "search or selection",
    ) { isSelecting ->
        if (isSelecting) lastRow?.invoke() else search()
    }
}
