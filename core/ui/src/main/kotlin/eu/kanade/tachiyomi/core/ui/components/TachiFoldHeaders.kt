package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled

// The arrow of a title stands over those of the cards.
private val ArrowEdge = 16.dp

/**
 * A [TachiSectionTitle] that folds its group, with the [count] of what the group holds. [onExpandedChange] is null
 * while the group cannot fold, as during a search, and [action] is for a control of the open group.
 */
@Suppress("LongParameterList") // The title, its count, the fold and the group's control.
@Composable
fun TachiFoldTitle(
    title: String,
    count: Int,
    isExpanded: Boolean,
    onExpandedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    action: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .foldIf(isExpanded = isExpanded, onExpandedChange = onExpandedChange)
                .heightIn(min = TachiTokens.TouchTarget)
                .padding(start = TachiTokens.CardTextMargin, end = TachiTokens.CardMargin + scaled(ArrowEdge)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            TachiHeadingText(text = title, maxLines = 1, modifier = Modifier.weight(weight = 1f, fill = false))
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = scaled(8.dp)),
            )
        }

        action()

        if (onExpandedChange != null) TachiFoldArrow(isExpanded = isExpanded)
    }
}

/** A row of one line that folds the rows after it on the same card, with the [count] of them. */
@Composable
fun TachiFoldCountRow(
    label: String,
    count: Int,
    isExpanded: Boolean,
    onExpandedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .foldIf(isExpanded = isExpanded, onExpandedChange = onExpandedChange)
                .heightIn(min = TachiTokens.TouchTarget)
                .padding(start = TachiTokens.ListHorizontalMargin, end = scaled(ArrowEdge)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = scaled(8.dp)),
        )

        if (onExpandedChange != null) TachiFoldArrow(isExpanded = isExpanded)
    }
}

@Composable
private fun Modifier.foldIf(
    isExpanded: Boolean,
    onExpandedChange: ((Boolean) -> Unit)?,
): Modifier =
    if (onExpandedChange == null) this else tachiFold(isExpanded = isExpanded, onExpandedChange = onExpandedChange)
