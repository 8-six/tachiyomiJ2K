package eu.kanade.tachiyomi.feature.settings.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.tachiCard

private val LeadingRoom = 10.dp

/**
 * The row of every settings page: 48 dp with a title and 56 dp with a one-line summary, as J2K's preferences. The M3
 * list item is not used because it keeps a two-line row at 72 dp at least. [modifier] is applied over the card color.
 * A title over its own control is no touch target itself, so it can pass a smaller [minHeight]. The room around a
 * [leadingContent] is the same on its four sides, and sets the height of a row whose text is no taller; beside a
 * taller text it stays at the top, where a one-line row has it.
 */
@Suppress("LongParameterList") // The slots of the M3 list item it stands in for.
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
    val colors = MaterialTheme.colorScheme
    val rowHeight = with(LocalDensity.current) { minHeight.roundToPx() }
    val place = Alignment.Vertical { size, space -> (minOf(a = rowHeight, b = space) - size).coerceAtLeast(0) / 2 }
    val textStart = if (leadingContent == null) TachiTokens.ListHorizontalMargin else 0.dp

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .tachiCard()
                .then(modifier)
                .heightIn(min = minHeight)
                .padding(end = TachiTokens.ListHorizontalMargin),
    ) {
        leadingContent?.let { leading ->
            Box(modifier = Modifier.align(place).padding(spacing.scaled(LeadingRoom))) { leading() }
        }

        Column(modifier = Modifier.weight(1f).padding(start = textStart, top = spacing.small, bottom = spacing.small)) {
            CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
                ProvideTextStyle(MaterialTheme.typography.bodyLarge, content)
            }

            supportingContent?.let { supporting ->
                CompositionLocalProvider(LocalContentColor provides colors.onSurfaceVariant) {
                    ProvideTextStyle(MaterialTheme.typography.bodyMedium, supporting)
                }
            }
        }

        trailingContent?.let { trailing ->
            Spacer(modifier = Modifier.width(spacing.medium))
            trailing()
        }
    }
}
