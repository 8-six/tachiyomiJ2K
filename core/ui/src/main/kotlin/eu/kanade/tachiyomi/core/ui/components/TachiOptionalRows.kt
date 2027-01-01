package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.updateTransition
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.core.designsystem.theme.tachiFoldExit
import eu.kanade.tachiyomi.core.designsystem.theme.tachiUnfoldEnter

/** Rows of a [TachiCardGroups] that show only while another setting asks for them, unfolding as they come and go. */
@Composable
fun TachiOptionalRows(
    isVisible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    TachiOptionalRows(value = Unit.takeIf { isVisible }, modifier = modifier) { content() }
}

/** [TachiOptionalRows] of a [value] that can go away: they fold showing the last one. */
@Composable
fun <T : Any> TachiOptionalRows(
    value: T?,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    val transition = updateTransition(targetState = value, label = "optional rows")

    transition.AnimatedVisibility(
        visible = { shown -> shown != null },
        modifier = modifier,
        enter = tachiUnfoldEnter(),
        exit = tachiFoldExit(),
    ) {
        (transition.targetState ?: transition.currentState)?.let { shown ->
            TachiCardRows { content(shown) }
        }
    }
}
