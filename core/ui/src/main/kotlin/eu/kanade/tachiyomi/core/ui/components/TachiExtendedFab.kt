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
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.designsystem.theme.speed
import eu.kanade.tachiyomi.core.ui.cover.fadesWithPage

private const val RESIZE_MILLIS = 150
private const val FADE_MILLIS = 80

private val FabSize = 56.dp

/**
 * A floating button with a label that folds away. The label fades out before the button narrows and in after it has
 * widened, so it is never seen cut. [description] is what a screen reader says, folded or not. Beside the main choice,
 * the other one [isSecondary], in quieter colors.
 */
@Suppress("LongParameterList") // The button's state, action, two texts, icon and rank.
@Composable
fun TachiExtendedFab(
    expanded: Boolean,
    onClick: () -> Unit,
    label: String,
    description: String,
    modifier: Modifier = Modifier,
    isSecondary: Boolean = false,
    icon: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isReduced = LocalReduceMotion.current
    val speed = MaterialTheme.motionScheme.speed
    val spacing = LocalTachiSpacing.current

    FloatingActionButton(
        onClick = onClick,
        modifier = modifier.fadesWithPage(isFirstToGo = true).semantics { contentDescription = description },
        containerColor = if (isSecondary) colors.surfaceContainerHighest else colors.primary,
        contentColor = if (isSecondary) colors.onSurface else colors.onPrimary,
    ) {
        Row(
            modifier =
                Modifier
                    .defaultMinSize(minWidth = FabSize, minHeight = FabSize)
                    .padding(
                        start = spacing.scaled(16.dp),
                        top = spacing.medium,
                        end = spacing.scaled(16.dp),
                        bottom = spacing.medium,
                    ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon()
            AnimatedVisibility(
                visible = expanded,
                enter = labelEnter(isReduced = isReduced, speed = speed),
                exit = labelExit(isReduced = isReduced, speed = speed),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    modifier =
                        Modifier
                            .padding(start = spacing.scaled(12.dp), end = spacing.scaled(4.dp))
                            .clearAndSetSemantics {},
                )
            }
        }
    }
}

// Widen first, then show the text.
private fun labelEnter(
    isReduced: Boolean,
    speed: Float,
): EnterTransition =
    if (isReduced) {
        EnterTransition.None
    } else {
        val resizeMillis = (RESIZE_MILLIS / speed).toInt()

        expandHorizontally(tween(resizeMillis)) +
            fadeIn(tween((FADE_MILLIS / speed).toInt(), delayMillis = resizeMillis))
    }

// Hide the text first, then narrow.
private fun labelExit(
    isReduced: Boolean,
    speed: Float,
): ExitTransition =
    if (isReduced) {
        ExitTransition.None
    } else {
        val fadeMillis = (FADE_MILLIS / speed).toInt()

        fadeOut(tween(fadeMillis)) +
            shrinkHorizontally(tween((RESIZE_MILLIS / speed).toInt(), delayMillis = fadeMillis))
    }
