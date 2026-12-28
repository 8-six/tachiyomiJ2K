package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.tachiFoldExit
import eu.kanade.tachiyomi.core.designsystem.theme.tachiUnfoldEnter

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
    AnimatedVisibility(
        visible = isExpanded,
        modifier = modifier,
        enter = tachiUnfoldEnter(),
        exit = tachiFoldExit(),
    ) {
        TachiCardDepth { TachiCardRows(content = content) }
    }
}
