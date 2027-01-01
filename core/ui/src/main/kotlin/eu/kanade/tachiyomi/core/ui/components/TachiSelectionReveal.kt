package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.tachiSelectionBarEnter
import eu.kanade.tachiyomi.core.designsystem.theme.tachiSelectionBarExit

/**
 * Slides [TachiSelectionActions] in from the bottom while there is a [selection], null for none. Where the tabs hide
 * the same place, the actions wait behind them instead and the tabs slide off.
 */
@Composable
fun <T : Any> TachiSelectionReveal(
    selection: T?,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    val isReduced = LocalReduceMotion.current
    val cover = LocalBottomBarCover.current
    val density = LocalDensity.current
    val covered = { with(density) { cover().roundToPx() } }
    // The picks are gone while the bar leaves, so it leaves with the last ones.
    var last by remember { mutableStateOf(selection) }

    if (selection != null) last = selection

    AnimatedVisibility(
        visible = selection != null,
        modifier = modifier,
        enter = tachiSelectionBarEnter(isReduced = isReduced, covered = covered),
        exit = tachiSelectionBarExit(isReduced = isReduced, covered = covered),
    ) {
        last?.let { shown -> content(shown) }
    }
}

/**
 * The room a list keeps at its end for the selection's bar of a scaffold, whose bottom padding is [scaffoldBottom]. The
 * bar covers the page instead of cutting it, and the room follows the bar, above the [system] navigation.
 */
@Composable
fun rememberSelectionRoom(
    isSelecting: Boolean,
    scaffoldBottom: Dp,
    system: WindowInsets = WindowInsets.navigationBars,
): State<Dp> {
    val navigation = system.asPaddingValues().calculateBottomPadding()

    return animateDpAsState(
        targetValue = if (isSelecting) (scaffoldBottom - navigation).coerceAtLeast(0.dp) else 0.dp,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "selection room",
    )
}
