package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing

/** The row that opens and closes the [TachiFoldRows] after it, with a [summary] of what they hold. */
@Composable
fun TachiFoldRow(
    label: String,
    summary: String,
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiListItem(
        modifier = modifier.tachiFold(isExpanded = isExpanded, onExpandedChange = onExpandedChange),
        supportingContent = { Text(text = summary, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        trailingContent = { TachiFoldArrow(isExpanded = isExpanded) },
        colors = tachiItemColors(),
        textVerticalPadding = LocalTachiSpacing.current.itemVertical,
    ) {
        Text(text = label)
    }
}

/** The rows a [TachiFoldRow] opens, on the same card of [TachiCardGroups] and one [TachiCardDepth] below. */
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
        TachiCardDepth { TachiCardRows(content = content) }
    }
}
