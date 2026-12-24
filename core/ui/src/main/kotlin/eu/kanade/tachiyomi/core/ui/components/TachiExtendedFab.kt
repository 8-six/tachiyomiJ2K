package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing

private const val RESIZE_MILLIS = 150
private const val FADE_MILLIS = 80

private val FabSize = 56.dp

/**
 * A floating button with a label that folds away. The label fades out before the button narrows and in after it has
 * widened, so it is never seen cut. [description] is what a screen reader says, folded or not.
 */
@Suppress("LongParameterList") // The button's state, action, two texts and icon.
@Composable
fun TachiExtendedFab(
    expanded: Boolean,
    onClick: () -> Unit,
    label: String,
    description: String,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    val isReduced = LocalReduceMotion.current
    val spacing = LocalTachiSpacing.current

    FloatingActionButton(
        onClick = onClick,
        modifier = modifier.semantics { contentDescription = description },
    ) {
        Row(
            modifier = Modifier.defaultMinSize(minWidth = FabSize, minHeight = FabSize).padding(spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon()
            AnimatedVisibility(
                visible = expanded,
                enter = labelEnter(isReduced),
                exit = labelExit(isReduced),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(start = spacing.small).clearAndSetSemantics {},
                )
            }
        }
    }
}

// Widen first, then show the text.
private fun labelEnter(isReduced: Boolean): EnterTransition =
    if (isReduced) {
        EnterTransition.None
    } else {
        expandHorizontally(tween(RESIZE_MILLIS)) + fadeIn(tween(FADE_MILLIS, delayMillis = RESIZE_MILLIS))
    }

// Hide the text first, then narrow.
private fun labelExit(isReduced: Boolean): ExitTransition =
    if (isReduced) {
        ExitTransition.None
    } else {
        fadeOut(tween(FADE_MILLIS)) + shrinkHorizontally(tween(RESIZE_MILLIS, delayMillis = FADE_MILLIS))
    }
