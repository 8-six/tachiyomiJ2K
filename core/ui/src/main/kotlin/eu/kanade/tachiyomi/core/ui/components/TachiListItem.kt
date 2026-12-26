package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled

private val SlotGap = 16.dp
private val TextRoom = 8.dp

/**
 * Material's list item at J2K's height: its own `ListItem` fixes 56, 72 and 88 dp and ignores the density. The slots
 * and colors are Material's, so a caller only changes the name. [startEdge] is for a card whose leading picture keeps
 * the same room at its side as above and below it, and [endEdge] for one that ends with an icon button.
 */
@Suppress("LongParameterList") // The slots of Material's ListItem.
@Composable
fun TachiListItem(
    modifier: Modifier = Modifier,
    overlineContent: (@Composable () -> Unit)? = null,
    supportingContent: (@Composable () -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    colors: ListItemColors = ListItemDefaults.colors(),
    startEdge: Dp = TachiTokens.ListHorizontalMargin,
    endEdge: Dp = TachiTokens.ListHorizontalMargin,
    headlineContent: @Composable () -> Unit,
) {
    val spacing = LocalTachiSpacing.current
    val typography = MaterialTheme.typography

    Row(
        modifier =
            modifier
                .semantics(mergeDescendants = true) {}
                .fillMaxWidth()
                .background(colors.containerColor)
                .heightIn(min = spacing.rowHeight)
                .padding(start = startEdge, end = endEdge),
        horizontalArrangement = Arrangement.spacedBy(scaled(SlotGap)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leadingContent?.let { slot -> Slot(colors.leadingContentColor, typography.bodyLarge, slot) }

        Column(modifier = Modifier.weight(1f).padding(vertical = spacing.scaled(TextRoom))) {
            overlineContent?.let { slot -> Slot(colors.overlineContentColor, typography.labelSmall, slot) }
            Slot(colors.contentColor, typography.bodyLarge, headlineContent)
            supportingContent?.let { slot -> Slot(colors.supportingContentColor, typography.bodySmall, slot) }
        }

        trailingContent?.let { slot -> Slot(colors.trailingContentColor, typography.labelSmall, slot) }
    }
}

@Composable
private fun Slot(
    color: Color,
    style: TextStyle,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides color, LocalTextStyle provides style, content = content)
}
