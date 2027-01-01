package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled

// J2K's preference row: 56 dp at the default density, with 10 dp over and under the text.
private val RoomOverRow = 8.dp
private val TextRoom = 10.dp

// A large icon stands beside two lines.
private val RoomOverIconRow = 16.dp
private val InfoRoom = 12.dp

/** The least height of a row of a settings page: J2K's 56 dp at the default density. */
val TachiSpacing.settingRow: Dp get() = rowHeight + scaled(RoomOverRow)

/**
 * The row of every settings page, on the page's card. It is [TachiListItem] at J2K's height and with its room over the
 * text. [modifier] is applied over the card color; a row whose own [modifier] draws the card, as `tachiCardRow` does in
 * a lazy list, sets [isOnCard]. A title over its own control is no touch target itself, so it can
 * pass a smaller [minHeight]. With a [leadingRoom], the same space is kept on the four sides of a large
 * [leadingContent]; beside a taller text it stays at the top, where a shorter row has it.
 */
@Suppress("LongParameterList") // The slots of the shared list item.
@Composable
fun TachiSettingRow(
    modifier: Modifier = Modifier,
    leadingContent: (@Composable () -> Unit)? = null,
    supportingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    minHeight: Dp = LocalTachiSpacing.current.settingRow,
    leadingRoom: Dp = 0.dp,
    isOnCard: Boolean = false,
    content: @Composable () -> Unit,
) {
    val spacing = LocalTachiSpacing.current
    val hasRoom = leadingContent != null && leadingRoom > 0.dp

    TachiListItem(
        modifier = if (isOnCard) modifier else Modifier.tachiCard().then(modifier),
        supportingContent =
            supportingContent?.let { slot ->
                { ProvideTextStyle(value = MaterialTheme.typography.bodyMedium, content = slot) }
            },
        leadingContent = leadingContent,
        trailingContent = trailingContent,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        startEdge = if (hasRoom) 0.dp else TachiTokens.ListHorizontalMargin,
        endEdge = TachiTokens.ListHorizontalMargin,
        minHeight = if (hasRoom) spacing.rowHeight + spacing.scaled(RoomOverIconRow) else minHeight,
        textVerticalPadding = spacing.scaled(TextRoom),
        leadingPadding = spacing.scaled(leadingRoom),
        leadingGap = if (hasRoom) 0.dp else spacing.medium,
        trailingGap = spacing.medium,
        headlineContent = content,
    )
}

/** A note about the rows over it, on their card. */
@Composable
fun TachiSettingInfo(
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.medium),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .tachiCard()
                .fillMaxWidth()
                .padding(horizontal = TachiTokens.ListHorizontalMargin, vertical = scaled(InfoRoom)),
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(TachiTokens.Icon),
        )

        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
