package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled

private val SlotGap = 16.dp

/**
 * Material's list item at J2K's height: its own `ListItem` fixes 56, 72 and 88 dp and ignores the density. The slots
 * and colors are Material's, so a caller only changes the name. [startEdge] is for a card whose leading picture keeps
 * the same room at its side as above and below it, and [endEdge] for one that ends with an icon button.
 *
 * [minHeight] defaults to [LocalTachiSpacing]'s row height; a title above its own control can pass a smaller one.
 * [leadingPadding] gives a leading slot the same room on all four sides and keeps it at the top of a taller row,
 * where a one-line row has it. [leadingGap] and [trailingGap] set the space after a leading slot and before a trailing
 * one, and [textVerticalPadding] sets the room above and below the text column.
 */
@Suppress("LongParameterList") // The slots and spacing of Material's ListItem, which a few rows tune.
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
    minHeight: Dp = LocalTachiSpacing.current.rowHeight,
    leadingPadding: Dp = 0.dp,
    leadingGap: Dp = LocalTachiSpacing.current.scaled(SlotGap),
    trailingGap: Dp = LocalTachiSpacing.current.scaled(SlotGap),
    textVerticalPadding: Dp = 0.dp,
    headlineContent: @Composable () -> Unit,
) {
    val typography = MaterialTheme.typography
    val rowHeight = with(LocalDensity.current) { minHeight.roundToPx() }
    val place = Alignment.Vertical { size, space -> (minOf(a = rowHeight, b = space) - size).coerceAtLeast(0) / 2 }

    Row(
        modifier =
            modifier
                .semantics(mergeDescendants = true) {}
                .fillMaxWidth()
                .background(colors.containerColor)
                .heightIn(min = minHeight)
                .tachiIndent()
                .padding(start = startEdge, end = endEdge),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leadingContent?.let { slot ->
            if (leadingPadding > 0.dp) {
                Box(modifier = Modifier.align(place).padding(leadingPadding)) {
                    Slot(colors.leadingContentColor, typography.bodyLarge, slot)
                }
            } else {
                Slot(colors.leadingContentColor, typography.bodyLarge, slot)
            }

            Spacer(modifier = Modifier.width(leadingGap))
        }

        Column(modifier = Modifier.weight(1f).padding(vertical = textVerticalPadding)) {
            overlineContent?.let { slot -> Slot(colors.overlineContentColor, typography.labelSmall, slot) }
            Slot(colors.contentColor, typography.bodyLarge, headlineContent)
            supportingContent?.let { slot -> Slot(colors.supportingContentColor, typography.bodySmall, slot) }
        }

        trailingContent?.let { slot ->
            Spacer(modifier = Modifier.width(trailingGap))
            Slot(colors.trailingContentColor, typography.labelSmall, slot)
        }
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
