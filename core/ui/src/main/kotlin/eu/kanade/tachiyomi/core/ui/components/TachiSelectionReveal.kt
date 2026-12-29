package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion

/** Slides [TachiSelectionActions] in from the bottom while there is a [selection], null for none. */
@Composable
fun <T : Any> TachiSelectionReveal(
    selection: T?,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    val isReduced = LocalReduceMotion.current
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    // The picks are gone while the bar leaves, so it leaves with the last ones.
    var last by remember { mutableStateOf(selection) }

    if (selection != null) last = selection

    AnimatedVisibility(
        visible = selection != null,
        modifier = modifier,
        enter = if (isReduced) EnterTransition.None else slideInVertically(spatial) { height -> height } + fadeIn(),
        exit = if (isReduced) ExitTransition.None else slideOutVertically(spatial) { height -> height } + fadeOut(),
    ) {
        last?.let { shown -> content(shown) }
    }
}
