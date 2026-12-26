package eu.kanade.tachiyomi.feature.settings.components

import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.tachiCard

// The 36 dp section icon keeps its room inside the 48 dp row at 280 dpi, where whole dp padding rounds over it.
private val LeadingRoom = 5.5.dp

/**
 * The row of every settings page, at the density's row height (48 dp at the default one), on the settings card. It is
 * [TachiListItem] with the card, the leading room and the tighter settings paddings. [modifier] is applied over the
 * card color. A title over its own control is no touch target itself, so it can pass a smaller [minHeight]. The room
 * around a [leadingContent] is the same on its four sides, and sets the height of a row whose text is no taller;
 * beside a taller text it stays at the top, where a one-line row has it.
 */
@Suppress("LongParameterList") // The slots of the shared list item.
@Composable
internal fun SettingsListItem(
    modifier: Modifier = Modifier,
    leadingContent: (@Composable () -> Unit)? = null,
    supportingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    minHeight: Dp = LocalTachiSpacing.current.rowHeight,
    content: @Composable () -> Unit,
) {
    val spacing = LocalTachiSpacing.current

    TachiListItem(
        modifier = Modifier.tachiCard().then(modifier),
        supportingContent = supportingContent,
        leadingContent = leadingContent,
        trailingContent = trailingContent,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        startEdge = if (leadingContent == null) TachiTokens.ListHorizontalMargin else 0.dp,
        endEdge = TachiTokens.ListHorizontalMargin,
        minHeight = minHeight,
        leadingPadding = spacing.scaled(LeadingRoom),
        leadingGap = 0.dp,
        trailingGap = spacing.medium,
        headlineContent = content,
    )
}
