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
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens

private val SlotGap = 16.dp
private val RowVertical = 6.dp

/**
 * Material's list item at J2K's height: its own `ListItem` fixes 56, 72 and 88 dp and ignores the density. The slots
 * and colors are Material's, so a caller only changes the name.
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
    headlineContent: @Composable () -> Unit,
) {
    val spacing = LocalTachiSpacing.current
    val typography = MaterialTheme.typography
    val hasSecondLine = supportingContent != null || overlineContent != null

    Row(
        modifier =
            modifier
                .semantics(mergeDescendants = true) {}
                .fillMaxWidth()
                .background(colors.containerColor)
                .heightIn(min = if (hasSecondLine) spacing.twoLineRowHeight else spacing.rowHeight)
                .padding(horizontal = TachiTokens.ListHorizontalMargin, vertical = RowVertical),
        horizontalArrangement = Arrangement.spacedBy(SlotGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leadingContent?.let { slot -> Slot(colors.leadingContentColor, typography.bodyLarge, slot) }

        Column(modifier = Modifier.weight(1f)) {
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
