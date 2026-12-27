package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.R

private const val ARROW_EXPANDED_DEGREES = 180f

/** The row that opens and closes the [TachiFoldRows] after it, with a [summary] of what they hold. */
@Composable
fun TachiFoldRow(
    label: String,
    summary: String,
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = stringResource(if (isExpanded) R.string.settings_menu_expanded else R.string.settings_menu_collapsed)
    val turn by animateFloatAsState(
        targetValue = if (isExpanded) ARROW_EXPANDED_DEGREES else 0f,
        animationSpec = if (LocalReduceMotion.current) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "fold arrow",
    )

    TachiListItem(
        modifier =
            modifier
                .clickable(role = Role.Button) { onExpandedChange(!isExpanded) }
                .semantics {
                    stateDescription = state

                    if (isExpanded) {
                        collapse {
                            onExpandedChange(false)
                            true
                        }
                    } else {
                        expand {
                            onExpandedChange(true)
                            true
                        }
                    }
                },
        supportingContent = { Text(text = summary, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        trailingContent = {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.rotate(turn),
                tint = if (isExpanded) MaterialTheme.colorScheme.primary else LocalContentColor.current,
            )
        },
        colors = tachiItemColors(),
        textVerticalPadding = LocalTachiSpacing.current.itemVertical,
    ) {
        Text(text = label)
    }
}

/** The rows a [TachiFoldRow] opens, on the same card of [TachiCardGroups]. */
@Composable
fun TachiFoldRows(
    isExpanded: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val isReduced = LocalReduceMotion.current
    val motion = MaterialTheme.motionScheme

    AnimatedVisibility(
        visible = isExpanded,
        modifier = modifier,
        enter =
            if (isReduced) {
                EnterTransition.None
            } else {
                expandVertically(motion.fastSpatialSpec()) + fadeIn(motion.fastEffectsSpec())
            },
        exit =
            if (isReduced) {
                ExitTransition.None
            } else {
                shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec())
            },
    ) {
        TachiCardRows(content = content)
    }
}
